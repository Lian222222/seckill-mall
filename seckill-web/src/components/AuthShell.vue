<script setup>
import { BadgeCheck, LockKeyhole, ShieldCheck, ShoppingBag, Zap } from '@lucide/vue'
</script>

<template>
  <section class="auth-shell">
    <div class="auth-form-side">
      <slot />
    </div>
    <div class="auth-promo-side">
      <span class="promo-label"><Zap :size="14" fill="currentColor" /> 拾光优选会员</span>
      <h2>登录后，抢购记录<br />和订单状态全都看得见。</h2>
      <ul>
        <li><ShieldCheck :size="18" /><span><strong>真实用户身份</strong><small>每个账号独立限购，不能冒用他人身份</small></span></li>
        <li><ShoppingBag :size="18" /><span><strong>订单随时可查</strong><small>抢购记录保存在“我的订单”中</small></span></li>
        <li><LockKeyhole :size="18" /><span><strong>账号安全保护</strong><small>密码加密保存，登录信息妥善保护</small></span></li>
        <li><BadgeCheck :size="18" /><span><strong>公平安心抢购</strong><small>库存透明，重复提交不会生成重复订单</small></span></li>
      </ul>
    </div>
  </section>
</template>

<style scoped>
.auth-shell {
  display: grid;
  width: min(980px, 100%);
  min-height: 560px;
  grid-template-columns: 1fr 0.9fr;
  margin: 30px auto 0;
  overflow: hidden;
  border: 1px solid var(--line);
  border-radius: 16px;
  background: #fff;
  box-shadow: 0 18px 50px rgba(0, 0, 0, 0.06);
}

.auth-form-side {
  display: flex;
  align-items: center;
  padding: 48px 55px;
}

.auth-promo-side {
  display: flex;
  flex-direction: column;
  justify-content: center;
  padding: 46px 42px;
  color: #fff;
  background:
    radial-gradient(circle at 85% 15%, rgba(255, 255, 255, 0.2), transparent 13rem),
    linear-gradient(145deg, #ff7d39 0%, #ff5000 56%, #e83d00 100%);
}

.promo-label {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  align-self: flex-start;
  padding: 5px 9px;
  border: 1px solid rgba(255, 255, 255, 0.35);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.12);
  font-size: 11px;
}

.auth-promo-side h2 {
  margin: 20px 0 28px;
  font-size: 28px;
  line-height: 1.45;
  letter-spacing: -0.03em;
}

.auth-promo-side ul {
  display: grid;
  gap: 19px;
  padding: 0;
  margin: 0;
  list-style: none;
}

.auth-promo-side li {
  display: flex;
  align-items: flex-start;
  gap: 11px;
}

.auth-promo-side li svg {
  flex: 0 0 auto;
  margin-top: 2px;
}

.auth-promo-side li span {
  display: grid;
}

.auth-promo-side strong {
  font-size: 13px;
}

.auth-promo-side small {
  margin-top: 3px;
  font-size: 11px;
  opacity: 0.82;
}

@media (max-width: 760px) {
  .auth-shell {
    grid-template-columns: 1fr;
  }

  .auth-promo-side {
    display: none;
  }

  .auth-form-side {
    padding: 35px 24px;
  }
}
</style>

