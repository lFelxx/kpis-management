import { AdminRepository } from '../../interfaces/repositories/AdminRepository';
import { AdminUserInput, StoreInput, validateUserInput, ZoneInput } from '../../domain/admin/Admin';

export class ManageZonesUseCase {
  constructor(private readonly repo: AdminRepository) {}
  list() { return this.repo.listZones(); }
  create(input: ZoneInput) { return this.repo.createZone(input); }
  update(id: number, input: ZoneInput) { return this.repo.updateZone(id, input); }
  deactivate(id: number) { return this.repo.deactivateZone(id); }
}

export class ManageStoresUseCase {
  constructor(private readonly repo: AdminRepository) {}
  list() { return this.repo.listStores(); }
  create(input: StoreInput) { return this.repo.createStore(input); }
  update(id: number, input: StoreInput) { return this.repo.updateStore(id, input); }
  deactivate(id: number) { return this.repo.deactivateStore(id); }
}

export class ManageUsersUseCase {
  constructor(private readonly repo: AdminRepository) {}
  list() { return this.repo.listUsers(); }
  create(input: AdminUserInput) {
    const error = validateUserInput(input, true);
    return error ? Promise.reject(new Error(error)) : this.repo.createUser(input);
  }
  update(id: number, input: AdminUserInput) {
    const error = validateUserInput(input, false);
    return error ? Promise.reject(new Error(error)) : this.repo.updateUser(id, input);
  }
  deactivate(id: number) { return this.repo.deactivateUser(id); }
  resetPassword(id: number) { return this.repo.resetPassword(id); }
}

export class ManageCommissionUseCase {
  constructor(private readonly repo: AdminRepository) {}
  get() { return this.repo.getCommission(); }
  update(basePct: number, thresholdPct: number) { return this.repo.updateCommission({ basePct, thresholdPct }); }
  applyToAll() { return this.repo.applyThresholdToAllStores(); }
}
