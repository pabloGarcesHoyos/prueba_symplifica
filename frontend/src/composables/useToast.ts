import { reactive } from 'vue'

export type ToastVariant = 'success' | 'error' | 'info'

export interface Toast {
  id: number
  message: string
  variant: ToastVariant
}

const toasts = reactive<Toast[]>([])
let nextId = 1

function dismiss(id: number) {
  const index = toasts.findIndex((toast) => toast.id === id)
  if (index !== -1) toasts.splice(index, 1)
}

function push(message: string, variant: ToastVariant = 'info', durationMs = 3200) {
  const id = nextId++
  toasts.push({ id, message, variant })
  window.setTimeout(() => dismiss(id), durationMs)
}

/**
 * Single shared toast queue for the whole app (module-scoped state, not a
 * Pinia store — this is transient UI feedback, not domain state anyone needs
 * to query or persist).
 */
export function useToast() {
  return {
    toasts,
    success: (message: string) => push(message, 'success'),
    error: (message: string) => push(message, 'error'),
    info: (message: string) => push(message, 'info'),
    dismiss,
  }
}
