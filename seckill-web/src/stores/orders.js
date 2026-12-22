import { defineStore } from 'pinia'

const STORAGE_KEY = 'seckill.recent-orders.v1'

function loadOrders() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    const value = raw ? JSON.parse(raw) : []
    return Array.isArray(value) ? value : []
  } catch {
    return []
  }
}

function persist(orders) {
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(orders.slice(0, 30)))
  } catch {
    // 浏览器禁用本地存储时，当前页面内仍可正常使用。
  }
}

export const useOrdersStore = defineStore('orders', {
  state: () => ({
    recent: loadOrders(),
  }),
  getters: {
    sortedRecent: (state) =>
      [...state.recent].sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt)),
  },
  actions: {
    findByRequestId(requestId) {
      return this.recent.find((item) => item.requestId === requestId)
    },
    upsert(record) {
      const index = this.recent.findIndex((item) => item.requestId === record.requestId)
      if (index === -1) {
        this.recent.unshift(record)
      } else {
        this.recent[index] = { ...this.recent[index], ...record }
      }
      persist(this.recent)
      return this.findByRequestId(record.requestId)
    },
    updateStatus(requestId, patch) {
      const current = this.findByRequestId(requestId)
      if (!current) return
      this.upsert({ ...current, ...patch, updatedAt: new Date().toISOString() })
    },
    clear() {
      this.recent = []
      persist(this.recent)
    },
  },
})

