import type { StoreApi } from 'zustand';
import { useStoreSelectionStore } from './useStoreSelectionStore';
import { useAdvisersStore } from '../advisers/advisers.store';
import { useAdviserMetricsStore } from '../advisers/adviserMetrics.store';
import { useBudgetStore } from '../budget/budget.store';
import { usePredictionStore } from '../prediction/prediction.store';
import { useSalesReportStore } from '../salesReport/salesReport.store';
import { useScheduleStore } from '../schedule/schedule.store';
import { useGenerationRuleStore } from '../schedule/generationRule.store';
import { useShiftTemplateStore } from '../schedule/shiftTemplate.store';

/** Stores que guardan datos de la tienda activa: al cambiarla se vacían para no mostrar los de la anterior. */
const resetter = <T,>(store: StoreApi<T>) => () => store.setState(store.getInitialState(), true);
const STORE_SCOPED = [
  resetter(useAdvisersStore), resetter(useAdviserMetricsStore), resetter(useBudgetStore), resetter(usePredictionStore),
  resetter(useSalesReportStore), resetter(useScheduleStore), resetter(useGenerationRuleStore), resetter(useShiftTemplateStore),
];

/**
 * Cambia la tienda activa sin recargar la app: limpia los datos de la anterior y el Layout
 * vuelve a montar solo la página (key = storeId), que pide los de la nueva.
 * shortcut: una petición de la tienda anterior que responda después del cambio puede pisar datos un instante; si se nota, cancelar con AbortController.
 */
export function switchStore(id: number) {
  if (useStoreSelectionStore.getState().storeId === id) return;
  STORE_SCOPED.forEach((reset) => reset());
  useStoreSelectionStore.getState().select(id);
}
