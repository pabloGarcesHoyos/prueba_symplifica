<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useEmployeesStore } from '../stores/employees'
import EmployeeCard from '../components/EmployeeCard.vue'
import EmployeeFormModal from '../components/EmployeeFormModal.vue'
import SkeletonCard from '../components/SkeletonCard.vue'
import EmptyState from '../components/EmptyState.vue'

const employeesStore = useEmployeesStore()
const searchQuery = ref('')
const isFormOpen = ref(false)

const filteredEmployees = computed(() => {
  const query = searchQuery.value.trim().toLowerCase()
  if (!query) return employeesStore.employees
  return employeesStore.employees.filter(
    (employee) => employee.name.toLowerCase().includes(query) || employee.city.toLowerCase().includes(query),
  )
})

onMounted(() => {
  employeesStore.fetchEmployees()
})
</script>

<template>
  <main class="page">
    <div class="list-header">
      <div>
        <h1>Empleados</h1>
        <p class="list-header__subtitle">Consulta el equipo y sus beneficios asignados.</p>
      </div>
      <button type="button" class="btn btn-primary" @click="isFormOpen = true">+ Nuevo empleado</button>
    </div>

    <div v-if="employeesStore.employees.length > 0 || employeesStore.loading" class="search-bar">
      <input
        v-model="searchQuery"
        type="search"
        placeholder="Buscar por nombre o ciudad…"
        aria-label="Buscar empleados"
      />
    </div>

    <p v-if="employeesStore.error" class="page-banner page-banner--error">
      {{ employeesStore.error.message }}
      <button type="button" class="btn btn-sm btn-secondary" @click="employeesStore.fetchEmployees()">
        Reintentar
      </button>
    </p>

    <div v-if="employeesStore.loading" class="employee-grid">
      <SkeletonCard v-for="n in 6" :key="n" />
    </div>

    <template v-else-if="!employeesStore.error">
      <div v-if="filteredEmployees.length > 0" class="employee-grid">
        <EmployeeCard v-for="employee in filteredEmployees" :key="employee.id" :employee="employee" />
      </div>

      <EmptyState
        v-else-if="employeesStore.loaded && employeesStore.employees.length === 0"
        icon="🧑‍💼"
        title="Todavía no hay empleados"
        description="Crea el primer registro para empezar a asignarle beneficios."
      >
        <button type="button" class="btn btn-primary" @click="isFormOpen = true">+ Nuevo empleado</button>
      </EmptyState>

      <EmptyState
        v-else
        icon="🔍"
        title="Sin resultados"
        :description="`No encontramos empleados que coincidan con “${searchQuery}”.`"
      />
    </template>

    <EmployeeFormModal :open="isFormOpen" @close="isFormOpen = false" />
  </main>
</template>

<style scoped>
.list-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-4);
  margin-bottom: var(--space-5);
  flex-wrap: wrap;
}

.list-header__subtitle {
  color: var(--color-ink-500);
  margin-top: var(--space-1);
}

.search-bar {
  margin-bottom: var(--space-5);
}

.search-bar input {
  width: 100%;
  max-width: 24rem;
  font-family: inherit;
  font-size: var(--text-base);
  padding: 0.625rem 0.9rem;
  border: 1.5px solid var(--color-border);
  border-radius: var(--radius-md);
  background: var(--color-surface);
}

.search-bar input:focus {
  outline: none;
  border-color: var(--color-primary-500);
  box-shadow: 0 0 0 3px var(--color-primary-100);
}

.employee-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: var(--space-4);
}

.page-banner {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-4);
  border-radius: var(--radius-md);
  margin-bottom: var(--space-5);
  font-size: var(--text-sm);
}

.page-banner--error {
  background: var(--color-danger-100);
  color: var(--color-danger-600);
}
</style>
