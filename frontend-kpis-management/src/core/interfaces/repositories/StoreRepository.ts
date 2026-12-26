import { Store } from '../../domain/Store/Store';

export interface StoreRepository {
  /** Tiendas visibles para el usuario; requiere el permiso STORES_VIEW. */
  getVisibleStores(): Promise<Store[]>;
}
