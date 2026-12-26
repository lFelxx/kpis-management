import { FormEvent, useState } from 'react';
import { manageStoresUseCase, manageZonesUseCase, notificationService } from '../../../core/instances/instances';
import { AdminStore, formatCoordinates, parseCoordinates } from '../../../core/domain/admin/Admin';
import { cardCls, ConfirmDialog, Field, ghostBtn, inputCls, Modal, notifyError, primaryBtn, StatusBadge, useList } from './AdminUi';

const loadStores = () => manageStoresUseCase.list();
const loadZones = () => manageZonesUseCase.list();

type Draft = Partial<AdminStore> & { threshold?: string; location?: string };

export function StoresTab() {
  const [stores, reload] = useList(loadStores);
  const [zones] = useList(loadZones);
  const [editing, setEditing] = useState<Draft | null>(null);
  const [toDeactivate, setToDeactivate] = useState<AdminStore | null>(null);

  const open = (s?: AdminStore) =>
    setEditing(s
      ? { ...s, threshold: s.commissionThresholdPct == null ? '' : String(s.commissionThresholdPct), location: formatCoordinates(s) }
      : { threshold: '', location: '' });

  const save = async (e: FormEvent) => {
    e.preventDefault();
    const d = editing!;
    if (!d.code?.trim() || !d.name?.trim()) return notificationService.showError('Código y nombre son obligatorios');
    const pct = d.threshold?.trim() ? Number(d.threshold) : null;
    if (pct !== null && (Number.isNaN(pct) || pct < 0 || pct > 100)) return notificationService.showError('El umbral debe estar entre 0 y 100');
    const coordinates = parseCoordinates(d.location ?? '');
    if (!coordinates) return notificationService.showError('La ubicación debe ser "latitud, longitud", por ejemplo 4.6097, -74.0817');
    const input = { code: d.code, name: d.name, zoneId: d.zoneId ?? null, commissionThresholdPct: pct, status: d.status, ...coordinates };
    try {
      if (d.id) await manageStoresUseCase.update(d.id, input);
      else await manageStoresUseCase.create(input);
      notificationService.showSuccess('Tienda guardada');
      setEditing(null);
      reload();
    } catch (err) { notifyError(err); }
  };

  const deactivate = async () => {
    try {
      await manageStoresUseCase.deactivate(toDeactivate!.id);
      notificationService.showSuccess('Tienda desactivada');
      reload();
    } catch (err) { notifyError(err); }
    setToDeactivate(null);
  };

  return (
    <div className={cardCls}>
      <div className="mb-4 flex justify-end"><button className={primaryBtn} onClick={() => open()}>Nueva tienda</button></div>
      <ul className="divide-y divide-slate-200 dark:divide-white/5">
        {stores?.map((s) => (
          <li key={s.id} className="flex items-center justify-between py-2 text-sm text-slate-800 dark:text-slate-100">
            <span>
              {s.code} · {s.name} <span className="text-slate-500">({s.zoneName ?? 'sin zona'})</span>{' '}
              {s.commissionThresholdPct != null && <span className="text-xs text-cyan-600">umbral {s.commissionThresholdPct}%</span>}{' '}
              <StatusBadge active={s.status === 'ACTIVE'} />
            </span>
            <span className="flex gap-2">
              <button className={ghostBtn} onClick={() => open(s)}>Editar</button>
              {s.status === 'ACTIVE'
                ? <button className={ghostBtn} aria-label={`Desactivar tienda ${s.name}`} onClick={() => setToDeactivate(s)}>Desactivar</button>
                : <button className={ghostBtn} onClick={() => manageStoresUseCase.update(s.id, { code: s.code, name: s.name, zoneId: s.zoneId, commissionThresholdPct: s.commissionThresholdPct, latitude: s.latitude, longitude: s.longitude, status: 'ACTIVE' }).then(reload).catch(notifyError)}>Reactivar</button>}
            </span>
          </li>
        ))}
      </ul>
      {editing && (
        <Modal title={editing.id ? 'Editar tienda' : 'Nueva tienda'}>
          <form onSubmit={save} className="space-y-3">
            <Field label="Código"><input className={inputCls} value={editing.code ?? ''} onChange={(e) => setEditing({ ...editing, code: e.target.value })} /></Field>
            <Field label="Nombre"><input className={inputCls} value={editing.name ?? ''} onChange={(e) => setEditing({ ...editing, name: e.target.value })} /></Field>
            <Field label="Zona">
              <select className={inputCls} value={editing.zoneId ?? ''} onChange={(e) => setEditing({ ...editing, zoneId: e.target.value ? Number(e.target.value) : null })}>
                <option value="">Sin zona</option>
                {zones?.filter((z) => z.status === 'ACTIVE' || z.id === editing.zoneId).map((z) => <option key={z.id} value={z.id}>{z.name}</option>)}
              </select>
            </Field>
            <Field label="Umbral de comisión propio (%) — vacío usa el global">
              <input className={inputCls} inputMode="decimal" value={editing.threshold ?? ''} onChange={(e) => setEditing({ ...editing, threshold: e.target.value })} />
            </Field>
            <Field label="Ubicación en el mapa (latitud, longitud)">
              <input className={inputCls} inputMode="decimal" placeholder="4.6097, -74.0817" value={editing.location ?? ''}
                aria-describedby="location-hint" onChange={(e) => setEditing({ ...editing, location: e.target.value })} />
            </Field>
            <p id="location-hint" className="-mt-1 text-xs text-slate-500">En Google Maps, clic derecho sobre la tienda y copia las coordenadas. Vacío: la tienda solo sale en la lista.</p>
            <div className="flex justify-end gap-2">
              <button type="button" className={ghostBtn} onClick={() => setEditing(null)}>Cancelar</button>
              <button type="submit" className={primaryBtn}>Guardar</button>
            </div>
          </form>
        </Modal>
      )}
      {toDeactivate && (
        <ConfirmDialog title="Desactivar tienda"
          message={`"${toDeactivate.name}" pasará a INACTIVA y dejará de aparecer entre las tiendas visibles. No se borra y se puede reactivar.`}
          onConfirm={deactivate} onCancel={() => setToDeactivate(null)} />
      )}
    </div>
  );
}
