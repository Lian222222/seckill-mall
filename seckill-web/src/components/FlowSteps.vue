<script setup>
import { Check, CircleDashed, LoaderCircle, X } from '@lucide/vue'
import { computed } from 'vue'

const props = defineProps({
  state: {
    type: String,
    default: 'PENDING',
  },
  compact: {
    type: Boolean,
    default: false,
  },
})

const steps = [
  { title: '提交订单', detail: '确认商品与购买信息' },
  { title: '锁定库存', detail: '为您保留抢购库存' },
  { title: '订单处理', detail: '商城正在确认订单' },
  { title: '订单完成', detail: '生成订单，可查看详情' },
]

const activeIndex = computed(() => {
  if (props.state === 'ORDER_CREATED') return 4
  if (props.state === 'PROCESSING') return 3
  if (props.state === 'FAILED' || props.state === 'CANCELLED') return -1
  return 2
})

function statusOf(index) {
  if (props.state === 'FAILED' || props.state === 'CANCELLED') {
    return index === 1 ? 'error' : index === 0 ? 'done' : 'idle'
  }
  if (index < activeIndex.value) return 'done'
  if (index === activeIndex.value) return props.state === 'PROCESSING' ? 'active' : 'active'
  return 'idle'
}
</script>

<template>
  <ol class="flow-steps" :class="{ compact }">
    <li
      v-for="(step, index) in steps"
      :key="step.title"
      :class="statusOf(index)"
      class="flow-step"
    >
      <div class="step-marker">
        <Check v-if="statusOf(index) === 'done'" :size="15" :stroke-width="3" />
        <X v-else-if="statusOf(index) === 'error'" :size="15" :stroke-width="3" />
        <LoaderCircle
          v-else-if="statusOf(index) === 'active'"
          :size="16"
          class="spin"
        />
        <CircleDashed v-else :size="16" />
      </div>
      <div class="step-copy">
        <strong>{{ step.title }}</strong>
        <span v-if="!compact">{{ step.detail }}</span>
      </div>
    </li>
  </ol>
</template>

<style scoped>
.flow-steps {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 18px;
  padding: 0;
  margin: 0;
  list-style: none;
}

.flow-step {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 11px;
  min-width: 0;
  text-align: center;
}

.flow-step:not(:last-child)::after {
  position: absolute;
  z-index: 0;
  top: 16px;
  left: calc(50% + 25px);
  width: calc(100% - 32px);
  height: 2px;
  content: "";
  border-radius: 2px;
  background: var(--line);
}

.flow-step.done:not(:last-child)::after {
  background: #63a584;
}

.step-marker {
  position: relative;
  z-index: 1;
  display: grid;
  width: 34px;
  height: 34px;
  flex: 0 0 auto;
  place-items: center;
  color: #9ca39e;
  border: 2px solid var(--line);
  border-radius: 50%;
  background: var(--surface);
}

.done .step-marker {
  color: #fff;
  border-color: var(--green);
  background: var(--green);
}

.active .step-marker {
  color: var(--brand);
  border-color: rgba(255, 80, 0, 0.42);
  background: var(--brand-soft);
  box-shadow: 0 0 0 5px rgba(255, 80, 0, 0.08);
}

.error .step-marker {
  color: #fff;
  border-color: var(--brand);
  background: var(--brand);
}

.step-copy {
  display: grid;
  width: 100%;
  min-width: 0;
  justify-items: center;
}

.step-copy strong {
  font-size: 13px;
  line-height: 1.45;
  white-space: nowrap;
}

.step-copy span {
  min-height: 32px;
  margin-top: 3px;
  color: var(--ink-soft);
  font-size: 11px;
  line-height: 1.5;
}

.active .step-copy strong {
  color: var(--brand-deep);
}

.error .step-copy strong {
  color: var(--brand-deep);
}

.compact .flow-step {
  align-items: center;
}

.compact .flow-step:not(:last-child)::after {
  top: 16px;
}

@media (max-width: 700px) {
  .flow-steps:not(.compact) {
    grid-template-columns: 1fr;
    gap: 0;
  }

  .flow-steps:not(.compact) .flow-step {
    align-items: flex-start;
    flex-direction: row;
    gap: 12px;
    padding-bottom: 24px;
    text-align: left;
  }

  .flow-steps:not(.compact) .flow-step:last-child {
    padding-bottom: 0;
  }

  .flow-steps:not(.compact) .flow-step:not(:last-child)::after {
    top: 38px;
    bottom: 0;
    left: 16px;
    width: 2px;
    height: auto;
  }

  .flow-steps:not(.compact) .step-copy {
    justify-items: start;
    padding-top: 1px;
  }

  .flow-steps:not(.compact) .step-copy span {
    min-height: 0;
  }

  .compact .step-copy {
    display: none;
  }

  .compact .flow-step:not(:last-child)::after {
    right: 5px;
    left: 36px;
  }
}
</style>
