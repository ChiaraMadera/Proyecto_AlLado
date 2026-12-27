import { Suspense } from 'react';
import { describe, expect, it, vi } from 'vitest';
import { renderToReadableStream } from 'react-dom/server.edge';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { PublicHome } from './PublicHome';

/**
 * #100 (AL-FE-011): el título principal es el LCP de "/".
 *
 * `src/app/loading.tsx` envuelve la página en un Suspense. Si el contenido de ese
 * límite pesa más que el bloque progresivo de React (12,8 kB), React manda primero el
 * fallback ("Cargando AlLado…") y el contenido oculto, que se revela después con un
 * script (con una espera de ~300 ms). El héroe tiene que llegar visible en el HTML.
 */
vi.mock('@/features/oportunidades/services/oportunidadService', () => ({
  oportunidadesService: { listarPublicas: () => new Promise(() => {}) },
}));

async function htmlDeLaHome() {
  const stream = await renderToReadableStream(
    <html lang="es">
      <body>
        {/* Margen para la navegación del layout real (~3,5 kB de HTML antes del <main>). */}
        <nav aria-hidden="true">{'x'.repeat(3500)}</nav>
        <main>
          <QueryClientProvider client={new QueryClient()}>
            <Suspense fallback={<p>Cargando AlLado…</p>}>
              <PublicHome />
            </Suspense>
          </QueryClientProvider>
        </main>
      </body>
    </html>,
  );
  await stream.allReady;
  return new Response(stream).text();
}

describe('PublicHome en el HTML del servidor', () => {
  it('manda el título principal visible, sin pasar por el fallback de carga', async () => {
    const html = await htmlDeLaHome();

    const titulo = html.indexOf('id="public-home-title"');
    const oculto = html.indexOf('<div hidden');
    expect(titulo).toBeGreaterThan(-1);
    expect(html).not.toContain('Cargando AlLado…');
    // Si hay contenido diferido, el título va antes, en la parte visible.
    if (oculto > -1) expect(titulo).toBeLessThan(oculto);
  });
});
