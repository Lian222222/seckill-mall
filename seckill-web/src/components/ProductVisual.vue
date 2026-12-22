<script setup>
import { computed } from 'vue'

const props = defineProps({
  imageCode: { type: String, default: 'gift' },
  accentColor: { type: String, default: '#ff6b4a' },
  tag: { type: String, default: '限时秒杀' },
  compact: { type: Boolean, default: false },
  mini: { type: Boolean, default: false },
})

const images = {
  audio: {
    src: '/images/products/headphones.jpg',
    alt: '星光降噪蓝牙耳机 Pro',
  },
  coffee: {
    src: '/images/products/coffee.jpg',
    alt: '山野手冲咖啡礼盒',
  },
  bag: {
    src: '/images/products/tote.jpg',
    alt: '轻盈通勤托特包',
  },
}

const image = computed(() => images[props.imageCode] || images.audio)
</script>

<template>
  <div
    class="product-visual"
    :class="{ compact, mini }"
    :style="{ '--accent': accentColor }"
  >
    <span v-if="!mini" class="product-tag">{{ tag }}</span>
    <img :src="image.src" :alt="image.alt" loading="lazy" />
  </div>
</template>

<style scoped>
.product-visual {
  position: relative;
  width: 100%;
  overflow: hidden;
  aspect-ratio: 3 / 2;
  border-radius: 12px;
  background: #f5f5f5;
}

.product-visual.compact {
  border-radius: 10px;
}

.product-visual.mini {
  aspect-ratio: 1.08 / 1;
  border-radius: 8px;
}

.product-visual img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.35s ease;
}

.product-card:hover .product-visual img {
  transform: scale(1.035);
}

.product-tag {
  position: absolute;
  z-index: 2;
  top: 14px;
  left: 14px;
  padding: 5px 9px;
  color: #fff;
  border-radius: 4px;
  background: var(--brand);
  box-shadow: 0 4px 12px rgba(255, 80, 0, 0.22);
  font-size: 11px;
  font-weight: 600;
}

.mini .product-tag {
  display: none;
}
</style>
