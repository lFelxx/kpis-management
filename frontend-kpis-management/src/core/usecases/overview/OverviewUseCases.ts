import { Overview, OverviewExport, OverviewFilter } from '../../domain/Overview/Overview';
import { OverviewRepository } from '../../interfaces/repositories/OverviewRepository';

export class GetOverviewUseCase {
  constructor(private readonly repository: OverviewRepository) {}
  execute(filter: OverviewFilter): Promise<Overview> {
    return this.repository.get(filter);
  }
}

export class ExportOverviewUseCase {
  constructor(private readonly repository: OverviewRepository) {}
  execute(filter: OverviewFilter): Promise<OverviewExport> {
    return this.repository.exportExcel(filter);
  }
}
