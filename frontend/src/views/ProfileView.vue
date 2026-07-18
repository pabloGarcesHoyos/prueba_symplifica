<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useAuthStore } from '../stores/auth'
import { useToast } from '../composables/useToast'
import { formatDate } from '../utils/format'

const authStore = useAuthStore()
const toast = useToast()

const form = reactive({ currentPassword: '', newPassword: '', confirmNewPassword: '' })
const submitting = ref(false)
const formError = ref<string | null>(null)
const fieldErrors = ref<Record<string, string>>({})

const passwordChecks = computed(() => ({
  length: form.newPassword.length >= 8,
  hasLetter: /[A-Za-z]/.test(form.newPassword),
  hasDigit: /\d/.test(form.newPassword),
}))
const isComplexEnough = computed(() => Object.values(passwordChecks.value).every(Boolean))

onMounted(() => {
  if (!authStore.profile) {
    authStore.fetchProfile().catch(() => {
      /* surfaced via authStore.error in the template */
    })
  }
})

function resetForm() {
  form.currentPassword = ''
  form.newPassword = ''
  form.confirmNewPassword = ''
  fieldErrors.value = {}
  formError.value = null
}

function validate(): boolean {
  const errors: Record<string, string> = {}
  if (!form.currentPassword) errors.currentPassword = 'Ingresa tu contraseña actual.'
  if (!isComplexEnough.value) errors.newPassword = 'La nueva contraseña no cumple los requisitos mínimos.'
  if (form.newPassword !== form.confirmNewPassword) errors.confirmNewPassword = 'Las contraseñas no coinciden.'
  if (form.newPassword && form.newPassword === form.currentPassword) {
    errors.newPassword = 'La nueva contraseña no puede ser igual a la actual.'
  }
  fieldErrors.value = errors
  return Object.keys(errors).length === 0
}

async function handleSubmit() {
  formError.value = null
  if (!validate()) return

  submitting.value = true
  try {
    await authStore.changePassword({ ...form })
    toast.success('Contraseña actualizada correctamente.')
    resetForm()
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
  <main class="page profile-page">
    <h1>Mi perfil</h1>

    <section v-if="authStore.profile" class="card profile-summary">
      <div class="profile-summary__row">
        <span class="profile-summary__label">Usuario</span>
        <span class="profile-summary__value">{{ authStore.profile.username }}</span>
      </div>
      <div class="profile-summary__row">
        <span class="profile-summary__label">Rol</span>
        <span class="badge badge-neutral">{{ authStore.profile.role }}</span>
      </div>
      <div class="profile-summary__row">
        <span class="profile-summary__label">Cuenta creada</span>
        <span class="profile-summary__value">{{ formatDate(authStore.profile.createdAt) }}</span>
      </div>
    </section>

    <p v-else-if="authStore.error" class="page-banner page-banner--error">
      {{ authStore.error.message }}
    </p>

    <section class="card password-form">
      <h2>Cambiar contraseña</h2>
      <form novalidate @submit.prevent="handleSubmit">
        <p v-if="formError" class="form-banner form-banner--error">{{ formError }}</p>

        <div class="field" :class="{ 'has-error': fieldErrors.currentPassword }">
          <label for="current-password">Contraseña actual</label>
          <input
            id="current-password"
            v-model="form.currentPassword"
            type="password"
            autocomplete="current-password"
          />
          <span v-if="fieldErrors.currentPassword" class="field-error">{{ fieldErrors.currentPassword }}</span>
        </div>

        <div class="field" :class="{ 'has-error': fieldErrors.newPassword }">
          <label for="new-password">Nueva contraseña</label>
          <input id="new-password" v-model="form.newPassword" type="password" autocomplete="new-password" />
          <ul class="password-requirements">
            <li :class="{ 'is-met': passwordChecks.length }">
              <span aria-hidden="true">{{ passwordChecks.length ? '✓' : '○' }}</span> Mínimo 8 caracteres
            </li>
            <li :class="{ 'is-met': passwordChecks.hasLetter }">
              <span aria-hidden="true">{{ passwordChecks.hasLetter ? '✓' : '○' }}</span> Al menos una letra
            </li>
            <li :class="{ 'is-met': passwordChecks.hasDigit }">
              <span aria-hidden="true">{{ passwordChecks.hasDigit ? '✓' : '○' }}</span> Al menos un número
            </li>
          </ul>
          <span v-if="fieldErrors.newPassword" class="field-error">{{ fieldErrors.newPassword }}</span>
        </div>

        <div class="field" :class="{ 'has-error': fieldErrors.confirmNewPassword }">
          <label for="confirm-new-password">Confirmar nueva contraseña</label>
          <input
            id="confirm-new-password"
            v-model="form.confirmNewPassword"
            type="password"
            autocomplete="new-password"
          />
          <span v-if="fieldErrors.confirmNewPassword" class="field-error">{{ fieldErrors.confirmNewPassword }}</span>
        </div>

        <button type="submit" class="btn btn-primary" :disabled="submitting">
          {{ submitting ? 'Guardando…' : 'Cambiar contraseña' }}
        </button>
      </form>
    </section>
  </main>
</template>

<style scoped>
.profile-page {
  max-width: 32rem;
}

.profile-summary {
  padding: var(--space-5);
  margin-bottom: var(--space-6);
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
}

.profile-summary__row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.profile-summary__label {
  color: var(--color-ink-500);
  font-size: var(--text-sm);
}

.profile-summary__value {
  font-weight: 600;
  color: var(--color-ink-900);
}

.password-form {
  padding: var(--space-6);
}

.password-form h2 {
  margin-bottom: var(--space-4);
}

.password-requirements {
  list-style: none;
  padding: 0;
  margin: var(--space-2) 0 0;
  display: flex;
  flex-direction: column;
  gap: 0.2rem;
  font-size: var(--text-xs);
  color: var(--color-ink-500);
}

.password-requirements li {
  display: flex;
  align-items: center;
  gap: 0.4rem;
}

.password-requirements li.is-met {
  color: var(--color-success-600);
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

.page-banner {
  padding: var(--space-3) var(--space-4);
  border-radius: var(--radius-md);
  font-size: var(--text-sm);
  margin-bottom: var(--space-5);
}

.page-banner--error {
  background: var(--color-danger-100);
  color: var(--color-danger-600);
}
</style>
