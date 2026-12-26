import { ReactNode } from 'react';
import { motion } from 'framer-motion';

const R = 48;
const C = 2 * Math.PI * R;
const ARC = C * (210 / 360);

interface Props {
  children: ReactNode;
  accent?: string;
  index?: number;
  className?: string;
  as?: 'section' | 'div';
  labelledBy?: string;
  /** false = sin brillo al pasar el mouse (contenedores grandes con contenido interactivo, como el mapa). */
  hover?: boolean;
}

/** Superficie de las tarjetas del dashboard (DashboardCard): borde, aurora al pasar el mouse y arco orbital. */
export function Panel({ children, accent = '#34d399', index = 0, className = '', as = 'section', labelledBy, hover = true }: Props) {
  const Tag = as === 'section' ? motion.section : motion.div;
  return (
    <Tag aria-labelledby={labelledBy}
      initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.45, delay: index * 0.07, ease: 'easeOut' }}
      whileHover={hover ? 'hover' : undefined}
      className={`relative overflow-hidden rounded-[1.4rem] ${className}`}
      style={{ background: 'var(--s-card)', border: '1px solid var(--b-line)', boxShadow: '0 1px 3px oklch(0 0 0 / 0.06)' }}>
      <motion.div className="pointer-events-none absolute inset-0" initial={{ opacity: 0 }}
        variants={{ hover: { opacity: 1, transition: { duration: 0.5 } } }}
        style={{ background: `radial-gradient(ellipse 75% 55% at 10% 110%, ${accent}18 0%, transparent 65%)` }} />
      <svg className="pointer-events-none absolute right-0 top-0" width="88" height="88" viewBox="0 0 88 88" fill="none" aria-hidden="true">
        <circle cx="88" cy="0" r={R} stroke={accent} strokeWidth="1" strokeDasharray={`${ARC} ${C}`} strokeLinecap="round" opacity="0.18" />
      </svg>
      <div className="relative z-10 h-full">{children}</div>
    </Tag>
  );
}

/** Título de sección con el mismo micro-rótulo que las tarjetas del dashboard. */
export function PanelTitle({ id, eyebrow, children }: { id: string; eyebrow: string; children: ReactNode }) {
  return (
    <div>
      <p className="mb-1 text-[10px] font-black uppercase tracking-[0.22em]" style={{ color: 'var(--t-micro)' }}>{eyebrow}</p>
      <h2 id={id} className="text-lg font-black tracking-tight" style={{ color: 'var(--t-primary)' }}>{children}</h2>
    </div>
  );
}
