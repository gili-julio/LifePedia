import { AlertTriangleIcon, CalendarRangeIcon, Loader2Icon, LockIcon, MoonIcon, NewspaperIcon, RotateCcwIcon, SaveIcon } from 'lucide-react'
import { useEffect, useId, useMemo, useRef, useState } from 'react'
import { Link, useBlocker } from 'react-router'
import { toast } from 'sonner'
import { PageHeader } from '@/components/PageHeader'
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
  AlertDialogTrigger,
} from '@/components/ui/alert-dialog'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Checkbox } from '@/components/ui/checkbox'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { Skeleton } from '@/components/ui/skeleton'
import { Switch } from '@/components/ui/switch'
import type { AppModule } from '@/features/auth/types'
import { useHiddenModules } from '@/features/auth/preferences'
import { useAuth } from '@/features/auth/auth-context'
import type { User } from '@/features/auth/types'
import { api, ApiError } from '@/lib/api'
import { TONE_CLASS } from '@/lib/tones'
import { cn } from '@/lib/utils'
import { useNotificationSettings, useSaveNotificationSettings } from '../api'
import { joinParts, SECTION_ORDER, SECTIONS, sectionVisible, weekdayName, WEEKDAYS } from '../digest'
import { TimeZonePicker } from '../TimeZonePicker'
import {
  defaultSettings,
  deviceTimeZone,
  digestWhen,
  LOCK_TEXT,
  MODES,
  moduleMeta,
  moduleOrder,
  noticeCount,
  TYPE_LABEL,
} from '../preferences'
import type {
  DigestSection,
  NotificationMode,
  NotificationSettings,
  NotificationSettingsRequest,
  NotificationType,
  TypeSetting,
} from '../types'

/** Tela das preferências de notificação (aberta pelo sino, pelo perfil e pela busca). */
export function NotificationPreferencesPage() {
  const { data, isLoading, isError, refetch, dataUpdatedAt } = useNotificationSettings()

  return (
    <div className="mx-auto max-w-3xl space-y-6">
      <PageHeader title="Preferências de notificações"
        description="Escolha como cada aviso chega. Vale para a sua conta, em todos os aparelhos." />
      {isLoading ? (
        <div className="space-y-4">
          {Array.from({ length: 3 }, (_, i) => <Skeleton key={i} className="h-40" />)}
        </div>
      ) : isError || !data ? (
        <Card>
          <CardContent className="flex flex-col items-start gap-3">
            <p className="flex items-center gap-2 text-sm">
              <AlertTriangleIcon className="size-4 text-warning" aria-hidden /> Não foi possível carregar suas preferências.
            </p>
            <Button variant="outline" onClick={() => void refetch()}>Tentar de novo</Button>
          </CardContent>
        </Card>
      ) : (
        <PreferencesForm key={dataUpdatedAt} settings={data} />
      )}
    </div>
  )
}

function toRequest(settings: NotificationSettings): NotificationSettingsRequest {
  const modes: NotificationSettingsRequest['modes'] = {}
  for (const t of settings.types) if (!t.lock && t.mode !== 'IMMEDIATE') modes[t.type] = t.mode
  return {
    quietEnabled: settings.quietEnabled,
    quietStart: settings.quietStart,
    quietEnd: settings.quietEnd,
    digestTime: settings.digestTime,
    timeZone: settings.timeZone,
    modes,
    digestOff: settings.digestOff ?? [],
    weeklyEnabled: settings.weeklyEnabled ?? false,
    weeklyDay: settings.weeklyDay ?? 1,
    homeCard: settings.homeCard ?? true,
  }
}

const normalized = (r: NotificationSettingsRequest) =>
  JSON.stringify({ ...r, modes: Object.entries(r.modes).sort(), digestOff: SECTION_ORDER.filter((s) => r.digestOff.includes(s)) })

const sameRequest = (a: NotificationSettingsRequest, b: NotificationSettingsRequest) => normalized(a) === normalized(b)

function PreferencesForm({ settings }: { settings: NotificationSettings }) {
  const saved = useMemo(() => toRequest(settings), [settings])
  const [draft, setDraft] = useState(saved)
  const save = useSaveNotificationSettings()
  const { setUser } = useAuth()
  const hidden = useHiddenModules()
  const device = deviceTimeZone()
  const dirty = !sameRequest(draft, saved)
  const sameQuietTimes = draft.quietEnabled && draft.quietStart === draft.quietEnd
  const invalid = sameQuietTimes || !draft.quietStart || !draft.quietEnd || !draft.digestTime
  const leaving = useRef(false)
  const blocker = useBlocker(({ currentLocation, nextLocation }) => dirty && !leaving.current
    && currentLocation.pathname !== nextLocation.pathname)

  useEffect(() => {
    if (!dirty) return
    const onBeforeUnload = (event: BeforeUnloadEvent) => event.preventDefault()
    window.addEventListener('beforeunload', onBeforeUnload)
    return () => window.removeEventListener('beforeunload', onBeforeUnload)
  }, [dirty])

  const groups = useMemo(() => {
    const byModule = new Map<AppModule | null, TypeSetting[]>()
    for (const t of settings.types) byModule.set(t.module, [...(byModule.get(t.module) ?? []), t])
    return [...byModule.entries()].sort(([a], [b]) => moduleOrder(a) - moduleOrder(b))
  }, [settings.types])

  function update(patch: Partial<NotificationSettingsRequest>) {
    setDraft((current) => ({ ...current, ...patch }))
  }

  function setMode(type: NotificationType, mode: NotificationMode) {
    setDraft((current) => {
      const modes = { ...current.modes }
      if (mode === 'IMMEDIATE') delete modes[type]
      else modes[type] = mode
      return { ...current, modes }
    })
  }

  async function submit(body: NotificationSettingsRequest, message: string) {
    try {
      await save.mutateAsync(body)
      if (body.homeCard !== saved.homeCard) setUser(await api<User>('/api/users/me'))
      toast.success(message)
    } catch (error) {
      toast.error(error instanceof ApiError ? error.message : 'Não foi possível salvar as preferências.')
    }
  }

  return (
    <div className="space-y-6">
      <SummaryCard settings={settings} draft={draft} saved={saved} hidden={hidden} onChange={update} />

      <Card>
        <CardHeader>
          <CardTitle className="flex items-center gap-2">
            <MoonIcon className="size-5 text-muted-foreground" aria-hidden /> Horário de silêncio
          </CardTitle>
          <CardDescription>
            Nada toca: sem push, sem som e sem aviso na tela (nem o resumo). O que chegar fica guardado e aparece no sino quando
            o silêncio acabar, marcado como "Chegou no silêncio".
          </CardDescription>
        </CardHeader>
        <CardContent className="space-y-4">
          <div className="flex items-center justify-between gap-3">
            <Label htmlFor="quiet-enabled" className="min-h-11 flex-1 cursor-pointer">Ligar o silêncio</Label>
            <Switch id="quiet-enabled" checked={draft.quietEnabled} onCheckedChange={(on) => update({ quietEnabled: on })}
              className="relative after:absolute after:-inset-3" />
          </div>
          {draft.quietEnabled && (
            <div className="space-y-2">
              <div className="flex flex-wrap gap-4">
                <div className="space-y-2">
                  <Label htmlFor="quiet-start">Começa</Label>
                  <Input id="quiet-start" type="time" required value={draft.quietStart} className="h-11 w-36 text-base md:h-9 md:text-sm"
                    aria-invalid={sameQuietTimes} onChange={(e) => update({ quietStart: e.target.value })} />
                </div>
                <div className="space-y-2">
                  <Label htmlFor="quiet-end">Termina</Label>
                  <Input id="quiet-end" type="time" required value={draft.quietEnd} className="h-11 w-36 text-base md:h-9 md:text-sm"
                    aria-invalid={sameQuietTimes} onChange={(e) => update({ quietEnd: e.target.value })} />
                </div>
              </div>
              {sameQuietTimes ? (
                <p className="text-sm text-destructive" role="alert">O silêncio precisa começar e terminar em horários diferentes.</p>
              ) : draft.quietStart > draft.quietEnd ? (
                <p className="text-xs text-muted-foreground">
                  Atravessa a meia-noite: das {draft.quietStart} de um dia às {draft.quietEnd} do dia seguinte.
                </p>
              ) : null}
            </div>
          )}
          <div className="space-y-2 border-t pt-4">
            <Label htmlFor="time-zone">Fuso horário</Label>
            <p className="text-xs text-muted-foreground">
              Vale para o silêncio e para o resumo. "Restaurar padrão" não muda o fuso.
            </p>
            <div className="flex flex-wrap items-center gap-2">
              <TimeZonePicker id="time-zone" value={draft.timeZone} onChange={(timeZone) => update({ timeZone })} />
              {device && device !== draft.timeZone && (
                <Button variant="outline" size="sm" className="h-auto min-h-11 w-full max-w-full whitespace-normal text-left sm:min-h-8 sm:w-auto"
                  onClick={() => update({ timeZone: device })}>
                  Usar o fuso deste aparelho ({device.replaceAll('_', ' ')})
                </Button>
              )}
            </div>
          </div>
        </CardContent>
      </Card>

      <section className="space-y-3" aria-labelledby="by-module">
        <div className="space-y-1">
          <h2 id="by-module" className="text-lg font-semibold">Avisos por módulo</h2>
          <p className="text-sm text-muted-foreground">
            "Na hora" é como sempre foi. "Só no resumo" guarda para o resumo do dia. "Desligado" não gera o aviso.
          </p>
        </div>
        {groups.map(([module, types]) => (
          <ModuleCard key={module ?? 'system'} module={module} types={types} hidden={!!module && hidden.has(module)}
            modes={draft.modes} onChange={setMode} />
        ))}
      </section>

      <div className="sticky bottom-0 z-10 -mx-4 flex items-center gap-2 border-t bg-background/95 px-4 py-3 backdrop-blur supports-[backdrop-filter]:bg-background/80 pb-[max(0.75rem,env(safe-area-inset-bottom))]">
        {dirty && (
          <p className="mr-auto shrink-0 text-xs text-muted-foreground sm:text-sm" role="status">
            <span className="sm:hidden">Não salvo</span><span className="hidden sm:inline">Alterações não salvas.</span>
          </p>
        )}
        <div className="ml-auto flex items-center justify-end gap-2">
          <AlertDialog>
            <AlertDialogTrigger asChild>
              <Button variant="outline" className="min-h-11 sm:min-h-9" disabled={save.isPending} aria-label="Restaurar padrão">
                <RotateCcwIcon className="max-sm:hidden" /> <span className="sm:hidden">Restaurar</span><span className="hidden sm:inline">Restaurar padrão</span>
              </Button>
            </AlertDialogTrigger>
            <AlertDialogContent>
              <AlertDialogHeader>
                <AlertDialogTitle>Restaurar o padrão?</AlertDialogTitle>
                <AlertDialogDescription>
                  Todos os avisos voltam para "Na hora", o silêncio é desligado e o resumo do dia volta para as 08:00 com todas as
                  partes. O resumo da semana é desligado e o cartão "Seu dia" volta ao Início. O fuso horário continua o mesmo. O
                  que já está guardado para o resumo continua indo nele.
                </AlertDialogDescription>
              </AlertDialogHeader>
              <AlertDialogFooter>
                <AlertDialogCancel>Cancelar</AlertDialogCancel>
                <AlertDialogAction onClick={() => void submit(defaultSettings(saved.timeZone), 'Preferências restauradas.')}>
                  Restaurar
                </AlertDialogAction>
              </AlertDialogFooter>
            </AlertDialogContent>
          </AlertDialog>
          <Button className="min-h-11 sm:min-h-9" disabled={!dirty || invalid || save.isPending}
            onClick={() => void submit(draft, 'Preferências salvas.')}>
            {save.isPending ? <Loader2Icon className="animate-spin" /> : <SaveIcon />} Salvar
          </Button>
        </div>
      </div>

      <AlertDialog open={blocker.state === 'blocked'} onOpenChange={(open) => { if (!open && !leaving.current) blocker.reset?.() }}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>Sair sem salvar?</AlertDialogTitle>
            <AlertDialogDescription>As mudanças nas preferências de notificação ainda não foram salvas e serão perdidas.</AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel>Continuar editando</AlertDialogCancel>
            <AlertDialogAction variant="destructive" onClick={() => { leaving.current = true; blocker.proceed?.() }}>
              Sair sem salvar
            </AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </div>
  )
}

type SummaryCardProps = {
  settings: NotificationSettings
  draft: NotificationSettingsRequest
  saved: NotificationSettingsRequest
  hidden: ReadonlySet<AppModule>
  onChange: (patch: Partial<NotificationSettingsRequest>) => void
}

/** Nome da parte no meio da frase ("Escola" é nome do módulo e fica com maiúscula). */
const partName = (section: DigestSection) => (section === 'SCHOOL' ? SECTIONS[section].label : SECTIONS[section].label.toLowerCase())

const PREVIEW_LINK = 'flex min-h-11 w-fit items-center rounded-md text-xs text-brand-text underline underline-offset-4 transition-colors '
  + 'focus-visible:ring-3 focus-visible:ring-ring/50 focus-visible:outline-none motion-reduce:transition-none md:min-h-8'

function SummaryCard({ settings, draft, saved, hidden, onChange }: SummaryCardProps) {
  const sections = SECTION_ORDER.filter((section) => sectionVisible(section, hidden))
  const on = sections.filter((section) => !draft.digestOff.includes(section))
  const partsText = on.length ? joinParts(on.map(partName)) : null
  const timeChanged = draft.digestTime !== saved.digestTime
  const partsChanged = draft.digestOff.join() !== saved.digestOff.join()
  const pendingSave = timeChanged && partsChanged ? 'o novo horário e as partes escolhidas'
    : timeChanged ? 'o novo horário' : partsChanged ? 'as partes escolhidas' : null
  const contents = sections.map(partName)
  const weeklyChanged = draft.weeklyEnabled !== saved.weeklyEnabled || draft.weeklyDay !== saved.weeklyDay || timeChanged

  function toggle(section: DigestSection, checked: boolean) {
    const off = new Set(draft.digestOff)
    if (checked) off.delete(section)
    else off.add(section)
    onChange({ digestOff: SECTION_ORDER.filter((s) => off.has(s)) })
  }

  return (
    <Card>
      <CardHeader>
        <CardTitle className="flex items-center gap-2">
          <NewspaperIcon className="size-5 text-muted-foreground" aria-hidden /> Resumo
        </CardTitle>
        <CardDescription>
          Um aviso por dia com {contents.length ? <>o que você tem no dia ({joinParts(contents)}) e </> : null}os avisos marcados
          como "Só no resumo". O push só diz quantos itens são, sem valores nem nomes. Sem nada, ele não chega.
        </CardDescription>
      </CardHeader>
      <CardContent className="space-y-5">
        <div className="space-y-2">
          <Label htmlFor="digest-time">Horário do resumo</Label>
          <Input id="digest-time" type="time" required value={draft.digestTime} className="h-11 w-36 text-base md:h-9 md:text-sm"
            onChange={(e) => onChange({ digestTime: e.target.value })} />
        </div>

        {sections.length > 0 && (
          <fieldset className="space-y-2">
            <legend className="text-sm font-medium">O que entra no resumo do dia</legend>
            <ul className="grid gap-1 sm:grid-cols-2">
              {sections.map((section) => {
                const meta = SECTIONS[section]
                const tone = TONE_CLASS[meta.tone]
                const id = `digest-part-${section}`
                return (
                  <li key={section}>
                    <label htmlFor={id} className="flex min-h-11 cursor-pointer items-start gap-3 rounded-xl px-2 py-2 hover:bg-muted">
                      <Checkbox id={id} checked={!draft.digestOff.includes(section)} className="mt-0.5"
                        onCheckedChange={(v) => toggle(section, v === true)} />
                      <span className="min-w-0 space-y-0.5">
                        <span className="flex items-center gap-1.5 text-sm font-medium">
                          <meta.icon className={cn('size-4 shrink-0', tone.icon)} aria-hidden /> {meta.label}
                        </span>
                        <span className="block text-xs text-muted-foreground">{meta.hint}</span>
                      </span>
                    </label>
                  </li>
                )
              })}
            </ul>
          </fieldset>
        )}

        <p className="rounded-xl bg-muted px-3 py-2 text-sm" aria-live="polite">
          <span className="font-medium">Próximo resumo: </span>
          {digestWhen(settings.next.at, settings.timeZone)}
          {partsText ? <>, com {partsText} do dia</> : null}
          {settings.next.count > 0
            ? <>{partsText ? ' e ' : ', com '}{noticeCount(settings.next.count)} {settings.next.count === 1 ? 'guardado' : 'guardados'}.</>
            : '.'}
          {!partsText && settings.next.count === 0 && (
            <span className="block text-xs text-muted-foreground">Nenhuma parte ligada e nada guardado: o resumo do dia não chega.</span>
          )}
          {settings.next.quiet && (
            <span className="mt-1 flex items-center gap-1.5 text-xs text-muted-foreground">
              <MoonIcon className="size-3.5 shrink-0" aria-hidden />
              O horário do resumo cai no silêncio: ele chega ao sino quando o silêncio acaba, sem push.
            </span>
          )}
          {pendingSave && <span className="block text-xs text-muted-foreground">Salve para valer {pendingSave}.</span>}
          <Link to="/notificacoes/resumo/hoje" className={PREVIEW_LINK}>
            Ver como está o seu dia agora
          </Link>
        </p>

        <div className="space-y-3 border-t pt-4">
          <div className="flex items-center justify-between gap-3">
            <Label htmlFor="weekly-enabled" className="min-h-11 flex-1 cursor-pointer leading-snug">
              <CalendarRangeIcon className="size-4 text-muted-foreground" aria-hidden /> Resumo da semana
            </Label>
            <Switch id="weekly-enabled" checked={draft.weeklyEnabled} onCheckedChange={(v) => onChange({ weeklyEnabled: v })}
              className="relative after:absolute after:-inset-3" />
          </div>
          <p className="text-xs text-muted-foreground">
            Uma vez por semana, no mesmo horário: o que você fez na semana que passou e o que vem nos próximos 7 dias
            (compromissos, vencimentos e provas).
          </p>
          {draft.weeklyEnabled && (
            <div className="space-y-2">
              <Label htmlFor="weekly-day">Dia da semana</Label>
              <Select value={String(draft.weeklyDay)} onValueChange={(v) => onChange({ weeklyDay: Number(v) })}>
                <SelectTrigger id="weekly-day" className="w-44 data-[size=default]:h-11 md:data-[size=default]:h-9"><SelectValue /></SelectTrigger>
                <SelectContent>
                  {WEEKDAYS.map((d) => <SelectItem key={d.value} value={String(d.value)} className="min-h-11 md:min-h-0">{d.label}</SelectItem>)}
                </SelectContent>
              </Select>
              <p className="rounded-xl bg-muted px-3 py-2 text-sm" aria-live="polite">
                <span className="font-medium">Próximo resumo da semana: </span>
                {settings.nextWeekly && !weeklyChanged
                  ? <>{digestWhen(settings.nextWeekly.at, settings.timeZone)}.</>
                  : <>toda {weekdayName(draft.weeklyDay)} às {draft.digestTime}. Salve para valer.</>}
                {settings.nextWeekly?.quiet && !weeklyChanged && (
                  <span className="mt-1 flex items-center gap-1.5 text-xs text-muted-foreground">
                    <MoonIcon className="size-3.5 shrink-0" aria-hidden />
                    Cai no silêncio: chega ao sino quando ele acaba, sem push.
                  </span>
                )}
                <Link to="/notificacoes/resumo/semana" className={PREVIEW_LINK}>
                  Ver os próximos 7 dias agora
                </Link>
              </p>
            </div>
          )}
        </div>

        <div className="space-y-1 border-t pt-4">
          <div className="flex items-center justify-between gap-3">
            <Label htmlFor="home-card" className="min-h-11 flex-1 cursor-pointer leading-snug">Mostrar o cartão "Seu dia" no Início</Label>
            <Switch id="home-card" checked={draft.homeCard} onCheckedChange={(v) => onChange({ homeCard: v })}
              className="relative after:absolute after:-inset-3" />
          </div>
          <Link to="/?editar=1" className={PREVIEW_LINK}>Mudar a ordem e os outros cartões em Editar Início</Link>
        </div>
      </CardContent>
    </Card>
  )
}

type ModuleCardProps = {
  module: AppModule | null
  types: TypeSetting[]
  hidden: boolean
  modes: NotificationSettingsRequest['modes']
  onChange: (type: NotificationType, mode: NotificationMode) => void
}

function ModuleCard({ module, types, hidden, modes, onChange }: ModuleCardProps) {
  const meta = moduleMeta(module)
  const tone = TONE_CLASS[meta.tone]
  const locks = [...new Set(types.map((t) => t.lock).filter((l) => l !== null))]

  return (
    <Card>
      <CardHeader>
        <CardTitle className="flex items-center gap-2">
          <span className={cn('flex size-8 shrink-0 items-center justify-center rounded-full', tone.chip)} aria-hidden>
            <meta.icon className={cn('size-4', tone.icon)} />
          </span>
          {meta.label}
        </CardTitle>
        {hidden && (
          <CardDescription>
            Módulo escondido no seu perfil: nenhum destes avisos chega enquanto ele estiver escondido. As escolhas abaixo
            passam a valer quando você mostrar o módulo de novo.{' '}
            <Link to="/perfil#modulos" className="text-brand-text underline underline-offset-4">Mostrar no menu</Link>
          </CardDescription>
        )}
        {locks.map((lock) => (
          <CardDescription key={lock} className="flex gap-2">
            <LockIcon className="mt-0.5 size-4 shrink-0" aria-hidden /> {LOCK_TEXT[lock]}
          </CardDescription>
        ))}
      </CardHeader>
      <CardContent>
        <ul className="divide-y">
          {types.map((t) => (
            <TypeRow key={t.type} setting={t} mode={t.lock ? 'IMMEDIATE' : modes[t.type] ?? 'IMMEDIATE'} dimmed={hidden}
              onChange={onChange} />
          ))}
        </ul>
      </CardContent>
    </Card>
  )
}

function TypeRow({ setting, mode, dimmed, onChange }: {
  setting: TypeSetting
  mode: NotificationMode
  dimmed: boolean
  onChange: (type: NotificationType, mode: NotificationMode) => void
}) {
  const labelId = useId()
  const label = TYPE_LABEL[setting.type]

  return (
    <li className="flex flex-col gap-2 py-3 first:pt-0 last:pb-0 sm:flex-row sm:items-center sm:justify-between sm:gap-4">
      <span id={labelId} className={cn('min-w-0 text-sm', dimmed && 'text-muted-foreground')}>{label}</span>
      {setting.lock ? (
        <span className="inline-flex min-h-8 w-fit shrink-0 items-center gap-1.5 rounded-full bg-muted px-3 text-xs font-medium text-muted-foreground">
          <LockIcon className="size-3.5" aria-hidden /> Sempre na hora
        </span>
      ) : (
        <div role="radiogroup" aria-labelledby={labelId}
          className="grid w-full shrink-0 grid-cols-3 gap-0.5 rounded-full border p-0.5 sm:w-auto sm:min-w-80">
          {MODES.map((option) => (
            <label key={option.value} className="relative min-w-0">
              <input type="radio" name={`mode-${setting.type}`} value={option.value} checked={mode === option.value}
                aria-label={option.label} onChange={() => onChange(setting.type, option.value)} className="peer sr-only" />
              <span className={cn(
                'flex min-h-11 cursor-pointer items-center justify-center gap-1 rounded-full border border-transparent px-1.5 text-center text-xs leading-tight font-medium text-muted-foreground transition-colors motion-reduce:transition-none sm:min-h-8 sm:px-2',
                'hover:bg-muted peer-checked:border-brand-border peer-checked:bg-brand-soft peer-checked:font-semibold peer-checked:text-brand-soft-foreground peer-focus-visible:ring-3 peer-focus-visible:ring-ring/50',
              )}>
                <option.icon className="hidden size-3.5 shrink-0 sm:block" aria-hidden />
                <span className="sm:hidden" aria-hidden>{option.short}</span>
                <span className="hidden sm:inline" aria-hidden>{option.label}</span>
              </span>
            </label>
          ))}
        </div>
      )}
    </li>
  )
}
