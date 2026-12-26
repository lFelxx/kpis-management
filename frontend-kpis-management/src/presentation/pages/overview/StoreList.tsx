import { AnimatePresence, motion } from 'framer-motion';
import { FiChevronDown } from 'react-icons/fi';
import { StoreOverview } from '../../../core/domain/Overview/Overview';
import { formatCurrency, formatPercentage } from '../../lib/format';
import { StoreDetail } from './StoreDetail';
import { achievementTone } from './storeTone';

interface Props {
  stores: StoreOverview[];
  selectedId: number | null;
  onSelect: (id: number | null) => void;
  onOpen: (id: number, path: '/dashboard' | '/schedule') => void;
}

/** Ranking por cumplimiento; cada tienda se despliega en su detalle (una a la vez). */
export function StoreList({ stores, selectedId, onSelect, onOpen }: Props) {
  return (
    <ol aria-label="Tiendas" className="divide-y" style={{ borderColor: 'var(--b-subtle)' }}>
      {stores.map((s, i) => {
        const tone = achievementTone(s.totals.achievementPct);
        const open = s.storeId === selectedId;
        return (
          <li key={s.storeId} style={{ borderColor: 'var(--b-subtle)' }}>
            <button type="button" aria-expanded={open} onClick={() => onSelect(open ? null : s.storeId)}
              className="group grid w-full grid-cols-[2rem_1fr_auto] items-center gap-4 px-5 py-4 text-left transition-colors hover:bg-[var(--s-subtle)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-inset focus-visible:ring-emerald-400">
              <span className="text-sm font-black" style={{ color: 'var(--t-micro)', fontVariantNumeric: 'tabular-nums' }}>{i + 1}</span>
              <span className="min-w-0">
                <span className="flex items-baseline justify-between gap-3">
                  <span className="truncate font-bold" style={{ color: 'var(--t-primary)' }}>{s.storeName}</span>
                  <span className="shrink-0 text-xs" style={{ color: 'var(--t-muted)' }}>
                    {formatCurrency(s.totals.sales)} <span className="hidden sm:inline">de {formatCurrency(s.totals.goalToDate)}</span>
                  </span>
                </span>
                <span className="mt-2 block h-1.5 overflow-hidden rounded-full" style={{ background: 'var(--s-subtle)' }} aria-hidden="true">
                  <motion.span className="block h-full rounded-full" style={{ background: tone.color, boxShadow: `0 0 8px ${tone.color}80` }}
                    initial={{ width: 0 }} animate={{ width: `${Math.min(s.totals.achievementPct, 100)}%` }}
                    transition={{ duration: 0.7, delay: 0.1 + i * 0.04, ease: 'easeOut' }} />
                </span>
              </span>
              <span className="flex items-center gap-3">
                <span className="w-16 text-right text-sm font-black" style={{ color: tone.color, fontVariantNumeric: 'tabular-nums' }}>
                  {formatPercentage(s.totals.achievementPct)}
                </span>
                <FiChevronDown aria-hidden="true" className={`transition-transform duration-300 ${open ? 'rotate-180' : ''}`} style={{ color: 'var(--t-muted)' }} />
              </span>
            </button>
            <AnimatePresence initial={false}>
              {open && (
                <motion.div key="detail" initial={{ height: 0, opacity: 0 }} animate={{ height: 'auto', opacity: 1 }} exit={{ height: 0, opacity: 0 }}
                  transition={{ duration: 0.3, ease: 'easeOut' }} className="overflow-hidden">
                  <div className="mx-5 mb-5 rounded-[1.2rem] p-5" style={{ background: 'var(--s-card-raised)', border: '1px solid var(--b-subtle)' }}>
                    <StoreDetail store={s} onOpen={(path) => onOpen(s.storeId, path)} />
                  </div>
                </motion.div>
              )}
            </AnimatePresence>
          </li>
        );
      })}
    </ol>
  );
}
