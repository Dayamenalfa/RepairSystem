import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import * as z from 'zod'
import { useAuth } from '@/contexts/AuthContext'
import { Alert, Button, Checkbox, Field, Input } from '@/components/ui'
import { http } from '@/lib/http'
import { mensajeError } from '@/lib/errores'

const registerSchema = z.object({
  nombres: z.string().min(2, 'Ingresa tus nombres'),
  apellidos: z.string().min(2, 'Ingresa tus apellidos'),
  documento: z.string().regex(/^\d{6,12}$/, 'El documento debe tener entre 6 y 12 dígitos'),
  email: z.email('Ingresa un correo válido'),
  telefono: z.string().regex(/^\d{7,15}$/, 'El teléfono debe tener entre 7 y 15 dígitos'),
  password: z
    .string()
    .regex(
      /^(?=.*[A-Z])(?=.*\d).{8,64}$/,
      'Entre 8 y 64 caracteres, con una mayúscula y un número',
    ),
  aceptaTratamientoDatos: z
    .boolean()
    .refine((val) => val === true, 'Debes aceptar el tratamiento de datos'),
})

type RegisterForm = z.infer<typeof registerSchema>

export function RegisterClientePage() {
  const navigate = useNavigate()
  const { login } = useAuth()
  const [apiError, setApiError] = useState<string | null>(null)

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<RegisterForm>({
    resolver: zodResolver(registerSchema),
    defaultValues: { aceptaTratamientoDatos: false },
  })

  const onSubmit = async (data: RegisterForm) => {
    try {
      setApiError(null)
      await http.post('/auth/registro-cliente', data)
      await login(data.email, data.password)
      navigate('/cliente/inicio', { replace: true })
    } catch (error) {
      setApiError(mensajeError(error, 'Error al crear la cuenta. Intenta de nuevo.'))
    }
  }

  return (
    <div className="mx-auto max-w-xl px-6 py-section">
      <div className="text-center">
        <h1 className="text-heading text-carbon">Crear cuenta de cliente</h1>
        <p className="mt-2 text-body-sm text-ash">
          Registra tus datos para empezar a gestionar tus equipos.
        </p>
      </div>

      <form onSubmit={handleSubmit(onSubmit)} className="mt-8 flex flex-col gap-4">
        {apiError && (
          <Alert variant="danger" title="No se pudo registrar">
            {apiError}
          </Alert>
        )}

        <div className="grid gap-4 md:grid-cols-2">
          <Field label="Nombres" htmlFor="nombres" error={errors.nombres?.message}>
            <Input
              id="nombres"
              autoComplete="given-name"
              {...register('nombres')}
              invalid={!!errors.nombres}
            />
          </Field>
          <Field label="Apellidos" htmlFor="apellidos" error={errors.apellidos?.message}>
            <Input
              id="apellidos"
              autoComplete="family-name"
              {...register('apellidos')}
              invalid={!!errors.apellidos}
            />
          </Field>
          <Field
            label="Documento de identidad"
            htmlFor="documento"
            error={errors.documento?.message}
          >
            <Input
              id="documento"
              autoComplete="off"
              {...register('documento')}
              invalid={!!errors.documento}
            />
          </Field>
          <Field label="Teléfono" htmlFor="telefono" error={errors.telefono?.message}>
            <Input
              id="telefono"
              type="tel"
              autoComplete="tel"
              {...register('telefono')}
              invalid={!!errors.telefono}
            />
          </Field>
        </div>

        <Field label="Correo electrónico" htmlFor="email" error={errors.email?.message}>
          <Input
            id="email"
            type="email"
            autoComplete="email"
            {...register('email')}
            invalid={!!errors.email}
          />
        </Field>

        <Field
          label="Contraseña"
          htmlFor="password"
          hint="Entre 8 y 64 caracteres, con una mayúscula y un número."
          error={errors.password?.message}
        >
          <Input
            id="password"
            type="password"
            autoComplete="new-password"
            {...register('password')}
            invalid={!!errors.password}
          />
        </Field>

        <div className="mt-2">
          <Checkbox
            label={
              <>
                Acepto la{' '}
                <Link
                  to="/privacidad"
                  target="_blank"
                  rel="noopener noreferrer"
                  className="font-bold underline hover:text-ash"
                  onClick={(e) => e.stopPropagation()} // Evita que el clic active el checkbox
                >
                  política de tratamiento de datos personales
                </Link>
              </>
            }
            error={errors.aceptaTratamientoDatos?.message}
            {...register('aceptaTratamientoDatos')}
          />
        </div>

        <Button type="submit" loading={isSubmitting} className="mt-4 w-full">
          Crear cuenta
        </Button>
      </form>

      <p className="mt-6 text-center text-body-sm text-ash">
        ¿Ya tienes cuenta?{' '}
        <Link to="/login" className="text-carbon font-bold underline">
          Inicia sesión
        </Link>
      </p>
    </div>
  )
}
