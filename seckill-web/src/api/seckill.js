import http from './http'

export async function getSku(skuId = 1001) {
  const response = await http.get(`/api/seckill/products/${skuId}`)
  return response.data
}

export async function getSkus() {
  const response = await http.get('/api/seckill/products')
  return response.data
}

export async function submitSeckillOrder(payload) {
  const response = await http.post('/api/seckill/orders', payload)
  return response.data
}

export async function getOrderStatus(requestId) {
  const response = await http.get(`/api/seckill/orders/${encodeURIComponent(requestId)}`)
  return response.data
}

export async function getMyOrders() {
  const response = await http.get('/api/seckill/orders')
  return response.data
}

export async function cancelMyOrder(requestId) {
  const response = await http.post(`/api/seckill/orders/${encodeURIComponent(requestId)}/cancel`)
  return response.data
}

export async function payMyOrder(requestId) {
  const response = await http.post(`/api/seckill/orders/${encodeURIComponent(requestId)}/pay`)
  return response.data
}


