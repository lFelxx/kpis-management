import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { beforeEach, describe, expect, it, vi } from 'vitest';

const m = vi.hoisted(() => ({
  zones: { list: vi.fn(), create: vi.fn(), update: vi.fn(), deactivate: vi.fn() },
  stores: { list: vi.fn(), create: vi.fn(), update: vi.fn(), deactivate: vi.fn() },
  users: { list: vi.fn(), create: vi.fn(), update: vi.fn(), deactivate: vi.fn(), resetPassword: vi.fn() },
  commission: { get: vi.fn(), update: vi.fn(), applyToAll: vi.fn() },
  notify: { showSuccess: vi.fn(), showError: vi.fn(), showInfo: vi.fn(), showWarning: vi.fn() },
}));
vi.mock('@/core/instances/instances', () => ({
  manageZonesUseCase: m.zones,
  manageStoresUseCase: m.stores,
  manageUsersUseCase: m.users,
  manageCommissionUseCase: m.commission,
  notificationService: m.notify,
}));

import { AdminPage } from '@/presentation/pages/AdminPage';
import { useAuthStore } from '@/presentation/stores/auth/auth.store';

const asUser = (permissions: string[]) =>
  useAuthStore.setState({ user: { id: '1', username: 'root', email: 'r@x.com', token: 't', role: 'PLATFORM_ADMIN', permissions } });

beforeEach(() => {
  vi.clearAllMocks();
  m.zones.list.mockResolvedValue([{ id: 1, name: 'Norte', status: 'ACTIVE' }]);
  m.stores.list.mockResolvedValue([{ id: 7, code: '036', name: 'Estación', zoneId: 1, zoneName: 'Norte', status: 'ACTIVE', commissionThresholdPct: null }]);
  m.users.list.mockResolvedValue([{ id: 5, username: 'ana', email: 'ana@x.com', active: true, role: 'ADVISER', storeId: 7, zoneIds: [] }]);
  m.users.create.mockResolvedValue({});
  m.commission.get.mockResolvedValue({ basePct: 1.2, thresholdPct: 80, storesWithOwnThreshold: [] });
});

describe('AdminPage: pestañas por permiso', () => {
  it('STORES_MANAGE muestra Zonas, Tiendas y Usuarios pero no Comisión', async () => {
    asUser(['STORES_MANAGE']);
    render(<AdminPage />);
    expect(screen.getByRole('tab', { name: 'Zonas' })).toBeInTheDocument();
    expect(screen.getByRole('tab', { name: 'Tiendas' })).toBeInTheDocument();
    expect(screen.getByRole('tab', { name: 'Usuarios' })).toBeInTheDocument();
    expect(screen.queryByRole('tab', { name: 'Comisión' })).toBeNull();
  });

  it('GLOBAL_CONFIG muestra solo Comisión', async () => {
    asUser(['GLOBAL_CONFIG']);
    render(<AdminPage />);
    expect(screen.getByRole('tab', { name: 'Comisión' })).toBeInTheDocument();
    expect(screen.queryByRole('tab', { name: 'Zonas' })).toBeNull();
    expect(screen.queryByRole('tab', { name: 'Usuarios' })).toBeNull();
  });
});

describe('AdminPage: formulario de usuario', () => {
  const openForm = async () => {
    asUser(['STORES_MANAGE']);
    render(<AdminPage />);
    const ui = userEvent.setup();
    await ui.click(screen.getByRole('tab', { name: 'Usuarios' }));
    await ui.click(await screen.findByRole('button', { name: 'Nuevo usuario' }));
    await ui.type(screen.getByLabelText('Usuario'), 'luis');
    await ui.type(screen.getByLabelText('Correo'), 'luis@x.com');
    await ui.type(screen.getByLabelText('Contraseña temporal'), 'secreto1');
    return ui;
  };

  it('STORE_ADMIN sin tienda no se envía', async () => {
    const ui = await openForm();
    await ui.selectOptions(screen.getByLabelText('Rol'), 'STORE_ADMIN');
    await ui.click(screen.getByRole('button', { name: 'Guardar' }));
    expect(screen.getByRole('alert')).toHaveTextContent(/requiere una tienda/i);
    expect(m.users.create).not.toHaveBeenCalled();
  });

  it('STORE_ADMIN con tienda se envía', async () => {
    const ui = await openForm();
    await ui.selectOptions(screen.getByLabelText('Rol'), 'STORE_ADMIN');
    await ui.selectOptions(screen.getByLabelText('Tienda'), '7');
    await ui.click(screen.getByRole('button', { name: 'Guardar' }));
    await waitFor(() => expect(m.users.create).toHaveBeenCalledWith(expect.objectContaining({ role: 'STORE_ADMIN', storeId: 7 })));
  });

  it('ZONE_COORDINATOR sin zonas no se envía, con una zona sí', async () => {
    const ui = await openForm();
    await ui.selectOptions(screen.getByLabelText('Rol'), 'ZONE_COORDINATOR');
    await ui.click(screen.getByRole('button', { name: 'Guardar' }));
    expect(screen.getByRole('alert')).toHaveTextContent(/al menos una zona/i);
    expect(m.users.create).not.toHaveBeenCalled();
    await ui.click(screen.getByRole('checkbox', { name: 'Norte' }));
    await ui.click(screen.getByRole('button', { name: 'Guardar' }));
    await waitFor(() => expect(m.users.create).toHaveBeenCalledWith(expect.objectContaining({ role: 'ZONE_COORDINATOR', zoneIds: [1] })));
  });
});

describe('AdminPage: rol Asesor', () => {
  it('no se ofrece al crear, pero se muestra al editar a quien ya lo tiene', async () => {
    asUser(['STORES_MANAGE']);
    render(<AdminPage />);
    const ui = userEvent.setup();
    await ui.click(screen.getByRole('tab', { name: 'Usuarios' }));
    await ui.click(await screen.findByRole('button', { name: 'Nuevo usuario' }));
    expect(screen.queryByRole('option', { name: 'Asesor' })).toBeNull();
    await ui.click(screen.getByRole('button', { name: 'Cancelar' }));
    await ui.click(screen.getByRole('button', { name: 'Editar usuario ana' }));
    expect(screen.getByLabelText('Rol')).toHaveDisplayValue('Asesor');
  });
});

describe('AdminPage: reseteo de contraseña', () => {
  it('muestra la contraseña temporal una vez y desaparece al cerrar', async () => {
    asUser(['STORES_MANAGE']);
    m.users.resetPassword.mockResolvedValue('k7Hq2Zp9Wm4Xtb');
    render(<AdminPage />);
    const ui = userEvent.setup();
    await ui.click(screen.getByRole('tab', { name: 'Usuarios' }));
    await ui.click(await screen.findByRole('button', { name: 'Restablecer contraseña de ana' }));
    await ui.click(screen.getByRole('button', { name: 'Confirmar' }));
    expect(await screen.findByText('k7Hq2Zp9Wm4Xtb')).toBeInTheDocument();
    expect(screen.getByText(/no se volverá a mostrar/i)).toBeInTheDocument();
    await ui.click(screen.getByRole('button', { name: 'Cerrar' }));
    expect(screen.queryByText('k7Hq2Zp9Wm4Xtb')).toBeNull();
  });
});
