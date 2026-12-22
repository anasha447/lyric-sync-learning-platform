# nlp-service

Analyses German lyric lines with spaCy (`de_core_news_md`): each line's tokens with their position, lemma, part of speech, morphology, and the other half of a split separable verb. The RabbitMQ pipeline arrives in BE-4.4.

The spaCy model is installed from spaCy's own GitHub release (pinned by URL in `pyproject.toml`, hash in `uv.lock`), not from PyPI, where spaCy's models aren't published (the `de-core-news-md` there is an empty 999.9.9 stub against dependency confusion).

## Run

```bash
uv sync                 # install the locked packages
uv run pytest           # tests (with the real model)
uv run ruff check .     # lint
uv run uvicorn nlp.main:app --reload   # http://localhost:8000/docs
```

## API

| Method & path | What it does |
|---|---|
| `GET /health` | `{"status": "UP", "model": "de_core_news_md", "modelVersion": "3.8.0"}` once the model is loaded |
| `POST /analyze` | `{"lines": [{"index": 0, "text": "Ich ging nach Hause"}]}` → each line's tokens (below) |

Lines are at most 500 characters, at most 1000 per request. Punctuation and emoji aren't tokens; an attached "es" is its own token (*geht's* → *geht* + *'s*).

A token, here the first half of *Ich **rufe** dich **an***:

```json
{
  "index": 1, "text": "rufe", "start": 4, "end": 8,
  "lemma": "rufen", "pos": "VERB",
  "morph": {"Mood": "Ind", "Number": "Sing", "Person": "1", "Tense": "Pres", "VerbForm": "Fin"},
  "partnerIndex": 3, "separableLemma": "anrufen"
}
```

- `start` and `end` count UTF-16 units, so `line.substring(start, end)` works in Java and JavaScript, emoji included.
- `morph` holds only the features that apply; a noun has `Gender`, `Number` and `Case`.
- `separableLemma` is a best guess. On 40 unseen lines 35 were right (`tests/test_quality.py`); most misses are prefixes the model doesn't mark, one was a wrong lemma.
