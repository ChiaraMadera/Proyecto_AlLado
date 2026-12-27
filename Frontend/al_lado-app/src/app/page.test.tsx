import { describe, expect, it, vi } from 'vitest';
import { render, screen } from '@testing-library/react';
import HomePage from './page';

const auth = vi.hoisted(() => ({ user: null as null | { email: string; roles: string[] } }));

vi.mock('@/features/auth/hooks/useAuth', () => ({ useAuth: () => auth }));
vi.mock('@/features/home/components/PublicHome', () => ({ PublicHome: () => <p>Inicio público</p> }));
vi.mock('@/features/home/components/MemberHome', () => ({ default: () => <p>Inicio del miembro</p> }));

/** La home elige la portada según haya sesión o no (se preserva con #100). */
describe('HomePage', () => {
  it('muestra la portada pública sin sesión', () => {
    auth.user = null;
    render(<HomePage />);

    expect(screen.getByText('Inicio público')).toBeInTheDocument();
    expect(screen.queryByText('Inicio del miembro')).not.toBeInTheDocument();
  });

  it('muestra el inicio del miembro con sesión', async () => {
    auth.user = { email: 'ana@allado.com', roles: ['TRABAJADOR'] };
    render(<HomePage />);

    expect(await screen.findByText('Inicio del miembro')).toBeInTheDocument();
    expect(screen.queryByText('Inicio público')).not.toBeInTheDocument();
  });
});
