<script setup>
import { ArrowRight, CircleAlert, LoaderCircle, LockKeyhole, UserRound } from '@lucide/vue'
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AuthShell from '@/components/AuthShell.vue'
import { loginAccount } from '@/api/auth'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const submitting = ref(false)
const errorMessage = ref('')
const form = reactive({ username: 'demo', password: 'demo123456' })

async function submit() {
  errorMessage.value = ''
  if (!form.username.trim() || !form.password) {
    errorMessage.value = '请输入用户名和密码'
    return
  }
  submitting.value = true
  try {
    const session = await loginAccount({ username: form.username.trim(), password: form.password })
    auth.setSession(session)
    await router.replace(String(route.query.redirect || '/'))
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <AuthShell>
    <form class="auth-form" @submit.prevent="submit">
      <span class="form-kicker">欢迎回来</span>
      <h1>账号登录</h1>
      <p class="form-lead">登录后即可立即抢购，并查看自己的订单记录。</p>

      <label>
        <span>用户名</span>
        <div class="input-box"><UserRound :size="17" /><input v-model="form.username" autocomplete="username" placeholder="请输入用户名" /></div>
      </label>
      <label>
        <span>密码</span>
        <div class="input-box"><LockKeyhole :size="17" /><input v-model="form.password" type="password" autocomplete="current-password" placeholder="请输入密码" /></div>
      </label>

      <div v-if="errorMessage" class="alert error"><CircleAlert :size="17" /> {{ errorMessage }}</div>

      <button class="submit-button" type="submit" :disabled="submitting">
        <LoaderCircle v-if="submitting" :size="18" class="spin" />
        登录 <ArrowRight v-if="!submitting" :size="17" />
      </button>

      <div class="demo-tip">
        <span>演示账号已自动填入</span>
        <code>demo / demo123456</code>
      </div>

      <p class="switch-line">还没有账号？<RouterLink :to="{ name: 'register', query: route.query }">免费注册</RouterLink></p>
    </form>
  </AuthShell>
</template>

<style scoped>
.auth-form {
  display: grid;
  width: 100%;
  gap: 17px;
}

.form-kicker {
  color: var(--brand);
  font-size: 12px;
  font-weight: 700;
}

.auth-form h1 {
  margin: -8px 0 0;
  font-size: 29px;
}

.form-lead {
  margin: -9px 0 8px;
  color: #888;
  font-size: 12px;
  line-height: 1.7;
}

label > span {
  display: block;
  margin-bottom: 7px;
  color: #555;
  font-size: 12px;
  font-weight: 600;
}

.input-box {
  display: flex;
  height: 44px;
  align-items: center;
  gap: 8px;
  padding: 0 12px;
  color: #aaa;
  border: 1px solid var(--line-strong);
  border-radius: 7px;
}

.input-box:focus-within {
  color: var(--brand);
  border-color: var(--brand);
  box-shadow: 0 0 0 3px rgba(255, 80, 0, 0.07);
}

.input-box input {
  min-width: 0;
  flex: 1;
  color: #333;
  border: 0;
  outline: 0;
  font-size: 13px;
}

.submit-button {
  display: flex;
  height: 46px;
  align-items: center;
  justify-content: center;
  gap: 7px;
  margin-top: 2px;
  color: #fff;
  border: 0;
  border-radius: 7px;
  background: var(--brand);
  font-size: 14px;
  font-weight: 600;
}

.submit-button:hover:not(:disabled) {
  background: var(--brand-deep);
}

.demo-tip {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 12px;
  color: #888;
  border-radius: 6px;
  background: #fafafa;
  font-size: 11px;
}

.demo-tip code {
  color: #555;
  font-family: Consolas, monospace;
}

.switch-line {
  margin: 2px 0 0;
  color: #888;
  font-size: 12px;
  text-align: center;
}

.switch-line a {
  color: var(--brand);
  font-weight: 600;
}
</style>

