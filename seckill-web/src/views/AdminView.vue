<script setup>
import {
  Boxes,
  CircleAlert,
  LoaderCircle,
  PackagePlus,
  RefreshCw,
  Save,
  ShieldCheck,
} from '@lucide/vue'
import { onMounted, reactive, ref } from 'vue'
import ProductVisual from '@/components/ProductVisual.vue'
import { getAdminSkus, updateAdminSku } from '@/api/admin'
import { formatMoney } from '@/utils/format'

const products = ref([])
const loading = ref(true)
const errorMessage = ref('')
const successMessage = ref('')
const savingId = ref(null)
const drafts = reactive({})

function resetDrafts(list) {
  for (const item of list) {
    drafts[item.skuId] = {
      price: Number(item.price),
      perUserLimit: item.perUserLimit,
      enabled: item.enabled,
      addStock: 0,
    }
  }
}

async function load() {
  loading.value = true
  errorMessage.value = ''
  try {
    products.value = await getAdminSkus()
    resetDrafts(products.value)
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    loading.value = false
  }
}

async function save(item) {
  const draft = drafts[item.skuId]
  if (!draft || savingId.value) return
  if (Number(draft.price) <= 0 || Number(draft.perUserLimit) < 1 || Number(draft.addStock) < 0) {
    errorMessage.value = '价格必须大于 0，限购至少 1 件，补货数量不能为负数'
    return
  }
  savingId.value = item.skuId
  errorMessage.value = ''
  successMessage.value = ''
  try {
    const updated = await updateAdminSku(item.skuId, {
      price: Number(draft.price),
      perUserLimit: Number(draft.perUserLimit),
      enabled: Boolean(draft.enabled),
      addStock: Number(draft.addStock) || 0,
    })
    const index = products.value.findIndex((product) => product.skuId === item.skuId)
    if (index !== -1) products.value[index] = updated
    drafts[item.skuId] = {
      price: Number(updated.price),
      perUserLimit: updated.perUserLimit,
      enabled: updated.enabled,
      addStock: 0,
    }
    successMessage.value = `${updated.productName} 已保存并立即生效`
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    savingId.value = null
  }
}

onMounted(load)
</script>

<template>
  <div class="admin-page">
    <section class="admin-head">
      <div>
        <span class="eyebrow"><ShieldCheck :size="14" /> ADMIN CONSOLE</span>
        <h1 class="page-heading">商品与活动管理</h1>
        <p class="page-lead">管理员可以调整秒杀价、限购数量、上下架状态和补货，保存后立即生效。</p>
      </div>
      <button class="btn btn-secondary" :disabled="loading" @click="load">
        <RefreshCw :size="15" :class="{ spin: loading }" /> 刷新商品
      </button>
    </section>

    <div v-if="errorMessage" class="alert error admin-alert"><CircleAlert :size="17" /> {{ errorMessage }}</div>
    <div v-if="successMessage" class="alert info admin-alert"><ShieldCheck :size="17" /> {{ successMessage }}</div>

    <div v-if="loading" class="admin-loading"><LoaderCircle :size="27" class="spin" /> 正在读取商品数据…</div>

    <section v-else class="admin-grid">
      <article v-for="item in products" :key="item.skuId" class="admin-card">
        <div class="admin-product-top">
          <div class="admin-visual">
            <ProductVisual mini :image-code="item.imageCode" :accent-color="item.accentColor" :tag="item.tag" />
          </div>
          <div class="admin-product-copy">
            <span>SKU {{ item.skuId }} · {{ item.category }}</span>
            <h2>{{ item.productName }}</h2>
            <p>{{ item.subtitle }}</p>
          </div>
          <span class="state-pill" :class="item.enabled && item.remainingStock > 0 ? 'success' : 'danger'">
            {{ !item.enabled ? '已下架' : item.remainingStock > 0 ? '售卖中' : '已售罄' }}
          </span>
        </div>

        <div class="stock-overview">
          <div><span>当前可售</span><strong>{{ item.remainingStock }}</strong></div>
          <div><span>已预扣</span><strong>{{ Math.max(0, item.totalStock - item.remainingStock) }}</strong></div>
          <div><span>活动总量</span><strong>{{ item.totalStock }}</strong></div>
          <div><span>秒杀原价</span><strong>{{ formatMoney(item.price) }}</strong></div>
        </div>

        <form v-if="drafts[item.skuId]" class="admin-form" @submit.prevent="save(item)">
          <label>
            <span>秒杀价（元）</span>
            <input v-model.number="drafts[item.skuId].price" type="number" min="0.01" step="0.01" />
          </label>
          <label>
            <span>每人限购</span>
            <input v-model.number="drafts[item.skuId].perUserLimit" type="number" min="1" max="100" step="1" />
          </label>
          <label>
            <span>本次补货</span>
            <div class="stock-input"><PackagePlus :size="15" /><input v-model.number="drafts[item.skuId].addStock" type="number" min="0" step="1" /></div>
          </label>
          <label class="switch-label">
            <span>商品状态</span>
            <button
              type="button"
              class="switch"
              :class="{ on: drafts[item.skuId].enabled }"
              @click="drafts[item.skuId].enabled = !drafts[item.skuId].enabled"
            >
              <i></i>{{ drafts[item.skuId].enabled ? '已上架' : '已下架' }}
            </button>
          </label>
          <button class="btn btn-primary save-button" type="submit" :disabled="savingId === item.skuId">
            <LoaderCircle v-if="savingId === item.skuId" :size="16" class="spin" />
            <Save v-else :size="16" /> 保存配置
          </button>
        </form>
      </article>
    </section>

    <section class="admin-note">
      <Boxes :size="18" />
      <p>补货后会立即增加可售库存；订单取消后，商品库存和限购额度会自动恢复。</p>
    </section>
  </div>
</template>

<style scoped>
.admin-page {
  width: min(1200px, calc(100% - 32px));
  margin: 0 auto;
  padding-top: 28px;
}

.admin-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 25px;
  margin-bottom: 22px;
}

.admin-head .page-lead {
  margin-top: 8px;
}

.admin-alert {
  margin-bottom: 14px;
}

.admin-loading {
  display: flex;
  min-height: 300px;
  align-items: center;
  justify-content: center;
  gap: 9px;
  color: #888;
  border: 1px solid var(--line);
  border-radius: 12px;
}

.admin-grid {
  display: grid;
  gap: 16px;
}

.admin-card {
  padding: 20px;
  border: 1px solid var(--line);
  border-radius: 12px;
  background: #fff;
}

.admin-product-top {
  display: grid;
  grid-template-columns: 92px 1fr auto;
  align-items: center;
  gap: 15px;
}

.admin-visual {
  width: 92px;
}

.admin-product-copy span {
  color: var(--brand);
  font-size: 10px;
  font-weight: 600;
}

.admin-product-copy h2 {
  margin: 4px 0;
  font-size: 17px;
}

.admin-product-copy p {
  margin: 0;
  color: #888;
  font-size: 11px;
}

.stock-overview {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 10px;
  margin: 17px 0;
  padding: 13px 15px;
  border-radius: 8px;
  background: #fafafa;
}

.stock-overview div {
  display: grid;
  gap: 3px;
}

.stock-overview span {
  color: #999;
  font-size: 10px;
}

.stock-overview strong {
  color: #333;
  font-size: 14px;
}

.admin-form {
  display: grid;
  grid-template-columns: 1fr 1fr 1fr 1fr auto;
  align-items: end;
  gap: 11px;
  padding-top: 15px;
  border-top: 1px solid var(--line);
}

.admin-form label > span {
  display: block;
  margin-bottom: 6px;
  color: #777;
  font-size: 10px;
  font-weight: 600;
}

.admin-form input {
  width: 100%;
  height: 37px;
  padding: 0 9px;
  color: #333;
  border: 1px solid var(--line-strong);
  border-radius: 6px;
  outline: 0;
  font-size: 12px;
}

.admin-form input:focus {
  border-color: var(--brand);
}

.stock-input {
  position: relative;
}

.stock-input svg {
  position: absolute;
  top: 11px;
  left: 9px;
  color: #aaa;
}

.stock-input input {
  padding-left: 30px;
}

.switch {
  display: flex;
  height: 37px;
  align-items: center;
  gap: 7px;
  padding: 0 10px;
  color: #888;
  border: 1px solid var(--line-strong);
  border-radius: 6px;
  background: #fff;
  font-size: 11px;
}

.switch i {
  width: 29px;
  height: 16px;
  padding: 2px;
  border-radius: 12px;
  background: #ccc;
}

.switch i::after {
  display: block;
  width: 12px;
  height: 12px;
  content: "";
  border-radius: 50%;
  background: #fff;
  transition: transform 0.15s ease;
}

.switch.on {
  color: var(--green);
  border-color: #b9ddcb;
  background: var(--green-soft);
}

.switch.on i {
  background: var(--green);
}

.switch.on i::after {
  transform: translateX(13px);
}

.save-button {
  min-height: 37px;
  padding: 0 14px;
  font-size: 12px;
}

.admin-note {
  display: flex;
  align-items: center;
  gap: 9px;
  margin-top: 17px;
  padding: 13px 15px;
  color: #777;
  border-radius: 8px;
  background: #f7f7f7;
  font-size: 11px;
}

.admin-note p {
  margin: 0;
}

@media (max-width: 850px) {
  .admin-form {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 600px) {
  .admin-page {
    width: min(100% - 20px, 1200px);
  }

  .admin-head {
    align-items: flex-start;
    flex-direction: column;
  }

  .admin-product-top {
    grid-template-columns: 72px 1fr;
  }

  .admin-product-top > .state-pill {
    grid-column: 2;
    justify-self: start;
  }

  .stock-overview {
    grid-template-columns: repeat(2, 1fr);
  }

  .admin-form {
    grid-template-columns: 1fr;
  }
}
</style>
