import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import type { AdviserPrediction } from '@/core/domain/Prediction/AdviserPrediction';
import type { RiskDetection } from '@/core/domain/Prediction/RiskDetection';
import type { SalesPattern } from '@/core/domain/Prediction/SalesPattern';
import type { StoreClosingPrediction } from '@/core/domain/Prediction/StoreClosingPrediction';
import { ClosingTab } from '@/presentation/pages/insights/ProjectionSection';
import { PatternsTab } from '@/presentation/pages/insights/PatternsSection';
import { TrendBadge } from '@/presentation/pages/insights/TrendSection';
import { StoreBreakdown, AdviserRow } from '@/presentation/pages/insights/RiskSection';
import { WeeklyTopProductWidget } from '@/presentation/pages/insights/WeeklyTopProductWidget';

type Detail = Parameters<typeof ClosingTab>[0]['detail'];

const closing: AdviserPrediction = {
  adviserId: 1, projectedSales: 9_000_000, projectedAchievementPct: 90, confidence: 'high',
  riskLevel: 'low', daysRemaining: 10, daysInMonth: 30, currentSales: 6_000_000,
  fullMonthGoal: 10_000_000, historicalDailyRate: 300_000, dailySalesByDay: [{ day: 1, amount: 200_000 }],
  methodUsed: 'bayesian', trendMonthlyPct: 5, trendDirection: 'up',
};
const risk: RiskDetection = {
  adviserId: 1, adviserName: 'Asesor Uno', riskScore: 0.3, predictedAchievementPct: 90,
  alertLevel: 'watch', paceRatio: 0.95, daysToAct: 5, reason: 'Ritmo ligeramente bajo',
};
const patterns: SalesPattern = {
  adviserId: 1, bestDayOfWeek: 'friday', worstDayOfWeek: 'monday', bestWeekOfMonth: 2,
  overallDailyAvg: 250_000, dataMonthsUsed: 6, isReliable: true,
  dailyPattern: [{ dayName: 'friday', relativeStrength: 120, avgSales: 300_000, sampleCount: 8 }],
  weeklyPattern: [{ weekOfMonth: 2, relativeStrength: 110, avgSales: 280_000, sampleCount: 5 }],
};
const store: StoreClosingPrediction = {
  projectedStoreSales: 18_000_000, currentStoreSales: 12_000_000, storeGoal: 20_000_000,
  projectedAchievementPct: 90, confidence: 'medium', riskLevel: 'medium', advisersAtRisk: 1, advisersOnTrack: 1,
  adviserProjections: [
    { adviserId: 1, adviserName: 'Asesor Uno', currentSales: 6_000_000, projectedSales: 9_000_000, projectedAchievementPct: 90, riskLevel: 'low' },
    { adviserId: 2, adviserName: 'Asesor Dos', currentSales: 3_000_000, projectedSales: 5_000_000, projectedAchievementPct: 50, riskLevel: 'critical' },
  ],
};

describe('secciones de InsightsPage', () => {
  it('ProjectionSection muestra la proyección y el riesgo', () => {
    render(<ClosingTab detail={{ loadingClosing: false, loadingRisk: false, closing, risk } as unknown as Detail} />);
    expect(screen.getByText('Proyección de cierre')).toBeInTheDocument();
    expect(screen.getByText('Ritmo ligeramente bajo')).toBeInTheDocument();
  });

  it('RiskSection pinta la tienda y la fila de asesor', () => {
    const { container } = render(<StoreBreakdown storeClosing={store} />);
    expect(container.textContent).toContain('Cobertura colectiva');
    render(<AdviserRow adviser={store.adviserProjections[0]} isSelected={false} onClick={() => {}} />);
    expect(screen.getAllByText('Asesor Uno').length).toBeGreaterThan(0);
  });

  it('PatternsSection muestra mejor y peor día', () => {
    render(<PatternsTab detail={{ loadingPatterns: false, patterns } as unknown as Detail} />);
    expect(screen.getByText('Mejor día')).toBeInTheDocument();
    expect(screen.getAllByText('Vie').length).toBeGreaterThan(0);
    expect(screen.getAllByText('Lun').length).toBeGreaterThan(0);
  });

  it('TrendSection muestra el badge de tendencia', () => {
    const { container } = render(<TrendBadge pct={5} direction="up" />);
    expect(container.textContent).toMatch(/5/);
  });

  it('WeeklyTopProductWidget muestra el SKU', () => {
    const { container } = render(<WeeklyTopProductWidget sku="SKU-123" qty={7} />);
    expect(container.textContent).toContain('SKU-123');
  });
});
