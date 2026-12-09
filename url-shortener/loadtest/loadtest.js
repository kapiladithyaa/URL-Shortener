import http from 'k6/http';
import { check } from 'k6';

const BASE = __ENV.BASE_URL || 'http://localhost:8080';
const LINKS = 200;

export const options = {
  stages: [
    { duration: '10s', target: 50 },
    { duration: '40s', target: 50 },
    { duration: '10s', target: 0 },
  ],
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<300'],
  },
};

// Create 200 URLs before the test starts.
export function setup() {
  const codes = [];

  for (let i = 0; i < LINKS; i++) {
    const res = http.post(
      `${BASE}/shorten`,
      JSON.stringify({
        url: `https://example.com/page/${i}-${Date.now()}`
      }),
      {
        headers: { 'Content-Type': 'application/json' }
      }
    );

    codes.push(res.json('code'));
  }

  return { codes };
}

// Simulate users accessing and creating URLs.
export default function (data) {
  if (Math.random() < 0.95) {
    // 95% redirect requests.
    const idx = Math.floor(Math.random() ** 2 * data.codes.length);

    const res = http.get(
      `${BASE}/${data.codes[idx]}`,
      { redirects: 0 }
    );

    check(res, {
      'redirect is 302': r => r.status === 302
    });

  } else {
    // 5% create requests.
    const res = http.post(
      `${BASE}/shorten`,
      JSON.stringify({
        url: `https://example.com/new/${__VU}-${__ITER}-${Date.now()}`
      }),
      {
        headers: { 'Content-Type': 'application/json' }
      }
    );

    check(res, {
      'create is 201': r => r.status === 201
    });
  }
}