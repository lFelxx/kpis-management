import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

const execute = vi.fn();
vi.mock('@/core/instances/instances', () => ({
  loginUseCase: {}, logoutUseCase: {}, getCurrentUserUseCase: {},
  changePasswordUseCase: { execute: (...a: unknown[]) => execute(...a) },
  notificationService: { showError: vi.fn(), showSuccess: vi.fn() },
}));

import { ProfilePage } from '@/presentation/pages/ProfilePage';
import { useAuthStore } from '@/presentation/stores/auth/auth.store';

const as = (over: Record<string, unknown> = {}) => useAuthStore.setState({
  user: { id: '1', username: 'coord', email: 'coord@test.com', token: 't', role: 'ZONE_COORDINATOR',
    permissions: ['DATA_READ', 'STORES_VIEW'], ...over },
});

const renderPage = () => render(<MemoryRouter><ProfilePage /></MemoryRouter>);

const fill = async (current: string, next: string, confirm = next) => {
  const user = userEvent.setup();
  await user.type(screen.getByLabelText(/^contraseña (actual|temporal)$/i), current);
  await user.type(screen.getByLabelText('Contraseña nueva', { selector: 'input' }), next);
  await user.type(screen.getByLabelText('Repite la contraseña nueva', { selector: 'input' }), confirm);
  return user;
};

describe('ProfilePage', () => {
  beforeEach(() => { execute.mockReset(); });
  afterEach(() => { vi.unstubAllGlobals(); });

  it('muestra el nombre del rol, no el código', () => {
    as();
    renderPage();
    expect(screen.getAllByText('Coordinador de zona').length).toBeGreaterThan(0);
    expect(screen.queryByText('ZONE_COORDINATOR')).toBeNull();
  });

  it('no deja enviar hasta cumplir las reglas y que coincidan', async () => {
    as();
    renderPage();
    const button = screen.getByRole('button', { name: 'Cambiar contraseña' });
    await fill('vieja', 'corta', 'otra');
    expect(button).toBeDisabled();
    expect(screen.getByText('Las contraseñas no coinciden')).toBeInTheDocument();
  });

  it('cambia la contraseña y limpia el formulario', async () => {
    as();
    execute.mockResolvedValue(undefined);
    renderPage();
    const user = await fill('vieja', 'Nueva-Clave-2026');
    await user.click(screen.getByRole('button', { name: 'Cambiar contraseña' }));
    await waitFor(() => expect(execute).toHaveBeenCalledWith('vieja', 'Nueva-Clave-2026'));
    await waitFor(() => expect(screen.getByLabelText('Contraseña nueva', { selector: 'input' })).toHaveValue(''));
  });

  it('muestra el error de contraseña actual junto al campo', async () => {
    as();
    execute.mockImplementation(async () => { throw new Error('La contraseña actual no es correcta'); });
    renderPage();
    const user = await fill('mala', 'Nueva-Clave-2026');
    await user.click(screen.getByRole('button', { name: 'Cambiar contraseña' }));
    expect(await screen.findByText('La contraseña actual no es correcta')).toBeInTheDocument();
    expect(screen.getByLabelText('Contraseña actual', { selector: 'input' })).toHaveAttribute('aria-invalid', 'true');
  });

  it('con contraseña temporal avisa y al crearla entra al dashboard', async () => {
    as({ mustChangePassword: true });
    const assign = vi.fn();
    vi.stubGlobal('location', { ...window.location, assign });
    execute.mockResolvedValue(undefined);
    renderPage();
    expect(screen.getByRole('alert')).toHaveTextContent(/contraseña temporal/i);
    const user = await fill('Temp12345678', 'Nueva-Clave-2026');
    await user.click(screen.getByRole('button', { name: 'Crear contraseña' }));
    await waitFor(() => expect(assign).toHaveBeenCalledWith('/dashboard'));
    expect(useAuthStore.getState().user?.mustChangePassword).toBe(false);
  });
});
