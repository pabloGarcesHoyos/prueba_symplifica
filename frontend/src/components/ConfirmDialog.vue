<script setup lang="ts">
withDefaults(
  defineProps<{
    open: boolean
    title: string
    message: string
    confirmLabel?: string
    cancelLabel?: string
    danger?: boolean
    busy?: boolean
  }>(),
  {
    confirmLabel: 'Confirmar',
    cancelLabel: 'Cancelar',
    danger: false,
    busy: false,
  },
)

const emit = defineEmits<{ confirm: []; cancel: [] }>()
</script>

<template>
  <Teleport to="body">
    <Transition name="fade">
      <div v-if="open" class="dialog-overlay" @click.self="emit('cancel')">
        <div class="dialog" role="alertdialog" aria-modal="true" :aria-label="title">
          <h3 class="dialog__title">{{ title }}</h3>
          <p class="dialog__message">{{ message }}</p>
          <div class="dialog__actions">
            <button type="button" class="btn btn-secondary" :disabled="busy" @click="emit('cancel')">
              {{ cancelLabel }}
            </button>
            <button
              type="button"
              class="btn"
              :class="danger ? 'btn-danger' : 'btn-primary'"
              :disabled="busy"
              @click="emit('confirm')"
            >
              {{ busy ? 'Procesando…' : confirmLabel }}
            </button>
          </div>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<style scoped>
.dialog-overlay {
  position: fixed;
  inset: 0;
  background: rgba(31, 41, 51, 0.45);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: var(--space-5);
  z-index: 60;
}

.dialog {
  background: var(--color-surface);
  border-radius: var(--radius-lg);
  padding: var(--space-6);
  max-width: 26rem;
  width: 100%;
  box-shadow: var(--shadow-lg);
}

.dialog__title {
  margin-bottom: var(--space-3);
}

.dialog__message {
  color: var(--color-ink-500);
  margin-bottom: var(--space-6);
}

.dialog__actions {
  display: flex;
  justify-content: flex-end;
  gap: var(--space-3);
}
</style>
