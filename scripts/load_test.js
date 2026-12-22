import http from 'k6/http'
import { check, sleep } from 'k6'

const BASE_URL = __ENV.BASE_URL || 'http://127.0.0.1:8080'
const SKU_ID = Number(__ENV.SKU_ID || 1002)
const USERS = Number(__ENV.USERS || 50)
const RUN_ID = `k6_${Date.now().toString(36)}`

export const options = {
  scenarios: {
    seckill: {
      executor: 'ramping-vus',
      startVUs: 1,
      stages: [
        { duration: '5s', target: 10 },
        { duration: '20s', target: USERS },
        { duration: '10s', target: USERS },
        { duration: '5s', target: 0 },
      ],
    },
  },
  thresholds: {
    http_req_failed: ['rate<0.02'],
    http_req_duration: ['p(95)<800'],
    checks: ['rate>0.98'],
  },
}

export function setup() {
  const sessions = []
  for (let index = 0; index < USERS; index += 1) {
    const username = `${RUN_ID}_${index}`
    const response = http.post(
      `${BASE_URL}/api/auth/register`,
      JSON.stringify({ username, password: 'demo123456', displayName: `压测${index}` }),
      { headers: { 'Content-Type': 'application/json' } },
    )
    check(response, { '测试用户注册成功': (res) => res.status === 200 })
    sessions.push({ token: response.json('data.token'), index })
  }
  return { sessions }
}

export default function (data) {
  const session = data.sessions[(__VU - 1) % data.sessions.length]
  const headers = {
    'Content-Type': 'application/json',
    Authorization: `Bearer ${session.token}`,
  }
  const requestId = `${RUN_ID}-${session.index}-${__ITER}`
  const response = http.post(
    `${BASE_URL}/api/seckill/orders`,
    JSON.stringify({ requestId, skuId: SKU_ID, quantity: 1 }),
    { headers },
  )
  const accepted = response.status === 200
  check(response, {
    '成功受理或明确售罄': (res) =>
      res.status === 200 || (res.status === 409 && String(res.body).includes('SOLD_OUT')),
  })
  if (accepted) {
    sleep(0.3)
    const status = http.get(`${BASE_URL}/api/seckill/orders/${requestId}`, { headers })
    check(status, {
      '订单查询成功': (res) => res.status === 200,
    })
  }
  sleep(Math.random() * 0.4 + 0.2)
}
