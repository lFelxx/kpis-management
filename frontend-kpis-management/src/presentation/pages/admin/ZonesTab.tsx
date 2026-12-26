import { FormEvent, useState } from 'react';
import { manageZonesUseCase, notificationService } from '../../../core/instances/instances';
import { Zone } from '../../../core/domain/admin/Admin';
import { cardCls, ConfirmDialog, Field, ghostBtn, inputCls, Modal, notifyError, primaryBtn, StatusBadge, useList } from './AdminUi';

const load = () => manageZonesUseCase.list();

export function ZonesTab() {
  const [zones, reload] = useList(load);
  const [editing, setEditing] = useState<Partial<Zone> | null>(null);
  const [toDeactivate, setToDeactivate] = useState<Zone | null>(null);

  const save = async (e: FormEvent) => {
    e.preventDefault();
    if (!editing?.name?.trim()) return notificationService.showError('El nombre es obligatorio');
    try {
      if (editing.id) await manageZonesUseCase.update(editing.id, { name: editing.name, status: editing.status });
      else await manageZonesUseCase.create({ name: editing.name });
      notificationService.showSuccess('Zona guardada');
      setEditing(null);
      reload();
    } catch (err) { notifyError(err); }
  };

  const deactivate = async () => {
    try {
      await manageZonesUseCase.deactivate(toDeactivate!.id);
      notificationService.showSuccess('Zona desactivada');
      reload();
    } catch (err) { notifyError(err); }
    setToDeactivate(null);
  };

  return (
    <div className={cardCls}>
      <div className="mb-4 flex justify-end"><button className={primaryBtn} onClick={() => setEditing({})}>Nueva zona</button></div>
      <ul className="divide-y divide-slate-200 dark:divide-white/5">
        {zones?.map((z) => (
          <li key={z.id} className="flex items-center justify-between py-2 text-sm text-slate-800 dark:text-slate-100">
            <span>{z.name} <StatusBadge active={z.status === 'ACTIVE'} /></span>
            <span className="flex gap-2">
              <button className={ghostBtn} onClick={() => setEditing(z)}>Editar</button>
              {z.status === 'ACTIVE'
                ? <button className={ghostBtn} aria-label={`Desactivar zona ${z.name}`} onClick={() => setToDeactivate(z)}>Desactivar</button>
                : <button className={ghostBtn} onClick={() => manageZonesUseCase.update(z.id, { name: z.name, status: 'ACTIVE' }).then(reload).catch(notifyError)}>Reactivar</button>}
            </span>
          </li>
        ))}
      </ul>
      {editing && (
        <Modal title={editing.id ? 'Editar zona' : 'Nueva zona'}>
          <form onSubmit={save} className="space-y-3">
            <Field label="Nombre"><input className={inputCls} value={editing.name ?? ''} onChange={(e) => setEditing({ ...editing, name: e.target.value })} /></Field>
            <div className="flex justify-end gap-2">
              <button type="button" className={ghostBtn} onClick={() => setEditing(null)}>Cancelar</button>
              <button type="submit" className={primaryBtn}>Guardar</button>
            </div>
          </form>
        </Modal>
      )}
      {toDeactivate && (
        <ConfirmDialog title="Desactivar zona"
          message={`La zona "${toDeactivate.name}" pasará a INACTIVA (no se borra). Sus tiendas activas siguen visibles hasta que las desactives.`}
          onConfirm={deactivate} onCancel={() => setToDeactivate(null)} />
      )}
    </div>
  );
}
