import { Listbox, ListboxButton, ListboxOption, ListboxOptions } from '@headlessui/react';
import { FaStore } from 'react-icons/fa';
import { FiCheck, FiChevronDown, FiGrid } from 'react-icons/fi';
import { Link } from 'react-router-dom';
import { Store } from '../../core/domain/Store/Store';
import { useStoreSelectionStore } from '../stores/store/useStoreSelectionStore';
import { switchStore } from '../stores/store/switchStore';

/**
 * Barra de contexto de las pantallas de una tienda: dice siempre qué tienda se está viendo y permite
 * cambiarla sin volver a "Mis tiendas". Solo para quien ve varias tiendas (o coordina una zona).
 */
export function StoreSwitcher() {
  const { stores, storeId } = useStoreSelectionStore();
  const current = stores.find((s) => s.id === storeId);
  if (!current) return null;

  return (
    <div className="flex flex-wrap items-center justify-between gap-3">
      <Listbox value={current.id} onChange={switchStore} disabled={stores.length < 2}>
        <ListboxButton aria-label={`Tienda: ${current.name}`}
          className="group flex min-w-0 items-center gap-3 rounded-2xl py-2 pl-2 pr-3 text-left transition-colors hover:bg-[var(--s-subtle)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-emerald-400 data-[disabled]:cursor-default data-[disabled]:hover:bg-transparent"
          style={{ background: 'var(--s-card)', border: '1px solid var(--b-line)' }}>
          <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-emerald-500/15 text-emerald-400">
            <FaStore size={14} aria-hidden="true" />
          </span>
          <span className="min-w-0">
            <span className="block text-[10px] font-black uppercase tracking-[0.22em]" style={{ color: 'var(--t-micro)' }}>
              {current.zoneName ? `Tienda · ${current.zoneName}` : 'Tienda'}
            </span>
            <span className="block truncate text-sm font-black" style={{ color: 'var(--t-primary)' }}>{current.name}</span>
          </span>
          {stores.length > 1 && (
            <FiChevronDown aria-hidden="true" className="ml-1 shrink-0 transition-transform group-data-[open]:rotate-180" style={{ color: 'var(--t-muted)' }} />
          )}
        </ListboxButton>

        <ListboxOptions anchor={{ to: 'bottom start', gap: 8 }} transition
          className="z-50 max-h-80 w-[var(--button-width)] min-w-64 overflow-y-auto rounded-2xl p-1.5 shadow-2xl outline-none transition duration-150 ease-out data-[closed]:-translate-y-1 data-[closed]:opacity-0"
          style={{ background: 'var(--s-card)', border: '1px solid var(--b-line)' }}>
          {byZone(stores).map(([zone, list]) => (
            <div key={zone} role="group" aria-label={zone}>
              <p className="px-3 pb-1 pt-2 text-[10px] font-black uppercase tracking-[0.22em]" style={{ color: 'var(--t-micro)' }}>{zone}</p>
              {list.map((s) => (
                <ListboxOption key={s.id} value={s.id}
                  className="group flex cursor-pointer items-center justify-between gap-3 rounded-xl px-3 py-2 text-sm data-[focus]:bg-[var(--s-subtle)]"
                  style={{ color: 'var(--t-primary)' }}>
                  <span className="truncate font-semibold">{s.name}</span>
                  <FiCheck aria-hidden="true" className="invisible shrink-0 text-emerald-400 group-data-[selected]:visible" />
                </ListboxOption>
              ))}
            </div>
          ))}
        </ListboxOptions>
      </Listbox>

      <Link to="/overview"
        className="flex items-center gap-2 rounded-xl px-3 py-2 text-xs font-bold transition-colors hover:bg-[var(--s-subtle)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-emerald-400"
        style={{ color: 'var(--t-secondary)' }}>
        <FiGrid aria-hidden="true" /> Mis tiendas
      </Link>
    </div>
  );
}

function byZone(stores: Store[]): [string, Store[]][] {
  const groups = new Map<string, Store[]>();
  stores.forEach((s) => {
    const zone = s.zoneName ?? 'Sin zona';
    groups.set(zone, [...(groups.get(zone) ?? []), s]);
  });
  return [...groups];
}
