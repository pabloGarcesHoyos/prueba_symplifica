import { ref } from 'vue'

const formatter = new Intl.NumberFormat('es-CO', { maximumFractionDigits: 0 })

function parseDigits(value: string): number | null {
  const digitsOnly = value.replace(/\D/g, '')
  return digitsOnly === '' ? null : Number(digitsOnly)
}

function formatValue(value: number | null): string {
  return value === null || Number.isNaN(value) ? '' : formatter.format(value)
}

/**
 * "Bank-style" thousands-separator input for a whole-number COP amount (no
 * cents — see BenefitRequest's Javadoc on the backend for why amounts are
 * always integers). Wraps `Intl.NumberFormat('es-CO')` instead of pulling in
 * an input-masking library just for this one field.
 * <p>
 * Cursor handling: measured from the END of the string (not the start)
 * before reformatting, then restored the same distance from the end after —
 * typing digits only ever inserts/removes separators to the *left* of the
 * cursor, so anchoring to the end keeps the cursor stable while typing
 * forward, which is the behavior that actually matters for someone typing an
 * amount left-to-right. Verified interactively (not just in theory) with
 * Playwright before shipping — see the E2E report.
 */
export function useCurrencyInput(initial: number | null = null) {
  const numericValue = ref<number | null>(initial)
  const displayValue = ref<string>(formatValue(initial))

  function onInput(event: Event) {
    const input = event.target as HTMLInputElement
    const cursorFromEnd = input.value.length - (input.selectionStart ?? input.value.length)

    const parsed = parseDigits(input.value)
    numericValue.value = parsed
    displayValue.value = formatValue(parsed)

    requestAnimationFrame(() => {
      const newPosition = Math.max(0, displayValue.value.length - cursorFromEnd)
      input.setSelectionRange(newPosition, newPosition)
    })
  }

  function setValue(value: number | null) {
    numericValue.value = value
    displayValue.value = formatValue(value)
  }

  return { numericValue, displayValue, onInput, setValue }
}
