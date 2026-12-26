import {
  AdminStore, AdminUser, AdminUserInput, CommissionConfig, CommissionInput, StoreInput, Zone, ZoneInput,
} from '../../domain/admin/Admin';

export interface AdminRepository {
  listZones(): Promise<Zone[]>;
  createZone(input: ZoneInput): Promise<Zone>;
  updateZone(id: number, input: ZoneInput): Promise<Zone>;
  deactivateZone(id: number): Promise<void>;

  listStores(): Promise<AdminStore[]>;
  createStore(input: StoreInput): Promise<AdminStore>;
  updateStore(id: number, input: StoreInput): Promise<AdminStore>;
  deactivateStore(id: number): Promise<void>;

  listUsers(): Promise<AdminUser[]>;
  createUser(input: AdminUserInput): Promise<AdminUser>;
  updateUser(id: number, input: AdminUserInput): Promise<AdminUser>;
  deactivateUser(id: number): Promise<void>;
  /** Devuelve la contraseña temporal; el backend no la vuelve a entregar. */
  resetPassword(id: number): Promise<string>;

  getCommission(): Promise<CommissionConfig>;
  updateCommission(input: CommissionInput): Promise<CommissionConfig>;
  applyThresholdToAllStores(): Promise<CommissionConfig>;
}
