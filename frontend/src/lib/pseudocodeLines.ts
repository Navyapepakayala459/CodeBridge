const squash = (text: string) => text.replace(/\s+/g, ' ').trim().toLowerCase()

/** Finds the line numbers (from 1) that hold the quoted steps, so that the editor can mark them. */
export function linesOfSteps(content: string, steps: string[]): number[] {
  const lines = content.split('\n').map(squash)
  const found = steps.map((step) => {
    const quote = squash(step)
    if (!quote) return 0
    const whole = lines.findIndex((line) => line.includes(quote))
    // A quote can cover several lines. Then its first line is marked.
    return (whole >= 0 ? whole : lines.findIndex((line) => line.length > 2 && quote.startsWith(line))) + 1
  })
  return [...new Set(found.filter((line) => line > 0))].sort((a, b) => a - b)
}
