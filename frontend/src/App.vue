<script setup lang="ts">
import { RouterLink, RouterView, useRouter } from 'vue-router'
import ToastNotification from './components/ToastNotification.vue'
import { useAuthStore } from './stores/auth'

const authStore = useAuthStore()
const router = useRouter()

function handleLogout() {
  authStore.logout()
  router.push('/login')
}
</script>

<template>
  <header class="app-header">
    <div class="app-header__inner">
      <RouterLink to="/" class="app-brand">
        <span class="app-brand__mark">S</span>
        <span class="app-brand__text">Symplifica</span>
      </RouterLink>
      <span class="app-header__subtitle">Empleados &amp; Beneficios</span>
      <nav v-if="authStore.isAuthenticated" class="app-header__nav">
        <RouterLink to="/usuarios" class="app-header__nav-link">Usuarios</RouterLink>
        <RouterLink to="/perfil" class="app-header__nav-link">Mi perfil</RouterLink>
        <button type="button" class="btn btn-ghost btn-sm app-header__logout" @click="handleLogout">
          Cerrar sesión
        </button>
      </nav>
    </div>
  </header>

  <RouterView v-slot="{ Component }">
    <Transition name="fade" mode="out-in">
      <component :is="Component" />
    </Transition>
  </RouterView>

  <ToastNotification />
</template>

<style scoped>
.app-header {
  border-bottom: 1px solid var(--color-border);
  background: var(--color-surface);
  position: sticky;
  top: 0;
  z-index: 20;
}

.app-header__inner {
  max-width: 1080px;
  margin: 0 auto;
  padding: var(--space-4) var(--space-5);
  display: flex;
  align-items: center;
  gap: var(--space-3);
}

.app-brand {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  color: var(--color-ink-900);
}
.app-brand:hover {
  text-decoration: none;
}

.app-brand__mark {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 2rem;
  height: 2rem;
  border-radius: var(--radius-md);
  background: var(--color-primary-600);
  color: white;
  font-weight: 800;
  font-size: var(--text-lg);
}

.app-brand__text {
  font-weight: 800;
  font-size: var(--text-lg);
  color: var(--color-ink-900);
}

.app-header__subtitle {
  color: var(--color-ink-500);
  font-size: var(--text-sm);
  flex: 1;
}

.app-header__nav {
  display: flex;
  align-items: center;
  gap: var(--space-4);
  flex-shrink: 0;
}

.app-header__nav-link {
  font-size: var(--text-sm);
  font-weight: 600;
  color: var(--color-ink-700);
}
.app-header__nav-link:hover {
  color: var(--color-primary-600);
  text-decoration: none;
}
.app-header__nav-link.router-link-active {
  color: var(--color-primary-600);
}

@media (max-width: 640px) {
  .app-header__subtitle {
    display: none;
  }
}

@media (max-width: 480px) {
  .app-header__nav-link {
    display: none;
  }
}
</style>
