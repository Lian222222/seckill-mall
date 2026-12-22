<script setup>
import {
  ArrowRight,
  ChevronRight,
  CircleAlert,
  Clock3,
  PackageCheck,
  RefreshCw,
  Search,
  ShoppingBag,
} from '@lucide/vue'
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import ProductVisual from '@/components/ProductVisual.vue'
import { getMyOrders, getSkus } from '@/api/seckill'
import { useAuthStore } from '@/stores/auth'
import { useOrdersStore } from '@/stores/orders'
import { formatTime, orderStatusLabel, stateLabel, stateTone } from '@/utils/format'

const router = useRouter()
const auth = useAuthStore()
const localOrders = useOrdersStore()
const serverOrders = ref([])
const products = ref([])
const loading = ref(true)
const errorMessage = ref('')
const keyword = ref('')
const activeTab = ref('all')

const productMap = computed(() => Object.fromEntries(products.value.map((item) => [item.skuId, item])))

const mergedOrders = computed(() => {
  const serverRequestIds = new Set(serverOrders.value.map((item) => item.requestId))
  const remote = serverOrders.value.map((item) => ({ ...item, source: 'server' }))
  const pendingLocal = localOrders.recent
    .filter((item) => {
      if (serverRequestIds.has(item.requestId)) return false
      if (auth.user && item.userId && item.userId !== auth.user.id) return false
      return ['PENDING', 'PROCESSING', 'UNKNOWN', 'SUBMITTING', 'FAILED'].includes(item.state)
    })
    .map((item) => ({
      ...item,
      state: item.state === 'SUBMITTING' ? 'UNKNOWN' : item.state,
      source: 'local',
      createdAt: item.createdAt,
    }))
  return [...remote, ...pendingLocal].sort((a, b) => new Date(b.createdAt || 0) - new Date(a.createdAt || 0))
})

const filteredOrders = computed(() => {
  const query = keyword.value.trim().toLowerCase()
  return mergedOrders.value.filter((item) => {
    const tabMatch =
      activeTab.value === 'all' ||
      (activeTab.value === 'success' && item.state === 'ORDER_CREATED') ||
      (activeTab.value === 'pending' && !['ORDER_CREATED', 'FAILED', 'CANCELLED'].includes(item.state))
    const keywordMatch =
      !query ||
      item.requestId.toLowerCase().includes(query) ||
      String(item.orderNo || '').toLowerCase().includes(query) ||
      (productMap.value[item.skuId]?.productName || '').toLowerCase().includes(query)
    return tabMatch && keywordMatch
  })
})

async function loadData() {
  loading.value = true
  errorMessage.value = ''
  try {
    const [orders, skuList] = await Promise.all([getMyOrders(), getSkus()])
    serverOrders.value = orders
    products.value = skuList
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    loading.value = false
  }
}

function openOrder(item) {
  router.push({ name: 'order-detail', params: { requestId: item.requestId } })
}

function formatAmount(item) {
  const amount = item.amount ?? (productMap.value[item.skuId]?.price * item.quantity)
  return amount === undefined ? '--' : Number(amount).toFixed(2)
}

onMounted(loadData)
</script>

<template>
  <div class="orders-page">
    <section class="orders-head">
      <div>
        <span class="eyebrow"><ShoppingBag :size="14" /> 个人中心</span>
        <h1 class="page-heading">我的订单</h1>
        <p class="page-lead">这里展示账号 {{ auth.user?.displayName || auth.user?.username }} 的全部抢购订单。</p>
      </div>
      <RouterLink to="/" class="btn btn-primary">继续逛逛 <ArrowRight :size="16" /></RouterLink>
    </section>

    <section class="orders-toolbar">
      <div class="order-tabs">
        <button :class="{ active: activeTab === 'all' }" @click="activeTab = 'all'">全部订单 <span>{{ mergedOrders.length }}</span></button>
        <button :class="{ active: activeTab === 'pending' }" @click="activeTab = 'pending'">处理中 <span>{{ mergedOrders.filter((i) => !['ORDER_CREATED', 'FAILED', 'CANCELLED'].includes(i.state)).length }}</span></button>
        <button :class="{ active: activeTab === 'success' }" @click="activeTab = 'success'">已完成 <span>{{ mergedOrders.filter((i) => i.state === 'ORDER_CREATED').length }}</span></button>
      </div>
      <div class="order-search">
        <Search :size="16" />
        <input v-model="keyword" type="search" placeholder="搜索商品、订单号或请求编号" />
      </div>
    </section>

    <div v-if="errorMessage" class="alert error">
      <CircleAlert :size="18" />
      <span>{{ errorMessage }}</span>
      <button class="btn btn-ghost" @click="loadData"><RefreshCw :size="14" /> 重试</button>
    </div>

    <section v-if="loading" class="order-list">
      <div v-for="index in 3" :key="index" class="order-skeleton"></div>
    </section>

    <section v-else-if="filteredOrders.length" class="order-list">
      <article v-for="item in filteredOrders" :key="item.requestId" class="order-card">
        <div class="order-card-head">
          <div>
            <Clock3 :size="14" />
            <span>{{ formatTime(item.createdAt) }}</span>
            <span class="divider"></span>
            <span class="mono">查询编号 {{ item.requestId }}</span>
          </div>
          <span class="state-pill" :class="stateTone(item.state)">{{ stateLabel(item.state) }}</span>
        </div>
        <div class="order-card-body">
          <div class="order-thumb">
            <ProductVisual
              v-if="productMap[item.skuId]"
              mini
              :image-code="productMap[item.skuId].imageCode"
              :accent-color="productMap[item.skuId].accentColor"
              :tag="productMap[item.skuId].tag"
            />
          </div>
          <div class="order-product">
            <span class="category">{{ productMap[item.skuId]?.category || '秒杀好物' }}</span>
            <h2>{{ productMap[item.skuId]?.productName || `秒杀商品 SKU ${item.skuId}` }}</h2>
            <p>{{ productMap[item.skuId]?.subtitle || '限时抢购商品' }}</p>
          </div>
          <div class="order-unit">
            <span>单价</span>
            <strong>¥{{ productMap[item.skuId] ? Number(productMap[item.skuId].price).toFixed(2) : '--' }}</strong>
          </div>
          <div class="order-quantity">
            <span>数量</span>
            <strong>× {{ item.quantity }}</strong>
          </div>
          <div class="order-total">
            <span>实付</span>
            <strong>¥{{ formatAmount(item) }}</strong>
          </div>
          <div class="order-actions">
            <small v-if="item.orderStatus">{{ orderStatusLabel(item.orderStatus) }}</small>
            <template v-if="item.orderNo">
              <small>订单号</small>
              <code>{{ item.orderNo }}</code>
            </template>
            <button class="btn btn-secondary" @click="openOrder(item)">
              {{ item.state === 'ORDER_CREATED' ? '查看订单' : '查看进度' }} <ChevronRight :size="15" />
            </button>
          </div>
        </div>
      </article>
    </section>

    <section v-else class="empty-orders">
      <div class="empty-icon"><PackageCheck :size="38" /></div>
      <h2>{{ keyword ? '没有匹配的订单' : '还没有订单' }}</h2>
      <p>{{ keyword ? '换一个关键词试试。' : '去首页选择喜欢的商品，体验第一次限时抢购。' }}</p>
      <RouterLink v-if="!keyword" to="/" class="btn btn-primary">去选购商品</RouterLink>
      <button v-else class="btn btn-secondary" @click="keyword = ''">清空搜索</button>
    </section>
  </div>
</template>

<style scoped>
.orders-page {
  width: min(1200px, calc(100% - 32px));
  margin: 0 auto;
  padding-top: 28px;
}

.orders-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 30px;
  margin-bottom: 25px;
}

.orders-head .page-lead {
  margin-top: 9px;
}

.orders-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  padding: 12px 15px;
  border: 1px solid var(--line);
  border-radius: 10px;
  background: #fafafa;
}

.order-tabs {
  display: flex;
  gap: 5px;
}

.order-tabs button {
  padding: 8px 13px;
  color: #666;
  border: 0;
  border-radius: 6px;
  background: transparent;
  font-size: 12px;
}

.order-tabs button.active {
  color: var(--brand);
  background: #fff;
  box-shadow: 0 2px 7px rgba(0, 0, 0, 0.06);
  font-weight: 600;
}

.order-tabs span {
  margin-left: 3px;
  color: #999;
}

.order-search {
  display: flex;
  width: 310px;
  height: 35px;
  align-items: center;
  gap: 7px;
  padding: 0 10px;
  color: #aaa;
  border: 1px solid var(--line-strong);
  border-radius: 6px;
  background: #fff;
}

.order-search input {
  min-width: 0;
  flex: 1;
  border: 0;
  outline: 0;
  font-size: 12px;
}

.orders-page > .alert {
  margin-top: 15px;
}

.orders-page > .alert span {
  flex: 1;
}

.order-list {
  display: grid;
  gap: 14px;
  margin-top: 16px;
}

.order-card {
  overflow: hidden;
  border: 1px solid var(--line);
  border-radius: 10px;
  background: #fff;
  transition: border-color 0.16s ease, box-shadow 0.16s ease;
}

.order-card:hover {
  border-color: #ffd0b6;
  box-shadow: var(--shadow-sm);
}

.order-card-head {
  display: flex;
  min-height: 42px;
  align-items: center;
  justify-content: space-between;
  gap: 15px;
  padding: 8px 16px;
  color: #888;
  border-bottom: 1px solid var(--line);
  background: #fafafa;
  font-size: 11px;
}

.order-card-head > div {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}

.order-card-head .mono {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.divider {
  width: 1px;
  height: 11px;
  background: #ddd;
}

.order-card-body {
  display: grid;
  grid-template-columns: 96px minmax(190px, 1fr) 90px 70px 100px 150px;
  align-items: center;
  gap: 16px;
  padding: 17px 16px;
}

.order-thumb {
  width: 96px;
}

.category {
  color: var(--brand);
  font-size: 10px;
  font-weight: 600;
}

.order-product h2 {
  margin: 5px 0 5px;
  font-size: 15px;
}

.order-product p {
  margin: 0;
  overflow: hidden;
  color: #999;
  font-size: 11px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.order-unit,
.order-quantity,
.order-total,
.order-actions {
  display: grid;
  gap: 5px;
}

.order-unit span,
.order-quantity span,
.order-total span,
.order-actions small {
  color: #999;
  font-size: 10px;
}

.order-unit strong,
.order-quantity strong {
  color: #555;
  font-size: 13px;
}

.order-total strong {
  color: var(--red);
  font-size: 16px;
}

.order-actions {
  justify-items: stretch;
}

.order-actions code {
  max-width: 150px;
  overflow: hidden;
  color: #666;
  font-size: 9px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.order-actions .btn {
  min-height: 34px;
  padding: 0 9px;
  margin-top: 4px;
  font-size: 11px;
}

.order-skeleton {
  height: 150px;
  border-radius: 10px;
  background: linear-gradient(100deg, #f4f4f4 30%, #fafafa 50%, #f4f4f4 70%);
  background-size: 200% 100%;
  animation: skeleton 1.3s infinite;
}

@keyframes skeleton {
  to {
    background-position-x: -200%;
  }
}

.empty-orders {
  display: flex;
  min-height: 340px;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  margin-top: 16px;
  color: #999;
  border: 1px solid var(--line);
  border-radius: 10px;
  background: #fafafa;
  text-align: center;
}

.empty-icon {
  display: grid;
  width: 78px;
  height: 78px;
  place-items: center;
  color: var(--brand);
  border-radius: 50%;
  background: var(--brand-soft);
}

.empty-orders h2 {
  margin: 16px 0 7px;
  color: #333;
  font-size: 20px;
}

.empty-orders p {
  margin: 0 0 17px;
  font-size: 13px;
}

@media (max-width: 960px) {
  .order-card-body {
    grid-template-columns: 96px 1fr 100px;
  }

  .order-unit,
  .order-quantity {
    display: none;
  }

  .order-actions {
    grid-column: 3;
    grid-row: 1 / span 2;
  }
}

@media (max-width: 650px) {
  .orders-page {
    width: min(100% - 20px, 1200px);
  }

  .orders-head {
    align-items: flex-start;
    flex-direction: column;
  }

  .orders-toolbar {
    align-items: stretch;
    flex-direction: column;
  }

  .order-tabs {
    overflow-x: auto;
  }

  .order-tabs button {
    flex: 0 0 auto;
  }

  .order-search {
    width: 100%;
  }

  .order-card-body {
    grid-template-columns: 80px 1fr;
    gap: 12px;
  }

  .order-thumb {
    width: 80px;
  }

  .order-total {
    grid-column: 2;
  }

  .order-actions {
    grid-column: 1 / -1;
    grid-row: auto;
  }
}
</style>
