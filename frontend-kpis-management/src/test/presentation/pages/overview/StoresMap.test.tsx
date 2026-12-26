import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import StoresMap from '@/presentation/pages/overview/StoresMap';
import { MAP_HEIGHT, MAP_WIDTH, project } from '@/presentation/pages/overview/colombiaDots';

describe('StoresMap', () => {
  it('ubica Bogotá dentro del mapa de Colombia', () => {
    const [x, y] = project(4.61, -74.08);
    expect(x).toBeGreaterThan(0); expect(x).toBeLessThan(MAP_WIDTH);
    expect(y).toBeGreaterThan(0); expect(y).toBeLessThan(MAP_HEIGHT);
  });

  it('clic en el punto de una tienda la selecciona', async () => {
    const onSelect = vi.fn();
    render(<StoresMap selectedId={null} onSelect={onSelect}
      stores={[{ id: 7, name: 'Centro', zoneId: 1, achievementPct: 92, latitude: 4.61, longitude: -74.08 }]} />);
    await userEvent.click(screen.getByRole('button', { name: /Centro/ }));
    expect(onSelect).toHaveBeenCalledWith(7);
  });
});
