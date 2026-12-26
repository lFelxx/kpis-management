import { describe, expect, it } from 'vitest';
import { formatCoordinates, parseCoordinates } from '@/core/domain/admin/Admin';

describe('parseCoordinates', () => {
  it('lee el formato que copia Google Maps', () =>
    expect(parseCoordinates(' 4.6097, -74.0817 ')).toEqual({ latitude: 4.6097, longitude: -74.0817 }));
  it('vacío es sin ubicación', () => expect(parseCoordinates('  ')).toEqual({ latitude: null, longitude: null }));
  it('rechaza texto, un solo número y valores fuera de rango', () => {
    expect(parseCoordinates('Bogotá')).toBeNull();
    expect(parseCoordinates('4.6')).toBeNull();
    expect(parseCoordinates('95, 10')).toBeNull();
    expect(parseCoordinates('4, 200')).toBeNull();
  });
  it('formatCoordinates es el inverso', () => {
    expect(formatCoordinates({ latitude: 4.6, longitude: -74.08 })).toBe('4.6, -74.08');
    expect(formatCoordinates({ latitude: null, longitude: null })).toBe('');
  });
});
