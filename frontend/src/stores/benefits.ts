import { defineStore } from 'pinia'
import { ref } from 'vue'
import * as api from '../services/api'
import type { AppError, Benefit, BenefitRequest, Coordinates, Employee } from '../types'

/**
 * Holds the "active" employee's detail view: their profile, their benefits,
 * and their city's coordinates. Scoped to whichever employee the user is
 * currently looking at — not a cache of every employee's benefits at once.
 */
export const useBenefitsStore = defineStore('benefits', () => {
  const employee = ref<Employee | null>(null)
  const benefits = ref<Benefit[]>([])
  const coordinates = ref<Coordinates | null>(null)
  const loading = ref(false)
  const error = ref<AppError | null>(null)

  async function fetchEmployeeBenefits(employeeId: number) {
    loading.value = true
    error.value = null
    try {
      const response = await api.getEmployeeBenefits(employeeId)
      employee.value = response.employee
      benefits.value = response.benefits
      coordinates.value = response.coordinates
    } catch (err) {
      error.value = err as AppError
    } finally {
      loading.value = false
    }
  }

  async function createBenefit(payload: BenefitRequest): Promise<Benefit> {
    const created = await api.createBenefit(payload)
    benefits.value = [...benefits.value, created]
    return created
  }

  async function updateBenefit(id: number, payload: BenefitRequest): Promise<Benefit> {
    const updated = await api.updateBenefit(id, payload)
    benefits.value = benefits.value.map((benefit) => (benefit.id === id ? updated : benefit))
    return updated
  }

  async function deleteBenefit(id: number): Promise<void> {
    await api.deleteBenefit(id)
    benefits.value = benefits.value.filter((benefit) => benefit.id !== id)
  }

  function reset() {
    employee.value = null
    benefits.value = []
    coordinates.value = null
    error.value = null
  }

  return {
    employee,
    benefits,
    coordinates,
    loading,
    error,
    fetchEmployeeBenefits,
    createBenefit,
    updateBenefit,
    deleteBenefit,
    reset,
  }
})
