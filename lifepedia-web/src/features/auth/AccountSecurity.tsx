import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { CheckCircle2Icon, KeyRoundIcon, Loader2Icon, LogOutIcon, MonitorSmartphoneIcon } from 'lucide-react'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { toast } from 'sonner'
import { z } from 'zod'
import { DialogBody, DialogScrollContent } from '@/components/DialogLayout'
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from '@/components/ui/alert-dialog'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Dialog, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { Field, FieldDescription, FieldError, FieldGroup, FieldLabel } from '@/components/ui/field'
import { Input } from '@/components/ui/input'
import { api, ApiError } from '@/lib/api'
import { useAuth } from './auth-context'
import { useAuthConfig } from './auth-config'
import { GoogleButton } from './GoogleButton'
import type { PasswordChangeRequest, SessionsInfo, User } from './types'

const SESSIONS_KEY = ['auth', 'sessions'] as const

/** Senha (trocar ou criar) e "sair dos outros aparelhos", no perfil. */
export function AccountSecurity() {
  const { user } = useAuth()
  const queryClient = useQueryClient()
  const [changing, setChanging] = useState(false)
  const [confirming, setConfirming] = useState(false)
  const sessions = useQuery({ queryKey: SESSIONS_KEY, queryFn: () => api<SessionsInfo>('/api/users/me/sessions') })
  const signOutOthers = useMutation({
    mutationFn: () => api<void>('/api/users/me/sessions', { method: 'DELETE' }),
    onSuccess: () => {
      toast.success('Pronto: os outros aparelhos saíram da sua conta.')
      void queryClient.invalidateQueries({ queryKey: SESSIONS_KEY })
    },
    onError: (error) => toast.error(error instanceof ApiError ? error.message : 'Não foi possível encerrar as outras sessões.'),
  })
  if (!user) return null

  const others = sessions.data?.others ?? 0

  return (
    <Card>
      <CardHeader>
        <CardTitle>Senha e aparelhos</CardTitle>
        <CardDescription>
          {user.hasPassword
            ? 'Troque a senha quando quiser. Ao trocar, os outros aparelhos saem da conta e este continua conectado.'
            : 'Sua conta entra pelo Google. Se quiser, crie uma senha para entrar também com e-mail e senha.'}
        </CardDescription>
      </CardHeader>
      <CardContent className="space-y-4">
        <Button variant="outline" onClick={() => setChanging(true)}>
          <KeyRoundIcon /> {user.hasPassword ? 'Trocar senha' : 'Criar senha'}
        </Button>

        <div className="flex flex-col gap-3 border-t pt-4 sm:flex-row sm:items-center sm:justify-between">
          <p className="flex items-start gap-2 text-sm">
            <MonitorSmartphoneIcon className="mt-0.5 size-4 shrink-0 text-muted-foreground" aria-hidden />
            <span>
              {sessions.isPending ? 'Verificando os aparelhos conectados…'
                : sessions.isError ? 'Não deu para ver os outros aparelhos agora. Você ainda pode encerrar as outras sessões.'
                : others === 0 ? 'Sua conta está aberta só neste aparelho.'
                : others === 1 ? 'Sua conta também está aberta em outro aparelho ou navegador.'
                : `Sua conta também está aberta em outros ${others} aparelhos ou navegadores.`}
            </span>
          </p>
          <Button variant="outline" className="shrink-0" disabled={(others === 0 && !sessions.isError) || signOutOthers.isPending} onClick={() => setConfirming(true)}>
            {signOutOthers.isPending ? <Loader2Icon className="animate-spin" /> : <LogOutIcon />} Sair dos outros aparelhos
          </Button>
        </div>
      </CardContent>

      <PasswordDialog open={changing} onOpenChange={setChanging} />

      <AlertDialog open={confirming} onOpenChange={setConfirming}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>Sair dos outros aparelhos?</AlertDialogTitle>
            <AlertDialogDescription>
              Todos os outros aparelhos e navegadores saem da sua conta na hora. Este continua conectado. Use se esqueceu a conta
              aberta em algum lugar ou se acha que alguém entrou nela.
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel>Cancelar</AlertDialogCancel>
            <AlertDialogAction onClick={() => signOutOthers.mutate()}>Sair dos outros</AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </Card>
  )
}

/** Todos os campos validados de uma vez; a senha atual só é pedida em conta que já tem senha. */
function makeSchema(requireCurrent: boolean) {
  return z.object({
    currentPassword: z.string().max(200),
    newPassword: z.string().min(8, 'Use pelo menos 8 caracteres.').max(72, 'Use até 72 caracteres.'),
    repeat: z.string(),
  }).superRefine((v, ctx) => {
    if (requireCurrent && !v.currentPassword) ctx.addIssue({ code: 'custom', path: ['currentPassword'], message: 'Informe a senha atual.' })
    if (v.newPassword !== v.repeat) ctx.addIssue({ code: 'custom', path: ['repeat'], message: 'As senhas não são iguais.' })
  })
}

type FormValues = z.infer<ReturnType<typeof makeSchema>>

function PasswordDialog({ open, onOpenChange }: { open: boolean; onOpenChange: (open: boolean) => void }) {
  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogScrollContent className="sm:max-w-md">
        <PasswordForm onDone={() => onOpenChange(false)} />
      </DialogScrollContent>
    </Dialog>
  )
}

function PasswordForm({ onDone }: { onDone: () => void }) {
  const { user, setUser } = useAuth()
  const { data: config } = useAuthConfig()
  const queryClient = useQueryClient()
  const creating = !!user && !user.hasPassword
  const [googleCredential, setGoogleCredential] = useState<string | null>(null)
  const [googleError, setGoogleError] = useState<string | null>(null)
  const [schema] = useState(() => makeSchema(!creating))
  const form = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: { currentPassword: '', newPassword: '', repeat: '' },
  })
  const { errors, isSubmitting } = form.formState

  function confirmGoogle(credential: string) {
    setGoogleCredential(credential)
    setGoogleError(null)
  }

  async function onSubmit(values: FormValues) {
    if (creating && !googleCredential) {
      setGoogleError('Confirme com a sua conta Google.')
      return
    }
    const body: PasswordChangeRequest = creating
      ? { newPassword: values.newPassword, googleCredential: googleCredential! }
      : { currentPassword: values.currentPassword, newPassword: values.newPassword }
    try {
      setUser(await api<User>('/api/users/me/password', { method: 'PUT', body }))
      void queryClient.invalidateQueries({ queryKey: SESSIONS_KEY })
      toast.success(creating ? 'Senha criada. Os outros aparelhos saíram da conta.' : 'Senha trocada. Os outros aparelhos saíram da conta.')
      onDone()
    } catch (error) {
      if (!(error instanceof ApiError)) {
        toast.error('Não foi possível salvar a senha.')
        return
      }
      const fields = Object.entries(error.fieldErrors).filter(([field]) => field === 'currentPassword' || field === 'newPassword')
      for (const [field, message] of fields) form.setError(field as 'currentPassword' | 'newPassword', { message })
      if (fields.length > 0) return
      if (!creating && error.status === 400 && /senha incorreta/i.test(error.message)) {
        form.setError('currentPassword', { message: error.message }, { shouldFocus: true })
      } else if (creating && error.status === 400) {
        setGoogleCredential(null)
        setGoogleError(error.message)
      } else {
        toast.error(error.message)
      }
    }
  }

  return (
    <form onSubmit={form.handleSubmit(onSubmit)} noValidate className="contents">
      <DialogHeader>
        <DialogTitle>{creating ? 'Criar senha' : 'Trocar senha'}</DialogTitle>
        <DialogDescription>Os outros aparelhos saem da conta. Este continua conectado.</DialogDescription>
      </DialogHeader>
      <DialogBody>
        <FieldGroup className="gap-4">
          {creating ? (
            <Field data-invalid={!!googleError}>
              <FieldLabel>Confirme que é você</FieldLabel>
              {googleCredential ? (
                <p className="flex items-center gap-2 text-sm"><CheckCircle2Icon className="size-4 text-income" aria-hidden /> Confirmado com o Google.</p>
              ) : config?.googleClientId ? (
                <GoogleButton onCredential={confirmGoogle} text="continue_with" />
              ) : (
                <p className="text-sm text-muted-foreground">O login com Google não está disponível agora. Tente mais tarde.</p>
              )}
              {googleError ? <FieldError>{googleError}</FieldError>
                : <FieldDescription>Sua conta entra pelo Google, então a confirmação é por ele.</FieldDescription>}
            </Field>
          ) : (
            <Field data-invalid={!!errors.currentPassword}>
              <FieldLabel htmlFor="password-current">Senha atual</FieldLabel>
              <Input id="password-current" type="password" autoComplete="current-password" className="text-base md:text-sm"
                aria-invalid={!!errors.currentPassword} {...form.register('currentPassword')} />
              <FieldError errors={[errors.currentPassword]} />
            </Field>
          )}
          <Field data-invalid={!!errors.newPassword}>
            <FieldLabel htmlFor="password-new">Nova senha</FieldLabel>
            <Input id="password-new" type="password" autoComplete="new-password" className="text-base md:text-sm"
              aria-invalid={!!errors.newPassword} {...form.register('newPassword')} />
            {errors.newPassword ? <FieldError errors={[errors.newPassword]} />
              : <FieldDescription>De 8 a 72 caracteres.</FieldDescription>}
          </Field>
          <Field data-invalid={!!errors.repeat}>
            <FieldLabel htmlFor="password-repeat">Repita a nova senha</FieldLabel>
            <Input id="password-repeat" type="password" autoComplete="new-password" className="text-base md:text-sm"
              aria-invalid={!!errors.repeat} {...form.register('repeat')} />
            <FieldError errors={[errors.repeat]} />
          </Field>
        </FieldGroup>
      </DialogBody>
      <DialogFooter>
        <Button type="button" variant="outline" onClick={onDone}>Cancelar</Button>
        <Button type="submit" disabled={isSubmitting}>
          {isSubmitting && <Loader2Icon className="animate-spin" />}
          {creating ? 'Criar senha' : 'Trocar senha'}
        </Button>
      </DialogFooter>
    </form>
  )
}
