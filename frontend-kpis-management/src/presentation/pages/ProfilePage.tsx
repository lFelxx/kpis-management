import { CSSProperties, ReactNode } from 'react';
import { motion, useReducedMotion } from 'framer-motion';
import { FaCheck, FaExclamationTriangle } from 'react-icons/fa';
import { useAuthStore } from '../stores/auth/auth.store';
import { roleLabel } from '../../core/domain/auth/roles';
import { EMERALD } from '../lib/colors';
import { PasswordField } from './profile/PasswordField';
import { PasswordLock } from './profile/PasswordLock';
import { useChangePasswordForm } from './profile/useChangePasswordForm';

const RULES_ID = 'password-rules';

export const ProfilePage = () => {
  const user = useAuthStore((s) => s.user);
  const username = user?.username ?? '';
  const forced = user?.mustChangePassword ?? false;
  const form = useChangePasswordForm(username, forced);

  return (
    <div className="mx-auto max-w-3xl space-y-6 p-4 sm:p-6">
      <Card index={0} style={{ background: `linear-gradient(135deg, ${EMERALD}1f 0%, var(--s-card) 60%)` }}>
        <div className="flex flex-col gap-5 sm:flex-row sm:items-center">
          <div className="relative shrink-0" aria-hidden="true">
            <div className="absolute -inset-1.5 rounded-[1.4rem] bg-gradient-to-br from-emerald-400/40 to-cyan-500/40 blur-md" />
            <div className="relative flex h-20 w-20 items-center justify-center rounded-[1.2rem] bg-gradient-to-br from-emerald-500 to-cyan-600 text-3xl font-black text-white">
              {username.slice(0, 1).toUpperCase() || '?'}
            </div>
          </div>
          <div className="min-w-0">
            <h1 className="truncate text-3xl font-black sm:text-4xl" style={{ color: 'var(--t-primary)', letterSpacing: '-0.025em' }}>{username}</h1>
            <div className="mt-2 flex flex-wrap items-center gap-x-3 gap-y-1.5">
              <span className="rounded-full border border-emerald-500/30 bg-emerald-500/10 px-3 py-1 text-xs font-bold text-emerald-700 dark:text-emerald-300">
                {roleLabel(user?.role)}
              </span>
              {user?.email && <span className="truncate text-sm" style={{ color: 'var(--t-muted)' }}>{user.email}</span>}
            </div>
          </div>
        </div>
      </Card>

      {forced && (
        <div role="alert" className="flex items-start gap-3 rounded-2xl border border-amber-500/30 bg-amber-500/10 p-4 text-amber-800 dark:text-amber-200">
          <FaExclamationTriangle className="mt-0.5 shrink-0" aria-hidden="true" />
          <p className="text-sm">
            Estás usando una contraseña temporal. Crea una propia para empezar a usar la aplicación; hasta entonces solo puedes ver esta página.
          </p>
        </div>
      )}

      <Card index={1} labelledBy="password-title">
        <div className="flex items-start justify-between gap-6">
          <div>
            <h2 id="password-title" className="text-lg font-bold" style={{ color: 'var(--t-primary)' }}>
              {forced ? 'Crea tu contraseña' : 'Cambiar contraseña'}
            </h2>
            <p className="mt-1 text-sm" style={{ color: 'var(--t-muted)' }}>Al guardarla, la anterior deja de funcionar.</p>
          </div>
          <PasswordLock total={form.check.results.length} passed={form.check.passed} empty={form.next.length === 0} />
        </div>

        <form onSubmit={form.submit} noValidate className="mt-6 space-y-5">
          {/* Campo oculto para que el gestor de contraseñas asocie la nueva al usuario correcto */}
          <input type="text" name="username" autoComplete="username" value={username} readOnly hidden />

          <PasswordField label={forced ? 'Contraseña temporal' : 'Contraseña actual'} value={form.current} autoFocus={forced}
            onChange={form.setCurrent} autoComplete="current-password" error={form.currentError} />

          <PasswordField label="Contraseña nueva" value={form.next} onChange={form.setNext} autoComplete="new-password" describedBy={RULES_ID} />

          <ul id={RULES_ID} aria-label="Requisitos de la contraseña nueva" className="grid gap-x-4 gap-y-2 rounded-2xl p-4 sm:grid-cols-2"
            style={{ background: 'var(--s-subtle)', border: '1px solid var(--b-subtle)' }}>
            {form.check.results.map((rule) => (
              <li key={rule.id} className={`flex items-center gap-2 text-sm transition-colors duration-300 ${rule.ok ? 'text-emerald-600 dark:text-emerald-400' : ''}`}
                style={rule.ok ? undefined : { color: 'var(--t-muted)' }}>
                <span aria-hidden="true" style={rule.ok ? undefined : { borderColor: 'var(--b-strong)' }}
                  className={`flex h-4 w-4 shrink-0 items-center justify-center rounded-full border transition-all duration-300 ${rule.ok ? 'scale-110 border-emerald-500 bg-emerald-500 text-white' : ''}`}>
                  {rule.ok && <FaCheck className="h-2.5 w-2.5" />}
                </span>
                {rule.label}
                <span className="sr-only">{rule.ok ? ': cumplido' : ': pendiente'}</span>
              </li>
            ))}
          </ul>
          <p className="sr-only" aria-live="polite">
            {form.next ? `${form.check.passed} de ${form.check.results.length} requisitos cumplidos` : ''}
          </p>

          <PasswordField label="Repite la contraseña nueva" value={form.confirm} onChange={form.setConfirm}
            autoComplete="new-password" error={form.mismatchError} />

          {form.formError && (
            <p role="alert" className="rounded-2xl border border-red-500/20 bg-red-500/10 p-3 text-sm text-red-700 dark:text-red-300">{form.formError}</p>
          )}

          <div className="flex justify-end">
            <button type="submit" disabled={!form.canSubmit} className="btn-primary">
              {form.saving ? 'Guardando…' : forced ? 'Crear contraseña' : 'Cambiar contraseña'}
            </button>
          </div>
        </form>
      </Card>
    </div>
  );
};

/** Superficie gris del tema, como DashboardCard: entrada escalonada y brillo al pasar el mouse. */
function Card({ children, index, labelledBy, style }: { children: ReactNode; index: number; labelledBy?: string; style?: CSSProperties }) {
  const reduceMotion = useReducedMotion();
  return (
    <motion.section
      aria-labelledby={labelledBy}
      initial={reduceMotion ? false : { opacity: 0, y: 20 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.45, delay: index * 0.08, ease: 'easeOut' }}
      whileHover="hover"
      className="relative overflow-hidden rounded-[1.4rem] p-6 sm:p-8"
      style={{ background: 'var(--s-card)', border: '1px solid var(--b-line)', boxShadow: '0 1px 3px oklch(0 0 0 / 0.06)', ...style }}
    >
      <motion.div aria-hidden="true" className="pointer-events-none absolute inset-0" initial={{ opacity: 0 }}
        variants={{ hover: { opacity: 1, transition: { duration: 0.5, ease: 'easeOut' } } }}
        style={{ background: `radial-gradient(ellipse 75% 55% at 10% 110%, ${EMERALD}18 0%, transparent 65%)` }} />
      <div className="relative">{children}</div>
    </motion.section>
  );
}
