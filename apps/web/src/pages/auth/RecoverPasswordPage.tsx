import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import * as z from 'zod'
import { isAxiosError } from 'axios'
import { Alert, Button, Field, Input } from '@/components/ui'
import { http } from '@/lib/http'

const emailSchema = z.object({ email: z.email('Correo inválido') })
const codeSchema = z.object({ codigo: z.string().length(6, 'El código debe tener 6 dígitos') })
const resetSchema = z
  .object({
    password: z
      .string()
      .regex(
        /^(?=.*[A-Z])(?=.*\d).{8,64}$/,
        'Entre 8 y 64 caracteres, con una mayúscula y un número',
      ),
    confirmPassword: z.string().min(8, 'Mínimo 8 caracteres'),
  })
  .refine((data) => data.password === data.confirmPassword, {
    message: 'Las contraseñas no coinciden',
    path: ['confirmPassword'],
  })

type Step = 1 | 2 | 3

export function RecoverPasswordPage() {
  const navigate = useNavigate()
  const [step, setStep] = useState<Step>(1)
  const [email, setEmail] = useState('')
  const [token, setToken] = useState('')
  const [apiError, setApiError] = useState<string | null>(null)

  const form1 = useForm<z.infer<typeof emailSchema>>({ resolver: zodResolver(emailSchema) })
  const form2 = useForm<z.infer<typeof codeSchema>>({ resolver: zodResolver(codeSchema) })
  const form3 = useForm<z.infer<typeof resetSchema>>({ resolver: zodResolver(resetSchema) })

  const onSubmitStep1 = async (data: z.infer<typeof emailSchema>) => {
    try {
      setApiError(null)
      await http.post('/auth/recuperar-password', data)
      setEmail(data.email)
      setStep(2)
    } catch {
      setApiError('Error al solicitar recuperación. Intenta de nuevo.')
    }
  }

  const onSubmitStep2 = async (data: z.infer<typeof codeSchema>) => {
    try {
      setApiError(null)
      const res = await http.post<{ tokenTemporal: string }>('/auth/verificar-codigo', {
        email,
        codigo: data.codigo,
      })
      setToken(res.data.tokenTemporal)
      setStep(3)
    } catch (error) {
      if (isAxiosError(error) && error.response?.data?.message) {
        setApiError(error.response.data.message)
      } else {
        setApiError('Código inválido.')
      }
    }
  }

  const onSubmitStep3 = async (data: z.infer<typeof resetSchema>) => {
    try {
      setApiError(null)
      await http.post('/auth/restablecer-password', {
        tokenTemporal: token,
        nuevaPassword: data.password,
      })
      navigate('/login', { replace: true })
    } catch {
      setApiError('Error al cambiar la contraseña.')
    }
  }

  return (
    <div className="mx-auto max-w-md px-6 py-hero">
      <div className="text-center">
        <h1 className="text-heading text-carbon">Recuperar contraseña</h1>
        <p className="mt-2 text-body-sm text-ash">
          {step === 1 && 'Ingresa tu correo electrónico.'}
          {step === 2 && 'Ingresa el código de 6 dígitos que enviamos a tu correo.'}
          {step === 3 && 'Crea una nueva contraseña.'}
        </p>
      </div>

      {apiError && (
        <Alert variant="danger" title="Error" className="mt-6">
          {apiError}
        </Alert>
      )}

      {step === 1 && (
        <form onSubmit={form1.handleSubmit(onSubmitStep1)} className="mt-8 flex flex-col gap-4">
          <Field
            label="Correo electrónico"
            htmlFor="email"
            error={form1.formState.errors.email?.message}
          >
            <Input
              id="email"
              type="email"
              autoComplete="email"
              {...form1.register('email')}
              invalid={!!form1.formState.errors.email}
            />
          </Field>
          <Button type="submit" loading={form1.formState.isSubmitting} className="mt-2 w-full">
            Enviar código
          </Button>
        </form>
      )}

      {step === 2 && (
        <form onSubmit={form2.handleSubmit(onSubmitStep2)} className="mt-8 flex flex-col gap-4">
          <Field
            label="Código de 6 dígitos"
            htmlFor="codigo"
            error={form2.formState.errors.codigo?.message}
          >
            <Input
              id="codigo"
              type="text"
              inputMode="numeric"
              autoComplete="one-time-code"
              {...form2.register('codigo')}
              invalid={!!form2.formState.errors.codigo}
            />
          </Field>
          <Button type="submit" loading={form2.formState.isSubmitting} className="mt-2 w-full">
            Verificar código
          </Button>
        </form>
      )}

      {step === 3 && (
        <form onSubmit={form3.handleSubmit(onSubmitStep3)} className="mt-8 flex flex-col gap-4">
          <Field
            label="Nueva contraseña"
            htmlFor="password"
            error={form3.formState.errors.password?.message}
          >
            <Input
              id="password"
              type="password"
              autoComplete="new-password"
              {...form3.register('password')}
              invalid={!!form3.formState.errors.password}
            />
          </Field>
          <Field
            label="Confirmar nueva contraseña"
            htmlFor="confirmPassword"
            error={form3.formState.errors.confirmPassword?.message}
          >
            <Input
              id="confirmPassword"
              type="password"
              autoComplete="new-password"
              {...form3.register('confirmPassword')}
              invalid={!!form3.formState.errors.confirmPassword}
            />
          </Field>
          <Button type="submit" loading={form3.formState.isSubmitting} className="mt-2 w-full">
            Guardar contraseña
          </Button>
        </form>
      )}

      <div className="mt-8 text-center">
        <Link to="/login" className="text-body-sm text-carbon underline hover:text-ash">
          Volver al inicio de sesión
        </Link>
      </div>
    </div>
  )
}
