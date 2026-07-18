<script setup lang="ts">
import { useToast } from '../composables/useToast'

const { toasts, dismiss } = useToast()

const icons: Record<string, string> = {
  success: '✓',
  error: '!',
  info: 'i',
}
</script>

<template>
  <div class="toast-stack" role="status" aria-live="polite">
    <TransitionGroup name="toast">
      <div v-for="toast in toasts" :key="toast.id" class="toast" :class="`toast--${toast.variant}`">
        <span class="toast__icon">{{ icons[toast.variant] }}</span>
        <span class="toast__message">{{ toast.message }}</span>
        <button class="toast__close" type="button" aria-label="Cerrar" @click="dismiss(toast.id)">
          ×
        </button>
      </div>
    </TransitionGroup>
  </div>
</template>

<style scoped>
.toast-stack {
  position: fixed;
  bottom: var(--space-5);
  right: var(--space-5);
  z-index: 100;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  max-width: min(360px, calc(100vw - 2 * var(--space-5)));
}

.toast {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-4);
  border-radius: var(--radius-md);
  background: var(--color-ink-900);
  color: white;
  box-shadow: var(--shadow-lg);
  font-size: var(--text-sm);
}

.toast--success {
  background: var(--color-success-600);
}
.toast--error {
  background: var(--color-danger-600);
}
.toast--info {
  background: var(--color-ink-900);
}

.toast__icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 1.25rem;
  height: 1.25rem;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.2);
  font-weight: 700;
  font-size: var(--text-xs);
  flex-shrink: 0;
}

.toast__message {
  flex: 1;
}

.toast__close {
  background: transparent;
  border: none;
  color: rgba(255, 255, 255, 0.8);
  font-size: var(--text-lg);
  line-height: 1;
  cursor: pointer;
  padding: 0;
}
.toast__close:hover {
  color: white;
}

.toast-enter-active,
.toast-leave-active {
  transition:
    opacity 0.2s ease,
    transform 0.2s ease;
}
.toast-enter-from {
  opacity: 0;
  transform: translateX(24px);
}
.toast-leave-to {
  opacity: 0;
  transform: translateX(24px);
}
</style>
