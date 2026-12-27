'use client';

import dynamic from 'next/dynamic';
import { useAuth } from '@/features/auth/hooks/useAuth';
import { PublicHome } from '@/features/home/components/PublicHome';

// AL-FE-011 (#100): el inicio del miembro (modal de postulación, formularios) solo se
// descarga con sesión; la portada pública no carga ese JS.
const MemberHome = dynamic(() => import('@/features/home/components/MemberHome'));

export default function HomePage() {
  const { user } = useAuth();
  return user ? <MemberHome /> : <PublicHome />;
}
