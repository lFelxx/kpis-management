import { motion } from 'framer-motion';
import { FaCalendarAlt, FaChartPie } from 'react-icons/fa';
import { StoreOverview } from '../../../core/domain/Overview/Overview';
import { formatCurrency, formatPercentage } from '../../lib/format';
import { achievementTone } from './storeTone';

const RING_R = 54;
const RING_C = 2 * Math.PI * RING_R;

interface Props {
  store: StoreOverview;
  onOpen: (path: '/dashboard' | '/schedule') => void;
  /** Columna angosta (al lado del mapa): todo apilado. */
  compact?: boolean;
}

/** Detalle de una tienda: anillo de cumplimiento, cifras clave y accesos a su dashboard y horario. */
export function StoreDetail({ store, onOpen, compact = false }: Props) {
  const t = store.totals;
  const tone = achievementTone(t.achievementPct);
  const missing = Math.max(t.goalToDate - t.sales, 0);
  const projection = t.projectedSales == null ? 'Sin proyección'
    : `${formatCurrency(t.projectedSales)}${t.projectedAchievementPct != null ? ` · ${formatPercentage(t.projectedAchievementPct)}` : ''}`;

  return (
    <div role="region" aria-label={`Detalle de ${store.storeName}`} className={`grid items-center gap-6 sm:grid-cols-[auto_1fr] ${compact ? 'lg:grid-cols-1' : ''}`}>
      <AchievementRing pct={t.achievementPct} color={tone.color} label={tone.label} />

      <div className="space-y-5">
        <dl className={`grid grid-cols-2 gap-3 ${compact ? 'md:grid-cols-4 lg:grid-cols-2' : 'xl:grid-cols-4'}`}>
          <Stat label="Venta" value={formatCurrency(t.sales)} />
          <Stat label="Meta a la fecha" value={formatCurrency(t.goalToDate)} />
          <Stat label="Falta para la meta" value={remainingLabel(t.goalToDate, missing)} accent={t.goalToDate > 0 && missing === 0 ? tone.color : undefined} />
          <Stat label="Proyección de cierre" value={projection} />
        </dl>
        <div className={compact ? 'grid grid-cols-2 gap-2' : 'flex flex-wrap gap-2'}>
          <button type="button" className="btn-primary flex items-center justify-center gap-2 whitespace-nowrap" onClick={() => onOpen('/dashboard')}>
            <FaChartPie aria-hidden="true" /> Abrir dashboard
          </button>
          <button type="button" className="btn-glass flex items-center justify-center gap-2 whitespace-nowrap" onClick={() => onOpen('/schedule')}>
            <FaCalendarAlt aria-hidden="true" /> Ver horario
          </button>
        </div>
      </div>
    </div>
  );
}

/** Sin meta cargada no hay nada que "cumplir": decirlo evita un "Meta cumplida" falso con $0 de $0. */
function remainingLabel(goal: number, missing: number) {
  if (goal <= 0) return 'Sin meta cargada';
  return missing > 0 ? formatCurrency(missing) : 'Meta cumplida';
}

function AchievementRing({ pct, color, label }: { pct: number; color: string; label: string }) {
  const filled = RING_C * Math.min(pct, 100) / 100;
  return (
    <div className="relative mx-auto h-36 w-36 shrink-0">
      <svg viewBox="0 0 128 128" className="h-full w-full -rotate-90" aria-hidden="true">
        <circle cx="64" cy="64" r={RING_R} stroke="var(--b-subtle)" strokeWidth="10" fill="none" />
        <motion.circle cx="64" cy="64" r={RING_R} stroke={color} strokeWidth="10" fill="none" strokeLinecap="round"
          strokeDasharray={RING_C} initial={{ strokeDashoffset: RING_C }} animate={{ strokeDashoffset: RING_C - filled }}
          transition={{ duration: 0.9, ease: 'easeOut' }} style={{ filter: `drop-shadow(0 0 6px ${color}66)` }} />
      </svg>
      <div className="absolute inset-0 flex flex-col items-center justify-center">
        <span className="text-2xl font-black tracking-tighter" style={{ color, fontVariantNumeric: 'tabular-nums' }}>{formatPercentage(pct)}</span>
        <span className="text-[10px] font-black uppercase tracking-[0.18em]" style={{ color: 'var(--t-micro)' }}>{label}</span>
      </div>
    </div>
  );
}

function Stat({ label, value, accent }: { label: string; value: string; accent?: string }) {
  return (
    <div className="rounded-2xl p-3" style={{ background: 'var(--s-subtle)', border: '1px solid var(--b-subtle)' }}>
      <dt className="text-[10px] font-black uppercase tracking-[0.16em]" style={{ color: 'var(--t-micro)' }}>{label}</dt>
      <dd className="mt-1 truncate text-sm font-black" title={value} style={{ color: accent ?? 'var(--t-primary)', fontVariantNumeric: 'tabular-nums' }}>{value}</dd>
    </div>
  );
}
