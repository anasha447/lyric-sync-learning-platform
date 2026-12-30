# How much traffic we can take

Measured on 30 December 2026 with `deploy/load.sh`, before the site is online. The server parts ran on 4 cores of a PC, with the memory limits of the production setup; the load came from the other 4 cores. **The real server will be slower:** its cores are shared with other customers, and requests travel through Cloudflare Tunnel. Measure again there (OPS-2).

## In short

| Part | Limit | Kind of number |
|---|---|---|
| Website on Cloudflare's free plan | 100,000 page requests a day ≈ **14,000 visits a day** | Cloudflare's limit, divided by a counted visit |
| Our server, songs in memory | at least **1,200 requests a second** | measured; the limit wasn't reached |
| Our server, songs from the database | **300 requests a second** | measured; slower at the end |
| Our server, to plan with | **100 requests a second** ≈ 18,000 people listening at once | estimate: a third of the measured value |

The website's daily limit comes first, not the server. One visit here means: open the library and three songs. Somebody who listens opens a new song about every 3 minutes, so they send one request to our server in that time.

## Measurements

The song answer is 113 KB, the list 2 KB. Three of four requests ask for a song. Every request comes from another visitor, because one visitor may only send 20 a second. Each row ran for 15 seconds.

300 songs, all of them in the backend's memory:

| Sent per second | Failed | Median | 95% within | 99% within | Data |
|---|---|---|---|---|---|
| 200 | 0% | 2 ms | 5 ms | 9 ms | 17 MB/s |
| 400 | 0% | 2 ms | 4 ms | 7 ms | 35 MB/s |
| 600 | 0% | 2 ms | 12 ms | 50 ms | 51 MB/s |
| 800 | 0% | 2 ms | 65 ms | 179 ms | 69 MB/s |
| 1,000 | 0% | 2 ms | 15 ms | 35 ms | 86 MB/s |
| 1,200 | 0% | 2 ms | 14 ms | 34 ms | 103 MB/s |

3,000 songs in random order. The memory keeps 500, so most come from the database:

| Sent per second | Failed | Median | 95% within | 99% within | Data |
|---|---|---|---|---|---|
| 50 | 0% | 10 ms | 55 ms | 122 ms | 4 MB/s |
| 100 | 0% | 8 ms | 265 ms | 808 ms | 9 MB/s |
| 150 | 0% | 7 ms | 19 ms | 39 ms | 13 MB/s |
| 200 | 0% | 7 ms | 18 ms | 31 ms | 17 MB/s |
| 300 | 0% | 11 ms | 579 ms | 1,171 ms | 26 MB/s |

In an earlier run, 400 a second from the database was too much: 256 were answered, and 35% failed.

## What the tests found

- **Traefik was killed at 1,200 requests a second.** 128 MB was too little. It has 256 MB now, and Go knows about the limit (`GOMEMLIMIT`).
- **The library loaded every song page in advance.** One view cost 24 page requests on a PC, and a click asked for the page again anyway. Now it costs 4. Before, the free plan would have been used up after about 3,700 visits a day.

## What breaks first, and what we do then

| Step | Sign | Answer | Cost |
|---|---|---|---|
| 1 | More than 100,000 page requests a day | Workers Paid: 10 million requests a month included | $5 a month |
| 2 | Many songs, or slow answers | Cloudflare keeps our song answers for a day (OPS-4). The target is 90% of song requests | free, needs the domain |
| 3 | The network of the server is full: 1,200 requests a second are over 800 Mbit/s | Compress the answers on our server | free |
| 4 | The processor is full | A bigger server first, then a second backend with Redis as the shared cache | more per month |

## What this doesn't say

- **Login, saved words and reviews** don't exist yet. They can't be cached, so they will cost the server more than songs do.
- **Audio** comes from R2, not from our server. 10 million reads a month are free. The `r2.dev` address is limited by Cloudflare and only for tests, so audio needs our own domain before the launch.
- **One server is one server.** While it is off, songs that Cloudflare has still open, and new ones don't.

## When something breaks

`deploy/failures.sh` runs in CI while 20 visitors a second read the library:

| Broken | What visitors notice | What an upload gets |
|---|---|---|
| DeepL never answers | nothing | the song is analysed, without English lines |
| R2 never answers | nothing | a 503 after about 5 seconds; from the fourth upload on, at once |
| The backend is off and starts again | nothing for songs in Cloudflare's cache; other songs don't open | - |

Cloudflare is played by a small program that follows our own `Cloudflare-CDN-Cache-Control` header. The real one comes with OPS-4.

Sources for the limits: [Workers](https://developers.cloudflare.com/workers/platform/pricing/), [R2](https://developers.cloudflare.com/r2/pricing/), [r2.dev](https://developers.cloudflare.com/r2/platform/limits/).
