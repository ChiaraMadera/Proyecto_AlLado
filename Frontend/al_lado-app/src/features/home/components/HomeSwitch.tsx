'use client';

import type { ReactNode } from 'react';
import dynamic from 'next/dynamic';
import { useAuth } from '@/features/auth/hooks/useAuth';

// AL-FE-011 (#100): el inicio del miembro (modal de postulación, formularios) solo se
// descarga con sesión; la portada pública no carga ese JS.
const MemberHome = dynamic(() => import('./MemberHome'));

/**
 * Elige la portada según la sesión. La portada pública llega ya renderizada en el
 * servidor (`publicHome`), así que este componente no la vuelve a enviar como JS.
 */
export function HomeSwitch({ publicHome }: { publicHome: ReactNode }) {
  const { user } = useAuth();
  return user ? <MemberHome /> : publicHome;
}
