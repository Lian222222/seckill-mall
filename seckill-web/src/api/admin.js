import http from './http'

export async function getAdminSkus() {
  const response = await http.get('/api/admin/skus')
  return response.data
}

export async function updateAdminSku(skuId, payload) {
  const response = await http.put(`/api/admin/skus/${skuId}`, payload)
  return response.data
}

