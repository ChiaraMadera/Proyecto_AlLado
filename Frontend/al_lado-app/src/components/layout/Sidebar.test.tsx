import { describe, expect, it, vi } from 'vitest';
import { render, screen } from '@testing-library/react';
import Sidebar from './Sidebar';
import BottomNav from './BottomNav';

/** #112 (ACC-03): landmarks del espacio trabajador con nombre propio. */
vi.mock('@/features/auth/hooks/useAuth', () => ({
  useAuth: () => ({ logout: vi.fn() }),
}));

describe('Navegación del trabajador', () => {
  it('la barra lateral y la navegación inferior tienen nombres distintos', () => {
    render(
      <>
        <Sidebar />
        <BottomNav />
      </>,
    );

    const lateral = screen.getByRole('complementary', { name: 'Espacio trabajador' });

    expect(lateral).toContainElement(
      screen.getByRole('navigation', { name: 'Menú del trabajador' }),
    );
    expect(screen.getByRole('navigation', { name: 'Accesos rápidos' })).toBeInTheDocument();
  });
});
