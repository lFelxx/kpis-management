/** Color según cumplimiento contra la meta a la fecha: al día, cerca o atrasada. */
export function achievementTone(pct: number) {
  if (pct >= 100) return { color: '#34d399', label: 'Al día' };
  if (pct >= 85) return { color: '#fbbf24', label: 'Cerca' };
  return { color: '#fb7185', label: 'Atrasada' };
}
