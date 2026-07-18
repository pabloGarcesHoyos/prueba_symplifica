import axios, { type AxiosError, type AxiosInstance } from 'axios'
import type {
  ApiError,
  AppError,
  Benefit,
  BenefitRequest,
  ChangePasswordRequest,
  CitySuggestion,
  CreateUserRequest,
  Employee,
  EmployeeBenefitsResponse,
  EmployeeRequest,
  LoginRequest,
  LoginResponse,
  UserProfile,
} from '../types'
import { useAuthStore } from '../stores/auth'
import { useToast } from '../composables/useToast'
import router from '../router'

const baseURL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api'

export const httpClient: AxiosInstance = axios.create({
  baseURL,
  timeout: 10000,
})

// `useAuthStore`/`router` are only called from inside these callbacks, never
// at module top level — that's what makes the api.ts <-> stores/auth.ts
// circular import (auth.ts calls api.login(), api.ts reads the auth store)
// safe: by the time a request actually fires, the app has mounted and both
// modules have finished initializing.
httpClient.interceptors.request.use((config) => {
  const token = useAuthStore().token
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

/**
 * Turns whatever Axios throws into a single, UI-friendly shape. Every caller
 * (stores, components) only ever has to deal with `AppError` — never with
 * raw Axios/HTTP details — so error-message decisions live in exactly one
 * place instead of being re-derived at every call site.
 */
function normalizeError(error: AxiosError<ApiError>): AppError {
  if (!error.response) {
    return {
      message: 'No pudimos conectar con el servidor. Verifica que el backend esté corriendo.',
    }
  }

  const { status, data } = error.response
  const backendMessage = data?.message

  switch (status) {
    case 400:
      return {
        status,
        message: backendMessage ?? 'Algunos datos no son válidos.',
        fieldErrors: data?.errors,
      }
    case 401:
      return { status, message: backendMessage ?? 'No autenticado.' }
    case 404:
      return { status, message: backendMessage ?? 'El recurso solicitado no existe.' }
    case 409:
      return {
        status,
        message: backendMessage ?? 'La operación entra en conflicto con el estado actual del recurso.',
      }
    default:
      // Includes 500: the backend already sends a safe, generic message for
      // unexpected errors (see GlobalExceptionHandler) — never a stack trace
      // or raw exception detail — so it's fine to surface it as-is.
      return { status, message: backendMessage ?? 'Ocurrió un error inesperado. Intenta de nuevo.' }
  }
}

httpClient.interceptors.response.use(
  (response) => response,
  (error: AxiosError<ApiError>) => {
    // A 401 from the login attempt itself is just "wrong credentials" — the
    // LoginView handles that inline. A 401 from any other endpoint means an
    // expired/invalid token on a request the user didn't initiate as a login,
    // so here (and only here) we clear the session and bounce to /login.
    const isLoginRequest = error.config?.url?.includes('/auth/login')
    if (error.response?.status === 401 && !isLoginRequest) {
      useAuthStore().logout()
      useToast().error('Tu sesión expiró. Inicia sesión de nuevo.')
      router.push('/login')
    }
    return Promise.reject(normalizeError(error))
  },
)

// --- Auth ---

export async function login(payload: LoginRequest): Promise<LoginResponse> {
  const { data } = await httpClient.post<LoginResponse>('/auth/login', payload)
  return data
}

export async function getProfile(): Promise<UserProfile> {
  const { data } = await httpClient.get<UserProfile>('/auth/me')
  return data
}

export async function changePassword(payload: ChangePasswordRequest): Promise<void> {
  await httpClient.put('/auth/me/password', payload)
}

export async function createUser(payload: CreateUserRequest): Promise<UserProfile> {
  const { data } = await httpClient.post<UserProfile>('/auth/usuarios', payload)
  return data
}

export async function getUsers(): Promise<UserProfile[]> {
  const { data } = await httpClient.get<UserProfile[]>('/auth/usuarios')
  return data
}

export async function deleteUser(id: number): Promise<void> {
  await httpClient.delete(`/auth/usuarios/${id}`)
}

// --- Empleados ---

export async function getEmployees(): Promise<Employee[]> {
  const { data } = await httpClient.get<Employee[]>('/empleados')
  return data
}

export async function getEmployee(id: number): Promise<Employee> {
  const { data } = await httpClient.get<Employee>(`/empleados/${id}`)
  return data
}

export async function createEmployee(payload: EmployeeRequest): Promise<Employee> {
  const { data } = await httpClient.post<Employee>('/empleados', payload)
  return data
}

export async function updateEmployee(id: number, payload: EmployeeRequest): Promise<Employee> {
  const { data } = await httpClient.put<Employee>(`/empleados/${id}`, payload)
  return data
}

export async function deleteEmployee(id: number): Promise<void> {
  await httpClient.delete(`/empleados/${id}`)
}

export async function getEmployeeBenefits(employeeId: number): Promise<EmployeeBenefitsResponse> {
  const { data } = await httpClient.get<EmployeeBenefitsResponse>(`/empleados/${employeeId}/beneficios`)
  return data
}

// --- Beneficios ---

export async function createBenefit(payload: BenefitRequest): Promise<Benefit> {
  const { data } = await httpClient.post<Benefit>('/beneficios', payload)
  return data
}

export async function updateBenefit(id: number, payload: BenefitRequest): Promise<Benefit> {
  const { data } = await httpClient.put<Benefit>(`/beneficios/${id}`, payload)
  return data
}

export async function deleteBenefit(id: number): Promise<void> {
  await httpClient.delete(`/beneficios/${id}`)
}

// --- Geolocalización ---

export async function suggestCities(query: string): Promise<CitySuggestion[]> {
  const { data } = await httpClient.get<CitySuggestion[]>('/geolocation/ciudades/sugerencias', {
    params: { query },
  })
  return data
}
