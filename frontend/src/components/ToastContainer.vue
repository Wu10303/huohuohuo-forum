<script setup>
import { useToast } from '../composables/toast'

const { toasts, dismiss } = useToast()
</script>

<template>
  <div class="toast-wrap">
    <transition-group name="toast">
      <div v-for="t in toasts" :key="t.id" class="toast" :class="`toast--${t.type}`" @click="dismiss(t.id)">
        {{ t.message }}
      </div>
    </transition-group>
  </div>
</template>

<style scoped>
.toast-wrap {
  position: fixed;
  top: 88px;
  left: 50%;
  transform: translateX(-50%);
  z-index: 1100;
  display: flex;
  flex-direction: column;
  gap: 0.55rem;
  align-items: center;
  width: min(92vw, 420px);
}

.toast {
  width: 100%;
  padding: 0.65rem 0.85rem;
  border-radius: 10px;
  border: 1px solid rgba(0, 0, 0, 0.08);
  background: #fff;
  box-shadow: 0 10px 24px rgba(0, 0, 0, 0.12);
  font-size: 0.88rem;
  line-height: 1.4;
  cursor: pointer;
}

.toast--success {
  border-color: rgba(76, 175, 80, 0.35);
  color: #2e7d32;
}

.toast--error {
  border-color: rgba(198, 40, 40, 0.35);
  color: #c62828;
}

.toast--info {
  border-color: rgba(194, 8, 6, 0.3);
  color: var(--accent);
}

.toast-enter-active,
.toast-leave-active {
  transition: all 0.2s ease;
}

.toast-enter-from,
.toast-leave-to {
  opacity: 0;
  transform: translateY(-8px);
}
</style>
