import { AdminRepository } from '../../core/interfaces/repositories/AdminRepository';
import { request } from './apiClient';

/** Lanza Error con el mensaje del backend cuando lo hay (400/403/409...). */
async function call<T>(url: string, method = 'GET', body?: unknown): Promise<T> {
  const r = await request(url, { method, body: body === undefined ? undefined : JSON.stringify(body) }, { requireAuth: true });
  if (!r.ok) {
    const err = await r.json().catch(() => ({}));
    throw new Error(err?.message || `Error ${r.status}`);
  }
  return r.status === 204 ? (undefined as T) : r.json();
}

export class AdminApiRepository implements AdminRepository {
  private readonly admin: string;
  constructor(baseUrl: string) { this.admin = `${baseUrl}/admin`; }

  listZones() { return call<never>(`${this.admin}/zones`); }
  createZone(i: Parameters<AdminRepository['createZone']>[0]) { return call<never>(`${this.admin}/zones`, 'POST', i); }
  updateZone(id: number, i: Parameters<AdminRepository['updateZone']>[1]) { return call<never>(`${this.admin}/zones/${id}`, 'PUT', i); }
  deactivateZone(id: number) { return call<void>(`${this.admin}/zones/${id}`, 'DELETE'); }

  listStores() { return call<never>(`${this.admin}/stores`); }
  createStore(i: Parameters<AdminRepository['createStore']>[0]) { return call<never>(`${this.admin}/stores`, 'POST', i); }
  updateStore(id: number, i: Parameters<AdminRepository['updateStore']>[1]) { return call<never>(`${this.admin}/stores/${id}`, 'PUT', i); }
  deactivateStore(id: number) { return call<void>(`${this.admin}/stores/${id}`, 'DELETE'); }

  listUsers() { return call<never>(`${this.admin}/users`); }
  createUser(i: Parameters<AdminRepository['createUser']>[0]) { return call<never>(`${this.admin}/users`, 'POST', i); }
  updateUser(id: number, i: Parameters<AdminRepository['updateUser']>[1]) { return call<never>(`${this.admin}/users/${id}`, 'PUT', i); }
  deactivateUser(id: number) { return call<void>(`${this.admin}/users/${id}`, 'DELETE'); }
  async resetPassword(id: number) {
    const r = await call<{ temporaryPassword: string }>(`${this.admin}/users/${id}/reset-password`, 'POST');
    return r.temporaryPassword;
  }

  getCommission() { return call<never>(`${this.admin}/config/commission`); }
  updateCommission(i: Parameters<AdminRepository['updateCommission']>[0]) { return call<never>(`${this.admin}/config/commission`, 'PUT', i); }
  applyThresholdToAllStores() { return call<never>(`${this.admin}/config/commission/apply-to-all`, 'POST'); }
}
