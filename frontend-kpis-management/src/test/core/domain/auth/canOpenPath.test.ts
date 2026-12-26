import { describe, expect, it } from 'vitest';
import { canOpenPath, homePath } from '@/core/domain/auth/roles';
import { canSeeOverview } from '@/presentation/routes/RequireOverview';

describe('canOpenPath', () => {
  it('el coordinador solo abre sus tiendas, dashboard, reporte, horario y perfil', () => {
    ['/overview', '/dashboard', '/report', '/schedule', '/profile'].forEach((p) => expect(canOpenPath('ZONE_COORDINATOR', p)).toBe(true));
    ['/advisers', '/budget', '/insights', '/admin', '/sales-report'].forEach((p) => expect(canOpenPath('ZONE_COORDINATOR', p)).toBe(false));
  });
  it('los demás roles se deciden por permisos, no por esta lista', () => {
    expect(canOpenPath('STORE_ADMIN', '/budget')).toBe(true);
    expect(canOpenPath('NATIONAL_MANAGER', '/advisers')).toBe(true);
  });

  it('el coordinador entra por Mis tiendas y la ve aunque su zona tenga una sola tienda', () => {
    expect(homePath('ZONE_COORDINATOR')).toBe('/overview');
    expect(homePath('STORE_ADMIN')).toBe('/dashboard');
    expect(canSeeOverview(() => false, 1, 'ZONE_COORDINATOR')).toBe(true);
    expect(canSeeOverview(() => false, 1, 'STORE_ADMIN')).toBe(false);
  });
});
