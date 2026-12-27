import { describe, expect, it } from 'vitest';
import { apiOrigin } from './apiOrigin';

/**
 * #100 (AL-FE-011): el origen de la API se usa para la CSP de `connect-src` y para el
 * `preconnect` del layout raíz; las dos tienen que coincidir.
 */
describe('apiOrigin', () => {
  it('devuelve solo el origen de la URL configurada', () => {
    expect(apiOrigin('https://api.allado.com.ar/v1/')).toBe('https://api.allado.com.ar');
  });

  it('usa http://localhost:8080 si la variable falta', () => {
    expect(apiOrigin(undefined)).toBe('http://localhost:8080');
  });

  it('usa http://localhost:8080 si la variable no es una URL válida', () => {
    expect(apiOrigin('no es una url')).toBe('http://localhost:8080');
  });
});
