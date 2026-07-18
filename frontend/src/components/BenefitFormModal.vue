<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import ModalShell from './ModalShell.vue'
import { useBenefitsStore } from '../stores/benefits'
import { useToast } from '../composables/useToast'
import { useCurrencyInput } from '../composables/useCurrencyInput'
import type { Benefit } from '../types'

// Mirrors ValidationPatterns.NAME_WITH_NUMBERS on the backend: letters, digits, spaces, hyphens.
const BENEFIT_NAME_PATTERN = /^[\p{L}0-9][\p{L}0-9\s-]*$/u

const props = defineProps<{
  open: boolean
  employeeId: number
  /** Present → edit mode; absent/null → create mode. */
  benefit?: Benefit | null
}>()
const emit = defineEmits<{ close: []; saved: [benefit: Benefit] }>()

const benefitsStore = useBenefitsStore()
const toast = useToast()
const amountInput = useCurrencyInput()

const isEditMode = computed(() => Boolean(props.benefit))
const title = computed(() => (isEditMode.value ? 'Editar beneficio' : 'Nuevo beneficio'))

const form = reactive({ benefitName: '' })
const fieldErrors = ref<Record<string, string>>({})
const submitting = ref(false)
const formError = ref<string | null>(null)

function resetForm() {
  form.benefitName = props.benefit?.benefitName ?? ''
  amountInput.setValue(props.benefit?.amount ?? null)
  fieldErrors.value = {}
  formError.value = null
}

watch(
  () => props.open,
  (isOpen) => {
    if (isOpen) resetForm()
  },
)

function validateBenefitName(): string | undefined {
  const value = form.benefitName.trim()
  if (!value) return 'El nombre del beneficio es obligatorio.'
  if (value.length > 255) return 'Máximo 255 caracteres.'
  if (!BENEFIT_NAME_PATTERN.test(value)) return 'Solo letras, números, espacios y guiones.'
  return undefined
}

function validateAmount(): string | undefined {
  const value = amountInput.numericValue.value
  if (value === null) return 'Ingresa un monto válido.'
  if (value <= 0) return 'El monto debe ser mayor a cero.'
  return undefined
}

function onFieldBlur() {
  const message = validateBenefitName()
  const next = { ...fieldErrors.value }
  if (message) next.benefitName = message
  else delete next.benefitName
  fieldErrors.value = next
}

function validate(): boolean {
  const errors: Record<string, string> = {}
  const nameError = validateBenefitName()
  const amountError = validateAmount()
  if (nameError) errors.benefitName = nameError
  if (amountError) errors.amount = amountError

  fieldErrors.value = errors
  return Object.keys(errors).length === 0
}

async function handleSubmit() {
  formError.value = null
  if (!validate()) return

  submitting.value = true
  try {
    // employeeId always comes from the employee whose detail page this modal
    // was opened from — never a form field the user can edit — so the
    // backend's 409 (employeeId mismatch on PUT) cannot be triggered from
    // this UI in normal use.
    const payload = {
      employeeId: props.employeeId,
      benefitName: form.benefitName.trim(),
      amount: amountInput.numericValue.value as number,
    }

    const saved = isEditMode.value
      ? await benefitsStore.updateBenefit(props.benefit!.id, payload)
      : await benefitsStore.createBenefit(payload)

    toast.success(isEditMode.value ? 'Beneficio actualizado.' : 'Beneficio agregado.')
    emit('saved', saved)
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
    <!-- novalidate: same reasoning as EmployeeFormModal — native constraint
         validation would otherwise silently intercept submission before our
         own validate()/error UI ever runs. -->
    <form novalidate @submit.prevent="handleSubmit">
      <p v-if="formError" class="form-banner form-banner--error">{{ formError }}</p>

      <div class="field" :class="{ 'has-error': fieldErrors.benefitName }">
        <label for="benefit-name">Nombre del beneficio</label>
        <input
          id="benefit-name"
          v-model="form.benefitName"
          type="text"
          placeholder="Seguro de vida"
          autocomplete="off"
          @blur="onFieldBlur"
        />
        <span v-if="fieldErrors.benefitName" class="field-error">{{ fieldErrors.benefitName }}</span>
      </div>

      <div class="field" :class="{ 'has-error': fieldErrors.amount }">
        <label for="benefit-amount">Monto (COP)</label>
        <input
          id="benefit-amount"
          :value="amountInput.displayValue.value"
          type="text"
          inputmode="numeric"
          placeholder="150.000"
          @input="amountInput.onInput"
        />
        <span v-if="fieldErrors.amount" class="field-error">{{ fieldErrors.amount }}</span>
      </div>

      <div class="form-actions">
        <button type="button" class="btn btn-secondary" :disabled="submitting" @click="emit('close')">
          Cancelar
        </button>
        <button type="submit" class="btn btn-primary" :disabled="submitting">
          {{ submitting ? 'Guardando…' : 'Guardar beneficio' }}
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
