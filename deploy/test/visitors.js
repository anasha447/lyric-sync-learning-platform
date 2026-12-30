// Visitors who read the library while something else is broken. Fails when one of them notices.
import http from "k6/http";
import { check } from "k6";

export const options = {
  scenarios: { visitors: { executor: "constant-arrival-rate", rate: 20, timeUnit: "1s", duration: __ENV.DURATION, preAllocatedVUs: 50 } },
  thresholds: { checks: ["rate==1"], http_req_duration: ["p(95)<1000"], dropped_iterations: ["count==0"] },
};

const random = (n) => Math.floor(Math.random() * n);

export default function () {
  const path = random(4) === 0 ? "/api/songs" : `/api/songs/lied-${1 + random(Number(__ENV.SONGS))}`;
  const answer = http.get(__ENV.ORIGIN + path, { headers: { "X-Forwarded-For": `10.1.${random(256)}.${random(256)}` } });
  check(answer, { "answered with 200": (r) => r.status === 200 });
}
