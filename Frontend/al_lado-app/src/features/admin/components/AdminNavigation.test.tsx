import { describe, expect, it, vi } from 'vitest';
import { render, screen } from '@testing-library/react';
import { AdminNavigation } from './AdminNavigation';

/**
 * #112 (ACC-03): las regiones landmark del panel tienen nombre propio, así no se
 * confunden con otros <aside> de la página (landmark-unique).
 */
vi.mock('@/features/auth/hooks/useAuth', () => ({
  useAuth: () => ({ logout: vi.fn() }),
}));

describe('AdminNavigation', () => {
  it('la barra lateral y su menú tienen nombre accesible', () => {
    render(<AdminNavigation />);

    const lateral = screen.getByRole('complementary', { name: 'Panel de administración' });

    expect(lateral).toContainElement(screen.getByRole('navigation', { name: 'Administración' }));
  });
});
