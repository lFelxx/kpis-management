import { Overview, OverviewExport, OverviewFilter } from '../../domain/Overview/Overview';

export interface OverviewRepository {
  get(filter: OverviewFilter): Promise<Overview>;
  exportExcel(filter: OverviewFilter): Promise<OverviewExport>;
}
