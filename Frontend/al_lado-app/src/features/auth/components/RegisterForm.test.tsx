import { beforeEach, describe, expect, it, vi } from 'vitest';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { RegisterForm } from './RegisterForm';
import { AuthProvider } from './AuthProvider';
import { authService } from '../services/authService';

/**
 * HU-04: Trabajador se registra y valida correo electrónico.
 *
 * Pruebas del formulario de registro: envío de datos, validación de
 * contraseña mínima y selección de rol.
 */
vi.mock('../services/authService', () => ({
  authService: { register: vi.fn() },
}));

// AuthProvider usa el router de Next; en jsdom no hay app router.
vi.mock('next/navigation', () => ({
  useRouter: () => ({ replace: vi.fn() }),
}));

const mockRegister = vi.mocked(authService.register);

function renderRegister() {
  return render(
    <QueryClientProvider
      client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}
    >
      {/* El registro real llega a authService a través del AuthProvider. */}
      <AuthProvider>
        <RegisterForm />
      </AuthProvider>
    </QueryClientProvider>,
  );
}

describe('RegisterForm', () => {
  beforeEach(() => {
    mockRegister.mockReset();
  });

  it('envía datos completos al registrarse como trabajador', async () => {
    mockRegister.mockResolvedValue({
      token: 'jwt',
      id: 7,
      email: 'ana@mail.com',
      roles: ['ROLE_TRABAJADOR'],
    });

    renderRegister();

    fireEvent.change(screen.getByLabelText(/nombre/i), { target: { value: 'Ana' } });
    fireEvent.change(screen.getByLabelText(/apellido/i), { target: { value: 'Gomez' } });
    fireEvent.change(screen.getByLabelText(/correo/i), { target: { value: 'ana@mail.com' } });
    fireEvent.change(screen.getByLabelText(/teléfono/i), { target: { value: '+5491100000000' } });
    fireEvent.change(screen.getByLabelText('Contraseña'), { target: { value: 'Clave123!' } });
    fireEvent.click(screen.getByRole('button', { name: /crear mi cuenta/i }));

    await waitFor(() => expect(mockRegister).toHaveBeenCalledWith({
      // El mock reemplaza a authService.register, que es quien combina
      // nombre + apellido antes de enviarlo al backend.
      nombre: 'Ana',
      apellido: 'Gomez',
      email: 'ana@mail.com',
      contrasena: 'Clave123!',
      telefono: '+5491100000000',
      rol: 'TRABAJADOR',
    }));
  });

  it('rechaza contraseña menor a 8 caracteres', async () => {
    renderRegister();

    // El resto de los campos va completo: si no, la validación nativa
    // (`required`) frena el envío antes de llegar a la del formulario.
    fireEvent.change(screen.getByLabelText(/nombre/i), { target: { value: 'Ana' } });
    fireEvent.change(screen.getByLabelText(/apellido/i), { target: { value: 'Gomez' } });
    fireEvent.change(screen.getByLabelText(/correo/i), { target: { value: 'ana@mail.com' } });
    fireEvent.change(screen.getByLabelText(/teléfono/i), { target: { value: '+5491100000000' } });
    fireEvent.change(screen.getByLabelText('Contraseña'), { target: { value: 'corta' } });
    fireEvent.click(screen.getByRole('button', { name: /crear mi cuenta/i }));

    // El error se anuncia (role="alert") y queda asociado al campo.
    const contrasena = screen.getByLabelText('Contraseña');
    await waitFor(() => expect(contrasena).toHaveAttribute('aria-invalid', 'true'));
    expect(contrasena).toHaveAccessibleDescription(/al menos 8 caracteres/i);
    expect(
      screen.getAllByRole('alert').some((alerta) => /al menos 8 caracteres/i.test(alerta.textContent ?? '')),
    ).toBe(true);
    expect(mockRegister).not.toHaveBeenCalled();
  });

  it('el botón de mostrar contraseña alterna el tipo del campo etiquetado', () => {
    renderRegister();

    const contrasena = screen.getByLabelText('Contraseña');
    expect(contrasena).toHaveAttribute('type', 'password');

    fireEvent.click(screen.getByRole('button', { name: 'Mostrar contraseña' }));
    expect(screen.getByLabelText('Contraseña')).toHaveAttribute('type', 'text');
    expect(screen.getByRole('button', { name: 'Ocultar contraseña' })).toHaveAttribute(
      'aria-pressed',
      'true',
    );

    fireEvent.click(screen.getByRole('button', { name: 'Ocultar contraseña' }));
    expect(screen.getByLabelText('Contraseña')).toHaveAttribute('type', 'password');
  });

  it('permite seleccionar rol de empleador', async () => {
    mockRegister.mockResolvedValue({
      token: 'jwt',
      id: 7,
      email: 'empleador@mail.com',
      roles: ['ROLE_EMPLEADOR'],
    });

    renderRegister();

    fireEvent.change(screen.getByLabelText(/nombre/i), { target: { value: 'Empresa' } });
    fireEvent.change(screen.getByLabelText(/apellido/i), { target: { value: 'ABC' } });
    fireEvent.change(screen.getByLabelText(/correo/i), { target: { value: 'e@mail.com' } });
    fireEvent.change(screen.getByLabelText(/teléfono/i), { target: { value: '+5491100000000' } });
    fireEvent.change(screen.getByLabelText('Contraseña'), { target: { value: 'Clave123!' } });
    fireEvent.click(screen.getByRole('button', { name: /quiero contratar/i }));
    fireEvent.click(screen.getByRole('button', { name: /crear mi cuenta/i }));

    await waitFor(() => expect(mockRegister).toHaveBeenCalledWith(
      expect.objectContaining({ rol: 'EMPLEADOR' }),
    ));
  });
});
