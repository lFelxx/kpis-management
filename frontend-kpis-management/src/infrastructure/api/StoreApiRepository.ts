import { Store } from '../../core/domain/Store/Store';
import { StoreRepository } from '../../core/interfaces/repositories/StoreRepository';
import { request } from './apiClient';

export class StoreApiRepository implements StoreRepository {
  constructor(private readonly baseUrl: string) {}

  async getVisibleStores(): Promise<Store[]> {
    const r = await request(`${this.baseUrl}/stores`, {}, { requireAuth: true });
    if (!r.ok) throw new Error('No se pudieron cargar las tiendas');
    return r.json();
  }
}
