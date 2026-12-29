"""The ingestion pipeline's side of RabbitMQ: song.ingested in, song.analyzed out.

The backend creates the exchanges and queues (IngestionMessagingConfig.java); this only uses them.
"""

import asyncio
import logging
from collections.abc import Mapping
from dataclasses import dataclass, field

import aio_pika
from aio_pika.abc import AbstractExchange, AbstractIncomingMessage
from pydantic import ValidationError
from spacy.language import Language

from nlp.analysis import analyse_lines
from nlp.models import SongAnalyzed, SongIngested
from nlp.pipeline import MODEL

EXCHANGE = "lyricsync"
DEAD_EXCHANGE = "lyricsync.dead"
QUEUE = "nlp.song-ingested"
ANALYZED = "song.analyzed"
FAILURE_REASON = "x-failure-reason"
RECONNECT_AFTER_SECONDS = 5

log = logging.getLogger("uvicorn.error")


@dataclass(frozen=True)
class Broker:
    """Separate values, not a URL: a password may contain any character."""

    host: str
    port: int
    user: str
    password: str = field(repr=False)

    @classmethod
    def from_env(cls, env: Mapping[str, str]) -> "Broker | None":
        """None without RABBITMQ_HOST: then only the HTTP API runs."""
        if not env.get("RABBITMQ_HOST"):
            return None
        return cls(
            host=env["RABBITMQ_HOST"],
            port=int(env.get("RABBITMQ_PORT", "5672")),
            user=env["RABBITMQ_USER"],
            password=env["RABBITMQ_PASSWORD"],
        )


async def consume_forever(broker: Broker, nlp: Language) -> None:
    """Starts over after any trouble: RabbitMQ restarting, or the backend not having created the queue yet."""
    while True:
        try:
            await _consume(broker, nlp)
        except Exception as error:
            log.warning(
                "RabbitMQ: %s: %s; trying again in %s s", type(error).__name__, error, RECONNECT_AFTER_SECONDS
            )
        await asyncio.sleep(RECONNECT_AFTER_SECONDS)


async def _consume(broker: Broker, nlp: Language) -> None:
    connection = await aio_pika.connect(
        host=broker.host, port=broker.port, login=broker.user, password=broker.password, timeout=10
    )
    async with connection:
        channel = await connection.channel()  # with publisher confirms: publish() waits for RabbitMQ's yes
        await channel.set_qos(prefetch_count=1)
        results = await channel.get_exchange(EXCHANGE)
        dead = await channel.get_exchange(DEAD_EXCHANGE)
        queue = await channel.get_queue(QUEUE)

        stopped = asyncio.get_running_loop().create_future()

        def stop(error: BaseException | None) -> None:
            if not stopped.done():
                stopped.set_exception(error or ConnectionError("connection closed"))

        connection.close_callbacks.add(lambda _, error: stop(error))
        channel.close_callbacks.add(lambda _, error: stop(error))

        async def on_message(message: AbstractIncomingMessage) -> None:
            try:
                await handle(nlp, message, results, dead)
            except Exception as error:
                stop(error)

        await queue.consume(on_message)
        log.info("RabbitMQ: waiting for songs")
        await stopped


async def handle(
    nlp: Language, message: AbstractIncomingMessage, results: AbstractExchange, dead: AbstractExchange
) -> None:
    """Acknowledges only once RabbitMQ has the answer, so a crash repeats the song, never loses it."""
    try:
        song = SongIngested.model_validate_json(message.body)
        # spaCy is CPU-bound: in a thread, so heartbeats and /health keep working
        lines = await asyncio.to_thread(analyse_lines, nlp, song.lines)
    except ValidationError as error:
        await _give_up(message, dead, f"The word analysis can't read the song: {_first_problem(error)}")
    except Exception:
        log.exception("Analysing a song failed")
        await _give_up(message, dead, "The word analysis failed on this song")
    else:
        answer = SongAnalyzed(
            song_id=song.song_id,
            run_id=song.run_id,
            model=MODEL,
            model_version=nlp.meta["version"],
            lines=lines,
        )
        await results.publish(_message(answer.model_dump_json(by_alias=True).encode()), ANALYZED)
        log.info("Analysed song %s (%d lines)", song.song_id, len(lines))
    await message.ack()


async def _give_up(message: AbstractIncomingMessage, dead: AbstractExchange, reason: str) -> None:
    await dead.publish(_message(message.body, {FAILURE_REASON: reason}), message.routing_key or "")


def _message(body: bytes, headers: dict[str, str] | None = None) -> aio_pika.Message:
    return aio_pika.Message(
        body,
        content_type="application/json",
        delivery_mode=aio_pika.DeliveryMode.PERSISTENT,
        headers=headers,
    )


def _first_problem(error: ValidationError) -> str:
    problem = error.errors()[0]
    where = ".".join(str(part) for part in problem["loc"])
    return f"{where}: {problem['msg']}" if where else problem["msg"]
