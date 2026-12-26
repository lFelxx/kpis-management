import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { AdviserApiRepository } from '@/infrastructure/api/AdviserApiRepository';

describe('AdviserApiRepository.addSale', () => {
  beforeEach(() => localStorage.setItem('token', 't'));
  afterEach(() => vi.unstubAllGlobals());

  it('propaga el mensaje del 400 del backend', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(
      new Response(JSON.stringify({ message: 'Este mes ya tiene reporte CSV; las ventas se cargan desde el archivo' }), { status: 400 })));
    await expect(new AdviserApiRepository('/api').addSale('1', 10)).rejects.toThrow('Este mes ya tiene reporte CSV');
  });
});
