<script setup>
import {
  ArrowRight,
  BadgeCheck,
  ChevronRight,
  CircleAlert,
  Clock3,
  Flame,
  RefreshCw,
  ShieldCheck,
  ShoppingBag,
  TicketPercent,
  Zap,
} from '@lucide/vue'
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import ProductVisual from '@/components/ProductVisual.vue'
import { getSkus } from '@/api/seckill'
import { formatMoney, formatTime } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const products = ref([])
const loading = ref(true)
const refreshing = ref(false)
const errorMessage = ref('')
const lastUpdated = ref(null)
let timer

const categories = computed(() => ['全部商品', ...new Set(products.value.map((item) => item.category))])
const selectedCategory = computed(() => String(route.query.category || '全部商品'))
const keyword = computed(() => String(route.query.q || '').trim().toLowerCase())

const filteredProducts = computed(() => {
  return products.value.filter((item) => {
    const categoryMatch = selectedCategory.value === '全部商品' || item.category === selectedCategory.value
    const keywordMatch =
      !keyword.value ||
      item.productName.toLowerCase().includes(keyword.value) ||
      item.subtitle.toLowerCase().includes(keyword.value) ||
      item.category.toLowerCase().includes(keyword.value)
    return categoryMatch && keywordMatch
  })
})

const totalRemaining = computed(() => products.value.reduce((sum, item) => sum + item.remainingStock, 0))

function chooseCategory(category) {
  router.push({
    name: 'home',
    query: category === '全部商品' ? {} : { category },
  })
}

async function loadProducts(silent = false) {
  if (silent) refreshing.value = true
  else loading.value = true
  try {
    products.value = await getSkus()
    errorMessage.value = ''
    lastUpdated.value = new Date().toISOString()
  } catch (error) {
    if (!silent || !products.value.length) errorMessage.value = error.message
  } finally {
    loading.value = false
    refreshing.value = false
  }
}

function goBuy(skuId) {
  router.push({ name: 'product', params: { skuId } })
}

onMounted(() => {
  loadProducts()
  timer = window.setInterval(() => {
    if (document.visibilityState === 'visible') loadProducts(true)
  }, 5000)
})

onBeforeUnmount(() => window.clearInterval(timer))
</script>

<template>
  <div class="mall-home">
    <section class="hero">
      <div class="hero-copy">
        <span class="hero-label"><Flame :size="15" fill="currentColor" /> 今日限时秒杀</span>
        <h1>大牌好物，<br /><em>限时直降到底。</em></h1>
        <p>精选数码、生活与穿搭好物，限量库存正在抢购中。每人限购，售完即止。</p>
        <div class="hero-actions">
          <a href="#products" class="btn btn-primary">立即抢购 <ArrowRight :size="17" /></a>
          <span v-if="lastUpdated"><Clock3 :size="14" /> 库存更新于 {{ formatTime(lastUpdated).slice(-8) }}</span>
        </div>
      </div>
      <div class="hero-board">
        <div class="board-head">
          <span>本场库存实时看板</span>
          <button :disabled="refreshing" @click="loadProducts(true)"><RefreshCw :size="15" :class="{ spin: refreshing }" /></button>
        </div>
        <div class="board-main">
          <div>
            <small>精选商品</small>
            <strong>{{ products.length }}</strong>
            <span>款</span>
          </div>
          <div>
            <small>剩余库存</small>
            <strong class="hot">{{ totalRemaining }}</strong>
            <span>件</span>
          </div>
        </div>
        <div class="board-lines">
          <span><i></i> 库存实时更新</span>
          <span><i></i> 每人公平限购</span>
          <span><i></i> 订单快速确认</span>
        </div>
      </div>
    </section>

    <div v-if="errorMessage && !products.length" class="alert error load-error">
      <CircleAlert :size="18" />
      <div>
        <strong>{{ errorMessage }}</strong>
        <p>商城服务暂时繁忙，请稍后刷新重试。</p>
        <button class="btn btn-secondary" :disabled="loading" @click="loadProducts()">重新连接</button>
      </div>
    </div>

    <section id="products" class="products-section">
      <div class="section-head">
        <div>
          <span class="section-kicker"><TicketPercent :size="17" /> 限时特卖</span>
          <h2>今日秒杀好物</h2>
        </div>
        <div class="category-tabs">
          <button
            v-for="category in categories"
            :key="category"
            :class="{ active: selectedCategory === category }"
            @click="chooseCategory(category)"
          >
            {{ category }}
          </button>
        </div>
      </div>

      <div v-if="loading && !products.length" class="product-grid">
        <div v-for="index in 3" :key="index" class="product-skeleton"></div>
      </div>

      <div v-else-if="filteredProducts.length" class="product-grid">
        <article v-for="item in filteredProducts" :key="item.skuId" class="product-card">
          <div class="visual-wrap" @click="goBuy(item.skuId)">
            <ProductVisual
              :image-code="item.imageCode"
              :accent-color="item.accentColor"
              :tag="item.tag"
              compact
            />
          </div>
          <div class="product-body">
            <div class="product-topline">
              <span class="category-name">{{ item.category }}</span>
              <span v-if="item.remainingStock > 0" class="stock-text">仅剩 {{ item.remainingStock }} 件</span>
              <span v-else class="stock-text sold">已售罄</span>
            </div>
            <h3 @click="goBuy(item.skuId)">{{ item.productName }}</h3>
            <p class="subtitle">{{ item.subtitle }}</p>
            <div class="price-line">
              <div>
                <strong><small>¥</small>{{ Number(item.price).toFixed(2) }}</strong>
                <del>¥{{ Number(item.originalPrice).toFixed(2) }}</del>
              </div>
              <span>限购 {{ item.perUserLimit }} 件</span>
            </div>
            <div class="stock-progress">
              <span :style="{ width: `${Math.max(4, (item.remainingStock / item.totalStock) * 100)}%` }"></span>
            </div>
            <div class="stock-meta">
              <span>剩余 {{ item.remainingStock }} / {{ item.totalStock }}</span>
              <span>已抢 {{ Math.max(0, item.totalStock - item.remainingStock) }} 件</span>
            </div>
            <button
              class="buy-card-button"
              :disabled="item.remainingStock <= 0 || !item.enabled"
              @click="goBuy(item.skuId)"
            >
              <Zap v-if="item.remainingStock > 0" :size="16" fill="currentColor" />
              {{ item.remainingStock > 0 ? '立即抢购' : '本场已抢光' }}
              <ChevronRight :size="16" />
            </button>
          </div>
        </article>
      </div>

      <div v-else class="empty-products">
        <ShoppingBag :size="42" />
        <h3>没有找到相关商品</h3>
        <p>换一个关键词或选择其他分类看看。</p>
        <button class="btn btn-primary" @click="chooseCategory('全部商品')">查看全部商品</button>
      </div>
    </section>

    <section class="promise-strip">
      <div><BadgeCheck :size="24" /><span><strong>正品好物</strong><small>严选品质商品</small></span></div>
      <div><ShieldCheck :size="24" /><span><strong>公平抢购</strong><small>每人限购，不超卖</small></span></div>
      <div><Zap :size="24" /><span><strong>极速响应</strong><small>库存实时更新</small></span></div>
      <div><ShoppingBag :size="24" /><span><strong>订单可查</strong><small>每一笔订单清晰可查</small></span></div>
    </section>
  </div>
</template>

<style scoped>
.mall-home {
  width: min(1200px, calc(100% - 32px));
  margin: 0 auto;
}

.hero {
  display: grid;
  min-height: 350px;
  grid-template-columns: 1.3fr 0.7fr;
  align-items: center;
  gap: 55px;
  padding: 42px 54px;
  margin-top: 22px;
  overflow: hidden;
  border: 1px solid #ffe2d2;
  border-radius: 18px;
  background:
    radial-gradient(circle at 88% 12%, rgba(255, 168, 121, 0.22), transparent 25rem),
    linear-gradient(110deg, #fff 20%, #fff8f4 100%);
}

.hero-label {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: var(--brand);
  font-size: 13px;
  font-weight: 700;
}

.hero h1 {
  margin: 16px 0 14px;
  font-size: clamp(36px, 5vw, 58px);
  line-height: 1.16;
  letter-spacing: -0.05em;
}

.hero h1 em {
  color: var(--brand);
  font-style: normal;
}

.hero-copy > p {
  max-width: 560px;
  margin: 0;
  color: var(--ink-soft);
  font-size: 15px;
  line-height: 1.8;
}

.hero-actions {
  display: flex;
  align-items: center;
  gap: 20px;
  margin-top: 26px;
}

.hero-actions .btn {
  min-width: 140px;
  min-height: 46px;
}

.hero-actions > span {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  color: #999;
  font-size: 11px;
}

.hero-board {
  padding: 23px;
  border: 1px solid rgba(255, 80, 0, 0.14);
  border-radius: 15px;
  background: rgba(255, 255, 255, 0.88);
  box-shadow: 0 18px 45px rgba(181, 76, 24, 0.1);
}

.board-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 14px;
  color: #555;
  border-bottom: 1px solid var(--line);
  font-size: 12px;
  font-weight: 600;
}

.board-head button {
  display: grid;
  width: 29px;
  height: 29px;
  place-items: center;
  color: #888;
  border: 1px solid var(--line);
  border-radius: 7px;
  background: #fff;
}

.board-main {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
  padding: 22px 0 19px;
}

.board-main div {
  display: flex;
  align-items: baseline;
  flex-wrap: wrap;
  gap: 4px;
}

.board-main small {
  width: 100%;
  margin-bottom: 5px;
  color: #999;
  font-size: 11px;
}

.board-main strong {
  font-size: 35px;
  line-height: 1;
}

.board-main strong.hot {
  color: var(--brand);
}

.board-main span {
  color: #888;
  font-size: 12px;
}

.board-lines {
  display: grid;
  gap: 8px;
  padding-top: 15px;
  border-top: 1px dashed var(--line);
}

.board-lines span {
  display: flex;
  align-items: center;
  gap: 7px;
  color: #777;
  font-size: 11px;
}

.board-lines i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--brand);
}

.load-error {
  margin-top: 20px;
  padding: 18px;
}

.load-error p {
  margin: 4px 0 11px;
}

.products-section {
  padding-top: 46px;
}

.section-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 30px;
  margin-bottom: 22px;
}

.section-kicker {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: var(--brand);
  font-size: 12px;
  font-weight: 700;
}

.section-head h2 {
  margin: 7px 0 0;
  font-size: 27px;
  letter-spacing: -0.03em;
}

.category-tabs {
  display: flex;
  gap: 6px;
  padding: 3px;
  border-radius: 9px;
  background: #f5f5f5;
}

.category-tabs button {
  padding: 8px 14px;
  color: #666;
  border: 0;
  border-radius: 7px;
  background: transparent;
  font-size: 12px;
}

.category-tabs button.active {
  color: var(--brand);
  background: #fff;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.07);
  font-weight: 600;
}

.product-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 18px;
}

.product-card {
  overflow: hidden;
  border: 1px solid var(--line);
  border-radius: 12px;
  background: #fff;
  transition: border-color 0.18s ease, box-shadow 0.18s ease, transform 0.18s ease;
}

.product-card:hover {
  border-color: #ffc5a3;
  box-shadow: 0 14px 32px rgba(0, 0, 0, 0.09);
  transform: translateY(-3px);
}

.visual-wrap {
  padding: 10px 10px 0;
  cursor: pointer;
}

.product-body {
  padding: 17px 18px 18px;
}

.product-topline,
.price-line,
.stock-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.category-name {
  color: var(--brand);
  font-size: 11px;
  font-weight: 600;
}

.stock-text {
  color: #dd7b00;
  font-size: 11px;
}

.stock-text.sold {
  color: #999;
}

.product-body h3 {
  margin: 11px 0 7px;
  overflow: hidden;
  font-size: 17px;
  text-overflow: ellipsis;
  white-space: nowrap;
  cursor: pointer;
}

.subtitle {
  height: 38px;
  margin: 0;
  overflow: hidden;
  color: #888;
  font-size: 12px;
  line-height: 1.6;
}

.price-line {
  margin-top: 15px;
}

.price-line div {
  display: flex;
  align-items: baseline;
  gap: 8px;
}

.price-line strong {
  color: var(--red);
  font-size: 23px;
}

.price-line strong small {
  margin-right: 1px;
  font-size: 13px;
}

.price-line del {
  color: #aaa;
  font-size: 11px;
}

.price-line > span {
  color: #999;
  font-size: 10px;
}

.stock-progress {
  height: 5px;
  margin-top: 14px;
  overflow: hidden;
  border-radius: 3px;
  background: #f0f0f0;
}

.stock-progress span {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: linear-gradient(90deg, #ff8b50, var(--brand));
  transition: width 0.3s ease;
}

.stock-meta {
  margin-top: 6px;
  color: #999;
  font-size: 10px;
}

.buy-card-button {
  display: flex;
  width: 100%;
  height: 41px;
  align-items: center;
  justify-content: center;
  gap: 6px;
  margin-top: 15px;
  color: #fff;
  border: 0;
  border-radius: 7px;
  background: var(--brand);
  font-size: 13px;
  font-weight: 600;
}

.buy-card-button:hover:not(:disabled) {
  background: var(--brand-deep);
}

.buy-card-button:disabled {
  color: #999;
  background: #eee;
  cursor: not-allowed;
}

.product-skeleton {
  height: 470px;
  border-radius: 12px;
  background: linear-gradient(100deg, #f5f5f5 30%, #fafafa 50%, #f5f5f5 70%);
  background-size: 200% 100%;
  animation: skeleton 1.3s infinite;
}

@keyframes skeleton {
  to {
    background-position-x: -200%;
  }
}

.empty-products {
  display: flex;
  min-height: 280px;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #aaa;
  border: 1px solid var(--line);
  border-radius: 12px;
  background: #fafafa;
}

.empty-products h3 {
  margin: 13px 0 5px;
  color: #444;
  font-size: 18px;
}

.empty-products p {
  margin: 0 0 16px;
  font-size: 13px;
}

.promise-strip {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 20px;
  margin-top: 52px;
  padding: 24px 28px;
  border: 1px solid var(--line);
  border-radius: 12px;
  background: #fafafa;
}

.promise-strip > div {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  color: var(--brand);
}

.promise-strip span {
  display: grid;
}

.promise-strip strong {
  color: #333;
  font-size: 13px;
}

.promise-strip small {
  margin-top: 3px;
  color: #999;
  font-size: 11px;
}

@media (max-width: 950px) {
  .hero {
    grid-template-columns: 1fr;
    gap: 28px;
    padding: 36px;
  }

  .hero-board {
    max-width: 430px;
  }

  .product-grid {
    grid-template-columns: repeat(2, 1fr);
  }

  .promise-strip {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 650px) {
  .mall-home {
    width: min(100% - 20px, 1200px);
  }

  .hero {
    padding: 27px 22px;
  }

  .hero-actions {
    align-items: flex-start;
    flex-direction: column;
    gap: 11px;
  }

  .section-head {
    align-items: flex-start;
    flex-direction: column;
  }

  .category-tabs {
    max-width: 100%;
    overflow-x: auto;
  }

  .category-tabs button {
    flex: 0 0 auto;
  }

  .product-grid {
    grid-template-columns: 1fr;
  }

  .promise-strip {
    padding: 20px 16px;
  }

  .promise-strip > div {
    justify-content: flex-start;
  }
}
</style>
