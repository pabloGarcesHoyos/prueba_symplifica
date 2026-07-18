<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import ModalShell from './ModalShell.vue'
import CityAutocomplete from './CityAutocomplete.vue'
import { useEmployeesStore } from '../stores/employees'
import { useToast } from '../composables/useToast'
import type { Employee } from '../types'

// Mirrors ValidationPatterns.PERSON_NAME on the backend: letters (incl. tildes/ñ), spaces, hyphens only.
const NAME_PATTERN = /^[\p{L}][\p{L}\s-]*$/u
const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

const props = defineProps<{
  open: boolean
  /** Present → edit mode; absent/null → create mode. */
  employee?: Employee | null
}>()
const emit = defineEmits<{ close: []; created: [employee: Employee]; updated: [employee: Employee] }>()

const employeesStore = useEmployeesStore()
const toast = useToast()

const isEditMode = computed(() => Boolean(props.employee))
const title = computed(() => (isEditMode.value ? 'Editar empleado' : 'Nuevo empleado'))

const form = reactive({ name: '', city: '', position: '', email: '' })
const cityConfirmed = ref(false)
const fieldErrors = ref<Record<string, string>>({})
const submitting = ref(false)
const formError = ref<string | null>(null)

function resetForm() {
  form.name = props.employee?.name ?? ''
  form.city = props.employee?.city ?? ''
  form.position = props.employee?.position ?? ''
  form.email = props.employee?.email ?? ''
  // Editing a real employee means their current city was already valid when
  // it was saved — don't force the user to re-search it if they're not
  // changing it. Any edit to the field flips this back to false (see
  // CityAutocomplete's `update:confirmed`).
  cityConfirmed.value = isEditMode.value
  fieldErrors.value = {}
  formError.value = null
}

watch(
  () => props.open,
  (isOpen) => {
    if (isOpen) resetForm()
  },
)

function validateName(): string | undefined {
  const value = form.name.trim()
  if (!value) return 'El nombre es obligatorio.'
  if (value.length > 255) return 'Máximo 255 caracteres.'
  if (!NAME_PATTERN.test(value)) return 'Solo letras, espacios y guiones — sin números ni símbolos.'
  return undefined
}

function validateEmail(): string | undefined {
  const value = form.email.trim()
  if (!value) return 'El email es obligatorio.'
  if (!EMAIL_PATTERN.test(value)) return 'El email no tiene un formato válido.'
  return undefined
}

function validatePosition(): string | undefined {
  const value = form.position.trim()
  if (value.length > 255) return 'Máximo 255 caracteres.'
  return undefined
}

function validateCity(): string | undefined {
  if (!form.city.trim()) return 'La ciudad es obligatoria.'
  if (!cityConfirmed.value) return 'Selecciona una ciudad de la lista.'
  return undefined
}

/** Live feedback as the user leaves a field — not just a wall of errors on submit. */
function onFieldBlur(field: 'name' | 'email' | 'position') {
  const validators = { name: validateName, email: validateEmail, position: validatePosition }
  const message = validators[field]()
  const next = { ...fieldErrors.value }
  if (message) next[field] = message
  else delete next[field]
  fieldErrors.value = next
}

function validate(): boolean {
  const errors: Record<string, string> = {}
  const nameError = validateName()
  const cityError = validateCity()
  const emailError = validateEmail()
  const positionError = validatePosition()
  if (nameError) errors.name = nameError
  if (cityError) errors.city = cityError
  if (emailError) errors.email = emailError
  if (positionError) errors.position = positionError

  fieldErrors.value = errors
  return Object.keys(errors).length === 0
}

async function handleSubmit() {
  formError.value = null
  if (!validate()) return

  submitting.value = true
  try {
    const payload = {
      name: form.name.trim(),
      city: form.city.trim(),
      position: form.position.trim() || null,
      email: form.email.trim(),
    }

    if (isEditMode.value) {
      const updated = await employeesStore.updateEmployee(props.employee!.id, payload)
      toast.success(`${updated.name} fue actualizado correctamente.`)
      emit('updated', updated)
    } else {
      const created = await employeesStore.createEmployee(payload)
      toast.success(`${created.name} fue agregado correctamente.`)
      emit('created', created)
    }
    emit('close')
  } catch (err) {
    const appError = err as { message: string; fieldErrors?: Record<string, string> }
    if (appError.fieldErrors) {
      fieldErrors.value = appError.fieldErrors
    } else {
      formError.value = appError.message
    }
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <ModalShell :open="open" :title="title" @close="emit('close')">
    <!-- novalidate: this form has its own JS-driven validation with custom-styled
         field errors (see validate()). Without it, the browser's native HTML5
         constraint validation on the type="email" input intercepts submission
         silently — @submit.prevent never fires, so handleSubmit() (and our
         own error UI) never runs, and the user sees a native tooltip instead
         of the app's own validation styling. -->
    <form novalidate @submit.prevent="handleSubmit">
      <p v-if="formError" class="form-banner form-banner--error">{{ formError }}</p>

      <div class="field" :class="{ 'has-error': fieldErrors.name }">
        <label for="employee-name">Nombre completo</label>
        <input
          id="employee-name"
          v-model="form.name"
          type="text"
          placeholder="Ana Gómez"
          autocomplete="off"
          @blur="onFieldBlur('name')"
        />
        <span v-if="fieldErrors.name" class="field-error">{{ fieldErrors.name }}</span>
      </div>

      <div class="field" :class="{ 'has-error': fieldErrors.city }">
        <label for="employee-city">Ciudad</label>
        <CityAutocomplete
          id="employee-city"
          v-model="form.city"
          :initial-confirmed="isEditMode"
          @update:confirmed="cityConfirmed = $event"
        />
        <span v-if="fieldErrors.city" class="field-error">{{ fieldErrors.city }}</span>
        <span v-else class="field-hint">Escribe al menos 3 letras y selecciona una ciudad de la lista.</span>
      </div>

      <div class="field" :class="{ 'has-error': fieldErrors.position }">
        <label for="employee-position">Cargo (opcional)</label>
        <input
          id="employee-position"
          v-model="form.position"
          type="text"
          placeholder="Backend Engineer"
          @blur="onFieldBlur('position')"
        />
        <span v-if="fieldErrors.position" class="field-error">{{ fieldErrors.position }}</span>
      </div>

      <div class="field" :class="{ 'has-error': fieldErrors.email }">
        <label for="employee-email">Email</label>
        <input
          id="employee-email"
          v-model="form.email"
          type="email"
          placeholder="ana@symplifica.com"
          @blur="onFieldBlur('email')"
        />
        <span v-if="fieldErrors.email" class="field-error">{{ fieldErrors.email }}</span>
      </div>

      <div class="form-actions">
        <button type="button" class="btn btn-secondary" :disabled="submitting" @click="emit('close')">
          Cancelar
        </button>
        <button type="submit" class="btn btn-primary" :disabled="submitting">
          {{ submitting ? 'Guardando…' : 'Guardar empleado' }}
        </button>
      </div>
    </form>
  </ModalShell>
</template>

<style scoped>
.form-actions {
  display: flex;
  justify-content: flex-end;
  gap: var(--space-3);
  margin-top: var(--space-5);
}

.form-banner {
  padding: var(--space-3) var(--space-4);
  border-radius: var(--radius-sm);
  font-size: var(--text-sm);
  margin-bottom: var(--space-4);
}

.form-banner--error {
  background: var(--color-danger-100);
  color: var(--color-danger-600);
}
</style>
