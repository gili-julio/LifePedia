import { zodResolver } from '@hookform/resolvers/zod'
import { Loader2Icon, TimerIcon } from 'lucide-react'
import { useEffect, useState } from 'react'
import { Controller, useForm, useWatch } from 'react-hook-form'
import { Link, useLocation, useNavigate } from 'react-router'
import { toast } from 'sonner'
import { z } from 'zod'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Checkbox } from '@/components/ui/checkbox'
import { Field, FieldError, FieldGroup, FieldLabel } from '@/components/ui/field'
import { Input } from '@/components/ui/input'
import { ApiError } from '@/lib/api'
import { AuthLayout } from './AuthLayout'
import { returnTo, useAuth } from './auth-context'
import { GoogleSignIn } from './GoogleSignIn'

const schema = z.object({
  email: z.email('Informe um e-mail válido.'),
  password: z.string().min(1, 'Informe sua senha.'),
  remember: z.boolean(),
})

type FormValues = z.infer<typeof schema>

export function LoginPage() {
  const { login } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const from = returnTo(location.state)

  const form = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: { email: '', password: '', remember: false },
  })
  const { errors, isSubmitting } = form.formState
  const remember = useWatch({ control: form.control, name: 'remember' })
  const [secondsLeft, startWait] = useCountdown()
  const waiting = secondsLeft > 0

  async function onSubmit(values: FormValues) {
    if (waiting) return
    try {
      await login(values)
      navigate(from, { replace: true })
    } catch (error) {
      if (error instanceof ApiError && error.status === 429 && error.retryAfter) {
        toast.dismiss()
        startWait(error.retryAfter)
        return
      }
      toast.error(error instanceof ApiError ? error.message : 'Não foi possível entrar.')
    }
  }

  return (
    <AuthLayout>
      <Card>
        <CardHeader>
          <CardTitle className="text-xl">Entrar</CardTitle>
          <CardDescription>Acesse sua conta para continuar.</CardDescription>
        </CardHeader>
        <CardContent>
          <form onSubmit={form.handleSubmit(onSubmit)} noValidate>
            <FieldGroup>
              <Field data-invalid={!!errors.email}>
                <FieldLabel htmlFor="email">E-mail</FieldLabel>
                <Input id="email" type="email" autoComplete="email" placeholder="voce@exemplo.com"
                  aria-invalid={!!errors.email} {...form.register('email')} />
                <FieldError errors={[errors.email]} />
              </Field>
              <Field data-invalid={!!errors.password}>
                <FieldLabel htmlFor="password">Senha</FieldLabel>
                <Input id="password" type="password" autoComplete="current-password"
                  aria-invalid={!!errors.password} {...form.register('password')} />
                <FieldError errors={[errors.password]} />
              </Field>
              <Field orientation="horizontal">
                <Controller control={form.control} name="remember" render={({ field }) => (
                  <Checkbox id="remember" checked={field.value} onCheckedChange={(v) => field.onChange(v === true)} />
                )} />
                <FieldLabel htmlFor="remember" className="font-normal">Lembrar de mim</FieldLabel>
              </Field>
              {waiting && (
                <p role="alert" className="flex gap-2 rounded-lg border border-warning/40 bg-warning/15 px-3 py-2 text-sm text-warning-text">
                  <TimerIcon className="mt-0.5 size-4 shrink-0" aria-hidden />
                  <span>
                    Muitas senhas erradas. Por segurança, espere{' '}
                    <span className="font-medium tabular-nums">{formatWait(secondsLeft)}</span> para tentar de novo
                    {' '}ou entre com o Google.
                  </span>
                </p>
              )}
              <Button type="submit" className="w-full" disabled={isSubmitting || waiting}>
                {isSubmitting && <Loader2Icon className="animate-spin" />}
                Entrar
              </Button>
              <GoogleSignIn remember={remember} text="signin_with" />
              <p className="text-center text-sm text-muted-foreground">
                Ainda não tem conta?{' '}
                <Link to="/cadastro" state={location.state} className="font-medium text-foreground underline underline-offset-4">
                  Cadastre-se
                </Link>
              </p>
            </FieldGroup>
          </form>
        </CardContent>
      </Card>
    </AuthLayout>
  )
}

/** Contagem regressiva em segundos (atualiza a cada segundo); `start(segundos)` começa de novo. */
function useCountdown(): [number, (seconds: number) => void] {
  const [clock, setClock] = useState<{ until: number; now: number } | null>(null)
  const left = clock ? Math.max(0, Math.ceil((clock.until - clock.now) / 1000)) : 0
  const active = left > 0
  useEffect(() => {
    if (!active) return
    const timer = window.setInterval(() => setClock((c) => c && { ...c, now: Date.now() }), 1000)
    return () => window.clearInterval(timer)
  }, [active])
  return [left, (seconds) => {
    const now = Date.now()
    setClock({ until: now + seconds * 1000, now })
  }]
}

function formatWait(seconds: number) {
  const unit = (n: number, one: string, many: string) => `${n} ${n === 1 ? one : many}`
  if (seconds < 60) return unit(seconds, 'segundo', 'segundos')
  const minutes = Math.floor(seconds / 60)
  const rest = seconds % 60
  return rest === 0 ? unit(minutes, 'minuto', 'minutos') : `${unit(minutes, 'minuto', 'minutos')} e ${unit(rest, 'segundo', 'segundos')}`
}
