const currencyFormatter = new Intl.NumberFormat('es-CO', {
  style: 'currency',
  currency: 'COP',
  maximumFractionDigits: 0,
})

const dateFormatter = new Intl.DateTimeFormat('es-ES', {
  day: 'numeric',
  month: 'long',
  year: 'numeric',
})

export function formatCurrency(amount: number): string {
  return currencyFormatter.format(amount)
}

/** `createdAt` arrives as an ISO string from the backend — never shown raw. */
export function formatDate(isoDate: string): string {
  return dateFormatter.format(new Date(isoDate))
}
