import { KeyboardEvent, useId, useState } from 'react';
import { FaEye, FaEyeSlash } from 'react-icons/fa';

interface Props {
  label: string;
  value: string;
  onChange: (value: string) => void;
  autoComplete: 'current-password' | 'new-password';
  error?: string | null;
  describedBy?: string;
  autoFocus?: boolean;
}

/** Campo de contraseña con mostrar/ocultar y aviso de Bloq Mayús. Pegar está permitido (gestores de contraseñas). */
export function PasswordField({ label, value, onChange, autoComplete, error, describedBy, autoFocus }: Props) {
  const id = useId();
  const [visible, setVisible] = useState(false);
  const [capsLock, setCapsLock] = useState(false);
  const errorId = `${id}-error`;
  const capsId = `${id}-caps`;
  const describedByIds = [describedBy, error ? errorId : null, capsLock ? capsId : null].filter(Boolean).join(' ') || undefined;

  const trackCaps = (e: KeyboardEvent<HTMLInputElement>) => setCapsLock(e.getModifierState?.('CapsLock') ?? false);

  return (
    <div>
      <label htmlFor={id} className="mb-1.5 block text-sm font-semibold" style={{ color: 'var(--t-secondary)' }}>{label}</label>
      <div className="relative">
        <input
          id={id}
          type={visible ? 'text' : 'password'}
          value={value}
          onChange={(e) => onChange(e.target.value)}
          onKeyDown={trackCaps}
          onKeyUp={trackCaps}
          onBlur={() => setCapsLock(false)}
          autoComplete={autoComplete}
          autoFocus={autoFocus}
          spellCheck={false}
          autoCapitalize="off"
          aria-invalid={!!error}
          aria-describedby={describedByIds}
          className={`w-full rounded-2xl border py-3 pl-4 pr-12 text-base outline-none transition-all duration-200 focus:ring-4 bg-[var(--s-card-raised)] ${error ? 'border-red-400 focus:ring-red-400/20' : 'border-[color:var(--b-line)] focus:border-emerald-500 focus:ring-emerald-500/15'}`}
          style={{ color: 'var(--t-primary)' }}
        />
        <button
          type="button"
          onClick={() => setVisible((v) => !v)}
          aria-pressed={visible}
          aria-label={visible ? `Ocultar ${label.toLowerCase()}` : `Mostrar ${label.toLowerCase()}`}
          className="absolute right-2 top-1/2 -translate-y-1/2 rounded-xl p-2 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-emerald-400"
          style={{ color: 'var(--t-muted)' }}
        >
          {visible ? <FaEyeSlash /> : <FaEye />}
        </button>
      </div>
      {capsLock && <p id={capsId} className="mt-1.5 text-xs font-medium text-amber-600 dark:text-amber-400">Bloq Mayús está activado</p>}
      {error && <p id={errorId} className="mt-1.5 text-sm text-red-600 dark:text-red-400">{error}</p>}
    </div>
  );
}
