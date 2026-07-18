<script setup lang="ts">
import type { Benefit } from '../types'
import { formatCurrency, formatDate } from '../utils/format'

defineProps<{ benefit: Benefit }>()
const emit = defineEmits<{ edit: []; delete: [] }>()
</script>

<template>
  <div class="benefit-card">
    <div class="benefit-card__info">
      <h3 class="benefit-card__name">{{ benefit.benefitName }}</h3>
      <p class="benefit-card__meta">Desde el {{ formatDate(benefit.createdAt) }}</p>
    </div>
    <div class="benefit-card__amount">{{ formatCurrency(benefit.amount) }}</div>
    <div class="benefit-card__actions">
      <button type="button" class="btn btn-ghost btn-sm" @click="emit('edit')">Editar</button>
      <button type="button" class="btn btn-ghost btn-sm benefit-card__delete" @click="emit('delete')">
        Eliminar
      </button>
    </div>
  </div>
</template>

<style scoped>
.benefit-card {
  display: flex;
  align-items: center;
  gap: var(--space-4);
  padding: var(--space-4) var(--space-5);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  background: var(--color-surface);
}

.benefit-card__info {
  flex: 1;
  min-width: 0;
}

.benefit-card__name {
  font-size: var(--text-base);
  font-weight: 700;
  margin-bottom: 0.15rem;
}

.benefit-card__meta {
  font-size: var(--text-xs);
  color: var(--color-ink-500);
}

.benefit-card__amount {
  font-weight: 700;
  color: var(--color-primary-700);
  font-size: var(--text-lg);
  white-space: nowrap;
}

.benefit-card__actions {
  display: flex;
  gap: var(--space-1);
  flex-shrink: 0;
}

.benefit-card__delete:hover {
  background: var(--color-danger-100);
  color: var(--color-danger-600);
}

@media (max-width: 560px) {
  .benefit-card {
    flex-wrap: wrap;
  }
  .benefit-card__actions {
    width: 100%;
    justify-content: flex-end;
  }
}
</style>
