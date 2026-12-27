/** Origen por defecto de la API, el mismo que usa `src/lib/api.ts`. */
const ORIGEN_POR_DEFECTO = 'http://localhost:8080';

/**
 * Origen (`protocolo://host:puerto`) de la API a partir de `NEXT_PUBLIC_API_URL`.
 *
 * Lo usan la CSP de `connect-src` (`next.config.ts`) y el `preconnect` del layout
 * raíz, así que los dos apuntan siempre al mismo origen. Si la variable falta o no es
 * una URL válida se cae al valor por defecto de la app.
 */
export function apiOrigin(value: string | undefined = process.env.NEXT_PUBLIC_API_URL): string {
  try {
    return new URL(value ?? ORIGEN_POR_DEFECTO).origin;
  } catch {
    return ORIGEN_POR_DEFECTO;
  }
}
