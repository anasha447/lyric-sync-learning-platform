"""Entry point. Songs arrive through RabbitMQ (nlp.messaging) when RABBITMQ_HOST is set;
`/analyze` runs the same analysis over HTTP for tests and debugging; Traefik has no route to it."""

import asyncio
import os
from collections.abc import AsyncIterator
from contextlib import asynccontextmanager, suppress
from typing import Annotated

from fastapi import Depends, FastAPI, Request
from spacy.language import Language

from nlp.analysis import analyse_lines
from nlp.messaging import Broker, consume_forever
from nlp.models import AnalyzeRequest, AnalyzeResponse, Health
from nlp.pipeline import MODEL, load_pipeline


@asynccontextmanager
async def lifespan(app: FastAPI) -> AsyncIterator[None]:
    # Loading takes a few seconds and ~150 MB: once per process, never per request.
    app.state.nlp = load_pipeline()
    broker = Broker.from_env(os.environ)
    if broker is None:
        yield
        return
    consumer = asyncio.create_task(consume_forever(broker, app.state.nlp))
    yield
    consumer.cancel()  # a song in progress isn't acknowledged, so RabbitMQ hands it out again
    with suppress(asyncio.CancelledError):
        await consumer


app = FastAPI(title="lyricsync nlp-service", version="0.1.0", lifespan=lifespan)


def get_nlp(request: Request) -> Language:
    return request.app.state.nlp


NlpDep = Annotated[Language, Depends(get_nlp)]


@app.get("/health")
def health(nlp: NlpDep) -> Health:
    return Health(status="UP", model=MODEL, model_version=nlp.meta["version"])


# A plain `def`: spaCy is CPU-bound, so FastAPI runs it in its thread pool, not on the event loop.
@app.post("/analyze")
def analyze(body: AnalyzeRequest, nlp: NlpDep) -> AnalyzeResponse:
    return AnalyzeResponse(
        model=MODEL, model_version=nlp.meta["version"], lines=analyse_lines(nlp, body.lines)
    )
