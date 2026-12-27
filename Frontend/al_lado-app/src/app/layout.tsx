import './globals.css';
import { Navbar } from '@/components/layout/Navbar';
import { Providers } from './providers';

export const metadata = {
  title: 'AlLado - Servicios Locales',
  description: 'Personas de tu barrio para lo que necesitás.',
};

export default function RootLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  return (
    <html lang="es">
      <body className="min-h-screen flex flex-col bg-[#0b0b0c] text-zinc-100">
        {/* WCAG 2.4.1: primer destino del tabulador, visible solo con foco. */}
        <a
          href="#contenido-principal"
          className={
            'sr-only focus:not-sr-only focus:fixed focus:left-4 focus:top-4 focus:z-50 ' +
            'focus:rounded-lg focus:bg-[#ffc107] focus:px-4 focus:py-2 focus:font-bold focus:text-black'
          }
        >
          Saltar al contenido principal
        </a>
        <Providers>
          <Navbar />
          <main
            id="contenido-principal"
            tabIndex={-1}
            className="flex-1 w-full max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-6 pb-24 md:pb-10 focus:outline-none"
          >
            {children}
          </main>
        </Providers>
      </body>
    </html>
  );
}
