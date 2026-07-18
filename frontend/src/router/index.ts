import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/login',
      name: 'login',
      component: () => import('../views/LoginView.vue'),
      meta: { public: true },
    },
    {
      path: '/',
      name: 'employee-list',
      component: () => import('../views/EmployeeListView.vue'),
    },
    {
      path: '/empleados/:id',
      name: 'employee-detail',
      component: () => import('../views/EmployeeDetailView.vue'),
      props: (route) => ({ id: Number(route.params.id) }),
    },
    {
      path: '/perfil',
      name: 'profile',
      component: () => import('../views/ProfileView.vue'),
    },
    {
      path: '/usuarios',
      name: 'user-management',
      component: () => import('../views/UserManagementView.vue'),
    },
  ],
})

// Global guard: every route except /login requires a token in the auth
// store. Runs on every navigation (not just the first), so it also catches
// e.g. clicking "back" into a protected route after logging out.
router.beforeEach((to) => {
  const authStore = useAuthStore()

  if (!to.meta.public && !authStore.isAuthenticated) {
    return { name: 'login' }
  }
  if (to.name === 'login' && authStore.isAuthenticated) {
    return { name: 'employee-list' }
  }
  return true
})

export default router
