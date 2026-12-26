import { useAdviserInsights } from '../../hooks/useAdviserInsights';
import { formatCurrency } from '../../lib/format';
import { EMERALD, AMBER, RED, ALERT_CONFIG } from './constants';
import { Tooltip, RadialGauge, ScoreBar, ConfidenceMeter, TabSkeleton, TabEmpty } from './shared';
import { TrendBadge } from './TrendSection';

// ── Tab: Closing ──────────────────────────────────────────────────────────────

export function ClosingTab({ detail }: { detail: ReturnType<typeof useAdviserInsights> }) {
  if (detail.loadingClosing || detail.loadingRisk) return <TabSkeleton />;
  if (!detail.closing && !detail.risk) return <TabEmpty label="No hay proyección disponible" />;

  const closing = detail.closing;
  const risk    = detail.risk;
  const pct     = closing?.projectedAchievementPct ?? 0;
  const gaugeColor = pct >= 80 ? EMERALD : pct >= 60 ? AMBER : RED;
  const alertCfg = ALERT_CONFIG[risk?.alertLevel ?? 'safe'];

  return (
    <div className="space-y-4">

      {/* Gauge hero */}
      {closing && (
        <div className="flex items-center gap-4">
          <RadialGauge pct={pct} color={gaugeColor} size={88} label="CUMPL." />
          <div className="flex-1">
            <div className="text-[9px] font-black uppercase tracking-[0.25em] mb-0.5" style={{ color: 'var(--t-micro)' }}>
              Vendido hasta hoy
            </div>
            <div className="text-base font-black leading-tight" style={{ color: 'var(--t-primary)' }}>
              {formatCurrency(closing.currentSales)}
            </div>
            <div className="text-[9px] font-black uppercase tracking-[0.25em] mt-2 mb-0.5" style={{ color: 'var(--t-micro)' }}>
              Proyección de cierre
            </div>
            <div className="text-lg font-black leading-tight" style={{ color: gaugeColor }}>
              {formatCurrency(closing.projectedSales)}
            </div>
            <div className="mt-2">
              <div className="text-[9px] mb-1 flex items-center" style={{ color: 'var(--t-micro)' }}>
                Confianza
                <Tooltip text="Qué tan fiable es la proyección según el historial disponible. Alta = más datos históricos. Baja = pocos meses de referencia." />
              </div>
              <ConfidenceMeter level={closing.confidence} />
            </div>
            <div className="mt-2 text-[9px]" style={{ color: 'var(--t-muted)' }}>
              {closing.daysRemaining === 0
                ? 'Mes cerrado'
                : `${closing.daysRemaining} días restantes`}
            </div>
          </div>
        </div>
      )}

      {/* Tendencia mensual */}
      {closing && closing.trendDirection !== undefined && (
        <TrendBadge pct={closing.trendMonthlyPct} direction={closing.trendDirection} />
      )}

      {/* Divider */}
      <div className="h-px" style={{ background: 'var(--b-subtle)' }} />

      {/* Risk section */}
      {risk && (
        <div className="space-y-3">
          {/* Alert badge */}
          <div className="flex items-center justify-between">
            <span className="text-[9px] font-black uppercase tracking-[0.25em] flex items-center" style={{ color: 'var(--t-micro)' }}>
              Nivel de alerta
              <Tooltip text="Clasificación del riesgo según la proyección de ventas al cierre del mes. Seguro ≥90%, Vigilar ≥80%, Alerta ≥70%, Crítico <70%." />
            </span>
            <span
              className="text-[10px] font-black px-2.5 py-0.5 rounded-full"
              style={{
                color: alertCfg.color,
                background: `${alertCfg.color}15`,
                border: `1px solid ${alertCfg.color}30`,
              }}
            >
              {alertCfg.label}
            </span>
          </div>

          {/* Risk score bar */}
          <div>
            <div className="flex justify-between mb-1">
              <span className="text-[9px] font-black uppercase tracking-[0.2em] flex items-center" style={{ color: 'var(--t-micro)' }}>
                Score de riesgo
                <Tooltip text="Índice de 0.0 a 1.0 que combina qué tan difícil es recuperar la meta (60%) y qué tan lejos está de ella (40%). 0.0 = sin riesgo, 1.0 = riesgo máximo." />
              </span>
            </div>
            <ScoreBar score={risk.riskScore} color={alertCfg.color} />
          </div>

          {/* Pace ratio */}
          <div className="flex items-center justify-between py-1.5" style={{ borderBottom: '1px solid var(--b-subtle)' }}>
            <span className="text-[10px] font-bold flex items-center" style={{ color: 'var(--t-muted)' }}>
              Pace ratio
              <Tooltip text="Cuántas veces más rápido debe vender el asesor para llegar al 80% de la meta. 1.0× = a su ritmo actual llega justo. 2.0× = necesita doblar su ritmo, casi imposible." />
            </span>
            <span className="text-[11px] font-black" style={{ color: risk.paceRatio >= 99 ? 'var(--t-micro)' : alertCfg.color }}>
              {risk.paceRatio >= 99 ? 'N/A' : `${risk.paceRatio.toFixed(2)}×`}
            </span>
          </div>

          <div className="flex items-center justify-between py-1.5" style={{ borderBottom: '1px solid var(--b-subtle)' }}>
            <span className="text-[10px] font-bold flex items-center" style={{ color: 'var(--t-muted)' }}>
              Días para actuar
              <Tooltip text="Días disponibles antes de que sea matemáticamente imposible recuperar el 80% de la meta, asumiendo que el asesor puede vender máximo el doble de su ritmo histórico." />
            </span>
            <span className="text-[11px] font-black" style={{ color: risk.daysToAct <= 2 ? RED : 'var(--t-primary)' }}>
              {risk.daysToAct}
            </span>
          </div>

          {/* Reason */}
          {risk.reason && (
            <div
              className="px-3 py-2.5 rounded-xl text-[10px] leading-relaxed"
              style={{ background: `${alertCfg.color}08`, border: `1px solid ${alertCfg.color}18`, color: 'var(--t-secondary)' }}
            >
              {risk.reason}
            </div>
          )}
        </div>
      )}
    </div>
  );
}
