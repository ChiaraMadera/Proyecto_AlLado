import { describe, expect, it } from 'vitest';
import { render, screen } from '@testing-library/react';
import { Field } from './Field';

/**
 * Field asocia etiqueta, error y ayuda al control (WCAG 1.3.1, 3.3.2), también
 * cuando lleva un adorno superpuesto (por ejemplo, mostrar contraseña).
 */
describe('Field', () => {
  it('asocia etiqueta, error y ayuda al control', () => {
    render(
      <Field label="Nombre" hint="H" error="E">
        <input />
      </Field>,
    );

    const control = screen.getByRole('textbox', { name: 'Nombre' });
    const id = control.id;

    expect(id).not.toBe('');
    expect(screen.getByText('Nombre')).toHaveAttribute('for', id);
    expect(control).toHaveAttribute('aria-describedby', `${id}-error ${id}-hint`);
    expect(control).toHaveAttribute('aria-invalid', 'true');
    expect(screen.getByRole('alert')).toHaveTextContent('E');
  });

  it('con adorno, la etiqueta sigue apuntando al control', () => {
    render(
      <Field label="Nombre" adornment={<button type="button" aria-label="Mostrar" />}>
        <input />
      </Field>,
    );

    const control = screen.getByRole('textbox', { name: 'Nombre' });

    expect(screen.getByText('Nombre')).toHaveAttribute('for', control.id);
    expect(control.parentElement).toHaveClass('relative');
    expect(control.parentElement).toContainElement(screen.getByRole('button', { name: 'Mostrar' }));
  });
});
