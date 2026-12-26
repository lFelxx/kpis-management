import { ReactNode, useCallback, useEffect, useState } from 'react';
import { motion } from 'framer-motion';
import { notificationService } from '../../../core/instances/instances';

export const inputCls =
  'w-full rounded-2xl border border-[color:var(--b-line)] bg-[var(--s-card-raised)] px-3 py-2 text-sm text-[color:var(--t-primary)] focus:outline-none focus:ring-2 focus:ring-emerald-500/50';
export const primaryBtn =
  'rounded-2xl bg-emerald-600 hover:bg-emerald-500 text-white text-sm font-semibold px-4 py-2 disabled:opacity-50';
export const ghostBtn =
  'rounded-2xl border border-[color:var(--b-line)] text-sm px-3 py-1.5 text-[color:var(--t-secondary)] hover:bg-[var(--s-subtle)] disabled:opacity-40';
export const cardCls =
  'rounded-[1.4rem] bg-[var(--s-card)] border border-[color:var(--b-line)] shadow-sm p-5';

/** Muestra el mensaje del backend tal cual (400/403/409); nunca un "error" genérico si lo hay. */
export const notifyError = (e: unknown) =>
  notificationService.showError(e instanceof Error && e.message ? e.message : 'Ocurrió un error inesperado');

/** Carga una lista al montar y expone reload. */
export function useList<T>(load: () => Promise<T>) {
  const [data, setData] = useState<T | null>(null);
  const reload = useCallback(() => load().then(setData).catch(notifyError), [load]);
  useEffect(() => { reload(); }, [reload]);
  return [data, reload] as const;
}

export function Modal({ title, children }: { title: string; children: ReactNode }) {
  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 backdrop-blur-sm p-4">
      <motion.div
        role="dialog" aria-modal="true" aria-label={title}
        initial={{ opacity: 0, scale: 0.96 }} animate={{ opacity: 1, scale: 1 }}
        className="w-full max-w-md rounded-[1.4rem] bg-[var(--s-card)] border border-[color:var(--b-line)] shadow-2xl p-6 space-y-4"
      >
        <h3 className="text-lg font-bold text-[color:var(--t-primary)]">{title}</h3>
        {children}
      </motion.div>
    </div>
  );
}

export function ConfirmDialog({ title, message, onConfirm, onCancel }: {
  title: string; message: string; onConfirm: () => void; onCancel: () => void;
}) {
  return (
    <Modal title={title}>
      <p className="text-sm text-[color:var(--t-secondary)]">{message}</p>
      <div className="flex justify-end gap-2">
        <button className={ghostBtn} onClick={onCancel}>Cancelar</button>
        <button className={primaryBtn} onClick={onConfirm}>Confirmar</button>
      </div>
    </Modal>
  );
}

export function Field({ label, children }: { label: string; children: ReactNode }) {
  return (
    <label className="block space-y-1 text-sm text-[color:var(--t-secondary)]">
      <span>{label}</span>
      {children}
    </label>
  );
}

export const StatusBadge = ({ active }: { active: boolean }) => (
  <span className={`rounded-full px-2 py-0.5 text-xs ${active ? 'bg-emerald-500/15 text-emerald-600' : 'bg-slate-500/15 text-slate-500'}`}>
    {active ? 'Activo' : 'Inactivo'}
  </span>
);
