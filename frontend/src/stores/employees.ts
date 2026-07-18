import { defineStore } from 'pinia'
import { ref } from 'vue'
import * as api from '../services/api'
import type { AppError, Employee, EmployeeRequest } from '../types'

export const useEmployeesStore = defineStore('employees', () => {
  const employees = ref<Employee[]>([])
  const loading = ref(false)
  const error = ref<AppError | null>(null)
  const loaded = ref(false)

  async function fetchEmployees() {
    loading.value = true
    error.value = null
    try {
      employees.value = await api.getEmployees()
      loaded.value = true
    } catch (err) {
      error.value = err as AppError
    } finally {
      loading.value = false
    }
  }

  async function createEmployee(payload: EmployeeRequest): Promise<Employee> {
    const created = await api.createEmployee(payload)
    employees.value = [...employees.value, created]
    return created
  }

  async function updateEmployee(id: number, payload: EmployeeRequest): Promise<Employee> {
    const updated = await api.updateEmployee(id, payload)
    employees.value = employees.value.map((employee) => (employee.id === id ? updated : employee))
    return updated
  }

  async function deleteEmployee(id: number): Promise<void> {
    await api.deleteEmployee(id)
    employees.value = employees.value.filter((employee) => employee.id !== id)
  }

  return {
    employees,
    loading,
    error,
    loaded,
    fetchEmployees,
    createEmployee,
    updateEmployee,
    deleteEmployee,
  }
})
