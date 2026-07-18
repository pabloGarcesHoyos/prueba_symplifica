<script setup lang="ts">
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useBenefitsStore } from '../stores/benefits'
import { useEmployeesStore } from '../stores/employees'
import { useToast } from '../composables/useToast'
import { getAvatarColor, getInitials } from '../utils/avatar'
import { formatCurrency } from '../utils/format'
import LocationMap from '../components/LocationMap.vue'
import BenefitCard from '../components/BenefitCard.vue'
import BenefitFormModal from '../components/BenefitFormModal.vue'
import EmployeeFormModal from '../components/EmployeeFormModal.vue'
import ConfirmDialog from '../components/ConfirmDialog.vue'
import EmptyState from '../components/EmptyState.vue'
import SkeletonCard from '../components/SkeletonCard.vue'
import type { Benefit } from '../types'

const props = defineProps<{ id: number }>()

const router = useRouter()
const benefitsStore = useBenefitsStore()
const employeesStore = useEmployeesStore()
const toast = useToast()

const isBenefitFormOpen = ref(false)
const editingBenefit = ref<Benefit | null>(null)
const pendingDelete = ref<Benefit | null>(null)
const deleting = ref(false)

const isEmployeeFormOpen = ref(false)
const isDeleteEmployeeDialogOpen = ref(false)
const deletingEmployee = ref(false)

const initials = computed(() => (benefitsStore.employee ? getInitials(benefitsStore.employee.name) : ''))
const avatarColor = computed(() => (benefitsStore.employee ? getAvatarColor(benefitsStore.employee.name) : ''))

const totalBenefitsAmount = computed(() =>
  benefitsStore.benefits.reduce((sum, benefit) => sum + benefit.amount, 0),
)

const isNotFound = computed(() => benefitsStore.error?.status === 404)

const deleteEmployeeMessage = computed(() => {
  const employee = benefitsStore.employee
  if (!employee) return ''
  const count = benefitsStore.benefits.length
  const benefitsClause =
    count === 0
      ? 'No tiene beneficios asociados.'
      : `Esto también eliminará permanentemente ${count === 1 ? 'su 1 beneficio asociado' : `sus ${count} beneficios asociados`}.`
  return `¿Eliminar a ${employee.name}? ${benefitsClause} Esta acción no se puede deshacer.`
})

function load() {
  benefitsStore.fetchEmployeeBenefits(props.id)
}

watch(() => props.id, load, { immediate: true })

onBeforeUnmount(() => {
  benefitsStore.reset()
})

function openCreateBenefit() {
  editingBenefit.value = null
  isBenefitFormOpen.value = true
}

function openEditBenefit(benefit: Benefit) {
  editingBenefit.value = benefit
  isBenefitFormOpen.value = true
}

function requestDelete(benefit: Benefit) {
  pendingDelete.value = benefit
}

async function confirmDelete() {
  if (!pendingDelete.value) return
  deleting.value = true
  try {
    await benefitsStore.deleteBenefit(pendingDelete.value.id)
    toast.success('Beneficio eliminado.')
    pendingDelete.value = null
  } catch (err) {
    toast.error((err as { message: string }).message)
  } finally {
    deleting.value = false
  }
}

function onEmployeeUpdated() {
  // Refresh so the header/location reflect the (possibly changed) city right away.
  load()
}

async function confirmDeleteEmployee() {
  if (!benefitsStore.employee) return
  deletingEmployee.value = true
  try {
    const name = benefitsStore.employee.name
    await employeesStore.deleteEmployee(benefitsStore.employee.id)
    toast.success(`${name} fue eliminado correctamente.`)
    router.push('/')
  } catch (err) {
    toast.error((err as { message: string }).message)
  } finally {
    deletingEmployee.value = false
    isDeleteEmployeeDialogOpen.value = false
  }
}
</script>

<template>
  <main class="page">
    <RouterLink to="/" class="back-link">← Volver a empleados</RouterLink>

    <div v-if="benefitsStore.loading" class="detail-skeleton">
      <SkeletonCard />
    </div>

    <EmptyState
      v-else-if="isNotFound"
      icon="🕵️"
      title="Este empleado ya no existe"
      description="Puede que haya sido eliminado o que el enlace esté desactualizado."
    >
      <RouterLink to="/" class="btn btn-primary">Volver a la lista</RouterLink>
    </EmptyState>

    <p v-else-if="benefitsStore.error" class="page-banner page-banner--error">
      {{ benefitsStore.error.message }}
      <button type="button" class="btn btn-sm btn-secondary" @click="load">Reintentar</button>
    </p>

    <template v-else-if="benefitsStore.employee">
      <header class="employee-header card">
        <div class="employee-header__avatar" :style="{ background: avatarColor }">{{ initials }}</div>
        <div class="employee-header__info">
          <h1>{{ benefitsStore.employee.name }}</h1>
          <p class="employee-header__position">
            {{ benefitsStore.employee.position || 'Sin cargo asignado' }}
          </p>
          <div class="employee-header__meta">
            <span>📍 {{ benefitsStore.employee.city }}</span>
            <span>✉️ {{ benefitsStore.employee.email }}</span>
          </div>
        </div>
        <div class="employee-header__actions">
          <button type="button" class="btn btn-secondary btn-sm" @click="isEmployeeFormOpen = true">
            Editar
          </button>
          <button
            type="button"
            class="btn btn-ghost btn-sm employee-header__delete"
            @click="isDeleteEmployeeDialogOpen = true"
          >
            Eliminar
          </button>
        </div>
      </header>

      <section class="detail-section">
        <h2>Ubicación</h2>
        <p v-if="benefitsStore.coordinates" class="location-caption">
          {{ benefitsStore.coordinates.displayName }}
        </p>
        <LocationMap :coordinates="benefitsStore.coordinates" />
      </section>

      <section class="detail-section">
        <div class="detail-section__header">
          <div>
            <h2>Beneficios</h2>
            <p v-if="benefitsStore.benefits.length > 0" class="benefits-total">
              Total asignado: <strong>{{ formatCurrency(totalBenefitsAmount) }}</strong>
            </p>
          </div>
          <button type="button" class="btn btn-accent" @click="openCreateBenefit">+ Agregar beneficio</button>
        </div>

        <div v-if="benefitsStore.benefits.length > 0" class="benefit-list">
          <BenefitCard
            v-for="benefit in benefitsStore.benefits"
            :key="benefit.id"
            :benefit="benefit"
            @edit="openEditBenefit(benefit)"
            @delete="requestDelete(benefit)"
          />
        </div>

        <EmptyState
          v-else
          icon="🎁"
          title="Todavía no tiene beneficios"
          description="Agrega el primer beneficio para este empleado."
        >
          <button type="button" class="btn btn-accent" @click="openCreateBenefit">+ Agregar beneficio</button>
        </EmptyState>
      </section>

      <BenefitFormModal
        :open="isBenefitFormOpen"
        :employee-id="props.id"
        :benefit="editingBenefit"
        @close="isBenefitFormOpen = false"
      />

      <ConfirmDialog
        :open="pendingDelete !== null"
        title="Eliminar beneficio"
        :message="`¿Seguro que quieres eliminar “${pendingDelete?.benefitName}”? Esta acción no se puede deshacer.`"
        confirm-label="Eliminar"
        danger
        :busy="deleting"
        @cancel="pendingDelete = null"
        @confirm="confirmDelete"
      />

      <EmployeeFormModal
        :open="isEmployeeFormOpen"
        :employee="benefitsStore.employee"
        @close="isEmployeeFormOpen = false"
        @updated="onEmployeeUpdated"
      />

      <ConfirmDialog
        :open="isDeleteEmployeeDialogOpen"
        title="Eliminar empleado"
        :message="deleteEmployeeMessage"
        confirm-label="Eliminar"
        danger
        :busy="deletingEmployee"
        @cancel="isDeleteEmployeeDialogOpen = false"
        @confirm="confirmDeleteEmployee"
      />
    </template>
  </main>
</template>

<style scoped>
.back-link {
  display: inline-block;
  color: var(--color-ink-500);
  font-size: var(--text-sm);
  font-weight: 600;
  margin-bottom: var(--space-5);
}
.back-link:hover {
  color: var(--color-primary-600);
}

.detail-skeleton {
  max-width: 32rem;
}

.employee-header {
  display: flex;
  align-items: center;
  gap: var(--space-5);
  padding: var(--space-6);
  margin-bottom: var(--space-6);
  flex-wrap: wrap;
}

.employee-header__avatar {
  flex-shrink: 0;
  width: 4.5rem;
  height: 4.5rem;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  font-weight: 700;
  font-size: var(--text-2xl);
}

.employee-header__info {
  flex: 1;
  min-width: 12rem;
}

.employee-header__position {
  color: var(--color-ink-500);
  margin: 0.2rem 0 var(--space-3);
}

.employee-header__meta {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-4);
  font-size: var(--text-sm);
  color: var(--color-ink-700);
}

.employee-header__actions {
  display: flex;
  gap: var(--space-2);
  flex-shrink: 0;
}

.employee-header__delete:hover {
  background: var(--color-danger-100);
  color: var(--color-danger-600);
}

.detail-section {
  margin-bottom: var(--space-6);
}

.detail-section__header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-4);
  margin-bottom: var(--space-4);
  flex-wrap: wrap;
}

.location-caption {
  color: var(--color-ink-500);
  font-size: var(--text-sm);
  margin-bottom: var(--space-3);
}

.benefits-total {
  color: var(--color-ink-500);
  font-size: var(--text-sm);
  margin-top: 0.2rem;
}
.benefits-total strong {
  color: var(--color-primary-700);
}

.benefit-list {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
}

.page-banner {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-4);
  border-radius: var(--radius-md);
  font-size: var(--text-sm);
}

.page-banner--error {
  background: var(--color-danger-100);
  color: var(--color-danger-600);
}
</style>
