<script setup>
import {
  ArrowLeft,
  Check,
  ChevronRight,
  CircleAlert,
  Clock3,
  LoaderCircle,
  LockKeyhole,
  Minus,
  Plus,
  RefreshCw,
  ShieldCheck,
  Truck,
  Zap,
} from '@lucide/vue'
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import ProductVisual from '@/components/ProductVisual.vue'
import { getSku, submitSeckillOrder } from '@/api/seckill'
import { useAuthStore } from '@/stores/auth'
import { useOrdersStore } from '@/stores/orders'
import { formatTime, makeRequestId } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const ordersStore = useOrdersStore()

const product = ref(null)
const loading = ref(true)
const submitting = ref(false)
const errorMessage = ref('')
const actionError = ref('')
const quantity = ref(1)
const lastUpdated = ref(null)

const skuId = computed(() => Number(route.params.skuId))
const discount = computed(() => {
  if (!product.value) return 0
  return Math.round((1 - product.value.price / product.value.originalPrice) * 100)
})
const soldOut = computed(() => product.value && product.value.remainingStock <= 0)
const canBuy = computed(() => product.value && product.value.enabled && !soldOut.value && !submitting.value)

async function loadProduct() {
  loading.value = true
  errorMessage.value = ''
  try {
    product.value = await getSku(skuId.value)
    quantity.value = Math.min(quantity.value, Math.max(1, product.value.perUserLimit))
    lastUpdated.value = new Date().toISOString()
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    loading.value = false
  }
}

function changeQuantity(step) {
  const limit = product.value?.perUserLimit || 1
  quantity.value = Math.min(limit, Math.max(1, quantity.value + step))
}

function requireLogin() {
  if (auth.isLoggedIn) return true
  router.push({ name: 'login', query: { redirect: route.fullPath } })
  return false
}

async function buyNow() {
  actionError.value = ''
  if (!canBuy.value || !requireLogin()) return
  if (quantity.value > product.value.remainingStock) {
    actionError.value = '当前库存不足，请减少购买数量'
    return
  }

  const payload = {
    requestId: makeRequestId(),
    skuId: skuId.value,
    quantity: quantity.value,
  }
  const createdAt = new Date().toISOString()
  ordersStore.upsert({
    ...payload,
    userId: auth.user.id,
    state: 'SUBMITTING',
    orderNo: '',
    submissionUnknown: false,
    createdAt,
  })

  submitting.value = true
  try {
    const accepted = await submitSeckillOrder(payload)
    ordersStore.updateStatus(payload.requestId, {
      orderNo: accepted.orderNo || '',
      state: accepted.state,
      duplicate: accepted.duplicate,
      remainingStock: accepted.remainingStock,
      submissionUnknown: false,
    })
    await router.push({ name: 'order-detail', params: { requestId: payload.requestId } })
  } catch (error) {
    if (['SOLD_OUT', 'LIMIT_EXCEEDED', 'IDEMPOTENCY_CONFLICT'].includes(error.code)) {
      ordersStore.updateStatus(payload.requestId, {
        state: 'FAILED',
        errorMessage: error.message,
        submissionUnknown: false,
      })
      actionError.value = error.message
      await loadProduct()
    } else {
      ordersStore.updateStatus(payload.requestId, {
        state: 'UNKNOWN',
        errorMessage: error.message,
        submissionUnknown: true,
        payload,
      })
      await router.push({ name: 'order-detail', params: { requestId: payload.requestId } })
    }
  } finally {
    submitting.value = false
  }
}

watch(skuId, loadProduct)
onMounted(loadProduct)
</script>

<template>
  <div class="product-page">
    <nav class="breadcrumb">
      <RouterLink to="/">首页</RouterLink>
      <ChevronRight :size="14" />
      <span>{{ product?.category || '商品详情' }}</span>
      <ChevronRight :size="14" />
      <span>{{ product?.productName || '加载中' }}</span>
    </nav>

    <div v-if="errorMessage && !product" class="alert error">
      <CircleAlert :size="18" />
      <div>
        <strong>{{ errorMessage }}</strong>
        <p>商品暂时无法加载，请稍后重试。</p>
        <button class="btn btn-secondary" @click="loadProduct">重新加载</button>
      </div>
    </div>

    <section v-else-if="product" class="detail-card">
      <div class="detail-visual">
        <ProductVisual
          :image-code="product.imageCode"
          :accent-color="product.accentColor"
          :tag="product.tag"
        />
        <div class="visual-benefits">
          <span><ShieldCheck :size="16" /> 正品保障</span>
          <span><Truck :size="16" /> 极速处理</span>
          <span><LockKeyhole :size="16" /> 安全下单</span>
        </div>
      </div>

      <div class="detail-info">
        <div class="title-area">
          <span class="product-category">{{ product.category }}</span>
          <h1>{{ product.productName }}</h1>
          <p>{{ product.subtitle }}</p>
        </div>

        <div class="price-panel">
          <div class="price-main">
            <span>秒杀价</span>
            <strong><small>¥</small>{{ Number(product.price).toFixed(2) }}</strong>
            <del>¥{{ Number(product.originalPrice).toFixed(2) }}</del>
          </div>
          <span class="discount-badge">直降 {{ discount }}%</span>
        </div>

        <div class="info-rows">
          <div>
            <span class="row-label">配送</span>
            <span>现货秒杀商品 · 下单后快速处理</span>
          </div>
          <div>
            <span class="row-label">保障</span>
            <span class="checks"><Check :size="14" /> 正品保证 <Check :size="14" /> 库存真实 <Check :size="14" /> 每人限购</span>
          </div>
          <div>
            <span class="row-label">库存</span>
            <div class="stock-line">
              <strong :class="{ empty: soldOut }">{{ soldOut ? '已售罄' : `仅剩 ${product.remainingStock} 件` }}</strong>
              <span>总量 {{ product.totalStock }} 件</span>
              <small v-if="lastUpdated"><RefreshCw :size="12" /> {{ formatTime(lastUpdated).slice(-8) }} 更新</small>
            </div>
          </div>
        </div>

        <div class="quantity-row">
          <span class="row-label">数量</span>
          <div class="stepper">
            <button :disabled="quantity <= 1 || submitting" @click="changeQuantity(-1)"><Minus :size="15" /></button>
            <strong>{{ quantity }}</strong>
            <button :disabled="quantity >= product.perUserLimit || submitting" @click="changeQuantity(1)"><Plus :size="15" /></button>
          </div>
          <span class="limit-note">每人限购 {{ product.perUserLimit }} 件</span>
        </div>

        <div v-if="actionError" class="alert error action-error">
          <CircleAlert :size="17" /> {{ actionError }}
        </div>

        <div class="buy-area">
          <button class="buy-now" :disabled="!canBuy" @click="buyNow">
            <LoaderCircle v-if="submitting" :size="20" class="spin" />
            <Zap v-else :size="20" fill="currentColor" />
            <span v-if="submitting">正在锁定库存…</span>
            <span v-else-if="soldOut">本场已抢光</span>
            <span v-else-if="!auth.isLoggedIn"><LockKeyhole :size="17" /> 登录后立即抢购</span>
            <span v-else>立即抢购</span>
          </button>
          <p><ShieldCheck :size="14" /> 登录用户每人限购 {{ product.perUserLimit }} 件，网络重试不会重复下单</p>
        </div>
      </div>
    </section>

    <div v-else class="detail-loading">
      <LoaderCircle :size="28" class="spin" /> 正在加载商品详情…
    </div>

    <section v-if="product" class="detail-description">
      <div class="description-nav">
        <span class="active">商品详情</span>
        <span>抢购说明</span>
        <span>服务保障</span>
      </div>
      <div class="description-body">
        <div>
          <h2>{{ product.productName }}</h2>
          <p>{{ product.subtitle }}</p>
          <p>
            本商品为限时秒杀商品，页面库存实时更新。每位已登录用户最多购买
            {{ product.perUserLimit }} 件，库存售完后自动停止接单。
          </p>
        </div>
        <div class="desc-points">
          <span><Check :size="15" /> 库存锁定后为您创建订单</span>
          <span><Check :size="15" /> 重复提交不会产生重复订单</span>
          <span><Check :size="15" /> 订单结果可在“我的订单”中查询</span>
        </div>
      </div>
    </section>

    <button class="back-home" @click="router.push('/')"><ArrowLeft :size="15" /> 返回全部商品</button>
  </div>
</template>

<style scoped>
.product-page {
  width: min(1200px, calc(100% - 32px));
  margin: 0 auto;
  padding-top: 18px;
}

.breadcrumb {
  display: flex;
  align-items: center;
  gap: 7px;
  margin-bottom: 17px;
  color: #999;
  font-size: 12px;
}

.breadcrumb a:hover {
  color: var(--brand);
}

.breadcrumb span:last-child {
  overflow: hidden;
  max-width: 360px;
  color: #555;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.detail-card {
  display: grid;
  grid-template-columns: 0.9fr 1.1fr;
  gap: 42px;
  padding: 25px;
  border: 1px solid var(--line);
  border-radius: 14px;
  background: #fff;
}

.detail-visual {
  min-width: 0;
}

.visual-benefits {
  display: flex;
  justify-content: space-around;
  padding: 15px 8px 0;
  color: #777;
  font-size: 12px;
}

.visual-benefits span {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}

.detail-info {
  padding: 7px 10px 3px 0;
}

.product-category {
  display: inline-block;
  padding: 4px 8px;
  color: var(--brand);
  border-radius: 4px;
  background: var(--brand-soft);
  font-size: 11px;
  font-weight: 600;
}

.title-area h1 {
  margin: 12px 0 9px;
  font-size: clamp(25px, 3vw, 34px);
  line-height: 1.3;
  letter-spacing: -0.025em;
}

.title-area p {
  margin: 0;
  color: #777;
  font-size: 14px;
  line-height: 1.7;
}

.price-panel {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  margin: 25px 0 18px;
  padding: 17px 19px;
  border-radius: 9px;
  background: linear-gradient(90deg, #fff5ef, #fffaf7);
}

.price-main {
  display: flex;
  align-items: baseline;
  gap: 12px;
}

.price-main > span {
  color: #8a5a42;
  font-size: 12px;
}

.price-main strong {
  color: var(--red);
  font-size: 34px;
  line-height: 1;
}

.price-main strong small {
  margin-right: 2px;
  font-size: 17px;
}

.price-main del {
  color: #aaa;
  font-size: 12px;
}

.discount-badge {
  padding: 6px 9px;
  color: #fff;
  border-radius: 5px;
  background: var(--brand);
  font-size: 11px;
  font-weight: 600;
}

.info-rows {
  display: grid;
  gap: 15px;
  padding: 5px 3px 19px;
  border-bottom: 1px solid var(--line);
}

.info-rows > div,
.quantity-row {
  display: flex;
  align-items: center;
  gap: 17px;
  color: #555;
  font-size: 13px;
}

.row-label {
  width: 44px;
  flex: 0 0 auto;
  color: #999;
  font-size: 12px;
}

.checks {
  display: inline-flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 5px;
  color: #666;
}

.checks svg {
  color: var(--green);
}

.stock-line {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}

.stock-line strong {
  color: var(--brand);
  font-size: 13px;
}

.stock-line strong.empty {
  color: #999;
}

.stock-line span,
.stock-line small {
  color: #999;
  font-size: 11px;
}

.stock-line small {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.quantity-row {
  padding: 18px 3px;
}

.stepper {
  display: flex;
  height: 36px;
  align-items: center;
  overflow: hidden;
  border: 1px solid var(--line-strong);
  border-radius: 6px;
}

.stepper button {
  display: grid;
  width: 34px;
  height: 100%;
  place-items: center;
  color: #555;
  border: 0;
  background: #fafafa;
}

.stepper button:disabled {
  opacity: 0.3;
}

.stepper strong {
  min-width: 40px;
  text-align: center;
  font-size: 13px;
}

.limit-note {
  color: #999;
  font-size: 11px;
}

.action-error {
  margin-bottom: 14px;
}

.buy-area {
  padding-top: 3px;
}

.buy-now {
  display: inline-flex;
  min-width: 220px;
  height: 50px;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 0 28px;
  color: #fff;
  border: 0;
  border-radius: 8px;
  background: linear-gradient(90deg, #ff6d24, var(--brand));
  box-shadow: 0 8px 18px rgba(255, 80, 0, 0.22);
  font-size: 16px;
  font-weight: 700;
}

.buy-now:hover:not(:disabled) {
  background: linear-gradient(90deg, #ff5a0a, var(--brand-deep));
}

.buy-now:disabled {
  color: #999;
  background: #e9e9e9;
  box-shadow: none;
  cursor: not-allowed;
}

.buy-now span {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.buy-area p {
  display: flex;
  align-items: center;
  gap: 5px;
  margin: 10px 0 0;
  color: #999;
  font-size: 11px;
}

.detail-loading {
  display: flex;
  min-height: 440px;
  align-items: center;
  justify-content: center;
  gap: 9px;
  color: #888;
  border: 1px solid var(--line);
  border-radius: 14px;
}

.detail-description {
  margin-top: 22px;
  overflow: hidden;
  border: 1px solid var(--line);
  border-radius: 12px;
}

.description-nav {
  display: flex;
  gap: 34px;
  padding: 0 24px;
  border-bottom: 1px solid var(--line);
  background: #fafafa;
}

.description-nav span {
  position: relative;
  padding: 15px 2px;
  color: #777;
  font-size: 13px;
}

.description-nav span.active {
  color: var(--brand);
  font-weight: 600;
}

.description-nav span.active::after {
  position: absolute;
  right: 0;
  bottom: 0;
  left: 0;
  height: 2px;
  content: "";
  background: var(--brand);
}

.description-body {
  display: grid;
  grid-template-columns: 1fr 0.85fr;
  gap: 55px;
  padding: 27px;
}

.description-body h2 {
  margin: 0 0 12px;
  font-size: 20px;
}

.description-body p {
  margin: 0 0 10px;
  color: #777;
  font-size: 13px;
  line-height: 1.85;
}

.desc-points {
  display: grid;
  align-content: center;
  gap: 13px;
  padding: 20px;
  border-radius: 9px;
  background: #fafafa;
}

.desc-points span {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #555;
  font-size: 12px;
}

.desc-points svg {
  color: var(--green);
}

.back-home {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 0;
  margin-top: 22px;
  color: #777;
  border: 0;
  background: transparent;
  font-size: 13px;
}

.back-home:hover {
  color: var(--brand);
}

@media (max-width: 850px) {
  .detail-card {
    grid-template-columns: 1fr;
    gap: 18px;
  }

  .description-body {
    grid-template-columns: 1fr;
    gap: 15px;
  }
}

@media (max-width: 520px) {
  .product-page {
    width: min(100% - 20px, 1200px);
  }

  .detail-card {
    padding: 15px;
  }

  .detail-info {
    padding: 0;
  }

  .price-panel {
    align-items: flex-start;
    flex-direction: column;
    gap: 10px;
  }

  .buy-now {
    width: 100%;
  }
}
</style>
