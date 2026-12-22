<script setup>
import { ArrowRight, CircleAlert, LoaderCircle, LockKeyhole, Smile, UserRound } from '@lucide/vue'
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AuthShell from '@/components/AuthShell.vue'
import { registerAccount } from '@/api/auth'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const submitting = ref(false)
const errorMessage = ref('')
const form = reactive({ username: '', displayName: '', password: '', confirmPassword: '' })

async function submit() {
  errorMessage.value = ''
  if (!/^[A-Za-z0-9_]{3,24}$/.test(form.username.trim())) {
    errorMessage.value = '用户名需为 3～24 位字母、数字或下划线'
    return
  }
  if (form.password.length < 6) {
    errorMessage.value = '密码至少需要 6 位'
    return
  }
  if (form.password !== form.confirmPassword) {
    errorMessage.value = '两次输入的密码不一致'
    return
  }
  submitting.value = true
  try {
    const session = await registerAccount({
      username: form.username.trim(),
      password: form.password,
      displayName: form.displayName.trim() || form.username.trim(),
    })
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
      <span class="form-kicker">新用户注册</span>
      <h1>创建商城账号</h1>
      <p class="form-lead">注册后自动登录。每个账号拥有独立的限购额度和订单记录。</p>

      <label>
        <span>用户名</span>
        <div class="input-box"><UserRound :size="17" /><input v-model="form.username" autocomplete="username" placeholder="3～24 位字母、数字或下划线" /></div>
      </label>
      <label>
        <span>显示昵称（选填）</span>
        <div class="input-box"><Smile :size="17" /><input v-model="form.displayName" maxlength="30" placeholder="例如：小光" /></div>
      </label>
      <div class="password-grid">
        <label>
          <span>密码</span>
          <div class="input-box"><LockKeyhole :size="17" /><input v-model="form.password" type="password" autocomplete="new-password" placeholder="至少 6 位" /></div>
        </label>
        <label>
          <span>确认密码</span>
          <div class="input-box"><LockKeyhole :size="17" /><input v-model="form.confirmPassword" type="password" autocomplete="new-password" placeholder="再次输入" /></div>
        </label>
      </div>

      <div v-if="errorMessage" class="alert error"><CircleAlert :size="17" /> {{ errorMessage }}</div>

      <button class="submit-button" type="submit" :disabled="submitting">
        <LoaderCircle v-if="submitting" :size="18" class="spin" />
        注册并登录 <ArrowRight v-if="!submitting" :size="17" />
      </button>

      <p class="switch-line">已经有账号？<RouterLink :to="{ name: 'login', query: route.query }">直接登录</RouterLink></p>
    </form>
  </AuthShell>
</template>

<style scoped>
.auth-form {
  display: grid;
  width: 100%;
  gap: 15px;
}

.form-kicker {
  color: var(--brand);
  font-size: 12px;
  font-weight: 700;
}

.auth-form h1 {
  margin: -7px 0 0;
  font-size: 29px;
}

.form-lead {
  margin: -7px 0 6px;
  color: #888;
  font-size: 12px;
  line-height: 1.7;
}

label > span {
  display: block;
  margin-bottom: 6px;
  color: #555;
  font-size: 12px;
  font-weight: 600;
}

.input-box {
  display: flex;
  height: 42px;
  align-items: center;
  gap: 8px;
  padding: 0 11px;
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

.password-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
}

.submit-button {
  display: flex;
  height: 46px;
  align-items: center;
  justify-content: center;
  gap: 7px;
  margin-top: 3px;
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

@media (max-width: 520px) {
  .password-grid {
    grid-template-columns: 1fr;
  }
}
</style>
