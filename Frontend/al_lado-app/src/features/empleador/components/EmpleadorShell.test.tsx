import { describe, expect, it, vi } from 'vitest';
import { fireEvent, render, screen } from '@testing-library/react';
import { EmpleadorShell } from './EmpleadorShell';

/** #112 (ACC-03): landmarks del espacio empleador con nombre propio. */
vi.mock('@/features/auth/hooks/useAuth', () => ({
  useAuth: () => ({
    user: { email: 'e@demo.com', roles: ['ROLE_EMPLEADOR'] },
    userId: 2,
    loading: false,
    logout: vi.fn(),
  }),
}));

describe('EmpleadorShell', () => {
  it('la barra lateral y sus menús tienen nombre accesible', () => {
    render(
      <EmpleadorShell>
        <p>Contenido</p>
      </EmpleadorShell>,
    );

    const lateral = screen.getByRole('complementary', { name: 'Espacio empleador' });
    expect(lateral).toContainElement(
      screen.getByRole('navigation', { name: 'Menú del empleador' }),
    );

    fireEvent.click(screen.getByRole('button', { name: /espacio empleador/i }));

    expect(
      screen.getByRole('navigation', { name: 'Menú del empleador (móvil)' }),
    ).toBeInTheDocument();
    expect(screen.getByText('Contenido')).toBeInTheDocument();
  });
});
