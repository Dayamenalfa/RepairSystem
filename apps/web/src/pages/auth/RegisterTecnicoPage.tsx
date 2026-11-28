import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useForm, Controller } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import * as z from 'zod'
import { Alert, Button, Checkbox, Field, FileUpload, Input } from '@/components/ui'
import { http } from '@/lib/http'
import { mensajeError } from '@/lib/errores'

const registerTecnicoSchema = z.object({
  nombres: z.string().min(2, 'Ingresa tus nombres'),
  apellidos: z.string().min(2, 'Ingresa tus apellidos'),
  documento: z.string().regex(/^\d{6,12}$/, 'El documento debe tener entre 6 y 12 dígitos'),
  email: z.email('Ingresa un correo válido'),
  telefono: z.string().regex(/^\d{7,15}$/, 'El teléfono debe tener entre 7 y 15 dígitos'),
  nombreTaller: z.string().min(2, 'Ingresa el nombre de tu taller'),
  password: z
    .string()
    .regex(
      /^(?=.*[A-Z])(?=.*\d).{8,64}$/,
      'Entre 8 y 64 caracteres, con una mayúscula y un número',
    ),
  aceptaTratamientoDatos: z
    .boolean()
    .refine((val) => val === true, 'Debes aceptar el tratamiento de datos'),
  certificado: z.custom<File>((v) => v instanceof File, 'El certificado es obligatorio'),
})

type RegisterTecnicoForm = z.infer<typeof registerTecnicoSchema>

export function RegisterTecnicoPage() {
  const navigate = useNavigate()
  const [apiError, setApiError] = useState<string | null>(null)
  const [success, setSuccess] = useState(false)

  const {
    register,
    handleSubmit,
    control,
    formState: { errors, isSubmitting },
  } = useForm<RegisterTecnicoForm>({
    resolver: zodResolver(registerTecnicoSchema),
    defaultValues: { aceptaTratamientoDatos: false },
  })

  const onSubmit = async (data: RegisterTecnicoForm) => {
    try {
      setApiError(null)
      const formData = new FormData()
      formData.append('nombres', data.nombres)
      formData.append('apellidos', data.apellidos)
      formData.append('documento', data.documento)
      formData.append('email', data.email)
      formData.append('telefono', data.telefono)
      formData.append('nombreTaller', data.nombreTaller)
      formData.append('password', data.password)
      formData.append('aceptaTratamientoDatos', String(data.aceptaTratamientoDatos))
      formData.append('certificado', data.certificado)

      await http.post('/auth/registro-tecnico', formData, {
        headers: { 'Content-Type': 'multipart/form-data' },
      })
      setSuccess(true)
    } catch (error) {
      setApiError(mensajeError(error, 'Error al enviar la solicitud. Intenta de nuevo.'))
    }
  }

  if (success) {
    return (
      <div className="mx-auto max-w-md px-6 py-hero text-center">
        <Alert variant="success" title="Registro exitoso">
          Tu cuenta será revisada por nuestro equipo. Te notificaremos por correo cuando sea
          aprobada.
        </Alert>
        <Button onClick={() => navigate('/login')} className="mt-6">
          Volver al inicio
        </Button>
      </div>
    )
  }

  return (
    <div className="mx-auto max-w-xl px-6 py-section">
      <div className="text-center">
        <h1 className="text-heading text-carbon">Registro de técnico</h1>
        <p className="mt-2 text-body-sm text-ash">
          Únete a nuestro equipo. Requiere verificación de certificados.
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

        <Field
          label="Nombre del taller"
          htmlFor="nombreTaller"
          error={errors.nombreTaller?.message}
        >
          <Input
            id="nombreTaller"
            autoComplete="organization"
            {...register('nombreTaller')}
            invalid={!!errors.nombreTaller}
          />
        </Field>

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

        <Controller
          control={control}
          name="certificado"
          render={({ field, fieldState }) => (
            <FileUpload
              label="Certificado de técnico (PDF, JPG o PNG)"
              value={field.value || null}
              onChange={field.onChange}
              error={fieldState.error?.message}
            />
          )}
        />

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
                  onClick={(e) => e.stopPropagation()}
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
          Enviar solicitud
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
