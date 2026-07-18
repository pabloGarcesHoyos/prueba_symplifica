<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const authStore = useAuthStore()

const form = reactive({ username: '', password: '' })
const fieldErrors = ref<Record<string, string>>({})
const formError = ref<string | null>(null)
const submitting = ref(false)

function validate(): boolean {
  const errors: Record<string, string> = {}
  if (!form.username.trim()) errors.username = 'El usuario es obligatorio.'
  if (!form.password.trim()) errors.password = 'La contraseña es obligatoria.'
  fieldErrors.value = errors
  return Object.keys(errors).length === 0
}

async function handleSubmit() {
  formError.value = null
  if (!validate()) return

  submitting.value = true
  try {
    await authStore.login({ username: form.username.trim(), password: form.password })
    router.push('/')
  } catch (err) {
    formError.value = (err as { message: string }).message
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <main class="login-page">
    <form class="login-card card" @submit.prevent="handleSubmit">
      <div class="login-brand">
        <span class="login-brand__mark">S</span>
        <h1>Symplifica</h1>
      </div>
      <p class="login-subtitle">Inicia sesión para gestionar empleados y beneficios.</p>

      <p v-if="formError" class="form-banner form-banner--error">{{ formError }}</p>

      <div class="field" :class="{ 'has-error': fieldErrors.username }">
        <label for="login-username">Usuario</label>
        <input
          id="login-username"
          v-model="form.username"
          type="text"
          autocomplete="username"
          placeholder="admin"
        />
        <span v-if="fieldErrors.username" class="field-error">{{ fieldErrors.username }}</span>
      </div>

      <div class="field" :class="{ 'has-error': fieldErrors.password }">
        <label for="login-password">Contraseña</label>
        <input
          id="login-password"
          v-model="form.password"
          type="password"
          autocomplete="current-password"
          placeholder="••••••••"
        />
        <span v-if="fieldErrors.password" class="field-error">{{ fieldErrors.password }}</span>
      </div>

      <button type="submit" class="btn btn-primary login-submit" :disabled="submitting">
        {{ submitting ? 'Ingresando…' : 'Ingresar' }}
      </button>
    </form>
  </main>
</template>

<style scoped>
.login-page {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: var(--space-5);
}

.login-card {
  width: 100%;
  max-width: 24rem;
  padding: var(--space-6);
}

.login-brand {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  margin-bottom: var(--space-2);
}

.login-brand__mark {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 2.5rem;
  height: 2.5rem;
  border-radius: var(--radius-md);
  background: var(--color-primary-600);
  color: white;
  font-weight: 800;
  font-size: var(--text-xl);
  flex-shrink: 0;
}

.login-subtitle {
  color: var(--color-ink-500);
  margin-bottom: var(--space-6);
}

.login-submit {
  width: 100%;
  margin-top: var(--space-2);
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
