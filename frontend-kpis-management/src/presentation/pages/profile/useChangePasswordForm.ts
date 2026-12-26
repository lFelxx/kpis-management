import { FormEvent, useState } from 'react';
import { useAuthStore } from '../../stores/auth/auth.store';
import { checkPassword } from '../../../core/domain/auth/passwordPolicy';

const CURRENT_PASSWORD_ERROR = /actual/i;

/** Estado y envío del cambio de contraseña. `forced`: viene de una contraseña temporal. */
export function useChangePasswordForm(username: string, forced: boolean) {
  const changePassword = useAuthStore((s) => s.changePassword);
  const [current, setCurrentValue] = useState('');
  const [next, setNext] = useState('');
  const [confirm, setConfirm] = useState('');
  const [currentError, setCurrentError] = useState<string | null>(null);
  const [formError, setFormError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  const check = checkPassword(next, username);
  const mismatchError = confirm.length > 0 && confirm !== next ? 'Las contraseñas no coinciden' : null;
  const canSubmit = current.length > 0 && check.valid && confirm === next && !saving;

  const setCurrent = (value: string) => {
    setCurrentValue(value);
    setCurrentError(null);
  };

  const showError = (message: string) => {
    if (CURRENT_PASSWORD_ERROR.test(message)) setCurrentError(message);
    else setFormError(message);
  };

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    if (!canSubmit) return;
    setSaving(true);
    setCurrentError(null);
    setFormError(null);
    try {
      await changePassword(current, next);
      setCurrentValue(''); setNext(''); setConfirm('');
      // Venía bloqueado: recarga completa para cargar tiendas y datos con la sesión ya habilitada
      if (forced) window.location.assign('/dashboard');
    } catch (err) {
      showError((err as Error).message);
    } finally {
      setSaving(false);
    }
  };

  return {
    current, next, confirm, setCurrent, setNext, setConfirm,
    check, currentError, mismatchError, formError, saving, canSubmit, submit,
  };
}
