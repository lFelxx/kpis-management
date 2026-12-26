import { describe, expect, it } from 'vitest';
import { checkPassword } from '@/core/domain/auth/passwordPolicy';

const failing = (p: string, u = 'ana') => checkPassword(p, u).results.filter((r) => !r.ok).map((r) => r.id);

describe('checkPassword (mismas reglas que PasswordPolicy.java)', () => {
  it('acepta una contraseña que cumple todo', () => {
    expect(checkPassword('Nueva-Clave-2026', 'ana').valid).toBe(true);
  });
  it('reporta cada regla incumplida', () => {
    expect(failing('Ab1')).toContain('length');
    expect(failing('sinmayuscula1')).toEqual(['upper']);
    expect(failing('SINMINUSCULA1')).toEqual(['lower']);
    expect(failing('SinNumeroAqui')).toEqual(['digit']);
    expect(failing(' Espacio123a')).toEqual(['trim']);
    expect(failing('xxANAxx12345b')).toEqual(['username']);
    expect(failing('Aa1' + 'x'.repeat(70))).toEqual(['length']);
  });
  it('cuenta las cumplidas para el anillo', () => {
    expect(checkPassword('', 'ana').passed).toBe(1); // solo "no contiene el usuario"
  });
});
