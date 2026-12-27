import { describe, expect, it, vi } from 'vitest';
import { render, screen, within } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import NuevoComunicadoPage from './page';
import { Button } from '@/components/ui/button';

/**
 * #118 (target-size): el enlace a /admin/comunicados envolvía un <button>, así
 * que el área propia del enlace quedaba tapada por el botón (2 px de alto).
 */
vi.mock('@/features/auth/hooks/useAuth', () => ({
  useAuth: () => ({ user: { email: 'admin@demo.com', roles: ['ROLE_ADMIN'] }, userId: 1 }),
}));
vi.mock('@/features/comunidad/services/moderacionService', () => ({
  comunicadosService: { crear: vi.fn() },
}));

function renderPage() {
  return render(
    <QueryClientProvider client={new QueryClient()}>
      <NuevoComunicadoPage />
    </QueryClientProvider>,
  );
}

describe('NuevoComunicadoPage', () => {
  it('"Volver sin crear" es un enlace propio, sin un botón anidado', () => {
    renderPage();

    const enlace = screen.getByRole('link', { name: 'Volver sin crear' });

    expect(enlace).toHaveAttribute('href', '/admin/comunicados');
    expect(within(enlace).queryByRole('button')).not.toBeInTheDocument();
  });

  it('"Volver sin crear" se ve igual que un botón outline (misma fuente de estilos)', () => {
    renderPage();
    const enlace = screen.getByRole('link', { name: 'Volver sin crear' });
    const { getByRole } = render(<Button variant="outline">Referencia</Button>);

    expect(enlace.className).toBe(getByRole('button', { name: 'Referencia' }).className);
  });

  it('mantiene el enlace de regreso y el botón de crear', () => {
    renderPage();

    expect(screen.getByRole('link', { name: /volver a comunicados/i })).toHaveAttribute(
      'href',
      '/admin/comunicados',
    );
    expect(screen.getByRole('button', { name: 'Crear comunicado' })).toBeInTheDocument();
  });
});
