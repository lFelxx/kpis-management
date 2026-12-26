import React, { useMemo, useEffect } from 'react';
import { useAdvisersStore } from '../stores/advisers/advisers.store';
import { useDashboardMetrics } from '../hooks/useDashboardMetrics';
import { useReportingDateStore } from '../stores/ui/reportingDate.store';
import { useSalesReportStore } from '../stores/salesReport/salesReport.store';
import FeaturedAdvisersSection from '../components/adviser/sections/FeaturedAdvisersSection';
import AdvisersPerformanceChart from '../components/adviser/sections/AdvisersPerformanceChart';
import AdvisersListSection from '../components/adviser/sections/AdvisersListSection';
import { AdviserTableSkeleton } from '../components/skeletons/SkeletonLoader';

export const AdvisersPage: React.FC = () => {
  const { advisers, loading: advisersLoading, error: advisersError, fetchAdvisers } = useAdvisersStore();
  const {
    bestAdviser,
    worstAdviser,
    loading: metricsLoading,
    error: metricsError,
    fetchMetrics
  } = useDashboardMetrics();

  const cutoffDate = useReportingDateStore((s) => s.cutoffDate);
  const { reports: salesReports, fetchReports } = useSalesReportStore();

  const cutoff       = useMemo(() => new Date(cutoffDate + 'T00:00:00'), [cutoffDate]);
  const currentYear  = cutoff.getFullYear();
  const currentMonth = cutoff.getMonth() + 1;

  useEffect(() => {
    fetchAdvisers(cutoffDate, true);
    fetchMetrics();
    fetchReports(currentYear, currentMonth);
  }, [fetchAdvisers, fetchMetrics, fetchReports, cutoffDate, currentYear, currentMonth]);

  const uptByAdviserId = useMemo(
    () => new Map(salesReports.map((r) => [r.adviserId, r.upt])),
    [salesReports]
  );

  const sortedAdvisers = useMemo(() => {
    return [...advisers]
      .sort((a, b) => (b.currentMonthSales ?? 0) - (a.currentMonthSales ?? 0))
      .map((a) => {
        const csvUpt = uptByAdviserId.get(Number(a.id));
        return csvUpt != null ? { ...a, upt: String(csvUpt) } : a;
      });
  }, [advisers, uptByAdviserId]);

  const bestAdviserAsAdviser = bestAdviser ? {
    id: bestAdviser.adviserId.toString(),
    name: bestAdviser.adviserName.split(' ')[0] || bestAdviser.adviserName,
    lastName: bestAdviser.adviserName.split(' ').slice(1).join(' ') || '',
    goalValue: bestAdviser.totalGoal,
    active: true,
    teamRole: 'ADVISER' as const,
    currentMonthSales: bestAdviser.totalSales,
    monthlySummaries: [],
    upt: (() => {
      const csvUpt = uptByAdviserId.get(Number(bestAdviser.adviserId));
      return csvUpt != null ? String(csvUpt) : (bestAdviser.upt?.toString() || '');
    })()
  } : null;

  const worstAdviserAsAdviser = worstAdviser ? {
    id: worstAdviser.adviserId.toString(),
    name: worstAdviser.adviserName.split(' ')[0] || worstAdviser.adviserName,
    lastName: worstAdviser.adviserName.split(' ').slice(1).join(' ') || '',
    goalValue: worstAdviser.totalGoal,
    active: true,
    teamRole: 'ADVISER' as const,
    currentMonthSales: worstAdviser.totalSales,
    monthlySummaries: [],
    upt: (() => {
      const csvUpt = uptByAdviserId.get(Number(worstAdviser.adviserId));
      return csvUpt != null ? String(csvUpt) : (worstAdviser.upt?.toString() || '');
    })()
  } : null;

  const loading = advisersLoading || metricsLoading;
  const error = advisersError || metricsError;

  if (error) {
    return (
      <div className="p-8 bg-destructive/10 rounded-lg border border-destructive/30">
        <h3 className="text-destructive font-semibold mb-2">Error</h3>
        <p className="text-destructive/80">{error}</p>
        <button
          onClick={() => {
            fetchAdvisers(cutoffDate, true);
            fetchMetrics();
          }}
          className="mt-4 px-4 py-2 bg-primary/10 hover:bg-primary/20 text-primary rounded-lg transition-colors"
        >
          Reintentar
        </button>
      </div>
    );
  }

  // Solo la primera carga reemplaza la página; al volver o refrescar se muestran los datos que ya hay
  if (loading && advisers.length === 0) {
    return (
      <div className="p-6 bg-background min-h-screen space-y-8">
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-6">
          {[0, 1].map((i) => (
            <div
              key={i}
              className="animate-pulse rounded-[1.4rem] p-6"
              style={{ background: 'var(--s-card)', border: '1px solid var(--b-line)', height: 160 }}
            />
          ))}
        </div>
        <div
          className="animate-pulse rounded-[1.4rem]"
          style={{ background: 'var(--s-card)', border: '1px solid var(--b-line)', height: 480 }}
        />
        <AdviserTableSkeleton rows={8} />
      </div>
    );
  }

  return (
    <div className="p-6 bg-background min-h-screen space-y-8">
      <FeaturedAdvisersSection bestAdviser={bestAdviserAsAdviser} worstAdviser={worstAdviserAsAdviser} />
      <AdvisersPerformanceChart advisers={sortedAdvisers} />
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-8">
        <AdvisersListSection advisers={sortedAdvisers} />
      </div>
    </div>
  );
};
