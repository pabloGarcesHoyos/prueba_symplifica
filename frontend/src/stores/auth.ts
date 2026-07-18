import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import * as api from '../services/api'
import type { AppError, ChangePasswordRequest, LoginRequest, UserProfile } from '../types'

const STORAGE_KEY = 'symplifica.auth.token'

/**
 * The token lives in reactive state (memory) as the source of truth for the
 * running app, mirrored into `sessionStorage` only so a page refresh during
 * development/demo doesn't force a re-login — `sessionStorage` clears itself
 * when the tab closes, unlike `localStorage`, which would keep the token
 * around indefinitely and is a much better target for an XSS-based token
 * theft. Neither is as safe as an httpOnly cookie set by the backend (immune
 * to JS-based theft entirely), which is what a real production deployment
 * should use instead — see the README for that tradeoff.
 */
export const useAuthStore = defineStore('auth', () => {
  const token = ref<string | null>(sessionStorage.getItem(STORAGE_KEY))
  const profile = ref<UserProfile | null>(null)
  const error = ref<AppError | null>(null)
  const loading = ref(false)

  const isAuthenticated = computed(() => token.value !== null)

  async function login(credentials: LoginRequest) {
    loading.value = true
    error.value = null
    try {
      const response = await api.login(credentials)
      setToken(response.token)
    } catch (err) {
      error.value = err as AppError
      throw err
    } finally {
      loading.value = false
    }
  }

  function logout() {
    setToken(null)
    profile.value = null
  }

  async function fetchProfile() {
    loading.value = true
    error.value = null
    try {
      profile.value = await api.getProfile()
    } catch (err) {
      error.value = err as AppError
      throw err
    } finally {
      loading.value = false
    }
  }

  async function changePassword(request: ChangePasswordRequest) {
    // Known limitation, documented in the README: this does not invalidate
    // the current session's token — it stays valid until it naturally
    // expires. Building real JWT revocation (a blacklist checked on every
    // request) is disproportionate complexity for this exercise's scope.
    await api.changePassword(request)
  }

  function setToken(value: string | null) {
    token.value = value
    if (value) {
      sessionStorage.setItem(STORAGE_KEY, value)
    } else {
      sessionStorage.removeItem(STORAGE_KEY)
    }
  }

  return { token, profile, error, loading, isAuthenticated, login, logout, fetchProfile, changePassword }
})
