<script setup>
import {
  ArrowLeft,
  ArrowRight,
  Check,
  CircleAlert,
  Clock3,
  Copy,
  LoaderCircle,
  PackageCheck,
  RefreshCw,
  RotateCcw,
  ShieldCheck,
  XCircle,
} from '@lucide/vue'
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import FlowSteps from '@/components/FlowSteps.vue'
import ProductVisual from '@/components/ProductVisual.vue'
import { cancelMyOrder, getOrderStatus, getSku, payMyOrder, submitSeckillOrder } from '@/api/seckill'
import { useOrdersStore } from '@/stores/orders'
import { formatMoney, orderStatusLabel, stateLabel, stateTone } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const ordersStore = useOrdersStore()

const status = ref(null)
const product = ref(null)
const loading = ref(true)
const polling = ref(false)
const pollTimedOut = ref(false)
const errorMessage = ref('')
const retrying = ref(false)
const lifecycleBusy = ref(false)
const lifecycleError = ref('')
const lifecycleMessage = ref('')
const orderStatus = ref('')
const copied = ref(false)
let stopPolling = false

const requestId = computed(() => String(route.params.requestId))
const record = computed(() => ordersStore.findByRequestId(requestId.value))
const displayState = computed(() => status.value?.state || record.value?.state || 'UNKNOWN')
const tone = computed(() => stateTone(displayState.value))
const isUnknownSubmission = computed(() => displayState.value === 'UNKNOWN' && record.value?.submissionUnknown === true)
const canRetrySameRequest = computed(() => isUnknownSubmission.value && record.value?.payload)
const details = computed(() => {
  const remote = status.value || {}
  const local = record.value || {}
  return {
    skuId: remote.skuId ?? local.skuId,
    quantity: remote.quantity ?? local.quantity,
    amount: remote.amount,
    orderNo: remote.orderNo || local.orderNo,
  }
})

function sleep(ms) {
  return new Promise((resolve) => window.setTimeout(resolve, ms))
}

async function loadProductIfNeeded(skuId) {
  if (!skuId || product.value?.skuId === skuId) return
  try {
    product.value = await getSku(skuId)
  } catch {
    product.value = null
  }
}

function applyStatus(next) {
  status.value = next
  orderStatus.value = next.orderStatus || ''
  ordersStore.updateStatus(requestId.value, {
    state: next.state,
    orderNo: next.orderNo || record.value?.orderNo || '',
    amount: next.amount,
    skuId: next.skuId ?? record.value?.skuId,
    quantity: next.quantity ?? record.value?.quantity,
    submissionUnknown: false,
  })
  if (next.skuId) loadProductIfNeeded(next.skuId)
}

async function queryOnce() {
  const next = await getOrderStatus(requestId.value)
  applyStatus(next)
  return next
}

async function pollOrder() {
  if (polling.value) return
  stopPolling = false
  polling.value = true
  pollTimedOut.value = false
  errorMessage.value = ''
  const startedAt = Date.now()
  try {
    while (!stopPolling && Date.now() - startedAt < 45000) {
      try {
        const next = await queryOnce()
        if (['ORDER_CREATED', 'FAILED', 'CANCELLED'].includes(next.state)) break
      } catch (error) {
        if (error.status === 404 && record.value?.submissionUnknown) {
          status.value = { requestId: requestId.value, state: 'UNKNOWN' }
          break
        }
        if (error.status === 404) {
          errorMessage.value = '没有找到这笔订单，请确认订单编号是否正确'
          break
        }
        if (Date.now() - startedAt > 12000) {
          errorMessage.value = error.message
          break
        }
      }
      await sleep(450)
    }
    if (!stopPolling && !errorMessage.value && !['ORDER_CREATED', 'FAILED', 'CANCELLED', 'UNKNOWN'].includes(displayState.value)) {
      pollTimedOut.value = true
    }
  } finally {
    polling.value = false
    loading.value = false
  }
}

async function refresh() {
  errorMessage.value = ''
  loading.value = true
  try {
    const next = await queryOnce()
    if (!['ORDER_CREATED', 'FAILED', 'CANCELLED'].includes(next.state)) await pollOrder()
    else loading.value = false
  } catch (error) {
    if (error.status === 404 && record.value?.submissionUnknown) {
      status.value = { requestId: requestId.value, state: 'UNKNOWN' }
    } else {
      errorMessage.value = error.message
    }
    loading.value = false
  }
}

async function retrySameRequest() {
  const payload = record.value?.payload
  if (!payload || retrying.value) return
  retrying.value = true
  errorMessage.value = ''
  try {
    const accepted = await submitSeckillOrder(payload)
    status.value = { requestId: requestId.value, state: accepted.state, orderNo: accepted.orderNo }
    ordersStore.updateStatus(requestId.value, {
      state: accepted.state,
      orderNo: accepted.orderNo || '',
      submissionUnknown: false,
    })
    await pollOrder()
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    retrying.value = false
  }
}

async function payOrder() {
  if (lifecycleBusy.value) return
  if (!window.confirm('模拟支付后订单将进入已支付状态，不能取消。确认支付吗？')) return
  lifecycleBusy.value = true
  lifecycleError.value = ''
  lifecycleMessage.value = ''
  try {
    const result = await payMyOrder(requestId.value)
    orderStatus.value = result.orderStatus
    lifecycleMessage.value = '支付成功，预扣库存已完成结算'
    await refresh()
  } catch (error) {
    lifecycleError.value = error.message
  } finally {
    lifecycleBusy.value = false
  }
}

async function cancelOrder() {
  if (lifecycleBusy.value) return
  if (!window.confirm('取消后会释放库存和限购额度。确认取消订单吗？')) return
  lifecycleBusy.value = true
  lifecycleError.value = ''
  lifecycleMessage.value = ''
  try {
    const result = await cancelMyOrder(requestId.value)
    orderStatus.value = result.orderStatus
    lifecycleMessage.value = '订单已取消，库存正在释放'
    await refresh()
  } catch (error) {
    lifecycleError.value = error.message
  } finally {
    lifecycleBusy.value = false
  }
}

async function copyRequestId() {
  try {
    await navigator.clipboard.writeText(requestId.value)
    copied.value = true
    window.setTimeout(() => (copied.value = false), 1400)
  } catch {
    copied.value = false
  }
}

watch(requestId, () => {
  stopPolling = true
  status.value = null
  product.value = null
  orderStatus.value = ''
  pollOrder()
})

onMounted(refresh)
onBeforeUnmount(() => (stopPolling = true))
</script>

<template>
  <div class="order-page">
    <nav class="order-breadcrumb">
      <RouterLink :to="{ name: 'orders' }">我的订单</RouterLink>
      <span>/</span>
      <span>订单进度</span>
    </nav>

    <section class="order-status-header">
      <div class="status-title">
        <span class="status-icon" :class="tone">
          <PackageCheck v-if="displayState === 'ORDER_CREATED'" :size="30" />
          <CircleAlert v-else-if="displayState === 'FAILED'" :size="30" />
          <XCircle v-else-if="displayState === 'CANCELLED'" :size="30" />
          <LoaderCircle v-else :size="30" :class="{ spin: polling }" />
        </span>
        <div>
          <span class="state-pill" :class="tone">{{ stateLabel(displayState) }}</span>
          <h1>
            {{ displayState === 'ORDER_CREATED' ? (orderStatus === 'PAID' ? '支付成功，订单已确认' : '抢购成功，等待支付') : displayState === 'FAILED' ? '本次抢购未成功' : displayState === 'CANCELLED' ? '订单已取消' : '正在确认订单结果' }}
          </h1>
          <p>
            {{
              displayState === 'ORDER_CREATED'
                ? (orderStatus === 'PAID' ? '支付成功，订单已经确认。' : '订单已创建，请在有效期内完成支付，超时后订单将自动关闭。')
                : displayState === 'FAILED'
                  ? '本次抢购已经结束，没有生成无效订单。'
                  : displayState === 'CANCELLED'
                    ? '订单已关闭，商品库存和限购额度将恢复。'
                  : '商品库存已为您保留，订单正在处理中，请稍候。'
            }}
          </p>
        </div>
      </div>
      <button class="btn btn-secondary" :disabled="loading || polling" @click="refresh">
        <RefreshCw :size="15" :class="{ spin: loading || polling }" /> 刷新状态
      </button>
    </section>

    <div class="order-layout">
      <section class="progress-card">
        <div class="card-title">
          <h2>订单处理进度</h2>
          <span v-if="polling"><LoaderCircle :size="15" class="spin" /> 实时查询中</span>
        </div>
        <FlowSteps :state="displayState === 'UNKNOWN' ? 'PENDING' : displayState" />

        <div v-if="polling" class="polling-note">
          <LoaderCircle :size="18" class="spin" />
          <div>
            <strong>订单服务正在处理</strong>
            <p>通常只需要几百毫秒，页面会自动刷新最终结果。</p>
          </div>
        </div>
        <div v-if="errorMessage" class="alert error"><CircleAlert :size="17" /> {{ errorMessage }}</div>
        <div v-if="pollTimedOut" class="alert warning">
          <Clock3 :size="17" />
          <div>
            <strong>正在排队处理</strong>
            <p>消息没有丢失，可以继续等待或稍后刷新。</p>
            <button @click="pollOrder">继续查询 <ArrowRight :size="13" /></button>
          </div>
        </div>
        <div v-if="canRetrySameRequest" class="retry-box">
          <div>
            <h3>提交结果暂时未知</h3>
            <p>网络中断前订单可能已经提交。重试不会生成重复订单。</p>
          </div>
          <button class="btn btn-primary" :disabled="retrying" @click="retrySameRequest">
            <LoaderCircle v-if="retrying" :size="16" class="spin" />
            <RotateCcw v-else :size="16" /> 安全重试
          </button>
        </div>
      </section>

      <aside class="order-summary">
        <template v-if="displayState === 'ORDER_CREATED'">
          <div class="summary-head">
            <span>{{ orderStatus === 'PAID' ? '支付成功' : '订单已创建' }}</span>
            <strong>¥{{ formatMoney(details.amount) }}</strong>
          </div>
          <div v-if="product" class="summary-product">
            <ProductVisual mini :image-code="product.imageCode" :accent-color="product.accentColor" :tag="product.tag" />
            <div>
              <h3>{{ product.productName }}</h3>
              <p>{{ product.subtitle }}</p>
              <span>¥{{ Number(product.price).toFixed(2) }} × {{ details.quantity }}</span>
            </div>
          </div>
          <dl class="order-details">
            <div><dt>订单编号</dt><dd class="mono">{{ details.orderNo || '同步中…' }}</dd></div>
            <div><dt>订单查询编号</dt><dd class="mono">{{ requestId }}</dd></div>
            <div><dt>商品 SKU</dt><dd>{{ details.skuId }}</dd></div>
            <div><dt>购买数量</dt><dd>{{ details.quantity }} 件</dd></div>
            <div><dt>订单状态</dt><dd>{{ orderStatusLabel(orderStatus) }}</dd></div>
            <div><dt>实付金额</dt><dd class="red">¥{{ formatMoney(details.amount) }}</dd></div>
          </dl>
          <div v-if="lifecycleMessage" class="alert info lifecycle-alert"><Check :size="16" /> {{ lifecycleMessage }}</div>
          <div v-if="lifecycleError" class="alert error lifecycle-alert"><CircleAlert :size="16" /> {{ lifecycleError }}</div>
          <div class="summary-actions">
            <template v-if="orderStatus === 'CREATED'">
              <button class="btn btn-secondary" :disabled="lifecycleBusy" @click="cancelOrder">取消订单</button>
              <button class="btn btn-primary" :disabled="lifecycleBusy" @click="payOrder">
                <LoaderCircle v-if="lifecycleBusy" :size="15" class="spin" /> 模拟支付
              </button>
            </template>
            <template v-else>
              <RouterLink :to="{ name: 'orders' }" class="btn btn-secondary">返回订单列表</RouterLink>
              <RouterLink to="/" class="btn btn-primary">继续逛逛 <ArrowRight :size="16" /></RouterLink>
            </template>
          </div>
        </template>

        <template v-else-if="displayState === 'CANCELLED'">
          <div class="summary-state danger"><XCircle :size="34" /><h2>订单已取消</h2></div>
          <p class="summary-desc">订单已经关闭，商品库存和限购额度正在恢复。</p>
          <div class="safe-list">
            <span><Check :size="15" /> 商品库存已经恢复</span>
            <span><Check :size="15" /> 限购额度已经恢复</span>
            <span><Check :size="15" /> 不会重复取消或重复恢复库存</span>
          </div>
          <RouterLink :to="{ name: 'orders' }" class="btn btn-primary summary-full-button">返回我的订单</RouterLink>
        </template>

        <template v-else-if="displayState === 'FAILED'">
          <div class="summary-state danger"><CircleAlert :size="34" /><h2>本次没有抢到</h2></div>
          <p class="summary-desc">{{ record?.errorMessage || '库存已售罄或请求未通过校验。' }}</p>
          <div class="safe-list">
            <span><Check :size="15" /> 没有生成无效订单</span>
            <span><Check :size="15" /> 库存预扣已经安全处理</span>
            <span><Check :size="15" /> 可以重新尝试购买</span>
          </div>
          <RouterLink to="/" class="btn btn-primary summary-full-button">返回商城 <ArrowRight :size="16" /></RouterLink>
        </template>

        <template v-else-if="displayState === 'UNKNOWN'">
          <div class="summary-state warning"><CircleAlert :size="34" /><h2>暂未找到这笔订单</h2></div>
          <p class="summary-desc">
            {{ canRetrySameRequest ? '可以点击左侧按钮安全重试，不会生成重复订单。' : '当前账号下没有查询到该订单。' }}
          </p>
          <RouterLink v-if="!canRetrySameRequest" :to="{ name: 'orders' }" class="btn btn-primary summary-full-button">返回我的订单</RouterLink>
        </template>

        <template v-else>
          <div class="summary-state pending"><LoaderCircle :size="35" class="spin" /><h2>订单正在路上</h2></div>
          <p class="summary-desc">商品库存已经为您保留，订单正在处理中，页面会自动更新结果。</p>
          <div class="safe-list">
            <span><ShieldCheck :size="15" /> 商品库存已为您保留</span>
            <span><Check :size="15" /> 订单正在快速处理</span>
            <span><Check :size="15" /> 成功后会生成唯一订单号</span>
          </div>
        </template>
      </aside>
    </div>

    <section class="request-number-card">
      <div>
        <span>订单查询编号</span>
        <code>{{ requestId }}</code>
        <p>刷新页面、稍后查询或网络重试都不会影响订单结果，也不会重复下单。</p>
      </div>
      <button class="btn btn-secondary" @click="copyRequestId">
        <Check v-if="copied" :size="15" /><Copy v-else :size="15" /> {{ copied ? '已复制' : '复制编号' }}
      </button>
    </section>
  </div>
</template>

<style scoped>
.order-page {
  width: min(1120px, calc(100% - 32px));
  margin: 0 auto;
  padding-top: 22px;
}

.order-breadcrumb {
  display: flex;
  gap: 7px;
  margin-bottom: 16px;
  color: #999;
  font-size: 12px;
}

.order-breadcrumb a:hover {
  color: var(--brand);
}

.order-status-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 25px;
  padding: 25px 27px;
  border: 1px solid var(--line);
  border-radius: 12px;
  background: #fff;
}

.status-title {
  display: flex;
  align-items: center;
  gap: 18px;
}

.status-icon {
  display: grid;
  width: 64px;
  height: 64px;
  flex: 0 0 auto;
  place-items: center;
  color: var(--brand);
  border-radius: 50%;
  background: var(--brand-soft);
}

.status-icon.success {
  color: var(--green);
  background: var(--green-soft);
}

.status-icon.danger {
  color: var(--red);
  background: var(--red-soft);
}

.status-title h1 {
  margin: 9px 0 5px;
  font-size: 23px;
}

.status-title p {
  margin: 0;
  color: #888;
  font-size: 12px;
}

.order-layout {
  display: grid;
  grid-template-columns: minmax(0, 1.25fr) minmax(310px, 0.75fr);
  align-items: start;
  gap: 17px;
  margin-top: 17px;
}

.progress-card,
.order-summary,
.request-number-card {
  border: 1px solid var(--line);
  border-radius: 12px;
  background: #fff;
}

.progress-card {
  min-height: 360px;
  padding: 25px;
}

.card-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 36px;
}

.card-title h2 {
  margin: 0;
  font-size: 18px;
}

.card-title span {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: #888;
  font-size: 11px;
}

.polling-note {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 25px;
  padding: 14px;
  color: var(--brand);
  border-radius: 8px;
  background: var(--brand-soft);
}

.polling-note div {
  display: grid;
}

.polling-note strong {
  color: #7b3410;
  font-size: 13px;
}

.polling-note p {
  margin: 3px 0 0;
  color: #9a6b4e;
  font-size: 11px;
}

.progress-card > .alert {
  margin-top: 18px;
}

.alert button {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 0;
  margin-top: 5px;
  color: inherit;
  border: 0;
  background: transparent;
  font-size: 12px;
  font-weight: 600;
}

.retry-box {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  margin-top: 20px;
  padding: 17px;
  border: 1px solid #f0d49a;
  border-radius: 9px;
  background: var(--gold-soft);
}

.retry-box h3 {
  margin: 0;
  font-size: 14px;
}

.retry-box p {
  margin: 5px 0 0;
  color: #886020;
  font-size: 11px;
  line-height: 1.6;
}

.order-summary {
  padding: 24px;
}

.summary-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  padding-bottom: 16px;
  border-bottom: 1px solid var(--line);
}

.summary-head span {
  color: #555;
  font-size: 14px;
  font-weight: 600;
}

.summary-head strong {
  color: var(--red);
  font-size: 23px;
}

.summary-product {
  display: grid;
  grid-template-columns: 92px 1fr;
  gap: 13px;
  padding: 17px 0;
  border-bottom: 1px solid var(--line);
}

.summary-product h3 {
  margin: 2px 0 5px;
  font-size: 14px;
}

.summary-product p {
  margin: 0 0 8px;
  color: #999;
  font-size: 10px;
  line-height: 1.5;
}

.summary-product span {
  color: #666;
  font-size: 11px;
}

.order-details {
  display: grid;
  gap: 10px;
  margin: 17px 0;
}

.order-details div {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 14px;
}

.order-details dt {
  flex: 0 0 auto;
  color: #999;
  font-size: 11px;
}

.order-details dd {
  margin: 0;
  overflow-wrap: anywhere;
  color: #444;
  font-size: 11px;
  text-align: right;
}

.order-details dd.red {
  color: var(--red);
  font-size: 14px;
  font-weight: 700;
}

.summary-actions {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
}

.summary-actions .btn {
  padding: 0 10px;
  font-size: 12px;
}

.lifecycle-alert {
  margin: 0 0 12px;
  padding: 9px 11px;
  font-size: 11px;
}

.summary-state {
  display: flex;
  align-items: center;
  gap: 11px;
  color: var(--brand);
}

.summary-state.success {
  color: var(--green);
}

.summary-state.danger {
  color: var(--red);
}

.summary-state.warning {
  color: var(--gold);
}

.summary-state h2 {
  margin: 0;
  color: #333;
  font-size: 20px;
}

.summary-desc {
  margin: 13px 0 18px;
  color: #888;
  font-size: 12px;
  line-height: 1.75;
}

.safe-list {
  display: grid;
  gap: 10px;
  margin-bottom: 20px;
  padding: 15px;
  border-radius: 8px;
  background: #fafafa;
}

.safe-list span {
  display: flex;
  align-items: center;
  gap: 7px;
  color: #666;
  font-size: 11px;
}

.safe-list svg {
  color: var(--green);
}

.summary-full-button {
  width: 100%;
}

.request-number-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 25px;
  margin-top: 17px;
  padding: 19px 23px;
}

.request-number-card > div {
  display: grid;
  min-width: 0;
  gap: 3px;
}

.request-number-card span {
  color: #999;
  font-size: 10px;
}

.request-number-card code {
  overflow: hidden;
  color: #444;
  font-family: Consolas, monospace;
  font-size: 12px;
  text-overflow: ellipsis;
}

.request-number-card p {
  margin: 3px 0 0;
  color: #999;
  font-size: 11px;
  line-height: 1.55;
}

.request-number-card .btn {
  flex: 0 0 auto;
  min-height: 36px;
  font-size: 12px;
}

@media (max-width: 850px) {
  .order-layout {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 600px) {
  .order-page {
    width: min(100% - 20px, 1120px);
  }

  .order-status-header {
    align-items: flex-start;
    flex-direction: column;
    padding: 20px;
  }

  .status-icon {
    width: 50px;
    height: 50px;
  }

  .progress-card,
  .order-summary {
    padding: 19px;
  }

  .retry-box,
  .request-number-card {
    align-items: flex-start;
    flex-direction: column;
  }

  .summary-actions {
    grid-template-columns: 1fr;
  }
}
</style>
