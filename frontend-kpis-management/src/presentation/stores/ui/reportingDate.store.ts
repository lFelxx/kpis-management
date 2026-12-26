import { create } from 'zustand';

function toDateString(date: Date): string {
  return date.toISOString().slice(0, 10);
}

function yesterday(): string {
  const d = new Date();
  d.setDate(d.getDate() - 1);
  return toDateString(d);
}

/** Año y mes (1-12) de una fecha "YYYY-MM-DD". */
export function cutoffYearMonth(cutoffDate: string): { year: number; month: number } {
  return { year: Number(cutoffDate.slice(0, 4)), month: Number(cutoffDate.slice(5, 7)) };
}

interface ReportingDateStore {
  cutoffDate: string;
  setCutoffDate: (date: string) => void;
}

export const useReportingDateStore = create<ReportingDateStore>((set) => ({
  cutoffDate: yesterday(),
  setCutoffDate: (date) => set({ cutoffDate: date }),
}));
