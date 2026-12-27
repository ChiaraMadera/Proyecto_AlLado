import { describe, expect, it } from 'vitest';
import { screen } from '@testing-library/react';
import { renderToStaticMarkup } from 'react-dom/server';
import RootLayout from './layout';

/**
 * #114 (WCAG 2.4.1 Bloques omitibles): el layout raíz ofrece un enlace para
 * saltar la navegación y llegar directo al contenido principal.
 */
function renderLayout() {
  // El layout renderiza <html>/<body>: se arma el marcado en el servidor y se
  // copia el <body> al documento de jsdom para consultarlo por rol.
  const html = renderToStaticMarkup(
    <RootLayout>
      <p>Contenido de la página</p>
    </RootLayout>,
  );
  const doc = new DOMParser().parseFromString(html, 'text/html');
  document.body.innerHTML = doc.body.innerHTML;
  return doc;
}

describe('RootLayout', () => {
  it('ofrece un enlace "Saltar al contenido principal" que apunta al <main>', () => {
    renderLayout();

    const enlace = screen.getByRole('link', { name: 'Saltar al contenido principal' });
    const main = screen.getByRole('main');

    expect(enlace).toHaveAttribute('href', '#contenido-principal');
    expect(main).toHaveAttribute('id', 'contenido-principal');
    expect(main).toHaveTextContent('Contenido de la página');
  });

  it('pone el enlace de salto antes que la navegación', () => {
    renderLayout();

    const enlace = screen.getByRole('link', { name: 'Saltar al contenido principal' });
    const navegacion = screen.getByRole('navigation', { name: 'Navegación principal' });

    // El enlace tiene que ser el primer destino del tabulador.
    expect(enlace.compareDocumentPosition(navegacion) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
  });

  it('abre la conexión con la API antes de hidratar (preconnect, #100)', () => {
    const doc = renderLayout();

    const hints = [...doc.head.querySelectorAll('link[rel="preconnect"]')];

    // Sin NEXT_PUBLIC_API_URL en los tests, el origen es el valor por defecto de la app.
    expect(hints.map((link) => link.getAttribute('href'))).toEqual(['http://localhost:8080']);
    // axios no manda cookies: la conexión tiene que ser del pool CORS anónimo.
    // (DOMParser crea otro documento: se lee el atributo en lugar de usar toHaveAttribute.)
    expect(hints[0].getAttribute('crossorigin')).toBe('');
  });
});
