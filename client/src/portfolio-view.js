// Stored drafts keep the original signed decimal string, including unfinished amounts.
export function splitCashFlow(value) {
  const raw = String(value).trim()
  return { withdrawal: raw.startsWith('-'), amount: raw.replace(/^[+-]/, '') }
}

export function signedCashFlow(amount, withdrawal) {
  return withdrawal && amount !== '' ? '-' + amount : amount
}

const colors = ['#078387', '#ee9841', '#6277d5', '#cf5976', '#70a24e', '#9867bd', '#427ba4', '#b69030']

function point(fraction) {
  const angle = fraction * 2 * Math.PI
  return (50 * Math.sin(angle)) + ' ' + (-50 * Math.cos(angle))
}

/** @param {(number | null)[]} values Holding values in one valuation currency, in table order. */
export function pieSlices(values) {
  if (values.some(value => value === null || !Number.isFinite(value) || value < 0)) return []
  const total = values.reduce((sum, value) => sum + value, 0)
  if (!Number.isFinite(total) || total <= 0) return []
  let running = 0
  return values.map((value, i) => {
    const start = running / total
    running += value
    const share = value / total
    const color = colors[i] ?? 'hsl(' + Math.round((i * 137.508) % 360) + ' 55% 48%)'
    // An SVG arc with coincident ends cannot draw a whole circle.
    const path = share > 0 && share < 1
      ? 'M0 0 L' + point(start) + ' A50 50 0 ' + (share > 0.5 ? 1 : 0) + ' 1 ' + point(running / total) + ' Z'
      : ''
    return { percent: share * 100, color, path }
  })
}
