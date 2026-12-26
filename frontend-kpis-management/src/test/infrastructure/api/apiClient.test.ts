import { beforeEach, describe, expect, it, vi } from 'vitest';
import { request } from '@/infrastructure/api/apiClient';

const fetchMock = vi.fn();

describe('apiClient: tienda activa', () => {
  beforeEach(() => {
    localStorage.clear();
    sessionStorage.clear();
    fetchMock.mockReset().mockResolvedValue(new Response('{}', { status: 200 }));
    vi.stubGlobal('fetch', fetchMock);
  });

  const sentHeaders = () => fetchMock.mock.calls[0][1].headers as Headers;

  it('agrega X-Store-Id cuando hay una tienda seleccionada', async () => {
    localStorage.setItem('kpis.storeId', '7');
    await request('/api/x');
    expect(sentHeaders().get('X-Store-Id')).toBe('7');
  });

  it('no agrega X-Store-Id sin tienda seleccionada', async () => {
    await request('/api/x');
    expect(sentHeaders().has('X-Store-Id')).toBe(false);
  });

  it('un 400 "Selecciona una tienda" borra la tienda guardada', async () => {
    localStorage.setItem('kpis.storeId', '7');
    fetchMock.mockResolvedValue(new Response(JSON.stringify({ message: 'Selecciona una tienda' }), { status: 400 }));
    vi.stubGlobal('location', { reload: vi.fn(), href: '' });
    await request('/api/x');
    expect(localStorage.getItem('kpis.storeId')).toBeNull();
  });

  const json = (status: number, message: string) => new Response(JSON.stringify({ message }), { status });

  it('un 403 de permisos (aunque haya un GET ok antes) no limpia la tienda ni recarga', async () => {
    const reload = vi.fn();
    vi.stubGlobal('location', { reload, href: '' });
    localStorage.setItem('kpis.storeId', '7');
    fetchMock
      .mockResolvedValueOnce(json(200, 'ok'))
      .mockResolvedValueOnce(json(403, 'No tienes permisos para esta acción'));
    await request('/api/a');
    await request('/api/b');
    expect(localStorage.getItem('kpis.storeId')).toBe('7');
    expect(reload).not.toHaveBeenCalled();
  });

  it('el 403 de tienda limpia la tienda y recarga una sola vez aunque haya respuestas ok intercaladas', async () => {
    const reload = vi.fn();
    vi.stubGlobal('location', { reload, href: '' });
    vi.resetModules();
    const { request: freshRequest } = await import('@/infrastructure/api/apiClient');
    const sequence = [json(403, 'No tienes acceso a esta tienda'), json(200, 'ok'), json(403, 'No tienes acceso a esta tienda')];
    fetchMock.mockImplementation(async () => sequence.shift()!);
    for (let i = 0; i < 3; i++) {
      localStorage.setItem('kpis.storeId', '7');
      await freshRequest('/api/x');
    }
    expect(reload).toHaveBeenCalledTimes(1);
    expect(localStorage.getItem('kpis.storeId')).toBe('7'); // la 3ª no volvió a limpiar
  });
});
