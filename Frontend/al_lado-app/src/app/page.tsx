import { HomeSwitch } from '@/features/home/components/HomeSwitch';
import { PublicHome } from '@/features/home/components/PublicHome';

/**
 * Home (componente de servidor, #100 / AL-FE-011): la portada pública se renderiza en
 * el servidor y `HomeSwitch` la reemplaza por el inicio del miembro si hay sesión.
 */
export default function HomePage() {
  return <HomeSwitch publicHome={<PublicHome />} />;
}
