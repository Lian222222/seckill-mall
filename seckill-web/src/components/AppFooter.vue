<script setup>
import { BadgeCheck, Headphones, ShieldCheck, Truck } from '@lucide/vue'
</script>

<template>
  <footer class="site-footer">
    <div class="service-row">
      <div class="footer-container">
        <div><BadgeCheck :size="25" /><span><strong>正品保障</strong><small>品质好物，放心选购</small></span></div>
        <div><Truck :size="25" /><span><strong>极速发货</strong><small>订单快速处理</small></span></div>
        <div><ShieldCheck :size="25" /><span><strong>安全交易</strong><small>库存与订单可靠一致</small></span></div>
        <div><Headphones :size="25" /><span><strong>贴心服务</strong><small>清晰查看抢购进度</small></span></div>
      </div>
    </div>
    <div class="footer-bottom">
      <div class="footer-container footer-bottom-inner">
        <span><strong>拾光优选</strong> · 品质生活限时特惠</span>
        <span>正品保障 · 极速服务 · 安心购物</span>
      </div>
    </div>
  </footer>
</template>

<style scoped>
.site-footer {
  margin-top: 60px;
  color: #666;
  background: #fff;
  border-top: 1px solid var(--line);
}

.footer-container {
  width: min(1200px, calc(100% - 32px));
  margin: 0 auto;
}

.service-row {
  padding: 28px 0;
  border-bottom: 1px solid var(--line);
}

.service-row .footer-container {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 20px;
}

.service-row > div > div {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  color: var(--brand);
}

.service-row span {
  display: grid;
}

.service-row strong {
  color: #333;
  font-size: 14px;
}

.service-row small {
  margin-top: 3px;
  color: #999;
  font-size: 11px;
}

.footer-bottom {
  padding: 20px 0;
  background: #fafafa;
}

.footer-bottom-inner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  color: #999;
  font-size: 12px;
}

.footer-bottom strong {
  color: #555;
}

@media (max-width: 700px) {
  .service-row .footer-container {
    grid-template-columns: repeat(2, 1fr);
  }

  .service-row > div > div {
    justify-content: flex-start;
  }

  .footer-bottom-inner {
    align-items: flex-start;
    flex-direction: column;
    gap: 6px;
  }
}
</style>
