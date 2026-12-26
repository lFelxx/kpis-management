import { useState } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import { useSalesReportStore } from '../../stores/salesReport/salesReport.store';
import { useAdviserInsights } from '../../hooks/useAdviserInsights';
import { EMERALD } from './constants';
import { SimulatorTab } from './SimulatorTab';
import { GEMINI_PURPLE, AiInsightTab } from './AiInsightTab';
import { ClosingTab } from './ProjectionSection';
import { PatternsTab } from './PatternsSection';

// ── Detail panel ──────────────────────────────────────────────────────────────

export type DetailTab = 'closing' | 'patterns' | 'simulator' | 'ai';


export function AdviserDetailPanel({
  adviserId, adviserName, year, month, onClose, onScrollToPlan,
}: { adviserId: number; adviserName: string; year: number; month: number; onClose: () => void; onScrollToPlan: () => void }) {
  const [activeTab, setActiveTab] = useState<DetailTab>('closing');
  const detail = useAdviserInsights(adviserId, year, month);
  const { reports } = useSalesReportStore();
  const starReport = reports.find(r => r.adviserId === adviserId);
  const starProductSku = starReport?.starProductSku ?? null;
  const starProductQty = starReport?.starProductQty ?? null;

  const tabs: { key: DetailTab; label: string }[] = [
    { key: 'closing',   label: 'Proyección' },
    { key: 'patterns',  label: 'Patrones'   },
    { key: 'simulator', label: 'Simulador'  },
    { key: 'ai',        label: '✦ IA'       },
  ];

  return (
    <motion.div
      key={adviserId}
      initial={{ opacity: 0, x: 16 }}
      animate={{ opacity: 1, x: 0 }}
      exit={{ opacity: 0, x: 16 }}
      transition={{ duration: 0.3, ease: 'easeOut' }}
      className="rounded-2xl overflow-hidden"
      style={{ background: 'var(--s-card)', border: '1px solid var(--b-subtle)' }}
    >
      {/* Header */}
      <div
        className="px-4 py-3 flex items-center justify-between"
        style={{ borderBottom: '1px solid var(--b-subtle)', background: `${EMERALD}06` }}
      >
        <div>
          <div className="text-[9px] font-black uppercase tracking-[0.3em]" style={{ color: `${EMERALD}70` }}>
            Análisis individual
          </div>
          <div className="font-black text-sm" style={{ color: 'var(--t-primary)' }}>{adviserName}</div>
        </div>
        <button
          onClick={onClose}
          className="w-7 h-7 rounded-lg flex items-center justify-center cursor-pointer"
          style={{ color: 'var(--t-muted)', background: 'var(--s-subtle)' }}
        >
          <svg width="10" height="10" viewBox="0 0 10 10" fill="none">
            <path d="M1 1l8 8M9 1L1 9" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" />
          </svg>
        </button>
      </div>

      {/* Tabs */}
      <div className="flex px-3 pt-3 gap-1">
        {tabs.map((tab) => {
          const isAi   = tab.key === 'ai';
          const accent = isAi ? GEMINI_PURPLE : EMERALD;
          const active = activeTab === tab.key;
          return (
            <button
              key={tab.key}
              onClick={() => setActiveTab(tab.key)}
              className="flex-1 py-1.5 rounded-lg text-[10px] font-black uppercase tracking-wide cursor-pointer transition-all duration-200"
              style={{
                color:      active ? accent : isAi ? `${GEMINI_PURPLE}90` : 'var(--t-muted)',
                background: active ? `${accent}18` : 'transparent',
                border:     `1px solid ${active ? `${accent}35` : isAi ? `${GEMINI_PURPLE}20` : 'transparent'}`,
              }}
            >
              {tab.label}
            </button>
          );
        })}
      </div>

      {/* Content */}
      <div className="p-4">
        <AnimatePresence mode="wait">
          {activeTab === 'closing' && (
            <motion.div key="closing"
              initial={{ opacity: 0, y: 6 }} animate={{ opacity: 1, y: 0 }} exit={{ opacity: 0, y: -6 }}
              transition={{ duration: 0.2 }}
            >
              <ClosingTab detail={detail} />
            </motion.div>
          )}
          {activeTab === 'patterns' && (
            <motion.div key="patterns"
              initial={{ opacity: 0, y: 6 }} animate={{ opacity: 1, y: 0 }} exit={{ opacity: 0, y: -6 }}
              transition={{ duration: 0.2 }}
            >
              <PatternsTab detail={detail} starProductSku={starProductSku} starProductQty={starProductQty} />
            </motion.div>
          )}
          {activeTab === 'simulator' && (
            <motion.div key="simulator"
              initial={{ opacity: 0, y: 6 }} animate={{ opacity: 1, y: 0 }} exit={{ opacity: 0, y: -6 }}
              transition={{ duration: 0.2 }}
            >
              <SimulatorTab detail={detail} />
            </motion.div>
          )}
          {activeTab === 'ai' && (
            <motion.div key="ai"
              initial={{ opacity: 0, y: 6 }} animate={{ opacity: 1, y: 0 }} exit={{ opacity: 0, y: -6 }}
              transition={{ duration: 0.2 }}
            >
              <AiInsightTab adviserId={adviserId} year={year} month={month} />
            </motion.div>
          )}
        </AnimatePresence>
      </div>

      {/* Ghost button → scroll to plan */}
      <div className="px-4 pb-4">
        <motion.button
          onClick={onScrollToPlan}
          whileHover={{ scale: 1.01 }}
          whileTap={{ scale: 0.98 }}
          className="w-full py-2.5 rounded-xl text-[10px] font-black uppercase tracking-[0.25em] cursor-pointer flex items-center justify-center gap-2"
          style={{
            color:      `${EMERALD}90`,
            background: `${EMERALD}08`,
            border:     `1px solid ${EMERALD}20`,
            transition: 'background 0.2s, border-color 0.2s',
          }}
          onMouseEnter={e => {
            (e.currentTarget as HTMLButtonElement).style.background    = `${EMERALD}14`;
            (e.currentTarget as HTMLButtonElement).style.borderColor   = `${EMERALD}40`;
          }}
          onMouseLeave={e => {
            (e.currentTarget as HTMLButtonElement).style.background    = `${EMERALD}08`;
            (e.currentTarget as HTMLButtonElement).style.borderColor   = `${EMERALD}20`;
          }}
        >
          Plan de acción
          <svg width="11" height="11" viewBox="0 0 12 12" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round">
            <polyline points="2,4 6,8 10,4" />
          </svg>
        </motion.button>
      </div>
    </motion.div>
  );
}
