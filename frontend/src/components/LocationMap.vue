<script setup lang="ts">
import { computed } from 'vue'
import type { Coordinates } from '../types'

const props = defineProps<{ coordinates: Coordinates | null }>()

const embedUrl = computed(() => {
  if (!props.coordinates) return null
  const { latitude, longitude } = props.coordinates
  const delta = 0.05
  const bbox = [longitude - delta, latitude - delta, longitude + delta, latitude + delta].join(',')
  return `https://www.openstreetmap.org/export/embed.html?bbox=${bbox}&marker=${latitude},${longitude}`
})
</script>

<template>
  <div class="location-map">
    <iframe
      v-if="coordinates && embedUrl"
      class="location-map__frame"
      :src="embedUrl"
      title="Mapa de ubicación del empleado"
      loading="lazy"
    />
    <div v-else class="location-map__unavailable">
      <span class="location-map__icon" aria-hidden="true">🧭</span>
      <p class="location-map__title">No pudimos ubicar esta ciudad en el mapa</p>
      <p class="location-map__hint">
        El proveedor de geolocalización no devolvió coordenadas para esta ciudad. Los demás datos del
        empleado siguen disponibles con normalidad.
      </p>
    </div>
  </div>
</template>

<style scoped>
.location-map {
  border-radius: var(--radius-lg);
  overflow: hidden;
  border: 1px solid var(--color-border);
  background: var(--color-surface);
}

.location-map__frame {
  width: 100%;
  height: 260px;
  border: none;
  display: block;
}

.location-map__unavailable {
  padding: var(--space-6) var(--space-5);
  text-align: center;
  color: var(--color-ink-500);
}

.location-map__icon {
  font-size: 2rem;
  display: block;
  margin-bottom: var(--space-3);
}

.location-map__title {
  color: var(--color-ink-700);
  font-weight: 600;
  margin-bottom: var(--space-2);
}

.location-map__hint {
  font-size: var(--text-sm);
  max-width: 40ch;
  margin: 0 auto;
}
</style>
