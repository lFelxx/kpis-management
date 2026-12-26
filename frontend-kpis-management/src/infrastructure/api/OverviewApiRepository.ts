import { Overview, OverviewExport, OverviewFilter } from '../../core/domain/Overview/Overview';
import { OverviewRepository } from '../../core/interfaces/repositories/OverviewRepository';
import { request } from './apiClient';
import { filenameFromContentDisposition } from './contentDisposition';

export class OverviewApiRepository implements OverviewRepository {
  constructor(private readonly baseUrl: string) {}

  private url(path: string, f: OverviewFilter): string {
    const q = new URLSearchParams({ year: String(f.year), month: String(f.month), cutoffDate: f.cutoffDate });
    if (f.zoneId !== undefined) q.set('zoneId', String(f.zoneId));
    return `${this.baseUrl}/v1/overview${path}?${q}`;
  }

  async get(filter: OverviewFilter): Promise<Overview> {
    const r = await request(this.url('', filter), {}, { requireAuth: true });
    if (!r.ok) throw new Error('No se pudo cargar el dashboard central');
    return r.json();
  }

  async exportExcel(filter: OverviewFilter): Promise<OverviewExport> {
    const r = await request(this.url('/export', filter), {}, { requireAuth: true });
    if (!r.ok) throw new Error('Error al exportar el dashboard central');
    return { blob: await r.blob(), filename: filenameFromContentDisposition(r.headers.get('Content-Disposition')) };
  }
}
