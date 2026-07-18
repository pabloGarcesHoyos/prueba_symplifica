import { defineStore } from 'pinia'
import { ref } from 'vue'
import * as api from '../services/api'
import type { AppError, CreateUserRequest, UserProfile } from '../types'

export const useUsersStore = defineStore('users', () => {
  const users = ref<UserProfile[]>([])
  const loading = ref(false)
  const error = ref<AppError | null>(null)
  const loaded = ref(false)

  async function fetchUsers() {
    loading.value = true
    error.value = null
    try {
      users.value = await api.getUsers()
      loaded.value = true
    } catch (err) {
      error.value = err as AppError
    } finally {
      loading.value = false
    }
  }

  async function createUser(payload: CreateUserRequest): Promise<UserProfile> {
    const created = await api.createUser(payload)
    users.value = [...users.value, created]
    return created
  }

  async function deleteUser(id: number): Promise<void> {
    await api.deleteUser(id)
    users.value = users.value.filter((user) => user.id !== id)
  }

  return { users, loading, error, loaded, fetchUsers, createUser, deleteUser }
})
