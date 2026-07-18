<script setup lang="ts">
defineProps<{ open: boolean; title: string }>()
const emit = defineEmits<{ close: [] }>()
</script>

<template>
  <Teleport to="body">
    <Transition name="fade">
      <div v-if="open" class="modal-overlay" @click.self="emit('close')">
        <div class="modal-panel" role="dialog" aria-modal="true" :aria-label="title">
          <div class="modal-panel__header">
            <h2>{{ title }}</h2>
            <button type="button" class="btn btn-ghost btn-icon" aria-label="Cerrar" @click="emit('close')">
              ×
            </button>
          </div>
          <div class="modal-panel__body">
            <slot />
          </div>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<style scoped>
.modal-overlay {
  position: fixed;
  inset: 0;
  background: rgba(31, 41, 51, 0.45);
  display: flex;
  align-items: flex-start;
  justify-content: center;
  padding: var(--space-6) var(--space-5);
  overflow-y: auto;
  z-index: 50;
}

.modal-panel {
  background: var(--color-surface);
  border-radius: var(--radius-lg);
  width: 100%;
  max-width: 30rem;
  box-shadow: var(--shadow-lg);
  margin: auto 0;
}

.modal-panel__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: var(--space-5) var(--space-6) 0;
}

.modal-panel__body {
  padding: var(--space-5) var(--space-6) var(--space-6);
}
</style>
