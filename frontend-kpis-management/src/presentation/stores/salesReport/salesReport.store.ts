import { create } from "zustand";
import { AdviserSalesReport, CsvUploadResult, SalesReportSummary } from "../../../core/domain/AdviserSalesReport/AdviserSalesReport";
import {
  uploadSalesReportUseCase,
  getSalesReportUseCase,
  notificationService,
} from "../../../core/instances/instances";

interface SalesReportState {
  reports: AdviserSalesReport[];
  summary: SalesReportSummary | null;
  lastUploadResult: CsvUploadResult | null;
  /** Mes al que corresponde `reports`; null mientras se carga o si falló. */
  loadedPeriod: { year: number; month: number } | null;
  loading: boolean;
  uploadCsvReport: (file: File) => Promise<void>;
  fetchReports: (year: number, month: number) => Promise<void>;
  clearUploadResult: () => void;
}

// Solo la última petición gana (evita que un mes viejo pise al actual)
let fetchSeq = 0;

export const useSalesReportStore = create<SalesReportState>((set) => ({
  reports: [],
  summary: null,
  lastUploadResult: null,
  loadedPeriod: null,
  loading: false,

  uploadCsvReport: async (file) => {
    set({ loading: true, lastUploadResult: null });
    try {
      const result = await uploadSalesReportUseCase.execute(file);
      set({ lastUploadResult: result, loading: false });
      notificationService.showSuccess(`${result.processedCount} asesores actualizados`);
    } catch (error) {
      const msg = (error as Error).message;
      set({ loading: false });
      notificationService.showError(msg);
    }
  },

  fetchReports: async (year, month) => {
    const mine = ++fetchSeq;
    set({ loading: true, loadedPeriod: null });
    try {
      const { advisers, summary } = await getSalesReportUseCase.execute(year, month);
      if (mine === fetchSeq) set({ reports: advisers, summary, loading: false, loadedPeriod: { year, month } });
    } catch (error) {
      if (mine !== fetchSeq) return; // respuesta obsoleta
      const msg = (error as Error).message;
      set({ reports: [], summary: null, loading: false, loadedPeriod: null });
      notificationService.showError(msg);
    }
  },

  clearUploadResult: () => set({ lastUploadResult: null }),
}));
