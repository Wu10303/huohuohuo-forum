<script setup>
import { computed } from 'vue'
import { cva } from 'class-variance-authority'
import { cn } from '../../../lib/utils'

const props = defineProps({
  variant: {
    type: String,
    default: 'default',
  },
  size: {
    type: String,
    default: 'md',
  },
  disabled: {
    type: Boolean,
    default: false,
  },
  type: {
    type: String,
    default: 'button',
  },
})

const buttonVariants = cva('ui-btn', {
  variants: {
    variant: {
      default: 'ui-btn--default',
      outline: 'ui-btn--outline',
      ghost: 'ui-btn--ghost',
      destructive: 'ui-btn--destructive',
    },
    size: {
      sm: 'ui-btn--sm',
      md: 'ui-btn--md',
      lg: 'ui-btn--lg',
    },
  },
  defaultVariants: {
    variant: 'default',
    size: 'md',
  },
})

const className = computed(() => cn(buttonVariants({ variant: props.variant, size: props.size })))
</script>

<template>
  <button :type="type" :disabled="disabled" :class="className">
    <slot />
  </button>
</template>

<style scoped>
.ui-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 0.5rem;
  border-radius: 10px;
  border: 1px solid transparent;
  font-family: inherit;
  font-weight: 600;
  transition: all 0.2s ease;
  cursor: pointer;
}

.ui-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.ui-btn--default {
  background: var(--accent);
  color: #fff;
}

.ui-btn--default:hover {
  background: #a00605;
}

.ui-btn--outline {
  background: #fff;
  border-color: var(--border);
  color: var(--text);
}

.ui-btn--outline:hover {
  border-color: rgba(194, 8, 6, 0.3);
  color: var(--accent);
}

.ui-btn--ghost {
  background: transparent;
  color: var(--text);
}

.ui-btn--ghost:hover {
  background: rgba(194, 8, 6, 0.07);
  color: var(--accent);
}

.ui-btn--destructive {
  background: #b42318;
  color: #fff;
}

.ui-btn--destructive:hover {
  background: #912018;
}

.ui-btn--sm {
  min-height: 34px;
  padding: 0.35rem 0.75rem;
  font-size: 0.85rem;
}

.ui-btn--md {
  min-height: 38px;
  padding: 0.5rem 0.95rem;
  font-size: 0.9rem;
}

.ui-btn--lg {
  min-height: 44px;
  padding: 0.6rem 1.2rem;
  font-size: 0.95rem;
}
</style>
