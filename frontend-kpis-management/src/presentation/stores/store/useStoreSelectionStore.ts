import { create } from 'zustand';
import { Store } from '../../../core/domain/Store/Store';
import { storeRepository } from '../../../core/instances/instances';
import { STORE_KEY } from '../../../infrastructure/api/apiClient';

interface StoreSelectionState {
  stores: Store[];
  storeId: number | null;
  /** Guarda las tiendas visibles y deja siempre una activa: la guardada si sigue visible, si no la primera. */
  setStores: (stores: Store[]) => void;
  select: (id: number) => void;
  /** Carga las tiendas visibles; sin STORES_VIEW no hay selector (el backend resuelve su única tienda). */
  load: (canViewStores: boolean) => Promise<void>;
  /** Al cerrar sesión o cambiar de usuario. */
  clear: () => void;
}

const stored = (): number | null => {
  const raw = localStorage.getItem(STORE_KEY);
  return raw ? Number(raw) : null;
};

export const useStoreSelectionStore = create<StoreSelectionState>((set, get) => ({
  stores: [],
  storeId: stored(),

  setStores: (stores) => {
    const saved = get().storeId;
    // Las pantallas de tienda (dashboard, reporte, horario) abren de una; el selector de la barra la cambia
    const storeId = stores.some((s) => s.id === saved) ? saved : stores[0]?.id ?? null;
    if (storeId === null) localStorage.removeItem(STORE_KEY);
    else localStorage.setItem(STORE_KEY, String(storeId));
    set({ stores, storeId });
  },

  select: (id) => {
    localStorage.setItem(STORE_KEY, String(id));
    set({ storeId: id });
  },

  load: async (canViewStores) => {
    if (!canViewStores) return get().clear();
    get().setStores(await storeRepository.getVisibleStores());
  },

  clear: () => {
    localStorage.removeItem(STORE_KEY);
    set({ stores: [], storeId: null });
  },
}));
