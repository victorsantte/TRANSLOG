export function excessoDaBarra(percentual: number): string | null {
  if (percentual <= 100) return null;
  return `+${Math.round(percentual - 100)}%`;
}
