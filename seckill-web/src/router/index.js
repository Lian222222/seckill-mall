import { createRouter, createWebHistory } from 'vue-router'
import HomeView from '@/views/HomeView.vue'

const router = createRouter({
  history: createWebHistory(),
  scrollBehavior() {
    return { top: 0 }
  },
  routes: [
    {
      path: '/',
      name: 'home',
      component: HomeView,
      meta: { title: '限时秒杀' },
    },
    {
      path: '/products/:skuId',
      name: 'product',
      component: () => import('@/views/ProductView.vue'),
      meta: { title: '商品详情' },
    },
    {
      path: '/login',
      name: 'login',
      component: () => import('@/views/LoginView.vue'),
      meta: { title: '登录', guestOnly: true },
    },
    {
      path: '/register',
      name: 'register',
      component: () => import('@/views/RegisterView.vue'),
      meta: { title: '注册', guestOnly: true },
    },
    {
      path: '/orders',
      name: 'orders',
      component: () => import('@/views/OrdersView.vue'),
      meta: { title: '我的订单', requiresAuth: true },
    },
    {
      path: '/orders/:requestId',
      name: 'order-detail',
      component: () => import('@/views/OrderView.vue'),
      meta: { title: '订单进度', requiresAuth: true },
    },
    {
      path: '/admin',
      name: 'admin',
      component: () => import('@/views/AdminView.vue'),
      meta: { title: '商品管理', requiresAuth: true, requiresAdmin: true },
    },
    {
      path: '/:pathMatch(.*)*',
      redirect: '/',
    },
  ],
})

router.afterEach((to) => {
  document.title = `${to.meta.title || '秒杀'} · 拾光秒杀`
})

router.beforeEach((to) => {
  const token = localStorage.getItem('seckill.auth.token')
  if (to.meta.requiresAuth && !token) {
    return {
      name: 'login',
      query: { redirect: to.fullPath },
    }
  }
  if (to.meta.requiresAdmin) {
    let user = null
    try {
      user = JSON.parse(localStorage.getItem('seckill.auth.user') || 'null')
    } catch {
      user = null
    }
    if (user?.role !== 'ADMIN') return { name: 'home' }
  }
  if (to.meta.guestOnly && token) {
    return { name: 'home' }
  }
  return true
})

export default router

