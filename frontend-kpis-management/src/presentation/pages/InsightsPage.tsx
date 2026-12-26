import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import { FaExclamationTriangle } from 'react-icons/fa';
import { useStoreClosing } from '../hooks/useStoreClosing';
import { usePredictionStore } from '../stores/prediction/prediction.store';
import { useSalesReportStore } from '../stores/salesReport/salesReport.store';
import { AdviserProjection } from '../../core/domain/Prediction/StoreClosingPrediction';
import { EMERALD, AMBER, RISK_ORDER, RISK_CONFIG } from './insights/constants';
import { RadarIdle } from './insights/shared';
import { DailyBarChart } from './insights/charts';
import { AdviserPlanSection } from './insights/PlanSection';
import { StoreBreakdown, AdviserRow } from './insights/RiskSection';
import { StoreSummaryBar } from './insights/StoreSummaryBar';
import { AdviserDetailPanel } from './insights/AdviserDetailPanel';
import { WeeklyTopProductWidget } from './insights/WeeklyTopProductWidget';

// ── Page ──────────────────────────────────────────────────────────────────────

export const InsightsPage = () => {
  const now          = useMemo(() => new Date(), []);
  const currentYear  = now.getFullYear();
  const currentMonth = now.getMonth() + 1;
  const monthName    = now.toLocaleString('es-CO', { month: 'long' });

  const { storeClosing, loading } = useStoreClosing(currentYear, currentMonth);
  const { selectedAdviserId, selectAdviser, adviserDetail } = usePredictionStore();
  const { summary, fetchReports } = useSalesReportStore();

  useEffect(() => { fetchReports(currentYear, currentMonth); }, [currentYear, currentMonth]);

  const noGoal   = storeClosing !== null && storeClosing.storeGoal === 0;
  const noSales  = storeClosing !== null && storeClosing.projectedStoreSales === 0;
  const notReady = noGoal || noSales;

  const planRef              = useRef<HTMLDivElement>(null);
  const [isPulsing, setIsPulsing]   = useState(false);
  const [isPlanOpen, setIsPlanOpen] = useState(false);

  // Colapsar el plan al cambiar de asesor
  useEffect(() => { setIsPlanOpen(false); }, [selectedAdviserId]);

  const handleScrollToPlan = useCallback(() => {
    setIsPlanOpen(true);
    // Dar un tick para que el DOM se expanda antes de scrollear
    setTimeout(() => {
      planRef.current?.scrollIntoView({ behavior: 'smooth', block: 'start' });
      setTimeout(() => {
        setIsPulsing(true);
        setTimeout(() => setIsPulsing(false), 1400);
      }, 600);
    }, 50);
  }, []);

  useEffect(() => { window.scrollTo(0, 0); }, []);

  const sortedAdvisers = useMemo(() => {
    if (!storeClosing || notReady) return [];
    return [...storeClosing.adviserProjections].sort(
      (a, b) => RISK_ORDER.indexOf(a.riskLevel) - RISK_ORDER.indexOf(b.riskLevel)
    );
  }, [storeClosing, notReady]);

  const selectedAdviser = sortedAdvisers.find(a => a.adviserId === selectedAdviserId) ?? null;

  const handleSelectAdviser = (adviser: AdviserProjection) => {
    selectAdviser(selectedAdviserId === adviser.adviserId ? null : adviser.adviserId);
  };

  return (
    <div className="max-w-7xl mx-auto px-4 py-6 md:px-6 md:py-8">

      {/* Header */}
      <motion.div
        initial={{ opacity: 0, y: -8 }} animate={{ opacity: 1, y: 0 }}
        transition={{ duration: 0.4 }} className="mb-6"
      >
        <div className="flex items-center gap-2 mb-1">
          <span className="relative flex h-2 w-2 shrink-0">
            <span className="animate-ping absolute inline-flex h-full w-full rounded-full opacity-75" style={{ background: EMERALD }} />
            <span className="relative inline-flex rounded-full h-2 w-2" style={{ background: EMERALD }} />
          </span>
          <span className="text-[9px] font-black uppercase tracking-[0.35em]" style={{ color: `${EMERALD}80` }}>
            Análisis estadístico · Estadísticas predictivas
          </span>
        </div>
        <h1 className="text-2xl md:text-3xl font-black tracking-tight" style={{ color: 'var(--t-primary)' }}>
          Inteligencia de ventas
        </h1>
        <p className="text-sm mt-1" style={{ color: 'var(--t-muted)' }}>
          Proyecciones para el mes actual · {now.toLocaleString('es-CO', { month: 'long', year: 'numeric' })}
        </p>
      </motion.div>

      {/* Store summary */}
      <motion.div initial={{ opacity: 0, y: 8 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: 0.4, delay: 0.1 }}>
        <StoreSummaryBar year={currentYear} month={currentMonth} />
      </motion.div>

      {/* Store breakdown */}
      {!loading && storeClosing && !notReady && storeClosing.adviserProjections.length > 0 && (
        <StoreBreakdown storeClosing={storeClosing} />
      )}

      {/* Weekly top product */}
      {summary?.weeklyTopProductSku && summary.weeklyTopProductQty != null && (
        <WeeklyTopProductWidget sku={summary.weeklyTopProductSku} qty={summary.weeklyTopProductQty} />
      )}

      {/* Not-ready notice */}
      {!loading && notReady && (
        <motion.div
          initial={{ opacity: 0, y: 6 }} animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.35, delay: 0.15 }}
          className="rounded-2xl px-5 py-5 mb-4 flex gap-4 items-start"
          style={{ background: 'oklch(0.13 0.025 210 / 0.95)', border: `1px solid ${AMBER}30` }}
        >
          <FaExclamationTriangle size={18} style={{ color: AMBER, flexShrink: 0, marginTop: 2 }} />
          <div className="flex flex-col gap-1">
            <span className="text-sm font-black" style={{ color: AMBER }}>
              {noGoal ? `Meta de ${monthName} no configurada` : `Sin ventas registradas en ${monthName}`}
            </span>
            <span className="text-xs leading-relaxed" style={{ color: 'var(--t-muted)' }}>
              {noGoal
                ? `Configura la meta de ${monthName} en la sección de asesores para activar las proyecciones.`
                : `Sube el primer CSV de ${monthName} para calcular el ritmo de ventas y proyectar el cierre.`}
            </span>
          </div>
        </motion.div>
      )}

      {/* Main grid */}
      <div className={`grid gap-4 ${selectedAdviser ? 'md:grid-cols-[1fr_390px]' : 'grid-cols-1'}`}>

        {/* Risk matrix */}
        <motion.div
          initial={{ opacity: 0, y: 8 }} animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.4, delay: 0.15 }}
          className="rounded-2xl overflow-hidden"
          style={{ background: 'var(--s-card)', border: '1px solid var(--b-subtle)' }}
        >
          <div className="px-4 py-3 flex items-center justify-between" style={{ borderBottom: '1px solid var(--b-subtle)' }}>
            <div>
              <div className="text-[9px] font-black uppercase tracking-[0.3em]" style={{ color: `${EMERALD}70` }}>
                Matriz de riesgo
              </div>
              <div className="font-black text-sm" style={{ color: 'var(--t-primary)' }}>Todos los asesores</div>
            </div>
            <span className="text-[9px] font-black px-2 py-0.5 rounded-full"
              style={{ background: `${EMERALD}12`, color: EMERALD, border: `1px solid ${EMERALD}25` }}>
              {sortedAdvisers.length} asesores
            </span>
          </div>

          <div className="p-2">
            {loading && (
              <div className="space-y-2 p-2 animate-pulse">
                {[...Array(4)].map((_, i) => (
                  <div key={i} className="h-16 rounded-xl" style={{ background: 'var(--s-subtle)' }} />
                ))}
              </div>
            )}

            {!loading && sortedAdvisers.length === 0 && (
              <div className="flex flex-col items-center gap-3 py-12">
                <RadarIdle />
                <span className="text-sm font-bold" style={{ color: 'var(--t-muted)' }}>
                  {notReady ? `Pendiente de datos de ${monthName}` : 'Sin datos de proyección'}
                </span>
              </div>
            )}

            {sortedAdvisers.map((adviser) => (
              <AdviserRow
                key={adviser.adviserId}
                adviser={adviser}
                isSelected={selectedAdviserId === adviser.adviserId}
                onClick={() => handleSelectAdviser(adviser)}
              />
            ))}
          </div>
        </motion.div>

        {/* Detail panel */}
        <AnimatePresence>
          {selectedAdviser && (
            <motion.div
              key={selectedAdviser.adviserId}
              initial={{ opacity: 0, x: 20 }} animate={{ opacity: 1, x: 0 }}
              exit={{ opacity: 0, x: 20 }} transition={{ duration: 0.3, ease: 'easeOut' }}
            >
              <AdviserDetailPanel
                adviserId={selectedAdviser.adviserId}
                adviserName={selectedAdviser.adviserName}
                year={currentYear}
                month={currentMonth}
                onClose={() => selectAdviser(null)}
                onScrollToPlan={handleScrollToPlan}
              />
            </motion.div>
          )}
        </AnimatePresence>
      </div>

      {/* Plan section — full-width, below grid */}
      <AnimatePresence>
        {selectedAdviser && (
          <div ref={planRef}>
            <AdviserPlanSection
              key={selectedAdviser.adviserId}
              adviserId={selectedAdviser.adviserId}
              adviserName={selectedAdviser.adviserName}
              riskLevel={selectedAdviser.riskLevel}
              year={currentYear}
              month={currentMonth}
              isPulsing={isPulsing}
              isOpen={isPlanOpen}
              onOpen={() => setIsPlanOpen(o => !o)}
            />
          </div>
        )}
      </AnimatePresence>

      {/* Daily bar chart — visible when adviser selected */}
      <AnimatePresence>
        {selectedAdviser && (
          <motion.div
            initial={{ opacity: 0, y: 16 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: 16 }}
            transition={{ duration: 0.35, ease: 'easeOut' }}
            className="mt-4"
          >
            {adviserDetail.loadingClosing && (
              <div className="h-48 rounded-2xl animate-pulse" style={{ background: 'var(--s-card)' }} />
            )}
            {!adviserDetail.loadingClosing && adviserDetail.closing && adviserDetail.closing.daysInMonth > 0 && (
              <DailyBarChart
                dailySales={adviserDetail.closing.dailySalesByDay}
                historicalDailyRate={adviserDetail.closing.historicalDailyRate}
                daysInMonth={adviserDetail.closing.daysInMonth}
                adviserName={selectedAdviser.adviserName}
                color={RISK_CONFIG[selectedAdviser.riskLevel].color}
              />
            )}
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  );
};
