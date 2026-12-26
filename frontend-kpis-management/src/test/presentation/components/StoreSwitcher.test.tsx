import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { beforeEach, describe, expect, it } from 'vitest';
import { StoreSwitcher } from '@/presentation/components/StoreSwitcher';
import { useStoreSelectionStore } from '@/presentation/stores/store/useStoreSelectionStore';
import { useAdvisersStore } from '@/presentation/stores/advisers/advisers.store';

const renderIt = () => render(<MemoryRouter><StoreSwitcher /></MemoryRouter>);

describe('StoreSwitcher', () => {
  beforeEach(() => useStoreSelectionStore.setState({ stores: [], storeId: null }));

  it('dice qué tienda se está viendo y su zona', () => {
    useStoreSelectionStore.setState({ stores: [{ id: 1, code: '036', name: 'La Estación', zoneName: 'Periferia' }], storeId: 1 });
    renderIt();
    expect(screen.getByRole('button', { name: 'Tienda: La Estación' })).toBeInTheDocument();
    expect(screen.getByText('Tienda · Periferia')).toBeInTheDocument();
  });

  it('cambia de tienda sin recargar y descarta los datos de la anterior', async () => {
    useAdvisersStore.setState({ advisers: [{ id: '9' } as never] });
    useStoreSelectionStore.setState({
      stores: [{ id: 1, code: '036', name: 'La Estación', zoneName: 'Periferia' }, { id: 2, code: '901', name: 'Plaza del Río', zoneName: 'Periferia' }],
      storeId: 1,
    });
    renderIt();
    await userEvent.click(screen.getByRole('button', { name: 'Tienda: La Estación' }));
    await userEvent.click(await screen.findByRole('option', { name: 'Plaza del Río' }));
    expect(useStoreSelectionStore.getState().storeId).toBe(2);
    expect(useAdvisersStore.getState().advisers).toEqual([]);
  });
});
