import { FormEvent, useEffect, useState } from 'react';
import { manageCommissionUseCase, notificationService } from '../../../core/instances/instances';
import { CommissionConfig } from '../../../core/domain/admin/Admin';
import { cardCls, ConfirmDialog, Field, inputCls, notifyError, primaryBtn, ghostBtn, useList } from './AdminUi';

const load = () => manageCommissionUseCase.get();
const inRange = (n: number) => !Number.isNaN(n) && n >= 0 && n <= 100;

export function CommissionTab() {
  const [cfg, reload] = useList(load);
  const [base, setBase] = useState('');
  const [threshold, setThreshold] = useState('');
  const [confirming, setConfirming] = useState(false);

  useEffect(() => {
    if (cfg) { setBase(String(cfg.basePct)); setThreshold(String(cfg.thresholdPct)); }
  }, [cfg]);

  const save = async (e: FormEvent) => {
    e.preventDefault();
    if (!inRange(Number(base)) || !inRange(Number(threshold)) || !base.trim() || !threshold.trim())
      return notificationService.showError('Los valores deben estar entre 0 y 100');
    try {
      await manageCommissionUseCase.update(Number(base), Number(threshold));
      notificationService.showSuccess('Configuración guardada');
      reload();
    } catch (err) { notifyError(err); }
  };

  const applyAll = async () => {
    try {
      await manageCommissionUseCase.applyToAll();
      notificationService.showSuccess('Umbral global aplicado a todas las tiendas');
      reload();
    } catch (err) { notifyError(err); }
    setConfirming(false);
  };

  const own: CommissionConfig['storesWithOwnThreshold'] = cfg?.storesWithOwnThreshold ?? [];

  return (
    <div className={`${cardCls} space-y-4`}>
      <form onSubmit={save} className="grid gap-3 sm:grid-cols-2">
        <Field label="Comisión base (%)"><input className={inputCls} inputMode="decimal" value={base} onChange={(e) => setBase(e.target.value)} /></Field>
        <Field label="Umbral global de cumplimiento (%)"><input className={inputCls} inputMode="decimal" value={threshold} onChange={(e) => setThreshold(e.target.value)} /></Field>
        <div className="sm:col-span-2 flex justify-end"><button type="submit" className={primaryBtn}>Guardar</button></div>
      </form>
      <div className="border-t border-slate-200 dark:border-white/5 pt-4 text-sm text-slate-700 dark:text-slate-200">
        <p className="mb-2">Tiendas con umbral propio: {own.length === 0 ? 'ninguna' : own.map((s) => `${s.name} (${s.commissionThresholdPct}%)`).join(', ')}</p>
        <button className={ghostBtn} disabled={own.length === 0} onClick={() => setConfirming(true)}>Aplicar umbral global a todas</button>
      </div>
      {confirming && (
        <ConfirmDialog title="Aplicar umbral global"
          message={`Se quitará el umbral propio de ${own.length} tienda(s); todas usarán el umbral global. No se puede deshacer automáticamente.`}
          onConfirm={applyAll} onCancel={() => setConfirming(false)} />
      )}
    </div>
  );
}
