import { beforeEach, describe, expect, it } from 'vitest';
import { useStoreSelectionStore } from '@/presentation/stores/store/useStoreSelectionStore';
import { Store } from '@/core/domain/Store/Store';

const store = (id: number): Store => ({ id, code: `00${id}`, name: `Tienda ${id}` });

describe('useStoreSelectionStore', () => {
  beforeEach(() => {
    localStorage.clear();
    useStoreSelectionStore.setState({ stores: [], storeId: null });
  });

  it('si la tienda guardada ya no es visible, abre la primera', () => {
    localStorage.setItem('kpis.storeId', '9');
    useStoreSelectionStore.setState({ storeId: 9 });
    useStoreSelectionStore.getState().setStores([store(1), store(2)]);
    expect(useStoreSelectionStore.getState().storeId).toBe(1);
    expect(localStorage.getItem('kpis.storeId')).toBe('1');
  });

  it('sin tienda guardada y con varias, abre la primera (no obliga a elegir antes)', () => {
    useStoreSelectionStore.getState().setStores([store(3), store(4)]);
    expect(useStoreSelectionStore.getState().storeId).toBe(3);
  });

  it('sin tiendas no hay tienda activa', () => {
    useStoreSelectionStore.getState().setStores([]);
    expect(useStoreSelectionStore.getState().storeId).toBeNull();
    expect(localStorage.getItem('kpis.storeId')).toBeNull();
  });

  it('conserva la tienda guardada si sigue visible', () => {
    useStoreSelectionStore.getState().select(2);
    useStoreSelectionStore.getState().setStores([store(1), store(2)]);
    expect(useStoreSelectionStore.getState().storeId).toBe(2);
    expect(localStorage.getItem('kpis.storeId')).toBe('2');
  });

  it('con una sola tienda la selecciona sola', () => {
    useStoreSelectionStore.getState().setStores([store(5)]);
    expect(useStoreSelectionStore.getState().storeId).toBe(5);
  });

  it('clear() limpia estado y localStorage', () => {
    useStoreSelectionStore.getState().select(2);
    useStoreSelectionStore.getState().clear();
    expect(useStoreSelectionStore.getState().storeId).toBeNull();
    expect(useStoreSelectionStore.getState().stores).toEqual([]);
    expect(localStorage.getItem('kpis.storeId')).toBeNull();
  });
});
