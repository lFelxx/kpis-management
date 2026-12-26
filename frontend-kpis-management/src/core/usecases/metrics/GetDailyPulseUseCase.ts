import { DailyPulseDay } from '../../domain/Metrics/DailyPulse';
import { AdviserRepository } from '../../interfaces/repositories/AdviserRepository';

export class GetDailyPulseUseCase {
  constructor(private adviserRepository: AdviserRepository) {}

  execute(year: number, month: number): Promise<DailyPulseDay[]> {
    return this.adviserRepository.getDailyPulse(year, month);
  }
}
