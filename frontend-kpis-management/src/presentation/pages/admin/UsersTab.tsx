import { FormEvent, useState } from 'react';
import { roleLabel } from '../../../core/domain/auth/roles';
import { manageStoresUseCase, manageUsersUseCase, manageZonesUseCase, notificationService } from '../../../core/instances/instances';
import { AdminUser, AdminUserInput, ROLES, validateUserInput } from '../../../core/domain/admin/Admin';
import { useAuthStore } from '../../stores/auth/auth.store';
import { cardCls, ConfirmDialog, Field, ghostBtn, inputCls, Modal, notifyError, primaryBtn, StatusBadge, useList } from './AdminUi';

const loadUsers = () => manageUsersUseCase.list();
const loadStores = () => manageStoresUseCase.list();
const loadZones = () => manageZonesUseCase.list();

const emptyUser: AdminUserInput = { username: '', email: '', password: '', role: 'STORE_ADMIN', storeId: null, zoneIds: [] };

export function UsersTab() {
  const me = useAuthStore((s) => s.user?.username);
  const [users, reload] = useList(loadUsers);
  const [stores] = useList(loadStores);
  const [zones] = useList(loadZones);
  const [editing, setEditing] = useState<{ id?: number; data: AdminUserInput } | null>(null);
  const [formError, setFormError] = useState<string | null>(null);
  const [toDeactivate, setToDeactivate] = useState<AdminUser | null>(null);
  const [toReset, setToReset] = useState<AdminUser | null>(null);
  const [tempPassword, setTempPassword] = useState<string | null>(null);

  const isSelf = (u: { username: string }) => u.username === me;
  const set = (patch: Partial<AdminUserInput>) => setEditing((e) => e && { ...e, data: { ...e.data, ...patch } });
  const open = (u?: AdminUser) => {
    setFormError(null);
    setEditing(u ? { id: u.id, data: { username: u.username, email: u.email, role: u.role, storeId: u.storeId, zoneIds: u.zoneIds, active: u.active } } : { data: { ...emptyUser } });
  };

  const save = async (e: FormEvent) => {
    e.preventDefault();
    const { id, data } = editing!;
    const error = validateUserInput(data, !id);
    if (error) return setFormError(error);
    setFormError(null);
    try {
      if (id) await manageUsersUseCase.update(id, data);
      else await manageUsersUseCase.create(data);
      notificationService.showSuccess('Usuario guardado');
      setEditing(null);
      reload();
    } catch (err) { notifyError(err); }
  };

  const deactivate = async () => {
    try {
      await manageUsersUseCase.deactivate(toDeactivate!.id);
      notificationService.showSuccess('Usuario desactivado');
      reload();
    } catch (err) { notifyError(err); }
    setToDeactivate(null);
  };

  const reset = async () => {
    const target = toReset!;
    setToReset(null);
    try { setTempPassword(await manageUsersUseCase.resetPassword(target.id)); } catch (err) { notifyError(err); }
  };

  const d = editing?.data;
  const needsStore = d?.role === 'STORE_ADMIN' || d?.role === 'ADVISER';

  return (
    <div className={cardCls}>
      <div className="mb-4 flex justify-end"><button className={primaryBtn} onClick={() => open()}>Nuevo usuario</button></div>
      <ul className="divide-y divide-slate-200 dark:divide-white/5">
        {users?.map((u) => (
          <li key={u.id} className="flex items-center justify-between py-2 text-sm text-slate-800 dark:text-slate-100">
            <span>{u.username} <span className="text-slate-500">· {u.email} · {roleLabel(u.role)}</span> <StatusBadge active={u.active} /></span>
            <span className="flex gap-2">
              <button className={ghostBtn} aria-label={`Editar usuario ${u.username}`} onClick={() => open(u)}>Editar</button>
              <button className={ghostBtn} aria-label={`Restablecer contraseña de ${u.username}`} onClick={() => setToReset(u)}>Restablecer contraseña</button>
              <button className={ghostBtn} disabled={isSelf(u) || !u.active} aria-label={`Desactivar usuario ${u.username}`} onClick={() => setToDeactivate(u)}>Desactivar</button>
            </span>
          </li>
        ))}
      </ul>

      {editing && d && (
        <Modal title={editing.id ? 'Editar usuario' : 'Nuevo usuario'}>
          <form onSubmit={save} className="space-y-3" noValidate>
            <Field label="Usuario">
              <input className={inputCls} value={d.username} disabled={isSelf(d)} onChange={(e) => set({ username: e.target.value })} />
            </Field>
            {editing.id && isSelf(d) && <p className="text-xs text-amber-600">No puedes cambiar tu propio usuario ni tu rol: cerraría tu sesión o te quitaría acceso.</p>}
            <Field label="Correo"><input className={inputCls} type="email" value={d.email} onChange={(e) => set({ email: e.target.value })} /></Field>
            {!editing.id && <>
              <Field label="Contraseña temporal"><input className={inputCls} type="password" autoComplete="new-password" aria-describedby="temp-password-hint" value={d.password ?? ''} onChange={(e) => set({ password: e.target.value })} /></Field>
              <p id="temp-password-hint" className="-mt-1 text-xs text-slate-500">El usuario tendrá que cambiarla al entrar por primera vez.</p>
            </>}
            <Field label="Rol">
              <select className={inputCls} value={d.role} disabled={!!editing.id && isSelf(d)} onChange={(e) => set({ role: e.target.value as AdminUserInput['role'] })}>
                {/* ADVISER no se ofrece hasta la fase de gamificación, salvo al editar a quien ya lo tiene */}
                {ROLES.filter((r) => r !== 'ADVISER' || d.role === 'ADVISER').map((r) => <option key={r} value={r}>{roleLabel(r)}</option>)}
              </select>
            </Field>
            {needsStore && (
              <Field label="Tienda">
                <select className={inputCls} value={d.storeId ?? ''} onChange={(e) => set({ storeId: e.target.value ? Number(e.target.value) : null })}>
                  <option value="">Selecciona una tienda</option>
                  {stores?.map((s) => <option key={s.id} value={s.id}>{s.name}</option>)}
                </select>
              </Field>
            )}
            {d.role === 'ZONE_COORDINATOR' && (
              <fieldset className="space-y-1 text-sm text-slate-600 dark:text-slate-300">
                <legend>Zonas</legend>
                {zones?.map((z) => (
                  <label key={z.id} className="flex items-center gap-2">
                    <input type="checkbox" checked={d.zoneIds.includes(z.id)}
                      onChange={(e) => set({ zoneIds: e.target.checked ? [...d.zoneIds, z.id] : d.zoneIds.filter((i) => i !== z.id) })} />
                    {z.name}
                  </label>
                ))}
              </fieldset>
            )}
            {formError && <p role="alert" className="text-sm text-red-500">{formError}</p>}
            <div className="flex justify-end gap-2">
              <button type="button" className={ghostBtn} onClick={() => setEditing(null)}>Cancelar</button>
              <button type="submit" className={primaryBtn}>Guardar</button>
            </div>
          </form>
        </Modal>
      )}

      {toDeactivate && (
        <ConfirmDialog title="Desactivar usuario"
          message={`"${toDeactivate.username}" no podrá iniciar sesión y su sesión actual dejará de servir de inmediato.`}
          onConfirm={deactivate} onCancel={() => setToDeactivate(null)} />
      )}
      {toReset && (
        <ConfirmDialog title="Restablecer contraseña"
          message={`Se generará una contraseña temporal para "${toReset.username}"; la actual dejará de servir.`}
          onConfirm={reset} onCancel={() => setToReset(null)} />
      )}
      {tempPassword && (
        <Modal title="Contraseña temporal">
          <code className="block rounded-2xl bg-slate-100 dark:bg-white/5 p-3 text-center text-lg tracking-wider select-all text-slate-800 dark:text-slate-100">{tempPassword}</code>
          <p className="text-sm text-amber-600">Cópiala ahora: no se volverá a mostrar.</p>
          <div className="flex justify-end gap-2">
            <button className={ghostBtn} onClick={() => navigator.clipboard?.writeText(tempPassword).then(() => notificationService.showSuccess('Copiada'))}>Copiar</button>
            <button className={primaryBtn} onClick={() => setTempPassword(null)}>Cerrar</button>
          </div>
        </Modal>
      )}
    </div>
  );
}
