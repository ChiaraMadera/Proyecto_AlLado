import * as React from 'react';
import { cn } from '@/lib/utils';

export interface ScrollableRegionProps extends React.HTMLAttributes<HTMLDivElement> {
  /** Nombre accesible de la región (por ejemplo, "Tabla de usuarios"). */
  label: string;
}

/**
 * Contenedor con desplazamiento horizontal alcanzable con el teclado.
 *
 * Recibe el foco (`tabIndex={0}`) para que las flechas lo desplacen y se anuncia
 * como región con nombre (WCAG 2.1.1, regla axe `scrollable-region-focusable`).
 * Tab sale de la región normalmente, sin trampa de foco.
 */
export function ScrollableRegion({ label, className, children, ...rest }: ScrollableRegionProps) {
  return (
    <div
      role="region"
      aria-label={label}
      tabIndex={0}
      className={cn(
        'overflow-x-auto focus:outline-none focus-visible:ring-2 focus-visible:ring-inset focus-visible:ring-[#ffc107]',
        className,
      )}
      {...rest}
    >
      {children}
    </div>
  );
}
