import { useState } from 'react';
import { useAuthStore } from '../stores/auth/auth.store';
import { ZonesTab } from './admin/ZonesTab';
import { StoresTab } from './admin/StoresTab';
import { UsersTab } from './admin/UsersTab';
import { CommissionTab } from './admin/CommissionTab';

const TABS = [
  { label: 'Zonas', permission: 'STORES_MANAGE', Component: ZonesTab },
  { label: 'Tiendas', permission: 'STORES_MANAGE', Component: StoresTab },
  { label: 'Usuarios', permission: 'STORES_MANAGE', Component: UsersTab },
  { label: 'Comisión', permission: 'GLOBAL_CONFIG', Component: CommissionTab },
];

export const AdminPage = () => {
  const hasPermission = useAuthStore((s) => s.hasPermission);
  const tabs = TABS.filter((t) => hasPermission(t.permission));
  const [selected, setSelected] = useState(tabs[0]?.label);
  const active = tabs.find((t) => t.label === selected) ?? tabs[0];

  return (
    <div className="space-y-6 p-4">
      <h1 className="text-2xl font-bold text-slate-800 dark:text-slate-100">Administración</h1>
      <div role="tablist" className="flex gap-2">
        {tabs.map((t) => (
          <button key={t.label} role="tab" aria-selected={t === active} onClick={() => setSelected(t.label)}
            className={`rounded-2xl px-4 py-2 text-sm font-semibold ${t === active ? 'bg-emerald-600 text-white' : 'text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-white/5'}`}>
            {t.label}
          </button>
        ))}
      </div>
      {active && <active.Component />}
    </div>
  );
};
