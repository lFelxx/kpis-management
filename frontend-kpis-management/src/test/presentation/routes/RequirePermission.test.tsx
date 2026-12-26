import { render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { beforeEach, describe, expect, it } from 'vitest';
import { RequirePermission } from '@/presentation/routes/RequirePermission';
import { useAuthStore } from '@/presentation/stores/auth/auth.store';
import { User } from '@/core/domain/auth/User';

const user = (role: string, permissions: string[]): User =>
  ({ id: '1', username: 'u', email: 'e', token: 't', role, permissions });

const renderAt = () => render(
  <MemoryRouter initialEntries={['/sales-report']}>
    <Routes>
      <Route element={<RequirePermission permission="DATA_WRITE" />}>
        <Route path="/sales-report" element={<div>subir CSV</div>} />
      </Route>
      <Route path="/dashboard" element={<div>dashboard</div>} />
    </Routes>
  </MemoryRouter>,
);

describe('RequirePermission (subir CSV)', () => {
  beforeEach(() => useAuthStore.setState({ user: null }));

  it('NATIONAL_MANAGER no ve subir CSV: lo manda al dashboard', () => {
    useAuthStore.setState({ user: user('NATIONAL_MANAGER', ['DATA_READ', 'VIEW_ALL_STORES']) });
    renderAt();
    expect(screen.queryByText('subir CSV')).toBeNull();
    expect(screen.getByText('dashboard')).toBeInTheDocument();
  });

  it('STORE_ADMIN sí', () => {
    useAuthStore.setState({ user: user('STORE_ADMIN', ['DATA_READ', 'DATA_WRITE']) });
    renderAt();
    expect(screen.getByText('subir CSV')).toBeInTheDocument();
  });
});
