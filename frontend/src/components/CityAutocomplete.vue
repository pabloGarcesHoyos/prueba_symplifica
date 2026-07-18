<script setup lang="ts">
import { onBeforeUnmount, ref, watch } from 'vue'
import { suggestCities } from '../services/api'
import type { CitySuggestion } from '../types'

const DEBOUNCE_MS = 400
// 3 is the backend's own minimum (see GeolocationController), but verified
// against the real Nominatim API: it does WORD-based matching, not prefix
// matching — "Medell" returns nothing while "Medellin" (the complete word)
// does. There's no shorter query length that would reliably return results
// sooner, so 3 stays as the floor (matches the backend) rather than being
// raised further, but the empty-state message below sets the right
// expectation instead of implying the city doesn't exist.
const MIN_QUERY_LENGTH = 3

const props = withDefaults(
  defineProps<{
    modelValue: string
    /** Set true when pre-loading an already-valid city (edit mode) — skips forcing a re-search. */
    initialConfirmed?: boolean
    id?: string
    placeholder?: string
  }>(),
  { initialConfirmed: false, placeholder: 'Bogotá' },
)

const emit = defineEmits<{ 'update:modelValue': [value: string]; 'update:confirmed': [value: boolean] }>()

const query = ref(props.modelValue)
const suggestions = ref<CitySuggestion[]>([])
const isOpen = ref(false)
const isLoading = ref(false)
const highlightedIndex = ref(-1)
let debounceTimer: ReturnType<typeof setTimeout> | undefined

watch(
  () => props.modelValue,
  (value) => {
    if (value !== query.value) query.value = value
  },
)

function scheduleSearch() {
  // Mirrors a plain v-model input: the parent's value tracks what's typed,
  // not just confirmed selections. Without this, typing a city and never
  // picking a suggestion leaves the parent's field at its old (often empty)
  // value, so validation reports "city is required" instead of the more
  // accurate "pick a city from the list" for text that's actually there.
  emit('update:modelValue', query.value)
  emit('update:confirmed', false)
  isOpen.value = true
  highlightedIndex.value = -1
  if (debounceTimer) clearTimeout(debounceTimer)

  const trimmed = query.value.trim()
  if (trimmed.length < MIN_QUERY_LENGTH) {
    suggestions.value = []
    isLoading.value = false
    return
  }

  isLoading.value = true
  debounceTimer = setTimeout(async () => {
    try {
      suggestions.value = await suggestCities(trimmed)
    } catch {
      // suggestCities() already normalizes backend/network failures into an
      // empty list server-side, but guard here too in case the request
      // itself is rejected client-side (e.g. session expired mid-typing).
      suggestions.value = []
    } finally {
      isLoading.value = false
    }
  }, DEBOUNCE_MS)
}

function selectSuggestion(suggestion: CitySuggestion) {
  query.value = suggestion.city
  isOpen.value = false
  suggestions.value = []
  emit('update:modelValue', suggestion.city)
  emit('update:confirmed', true)
}

function onKeydown(event: KeyboardEvent) {
  if (!isOpen.value || suggestions.value.length === 0) return
  if (event.key === 'ArrowDown') {
    event.preventDefault()
    highlightedIndex.value = Math.min(highlightedIndex.value + 1, suggestions.value.length - 1)
  } else if (event.key === 'ArrowUp') {
    event.preventDefault()
    highlightedIndex.value = Math.max(highlightedIndex.value - 1, 0)
  } else if (event.key === 'Enter' && highlightedIndex.value >= 0) {
    event.preventDefault()
    selectSuggestion(suggestions.value[highlightedIndex.value]!)
  } else if (event.key === 'Escape') {
    isOpen.value = false
  }
}

onBeforeUnmount(() => {
  if (debounceTimer) clearTimeout(debounceTimer)
})
</script>

<template>
  <div class="city-autocomplete">
    <div class="city-autocomplete__input-wrap">
      <input
        :id="id"
        v-model="query"
        type="text"
        autocomplete="off"
        role="combobox"
        aria-autocomplete="list"
        :aria-expanded="isOpen"
        :placeholder="placeholder"
        @input="scheduleSearch"
        @keydown="onKeydown"
        @focus="isOpen = suggestions.length > 0"
        @blur="isOpen = false"
      />
      <span v-if="isLoading" class="city-autocomplete__spinner" aria-hidden="true"></span>
    </div>

    <ul v-if="isOpen && suggestions.length > 0" class="city-autocomplete__dropdown" role="listbox">
      <li
        v-for="(suggestion, index) in suggestions"
        :key="suggestion.city + suggestion.displayName"
        role="option"
        :aria-selected="index === highlightedIndex"
        class="city-autocomplete__option"
        :class="{ 'is-highlighted': index === highlightedIndex }"
        @mousedown.prevent="selectSuggestion(suggestion)"
      >
        <span class="city-autocomplete__city">{{ suggestion.city }}</span>
        <span class="city-autocomplete__context">{{ suggestion.displayName }}</span>
      </li>
    </ul>

    <p
      v-else-if="isOpen && !isLoading && query.trim().length >= MIN_QUERY_LENGTH"
      class="city-autocomplete__empty"
    >
      No encontramos ciudades para "{{ query.trim() }}". Escribe el nombre completo — Nominatim busca por
      palabra, no por las primeras letras.
    </p>
  </div>
</template>

<style scoped>
.city-autocomplete {
  position: relative;
}

.city-autocomplete__input-wrap {
  position: relative;
}

.city-autocomplete__spinner {
  position: absolute;
  right: 0.75rem;
  top: 50%;
  transform: translateY(-50%);
  width: 1rem;
  height: 1rem;
  border: 2px solid var(--color-border);
  border-top-color: var(--color-primary-600);
  border-radius: 50%;
  animation: city-autocomplete-spin 0.6s linear infinite;
}

@keyframes city-autocomplete-spin {
  to {
    transform: translateY(-50%) rotate(360deg);
  }
}

.city-autocomplete__dropdown {
  position: absolute;
  z-index: 30;
  top: calc(100% + 4px);
  left: 0;
  right: 0;
  margin: 0;
  padding: var(--space-1);
  list-style: none;
  background: var(--color-surface);
  border: 1.5px solid var(--color-border);
  border-radius: var(--radius-sm);
  box-shadow: var(--shadow-md);
  max-height: 14rem;
  overflow-y: auto;
}

.city-autocomplete__option {
  padding: var(--space-2) var(--space-3);
  border-radius: var(--radius-sm);
  cursor: pointer;
  display: flex;
  flex-direction: column;
  gap: 0.1rem;
}

.city-autocomplete__option:hover,
.city-autocomplete__option.is-highlighted {
  background: var(--color-primary-50);
}

.city-autocomplete__city {
  font-weight: 600;
  color: var(--color-ink-900);
  font-size: var(--text-sm);
}

.city-autocomplete__context {
  font-size: var(--text-xs);
  color: var(--color-ink-500);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.city-autocomplete__empty {
  position: absolute;
  z-index: 30;
  top: calc(100% + 4px);
  left: 0;
  right: 0;
  margin: 0;
  padding: var(--space-3);
  background: var(--color-surface);
  border: 1.5px solid var(--color-border);
  border-radius: var(--radius-sm);
  box-shadow: var(--shadow-md);
  font-size: var(--text-sm);
  color: var(--color-ink-500);
}
</style>
