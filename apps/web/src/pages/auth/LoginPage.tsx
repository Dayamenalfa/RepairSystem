import { useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import * as z from 'zod'
import { isAxiosError } from 'axios'
import { homeRouteForRole, useAuth } from '@/contexts/AuthContext'
import { Alert, Button, Field, Input } from '@/components/ui'

const loginSchema = z.object({
  email: z.email('Ingresa un correo electrónico válido'),
  password: z.string().min(1, 'La contraseña es obligatoria'),
})

type LoginForm = z.infer<typeof loginSchema>

export function LoginPage() {
  const { login } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [apiError, setApiError] = useState<string | null>(null)

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<LoginForm>({
    resolver: zodResolver(loginSchema),
  })

  const onSubmit = async (data: LoginForm) => {
    try {
      setApiError(null)
      const res = await login(data.email, data.password)
      const from = (location.state as { from?: { pathname: string } })?.from?.pathname
      navigate(from || homeRouteForRole(res.usuario.rol), { replace: true })
    } catch (error) {
      if (isAxiosError(error)) {
        if (error.response?.status === 401) {
          setApiError('Correo o contraseña incorrectos')
        } else if (error.response?.data?.message) {
          setApiError(error.response.data.message)
        } else {
          setApiError('Error al iniciar sesión. Intenta de nuevo.')
        }
      } else {
        setApiError('Error al iniciar sesión. Intenta de nuevo.')
      }
    }
  }

  return (
    <div className="mx-auto max-w-md px-6 py-hero">
      <div className="text-center">
        <h1 className="text-heading text-carbon">Iniciar sesión</h1>
        <p className="mt-2 text-body-sm text-ash">
          Ingresa a tu cuenta para gestionar tus reparaciones.
        </p>
      </div>

      <form onSubmit={handleSubmit(onSubmit)} className="mt-8 flex flex-col gap-4">
        {apiError && (
          <Alert variant="danger" title="No se pudo iniciar sesión">
            {apiError}
          </Alert>
        )}

        <Field label="Correo electrónico" htmlFor="email" error={errors.email?.message}>
          <Input
            id="email"
            type="email"
            autoComplete="username"
            {...register('email')}
            invalid={!!errors.email}
          />
        </Field>

        <Field label="Contraseña" htmlFor="password" error={errors.password?.message}>
          <Input
            id="password"
            type="password"
            autoComplete="current-password"
            {...register('password')}
            invalid={!!errors.password}
          />
        </Field>

        <div className="flex justify-end">
          <Link
            to="/recuperar-password"
            className="text-body-sm text-carbon underline hover:text-ash"
          >
            ¿Olvidaste tu contraseña?
          </Link>
        </div>

        <Button type="submit" loading={isSubmitting} className="mt-2 w-full">
          Ingresar
        </Button>
      </form>

      <div className="mt-8 border-t border-concrete pt-6 text-center text-body-sm">
        <p className="text-ash">¿No tienes cuenta?</p>
        <div className="mt-2 flex flex-col gap-2">
          <Link to="/registro" className="text-carbon font-bold underline hover:text-ash">
            Registrarme como cliente
          </Link>
          <Link to="/registro-tecnico" className="text-carbon font-bold underline hover:text-ash">
            Registrarme como técnico
          </Link>
        </div>
      </div>
    </div>
  )
}
