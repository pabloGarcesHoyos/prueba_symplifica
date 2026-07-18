export interface Employee {
  id: number
  name: string
  city: string
  position: string | null
  email: string
  createdAt: string
}

export interface Benefit {
  id: number
  employeeId: number
  benefitName: string
  amount: number
  createdAt: string
}

export interface Coordinates {
  latitude: number
  longitude: number
  displayName: string
}

export interface EmployeeBenefitsResponse {
  employee: Employee
  benefits: Benefit[]
  coordinates: Coordinates | null
}

export interface EmployeeRequest {
  name: string
  city: string
  position?: string | null
  email: string
}

export interface BenefitRequest {
  employeeId: number
  benefitName: string
  amount: number
}

export interface LoginRequest {
  username: string
  password: string
}

export interface LoginResponse {
  token: string
  expiresAt: string
}

export type Role = 'ADMIN'

export interface CitySuggestion {
  city: string
  displayName: string
  latitude: number | null
  longitude: number | null
}

export interface UserProfile {
  id: number
  username: string
  role: Role
  createdAt: string
}

export interface ChangePasswordRequest {
  currentPassword: string
  newPassword: string
  confirmNewPassword: string
}

export interface CreateUserRequest {
  username: string
  password: string
  role: Role
}

/** Shape of every error response the backend returns (400/404/409/500). */
export interface ApiError {
  status: number
  message: string
  timestamp: string
  errors?: Record<string, string>
}

/**
 * Normalized error the UI actually works with, regardless of whether it came
 * from a backend response, a network failure, or something else unexpected.
 */
export interface AppError {
  message: string
  fieldErrors?: Record<string, string>
  status?: number
}
