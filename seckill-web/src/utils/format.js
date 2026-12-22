export function formatMoney(value) {
  if (value === null || value === undefined || Number.isNaN(Number(value))) return '--'
  return new Intl.NumberFormat('zh-CN', {
    style: 'currency',
    currency: 'CNY',
    minimumFractionDigits: 2,
  }).format(Number(value))
}

export function formatTime(value) {
  if (!value) return '--'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return '--'
  return new Intl.DateTimeFormat('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
    hour12: false,
  }).format(date)
}

export function stateLabel(state) {
  return (
    {
      PENDING: '排队处理中',
      PROCESSING: '正在创建订单',
      ORDER_CREATED: '抢购成功',
      CANCELLED: '已取消',
      FAILED: '抢购未成功',
      UNKNOWN: '等待确认',
    }[state] || '等待结果'
  )
}

export function stateTone(state) {
  if (state === 'ORDER_CREATED') return 'success'
  if (state === 'FAILED' || state === 'CANCELLED') return 'danger'
  if (state === 'UNKNOWN') return 'warning'
  return 'pending'
}

export function orderStatusLabel(status) {
  return (
    {
      CREATED: '待支付',
      PAID: '已支付',
      CANCELLED: '已取消',
    }[status] || '处理中'
  )
}

export function makeRequestId() {
  const random = new Uint32Array(2)
  crypto.getRandomValues(random)
  const suffix = Array.from(random, (v) => v.toString(36)).join('')
  return `web_${Date.now().toString(36)}_${suffix}`
}

