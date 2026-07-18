<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useUsersStore } from '../stores/users'
import { useAuthStore } from '../stores/auth'
import { useToast } from '../composables/useToast'
import ConfirmDialog from '../components/ConfirmDialog.vue'
import EmptyState from '../components/EmptyState.vue'
import { formatDate } from '../utils/format'
import type { UserProfile } from '../types'

const USERNAME_PATTERN = /^[a-zA-Z0-9._-]{3,50}$/

const usersStore = useUsersStore()
const authStore = useAuthStore()
const toast = useToast()

const form = reactive({ username: '', password: '' })
const submitting = ref(false)
const formError = ref<string | null>(null)
const fieldErrors = ref<Record<string, string>>({})
const pendingDelete = ref<UserProfile | null>(null)
const deleting = ref(false)

const passwordChecks = computed(() => ({
  length: form.password.length >= 8,
  hasLetter: /[A-Za-z]/.test(form.password),
  hasDigit: /\d/.test(form.password),
}))
const isPasswordComplexEnough = computed(() => Object.values(passwordChecks.value).every(Boolean))

function isCurrentUser(user: UserProfile): boolean {
  return user.username === authStore.profile?.username
}

onMounted(() => {
  if (!authStore.profile) authStore.fetchProfile().catch(() => undefined)
  usersStore.fetchUsers()
})

function resetForm() {
  form.username = ''
  form.password = ''
  fieldErrors.value = {}
  formError.value = null
}

function validate(): boolean {
  const errors: Record<string, string> = {}
  const username = form.username.trim()
  if (!username) errors.username = 'El usuario es obligatorio.'
  else if (!USERNAME_PATTERN.test(username)) {
    errors.username = '3-50 caracteres: letras, números, puntos, guiones y guiones bajos, sin espacios.'
  }
  if (!isPasswordComplexEnough.value) errors.password = 'La contraseña no cumple los requisitos mínimos.'

  fieldErrors.value = errors
  return Object.keys(errors).length === 0
}

async function handleSubmit() {
  formError.value = null
  if (!validate()) return

  submitting.value = true
  try {
    const created = await usersStore.createUser({ username: form.username.trim(), password: form.password, role: 'ADMIN' })
    toast.success(`Usuario ${created.username} creado correctamente.`)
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

function requestDelete(user: UserProfile) {
  pendingDelete.value = user
}

async function confirmDelete() {
  if (!pendingDelete.value) return
  deleting.value = true
  try {
    await usersStore.deleteUser(pendingDelete.value.id)
    toast.success('Usuario eliminado.')
    pendingDelete.value = null
  } catch (err) {
    // Surfaces the backend's exact safeguard message (self-deletion / last
    // remaining user) instead of a generic one — the whole point of those
    // 409s is to explain precisely why the action was rejected.
    toast.error((err as { message: string }).message)
  } finally {
    deleting.value = false
  }
}
</script>

<template>
  <main class="page">
    <h1>Usuarios</h1>
    <p class="page-subtitle">Gestiona quién puede acceder al sistema.</p>

    <section class="card create-user-form">
      <h2>Nuevo usuario</h2>
      <form novalidate @submit.prevent="handleSubmit">
        <p v-if="formError" class="form-banner form-banner--error">{{ formError }}</p>

        <div class="field" :class="{ 'has-error': fieldErrors.username }">
          <label for="new-username">Usuario</label>
          <input id="new-username" v-model="form.username" type="text" autocomplete="off" placeholder="jperez" />
          <span v-if="fieldErrors.username" class="field-error">{{ fieldErrors.username }}</span>
          <span v-else class="field-hint">3-50 caracteres, sin espacios.</span>
        </div>

        <div class="field" :class="{ 'has-error': fieldErrors.password }">
          <label for="new-user-password">Contraseña</label>
          <input id="new-user-password" v-model="form.password" type="password" autocomplete="new-password" />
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
          <span v-if="fieldErrors.password" class="field-error">{{ fieldErrors.password }}</span>
        </div>

        <button type="submit" class="btn btn-primary" :disabled="submitting">
          {{ submitting ? 'Creando…' : 'Crear usuario' }}
        </button>
      </form>
    </section>

    <section class="user-list-section">
      <h2>Usuarios existentes</h2>

      <div v-if="usersStore.loading" class="page-banner">Cargando…</div>

      <p v-else-if="usersStore.error" class="page-banner page-banner--error">
        {{ usersStore.error.message }}
      </p>

      <EmptyState
        v-else-if="usersStore.users.length === 0"
        icon="👤"
        title="No hay usuarios"
        description="Crea el primer usuario con el formulario de arriba."
      />

      <ul v-else class="user-list">
        <li v-for="user in usersStore.users" :key="user.id" class="user-row">
          <div class="user-row__info">
            <span class="user-row__username">{{ user.username }}</span>
            <span class="badge badge-neutral">{{ user.role }}</span>
            <span class="user-row__date">Creado el {{ formatDate(user.createdAt) }}</span>
          </div>
          <button
            type="button"
            class="btn btn-ghost btn-sm user-row__delete"
            :disabled="isCurrentUser(user)"
            :title="isCurrentUser(user) ? 'No puedes eliminar tu propio usuario.' : undefined"
            @click="requestDelete(user)"
          >
            Eliminar
          </button>
        </li>
      </ul>
    </section>

    <ConfirmDialog
      :open="pendingDelete !== null"
      title="Eliminar usuario"
      :message="`¿Seguro que quieres eliminar al usuario “${pendingDelete?.username}”? Esta acción no se puede deshacer.`"
      confirm-label="Eliminar"
      danger
      :busy="deleting"
      @cancel="pendingDelete = null"
      @confirm="confirmDelete"
    />
  </main>
</template>

<style scoped>
.page-subtitle {
  color: var(--color-ink-500);
  margin-bottom: var(--space-5);
}

.create-user-form {
  padding: var(--space-6);
  max-width: 28rem;
  margin-bottom: var(--space-7);
}

.create-user-form h2 {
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

.user-list-section h2 {
  margin-bottom: var(--space-4);
}

.user-list {
  list-style: none;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
}

.user-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  padding: var(--space-4) var(--space-5);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  background: var(--color-surface);
  flex-wrap: wrap;
}

.user-row__info {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
}

.user-row__username {
  font-weight: 700;
  color: var(--color-ink-900);
}

.user-row__date {
  font-size: var(--text-xs);
  color: var(--color-ink-500);
}

.user-row__delete:hover {
  background: var(--color-danger-100);
  color: var(--color-danger-600);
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
