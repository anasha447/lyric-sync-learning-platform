// Raises the number of requests step by step. Every request comes from another visitor, as Cloudflare would report it.
//   STEPS=50,100,200 SONGS=300 k6 run load.js
import http from "k6/http";
import { check } from "k6";

const steps = __ENV.STEPS.split(",").map(Number);
const seconds = Number(__ENV.SECONDS || 15);
const name = (rate) => `rate_${rate}`;

export const options = {
  discardResponseBodies: true,
  summaryTrendStats: ["med", "p(95)", "p(99)"],
  scenarios: Object.fromEntries(
    steps.map((rate, i) => [
      name(rate),
      {
        executor: "constant-arrival-rate",
        rate,
        timeUnit: "1s",
        duration: `${seconds}s`,
        startTime: `${i * (seconds + 3)}s`,
        gracefulStop: "3s",
        preAllocatedVUs: Math.min(rate, 200),
        maxVUs: 600,
      },
    ]),
  ),
  // no goals here: this makes k6 count each step on its own
  thresholds: Object.fromEntries(
    steps.flatMap((rate) => [
      [`http_req_duration{scenario:${name(rate)}}`, ["max>=0"]],
      [`checks{scenario:${name(rate)}}`, ["rate>=0"]],
      [`http_reqs{scenario:${name(rate)}}`, ["count>=0"]],
      [`data_received{scenario:${name(rate)}}`, ["count>=0"]],
    ]),
  ),
};

const random = (n) => Math.floor(Math.random() * n);

export default function () {
  // one list for every three songs
  const path = random(4) === 0 ? `/api/songs?page=${random(10)}` : `/api/songs/lied-${1 + random(Number(__ENV.SONGS))}`;
  const answer = http.get(`http://traefik${path}`, {
    headers: { "X-Forwarded-For": `10.${random(256)}.${random(256)}.${random(256)}`, "Accept-Encoding": "gzip" },
    timeout: "10s",
  });
  check(answer, { "answered with 200": (r) => r.status === 200 });
}

export function handleSummary({ metrics }) {
  const rows = steps.map((rate) => {
    const of = (metric) => metrics[`${metric}{scenario:${name(rate)}}`].values;
    const time = of("http_req_duration");
    const cells = [
      rate,
      Math.round(of("http_reqs").count / seconds),
      `${((1 - of("checks").rate) * 100).toFixed(2)} %`,
      `${Math.round(time.med)} ms`,
      `${Math.round(time["p(95)"])} ms`,
      `${Math.round(time["p(99)"])} ms`,
      `${(of("data_received").count / seconds / 1e6).toFixed(1)} MB/s`,
    ];
    return `| ${cells.join(" | ")} |`;
  });
  return { stdout: ["| Sent per second | Answered | Failed | Median | 95% within | 99% within | Data |", "|---|---|---|---|---|---|---|", ...rows, ""].join("\n") };
}
