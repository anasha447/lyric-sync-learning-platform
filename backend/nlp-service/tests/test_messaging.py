"""What happens to one message. The broker is replaced by a recorder; the real one is used by the
backend's tests and by the end-to-end test in CI."""

import asyncio
import json
from types import SimpleNamespace

import pytest

from nlp import messaging

SONG = "0b8f7a52-7a4e-4b39-9d55-0b1d6a3c0001"
RUN = "5f0c1f8e-3a52-4d0b-8a51-6c1d2e3f0002"


class Exchange:
    def __init__(self, fails=False):
        self.sent = []
        self.fails = fails

    async def publish(self, message, routing_key):
        if self.fails:
            raise ConnectionError("RabbitMQ is gone")
        self.sent.append((routing_key, message))


class Incoming(SimpleNamespace):
    acked = False

    async def ack(self):
        self.acked = True


def incoming(body) -> Incoming:
    raw = body if isinstance(body, bytes) else json.dumps(body).encode()
    return Incoming(body=raw, routing_key="song.ingested", content_type="application/json")


def handle(german, message, results=None, dead=None):
    results, dead = results or Exchange(), dead or Exchange()
    asyncio.run(messaging.handle(german, message, results, dead))
    return results.sent, dead.sent


def test_answers_with_the_tokens_of_every_line(german):
    message = incoming(
        {
            "songId": SONG,
            "runId": RUN,
            "lines": [{"index": 0, "text": "Ruf mich an"}, {"index": 2, "text": "Haus"}],
        }
    )

    [(routing_key, answer)], dead = handle(german, message)

    body = json.loads(answer.body)
    assert routing_key == "song.analyzed"
    assert answer.content_type == "application/json"
    assert answer.delivery_mode == 2  # survives a RabbitMQ restart
    assert body["songId"] == SONG
    assert body["runId"] == RUN  # so the backend knows which of its requests this answers
    assert body["modelVersion"] == "3.8.0"
    assert [line["index"] for line in body["lines"]] == [0, 2]
    assert body["lines"][0]["tokens"][0]["separableLemma"] == "anrufen"
    assert message.acked
    assert not dead


@pytest.mark.parametrize(
    ("body", "reason"),
    [
        (
            {"songId": SONG, "runId": RUN, "lines": [{"index": 4, "text": "la" * 300}]},
            "The word analysis can't read the song: lines.0.text: String should have at most 500 characters",
        ),
        (b"not json", "The word analysis can't read the song: Invalid JSON"),
    ],
)
def test_gives_up_on_a_song_it_cannot_read_and_says_why(german, body, reason):
    message = incoming(body)

    sent, [(routing_key, letter)] = handle(german, message)

    assert letter.headers["x-failure-reason"].startswith(reason)
    assert letter.body == message.body
    assert routing_key == "song.ingested"
    assert message.acked
    assert not sent


def test_an_unexpected_error_fails_the_song_without_showing_internals(german, monkeypatch):
    def broken(*_):
        raise RuntimeError("secret detail")

    monkeypatch.setattr(messaging, "analyse_lines", broken)

    _, [(_, letter)] = handle(german, incoming({"songId": SONG, "runId": RUN, "lines": []}))

    assert letter.headers["x-failure-reason"] == "The word analysis failed on this song"


def test_keeps_the_message_when_the_answer_cannot_be_sent(german):
    message = incoming({"songId": SONG, "runId": RUN, "lines": []})

    with pytest.raises(ConnectionError):
        handle(german, message, results=Exchange(fails=True))

    assert not message.acked  # RabbitMQ delivers it again


def test_connects_only_when_a_broker_is_configured():
    env = {"RABBITMQ_HOST": "mq", "RABBITMQ_USER": "me", "RABBITMQ_PASSWORD": "p@ss/w:rd"}

    assert messaging.Broker.from_env({}) is None
    assert messaging.Broker.from_env(env).password == "p@ss/w:rd"
    assert "p@ss" not in repr(messaging.Broker.from_env(env))  # never in a log
