<script setup>
import { ChevronDown, LogOut, Search, ShoppingBag, UserRound, Zap } from '@lucide/vue'
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const keyword = ref('')
const menuOpen = ref(false)

const categories = ['全部商品', '数码好物', '品质生活', '时尚穿搭']

function categoryQuery(category) {
  return category === '全部商品' ? {} : { category }
}

function search() {
  router.push({ name: 'home', query: keyword.value.trim() ? { q: keyword.value.trim() } : {} })
}

function logout() {
  auth.logout()
  menuOpen.value = false
  router.push({ name: 'home' })
}

onMounted(() => {
  if (auth.isLoggedIn) auth.refreshUser()
})
</script>

<template>
  <header class="shop-header">
    <div class="utility-bar">
      <div class="header-container utility-inner">
        <p>正品保障 · 极速下单 · 限时特惠</p>
        <div class="utility-actions">
          <template v-if="auth.isLoggedIn">
            <span>你好，{{ auth.user?.displayName || auth.user?.username }}</span>
            <button @click="logout">退出登录</button>
          </template>
          <template v-else>
            <RouterLink :to="{ name: 'login' }">请登录</RouterLink>
            <RouterLink :to="{ name: 'register' }" class="register-link">免费注册</RouterLink>
          </template>
          <span class="divider"></span>
          <RouterLink :to="{ name: 'orders' }">我的订单</RouterLink>
          <RouterLink v-if="auth.isAdmin" :to="{ name: 'admin' }">商品管理</RouterLink>
        </div>
      </div>
    </div>

    <div class="main-header">
      <div class="header-container main-header-inner">
        <RouterLink to="/" class="brand" aria-label="拾光优选首页">
          <span class="brand-mark"><Zap :size="24" fill="currentColor" /></span>
          <span class="brand-text">
            <strong>拾光优选</strong>
            <small>品质好物 · 限时特惠</small>
          </span>
        </RouterLink>

        <form class="search-bar" @submit.prevent="search">
          <Search :size="18" />
          <input v-model="keyword" type="search" placeholder="搜索秒杀商品" aria-label="搜索商品" />
          <button type="submit">搜索</button>
        </form>

        <RouterLink :to="{ name: 'orders' }" class="order-entry">
          <span class="order-icon">
            <ShoppingBag :size="21" />
            <i v-if="auth.isLoggedIn">我的</i>
          </span>
          <span>
            <small>我的订单</small>
            <strong>{{ auth.isLoggedIn ? '查看抢购记录' : '登录后查看' }}</strong>
          </span>
        </RouterLink>

        <div v-if="auth.isLoggedIn" class="user-menu">
          <button class="user-button" @click="menuOpen = !menuOpen">
            <span class="avatar">{{ (auth.user?.displayName || 'U').slice(0, 1).toUpperCase() }}</span>
            <span>{{ auth.user?.displayName || auth.user?.username }}</span>
            <ChevronDown :size="15" />
          </button>
          <div v-if="menuOpen" class="user-dropdown">
            <div class="dropdown-user">
              <UserRound :size="18" />
              <div>
                <strong>{{ auth.user?.displayName }}</strong>
                <small>@{{ auth.user?.username }}</small>
              </div>
            </div>
            <RouterLink :to="{ name: 'orders' }" @click="menuOpen = false">我的订单</RouterLink>
            <RouterLink v-if="auth.isAdmin" :to="{ name: 'admin' }" @click="menuOpen = false">商品管理</RouterLink>
            <button @click="logout"><LogOut :size="15" /> 退出登录</button>
          </div>
        </div>
      </div>
    </div>

    <nav class="category-nav" aria-label="商品分类">
      <div class="header-container category-inner">
        <RouterLink
          v-for="item in categories"
          :key="item"
          :to="{ name: 'home', query: categoryQuery(item) }"
          :class="{ active: route.name === 'home' && (item === '全部商品' ? !route.query.category : route.query.category === item) }"
        >
          {{ item }}
        </RouterLink>
        <span class="nav-promise">限时秒杀 · 每人限购 · 售完即止</span>
      </div>
    </nav>
  </header>
</template>

<style scoped>
.shop-header {
  position: sticky;
  z-index: 50;
  top: 0;
  background: #fff;
  border-bottom: 1px solid var(--line);
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.035);
}

.header-container {
  width: min(1200px, calc(100% - 32px));
  margin: 0 auto;
}

.utility-bar {
  color: #666;
  background: #f7f7f7;
  border-bottom: 1px solid #eee;
  font-size: 12px;
}

.utility-inner {
  display: flex;
  min-height: 34px;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
}

.utility-inner p {
  margin: 0;
  color: #888;
}

.utility-actions {
  display: flex;
  align-items: center;
  gap: 14px;
  white-space: nowrap;
}

.utility-actions button {
  padding: 0;
  color: inherit;
  border: 0;
  background: transparent;
  font-size: 12px;
}

.utility-actions a:hover,
.utility-actions button:hover {
  color: var(--brand);
}

.register-link {
  color: var(--brand);
}

.divider {
  width: 1px;
  height: 12px;
  background: #d8d8d8;
}

.main-header {
  background: #fff;
}

.main-header-inner {
  display: flex;
  min-height: 88px;
  align-items: center;
  gap: 30px;
}

.brand {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  flex: 0 0 auto;
}

.brand-mark {
  display: grid;
  width: 46px;
  height: 46px;
  place-items: center;
  color: #fff;
  border-radius: 12px;
  background: var(--brand);
  box-shadow: 0 6px 16px rgba(255, 80, 0, 0.22);
}

.brand-text {
  display: grid;
  line-height: 1.1;
}

.brand-text strong {
  font-size: 23px;
  letter-spacing: 0.02em;
}

.brand-text small {
  margin-top: 5px;
  color: #999;
  font-size: 10px;
  letter-spacing: 0.08em;
}

.search-bar {
  display: flex;
  height: 44px;
  min-width: 0;
  flex: 1;
  align-items: center;
  gap: 9px;
  padding-left: 14px;
  color: #999;
  border: 2px solid var(--brand);
  border-radius: 8px;
  background: #fff;
}

.search-bar input {
  min-width: 0;
  flex: 1;
  color: var(--ink);
  border: 0;
  outline: 0;
  background: transparent;
  font-size: 13px;
}

.search-bar button {
  align-self: stretch;
  min-width: 80px;
  color: #fff;
  border: 0;
  background: var(--brand);
  font-size: 14px;
  font-weight: 600;
}

.search-bar button:hover {
  background: var(--brand-deep);
}

.order-entry {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 5px;
  flex: 0 0 auto;
}

.order-icon {
  position: relative;
  display: grid;
  width: 42px;
  height: 42px;
  place-items: center;
  color: var(--brand);
  border: 1px solid #ffd8c3;
  border-radius: 10px;
  background: #fff8f4;
}

.order-icon i {
  position: absolute;
  top: -7px;
  right: -10px;
  padding: 2px 5px;
  color: #fff;
  border-radius: 8px;
  background: var(--red);
  font-size: 9px;
  font-style: normal;
}

.order-entry > span:last-child {
  display: grid;
}

.order-entry small {
  color: #999;
  font-size: 10px;
}

.order-entry strong {
  margin-top: 2px;
  font-size: 12px;
}

.user-menu {
  position: relative;
  flex: 0 0 auto;
}

.user-button {
  display: flex;
  height: 42px;
  align-items: center;
  gap: 7px;
  padding: 0 10px 0 6px;
  color: #333;
  border: 1px solid var(--line);
  border-radius: 22px;
  background: #fff;
  font-size: 12px;
}

.avatar {
  display: grid;
  width: 30px;
  height: 30px;
  place-items: center;
  color: #fff;
  border-radius: 50%;
  background: linear-gradient(135deg, #ff7a2e, var(--brand));
  font-size: 12px;
  font-weight: 700;
}

.user-dropdown {
  position: absolute;
  top: calc(100% + 9px);
  right: 0;
  display: grid;
  width: 190px;
  padding: 8px;
  border: 1px solid var(--line);
  border-radius: 10px;
  background: #fff;
  box-shadow: var(--shadow-md);
}

.dropdown-user {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 9px 8px 11px;
  border-bottom: 1px solid var(--line);
}

.dropdown-user div {
  display: grid;
}

.dropdown-user strong {
  font-size: 13px;
}

.dropdown-user small {
  margin-top: 2px;
  color: #999;
  font-size: 11px;
}

.user-dropdown a,
.user-dropdown button {
  display: flex;
  align-items: center;
  gap: 7px;
  padding: 9px 8px;
  color: #555;
  border: 0;
  border-radius: 6px;
  background: transparent;
  font-size: 12px;
  text-align: left;
}

.user-dropdown a:hover,
.user-dropdown button:hover {
  color: var(--brand);
  background: var(--brand-soft);
}

.category-nav {
  border-top: 1px solid #f1f1f1;
}

.category-inner {
  display: flex;
  min-height: 43px;
  align-items: center;
  gap: 30px;
}

.category-inner a {
  position: relative;
  display: inline-flex;
  height: 43px;
  align-items: center;
  color: #555;
  font-size: 14px;
}

.category-inner a:hover,
.category-inner a.active {
  color: var(--brand);
  font-weight: 600;
}

.category-inner a.active::after {
  position: absolute;
  right: 0;
  bottom: 0;
  left: 0;
  height: 2px;
  content: "";
  background: var(--brand);
}

.nav-promise {
  margin-left: auto;
  color: #aaa;
  font-size: 11px;
}

@media (max-width: 920px) {
  .main-header-inner {
    flex-wrap: wrap;
    gap: 14px;
    padding: 14px 0;
  }

  .search-bar {
    order: 3;
    width: 100%;
    flex-basis: 100%;
  }

  .order-entry {
    margin-left: auto;
  }

  .order-entry > span:last-child {
    display: none;
  }

  .user-menu {
    display: none;
  }
}

@media (max-width: 640px) {
  .header-container {
    width: min(100% - 20px, 1200px);
  }

  .utility-inner p,
  .nav-promise {
    display: none;
  }

  .utility-inner {
    justify-content: flex-end;
    overflow-x: auto;
  }

  .brand-text small {
    display: none;
  }

  .category-inner {
    gap: 22px;
    overflow-x: auto;
    scrollbar-width: none;
  }

  .category-inner a {
    flex: 0 0 auto;
  }
}
</style>
