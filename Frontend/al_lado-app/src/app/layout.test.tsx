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
});
