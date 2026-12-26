import { describe, expect, it } from 'vitest';
import { accessScope } from '@/core/domain/auth/accessScope';
import { User } from '@/core/domain/auth/User';

const user = (zoneNames?: string[]): User =>
  ({ id: '1', username: 'u', email: '', token: '', role: 'STORE_ADMIN', permissions: [], zoneNames });

describe('accessScope', () => {
  it('sin usuario o sin zonas no muestra nada', () => {
    expect(accessScope(null)).toBeNull();
    expect(accessScope(user([]))).toBeNull();
    expect(accessScope(user())).toBeNull();
  });
  it('una zona', () => expect(accessScope(user(['Central']))).toBe('Zona Central'));
  it('no repite "Zona" si el nombre ya lo trae', () => expect(accessScope(user(['Zona Norte']))).toBe('Zona Norte'));
  it('varias zonas', () => expect(accessScope(user(['A', 'B', 'C']))).toBe('3 zonas'));
});
