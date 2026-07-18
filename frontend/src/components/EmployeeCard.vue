<script setup lang="ts">
import { computed } from 'vue'
import type { Employee } from '../types'
import { getAvatarColor, getInitials } from '../utils/avatar'

const props = defineProps<{ employee: Employee }>()

const initials = computed(() => getInitials(props.employee.name))
const avatarColor = computed(() => getAvatarColor(props.employee.name))
</script>

<template>
  <RouterLink :to="`/empleados/${employee.id}`" class="employee-card">
    <div class="employee-card__avatar" :style="{ background: avatarColor }">
      {{ initials }}
    </div>
    <div class="employee-card__body">
      <h3 class="employee-card__name" :title="employee.name">{{ employee.name }}</h3>
      <p class="employee-card__position" :title="employee.position || undefined">
        {{ employee.position || 'Sin cargo asignado' }}
      </p>
      <p class="employee-card__city" :title="employee.city">
        <span aria-hidden="true">📍</span>
        <span class="employee-card__city-text">{{ employee.city }}</span>
      </p>
    </div>
  </RouterLink>
</template>

<style scoped>
.employee-card {
  display: flex;
  align-items: center;
  gap: var(--space-4);
  padding: var(--space-5);
  border-radius: var(--radius-lg);
  border: 1px solid var(--color-border);
  background: var(--color-surface);
  box-shadow: var(--shadow-sm);
  color: inherit;
  transition:
    transform 0.15s ease,
    box-shadow 0.15s ease,
    border-color 0.15s ease;
}

.employee-card:hover {
  text-decoration: none;
  transform: translateY(-2px);
  box-shadow: var(--shadow-md);
  border-color: var(--color-primary-500);
}

.employee-card__avatar {
  flex-shrink: 0;
  width: 3rem;
  height: 3rem;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  font-weight: 700;
  font-size: var(--text-base);
}

.employee-card__body {
  min-width: 0;
}

.employee-card__name {
  font-size: var(--text-lg);
  margin-bottom: 0.15rem;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.employee-card__position {
  color: var(--color-ink-500);
  font-size: var(--text-sm);
  margin-bottom: var(--space-2);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.employee-card__city {
  display: flex;
  align-items: center;
  gap: 0.3rem;
  font-size: var(--text-sm);
  color: var(--color-primary-700);
  font-weight: 600;
  min-width: 0;
}

.employee-card__city-text {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  min-width: 0;
}
</style>
