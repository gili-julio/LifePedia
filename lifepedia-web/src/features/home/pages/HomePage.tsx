import {
  AlarmClockIcon,
  AlertTriangleIcon,
  ArrowRightIcon,
  BanknoteIcon,
  CalendarCheckIcon,
  ClockIcon,
  FlameIcon,
  LayoutDashboardIcon,
  NewspaperIcon,
  PartyPopperIcon,
  PinIcon,
  TruckIcon,
  WrenchIcon,
  UsersIcon,
  WalletIcon,
  XIcon,
  ZapIcon,
} from 'lucide-react'
import { Fragment, lazy, Suspense, useState, type ReactNode } from 'react'
import { Link, useLocation, useNavigate, useSearchParams } from 'react-router'
import { toast } from 'sonner'
import { Button } from '@/components/ui/button'
import { Checkbox } from '@/components/ui/checkbox'
import { Skeleton } from '@/components/ui/skeleton'
import { absenceTone, remainingLabel, TONE_BAR, TONE_TEXT } from '@/features/attendance/absences'
import { useCommitments } from '@/features/attendance/api'
import { useAuth } from '@/features/auth/auth-context'
import { useHiddenModules } from '@/features/auth/preferences'
import { useContestSummary } from '@/features/contests/api'
import { useDeliverySummary } from '@/features/deliveries/api'
import { useVehicleSummary } from '@/features/vehicles/api'
import { STAGE_LABEL, dueText } from '@/features/vehicles/labels'
import { useDevToday } from '@/features/dev/api'
import { useSummary } from '@/features/finance/api'
import { useFinancingOverview } from '@/features/financing/api'
import { useIntegrationSummary } from '@/features/integrations/api'
import { useNotes } from '@/features/notes/api'
import { useAssessmentDone, useSchool } from '@/features/school/api'
import { useAgenda, useHabits } from '@/features/tasks/api'
import { formatTime } from '@/features/tasks/dates'
import type { TaskFilters, TaskItem } from '@/features/tasks/types'
import { ApiError } from '@/lib/api'
import { currentYearMonth, formatDate, formatMonth, formatRelative, todayIso } from '@/lib/format'
import { useMoney } from '@/lib/hide-values'
import { TONE_CLASS } from '@/lib/tones'
import { cn } from '@/lib/utils'
import { dismissBanner, dismissedBannerYear, featuredYear } from '@/features/retrospective/season'
import { HomeCard, HomeCardFallback } from '../components/HomeCard'
import { HomeLayoutEditor } from '../components/HomeLayoutEditor'
import { RecentChanges } from '../components/RecentChanges'
import { DEFAULT_ORDER, type HomeCardId, moduleHidden, useHomeLayout } from '../layout'

const FILTERS: TaskFilters = { list: null, tag: null, assignee: null, sort: 'MANUAL' }
const NOTE_FILTERS = { status: 'ACTIVE', q: '', folderId: null, tagId: null, taskId: null, commitmentId: null } as const
const SHOWN = 5

const longDate = new Intl.DateTimeFormat('pt-BR', { weekday: 'long', day: 'numeric', month: 'long' })

/** Link que abre a tarefa no quadro dela (pessoal ou do grupo). */
function taskLink(item: TaskItem) {
  const id = encodeURIComponent(item.taskId)
  return item.groupId ? `/grupos/${item.groupId}?aba=tarefas&tarefa=${id}` : `/tarefas?tarefa=${id}`
}

const DayDigestCard = lazy(() => import('@/features/notifications/DayDigestCard'))
const PricesHomeCard = lazy(() => import('../components/PricesHomeCard'))
const ArchitectureHomeCard = lazy(() => import('../components/ArchitectureHomeCard'))

/** Cartão de cada id do layout (largura no desktop no `className`). */
const CARDS: Record<HomeCardId, (today: string) => ReactNode> = {
  DAY_DIGEST: () => (
    <Suspense fallback={<HomeCardFallback title="Seu dia" to="/notificacoes/resumo/hoje" icon={NewspaperIcon} body="h-15"
      description="O que você tem hoje nos módulos do resumo." className="lg:col-span-3" />}>
      <DayDigestCard className="lg:col-span-3" />
    </Suspense>
  ),
  TASKS: (today) => <TasksCard today={today} />,
  HABITS: () => <HabitsCard />,
  ATTENDANCE: () => <AttendanceCard />,
  SCHOOL: (today) => <SchoolCard today={today} />,
  CONTESTS: () => <ContestCard />,
  FINANCE: () => <FinanceCard />,
  FINANCING: () => <FinancingsCard />,
  NOTES: () => <NotesCard />,
  DEV: () => <DevCard />,
  DELIVERIES: () => <DeliveriesCard />,
  VEHICLES: () => <VehiclesCard />,
  PRICES: () => <Suspense fallback={null}><PricesHomeCard /></Suspense>,
  ARCHITECTURE: () => (
    <Suspense fallback={<HomeCardFallback title="Arquitetura" to="/arquitetura" description="Projetos e maquetes" body="h-14" />}>
      <ArchitectureHomeCard />
    </Suspense>
  ),
  ACCOUNTS: () => <AccountsCard />,
}

/**
 * Início: retrospectiva (dezembro e janeiro) e os cartões na ordem escolhida pela pessoa ("Editar Início", `?editar=1`):
 * "Seu dia", tarefas, hábitos, frequência, escola, concursos, financeiro, financiamentos, notas, Dev, entregas, veículos,
 * preços, arquitetura e contas ligadas; depois as mudanças do sistema.
 */
export function HomePage() {
  const { user } = useAuth()
  const today = todayIso()
  const firstName = user?.name.trim().split(/\s+/)[0] ?? ''
  const hidden = useHiddenModules()
  const layout = useHomeLayout(user)
  const [params, setParams] = useSearchParams()
  const location = useLocation()
  const navigate = useNavigate()
  const editing = params.has('editar')
  const customized = user?.preferences.homeLayout?.custom ?? false
  const cards = layout.order.filter((id) => !layout.hidden.includes(id) && !moduleHidden(id, hidden))
  const retroYear = user ? featuredYear(today, user.createdAt) : null
  const unknownHidden = (user?.preferences.homeLayout?.hidden ?? []).filter((id) => !(DEFAULT_ORDER as string[]).includes(id))

  function startEditing() {
    setParams((current) => {
      const next = new URLSearchParams(current)
      next.set('editar', '1')
      return next
    }, { state: { fromHome: true } })
  }

  /** Aberto pelo botão daqui: volta no histórico (sem entrada repetida); por link de fora, troca a URL. */
  function stopEditing() {
    if ((location.state as { fromHome?: boolean } | null)?.fromHome) {
      void navigate(-1)
      return
    }
    setParams((current) => {
      const next = new URLSearchParams(current)
      next.delete('editar')
      return next
    }, { replace: true })
  }

  return (
    <div className="space-y-6">
      <div className="flex items-start justify-between gap-3">
        <div className="min-w-0 space-y-1">
          <h1 className="text-2xl font-semibold tracking-tight">Olá{firstName && `, ${firstName}`}</h1>
          <p className="text-sm text-muted-foreground first-letter:uppercase">{longDate.format(new Date(`${today}T12:00:00`))}</p>
        </div>
        {!editing && (
          <Button variant="outline" className="min-h-11 shrink-0 sm:min-h-9" aria-label="Editar Início" onClick={startEditing}>
            <LayoutDashboardIcon /> <span className="sm:hidden">Editar</span><span className="hidden sm:inline">Editar Início</span>
          </Button>
        )}
      </div>
      {editing ? (
        <HomeLayoutEditor key={layout.order.join() + layout.hidden.join()} saved={layout} unknownHidden={unknownHidden}
          onClose={stopEditing} />
      ) : (
        <>
          {retroYear != null && <RetrospectiveBanner year={retroYear} />}
          {/* Escondido não aparece nem busca os dados. Ordem padrão: `grid-flow-dense` fecha buracos; ordem escolhida: respeitada. */}
          {cards.length ? (
            <div className={cn('grid gap-4 lg:grid-cols-3', !customized && 'lg:grid-flow-dense')}>
              {cards.map((id) => <Fragment key={id}>{CARDS[id](today)}</Fragment>)}
            </div>
          ) : (
            <div className="flex flex-col items-start gap-3 rounded-xl border border-dashed p-4 text-sm text-muted-foreground">
              <p>Nenhum cartão no Início. Escolha os que quer ver ou ligue os módulos no <Link to="/perfil#modulos" className="font-medium text-foreground underline-offset-2 hover:underline">perfil</Link>.</p>
              <Button variant="outline" size="sm" className="min-h-11 sm:min-h-8" onClick={startEditing}>
                <LayoutDashboardIcon /> Editar Início
              </Button>
            </div>
          )}
          <section aria-labelledby="recent-changes" className="space-y-4">
            <div className="flex items-center justify-between gap-3">
              <h2 id="recent-changes" className="text-lg font-semibold tracking-tight">Mudanças recentes no sistema</h2>
              <Button asChild variant="ghost" size="sm">
                <Link to="/novidades">Ver todas <ArrowRightIcon /></Link>
              </Button>
            </div>
            <div className="max-w-3xl">
              <RecentChanges limit={3} />
            </div>
          </section>
        </>
      )}
    </div>
  )
}

/** Chamada para a retrospectiva no fim e no começo do ano (de 1º de dezembro a 31 de janeiro); fechada, só volta no ano seguinte. */
function RetrospectiveBanner({ year }: { year: number }) {
  const [dismissed, setDismissed] = useState(() => dismissedBannerYear() === year)
  if (dismissed) return null

  function close() {
    dismissBanner(year)
    setDismissed(true)
  }

  return (
    <section aria-labelledby="retro-banner"
      className="relative flex flex-col gap-4 overflow-hidden rounded-2xl border bg-card p-4 sm:flex-row sm:items-center sm:p-5">
      <div aria-hidden className="pointer-events-none absolute -top-16 -right-16 size-48 rounded-full bg-brand/15 blur-3xl" />
      <span className="relative flex size-11 shrink-0 items-center justify-center rounded-xl bg-primary text-primary-foreground">
        <ZapIcon className="size-6 fill-current" aria-hidden />
      </span>
      <div className="relative min-w-0 flex-1 space-y-1">
        <h2 id="retro-banner" className="text-lg font-bold tracking-tight tabular-nums">Seu {year} no LifePedia</h2>
        <p className="text-sm text-muted-foreground">Veja os números do seu ano em cada módulo e compartilhe uma imagem com os amigos.</p>
      </div>
      <Button asChild className="relative w-full sm:w-auto">
        <Link to="/retrospectiva"><PartyPopperIcon /> Ver retrospectiva</Link>
      </Button>
      <Button variant="ghost" size="icon-sm" aria-label="Fechar o cartão da retrospectiva" onClick={close}
        className="absolute top-1 right-1 size-11 sm:relative sm:top-auto sm:right-auto sm:-my-2 sm:-mr-2">
        <XIcon />
      </Button>
    </section>
  )
}

function TasksCard({ today }: { today: string }) {
  const { data, isLoading, isError } = useAgenda(null, today, today, true, FILTERS)
  const pending = data?.days.flatMap((d) => d.items).filter((i) => i.status === 'PENDING') ?? []
  const overdue = data?.overdue ?? []
  // Atrasadas da mesma tarefa numa linha só (como no quadro).
  const late = new Map<string, { item: TaskItem; count: number }>()
  for (const item of overdue) {
    const entry = late.get(item.taskId)
    if (entry) entry.count++
    else late.set(item.taskId, { item, count: 1 })
  }
  const rows = [...late.values(), ...pending.map((item) => ({ item, count: 1 }))]
  const items = rows.slice(0, SHOWN)
  const rest = rows.length - items.length

  return (
    <HomeCard title="Tarefas" to="/tarefas" className="lg:col-span-2"
      description={data ? `${pending.length} para hoje · ${overdue.length} atrasada${overdue.length === 1 ? '' : 's'}` : 'Hoje'}>
      {isError ? <p className="text-sm text-destructive">Não foi possível carregar as tarefas.</p>
        : isLoading ? <Skeleton className="h-32 w-full" />
        : items.length === 0 ? (
          <div className="flex flex-col items-start gap-3 py-2">
            <p className="flex items-center gap-2 text-sm text-muted-foreground">
              <CalendarCheckIcon className="size-4" aria-hidden /> Nada pendente para hoje.
            </p>
            <Button asChild variant="outline" size="sm"><Link to="/tarefas">Planejar tarefas</Link></Button>
          </div>
        ) : (
          <ul className="divide-y">
            {items.map(({ item, count }) => {
              const time = formatTime(item.dueTime, null)
              return (
                <li key={`${item.taskId}|${item.date ?? ''}`}>
                  <Link to={taskLink(item)}
                    className="flex items-center gap-2 rounded-md py-2 text-sm outline-none hover:bg-muted/50 focus-visible:ring-[3px] focus-visible:ring-ring/50">
                    <span className="min-w-0 flex-1 truncate">{item.title}</span>
                    {item.groupId && <UsersIcon className="size-3.5 shrink-0 text-muted-foreground" aria-label="Tarefa de grupo" />}
                    {item.overdue ? (
                      <span className="flex shrink-0 items-center gap-1 text-xs text-destructive">
                        <AlarmClockIcon className="size-3.5" aria-hidden />
                        {count > 1 ? `${count} atrasadas` : item.scheduledDate ? formatDate(item.scheduledDate) : 'Atrasada'}
                      </span>
                    ) : time && (
                      <span className="flex shrink-0 items-center gap-1 text-xs text-muted-foreground tabular-nums">
                        <ClockIcon className="size-3.5" aria-hidden />{time}
                      </span>
                    )}
                  </Link>
                </li>
              )
            })}
            {rest > 0 && (
              <li className="pt-2 text-xs text-muted-foreground">
                e mais {rest}, <Link to="/tarefas" className="underline underline-offset-2">ver todas</Link>
              </li>
            )}
          </ul>
        )}
    </HomeCard>
  )
}

function HabitsCard() {
  const { data, isLoading, isError } = useHabits(null)
  const habits = [...(data ?? [])].sort((a, b) => b.streak - a.streak).slice(0, SHOWN)
  return (
    <HomeCard title="Hábitos" to="/tarefas?aba=habitos" description="Sequência atual e o mês">
      {isError ? <p className="text-sm text-destructive">Não foi possível carregar os hábitos.</p>
        : isLoading ? <Skeleton className="h-32 w-full" />
        : habits.length === 0 ? (
          <p className="text-sm text-muted-foreground">
            Nenhum hábito ainda. Numa tarefa repetida, ligue “Acompanhar como hábito”.
          </p>
        ) : (
          <ul className="space-y-2">
            {habits.map((h) => (
              <li key={h.taskId} className="flex items-center gap-2 text-sm">
                <span className="min-w-0 flex-1 truncate">{h.title}</span>
                {h.monthRate !== null && <span className="text-xs text-muted-foreground tabular-nums">{h.monthRate}% no mês</span>}
                <span className="flex w-10 shrink-0 items-center justify-end gap-0.5 font-semibold tabular-nums"
                  aria-label={`Sequência de ${h.streak}`}>
                  <FlameIcon className={cn('size-4', h.streak > 0 ? 'text-cat-orange' : 'text-muted-foreground')} aria-hidden />
                  <span aria-hidden>{h.streak}</span>
                </span>
              </li>
            ))}
          </ul>
        )}
    </HomeCard>
  )
}

function AttendanceCard() {
  const { data, isLoading, isError } = useCommitments()
  const pending = (data ?? []).reduce((total, c) => total + c.stats.pending, 0)
  return (
    <HomeCard title="Frequência" to="/frequencia"
      description={pending > 0 ? `${pending} ${pending === 1 ? 'dia pendente' : 'dias pendentes'} para marcar` : 'Faltas de cada compromisso'}>
      {isError ? <p className="text-sm text-destructive">Não foi possível carregar a frequência.</p>
        : isLoading || !data ? <Skeleton className="h-32 w-full" />
        : data.length === 0 ? (
          <div className="flex flex-col items-start gap-3">
            <p className="text-sm text-muted-foreground">Cadastre suas matérias ou compromissos fixos para contar as faltas.</p>
            <Button asChild variant="outline" size="sm"><Link to="/frequencia">Cadastrar</Link></Button>
          </div>
        ) : (
          <ul className="space-y-3">
            {data.slice(0, SHOWN).map((c) => {
              const tone = absenceTone(c.stats.absences, c.maxAbsences)
              return (
                <li key={c.id} className="space-y-1 text-sm">
                  <div className="flex items-center gap-2">
                    <span className="size-2.5 shrink-0 rounded-full" style={{ background: c.color }} aria-hidden />
                    <span className="min-w-0 flex-1 truncate">{c.name}</span>
                    <span className="shrink-0 font-semibold tabular-nums">{c.stats.absences}/{c.maxAbsences}</span>
                  </div>
                  <div className="h-1.5 overflow-hidden rounded-full bg-track" aria-hidden>
                    <div className={cn('h-full rounded-full', TONE_BAR[tone])}
                      style={{ width: `${c.maxAbsences > 0 ? Math.min(100, (c.stats.absences / c.maxAbsences) * 100) : c.stats.absences > 0 ? 100 : 0}%` }} />
                  </div>
                  <p className={cn('text-xs', TONE_TEXT[tone])}>{remainingLabel(c.stats.absences, c.maxAbsences)}</p>
                </li>
              )
            })}
          </ul>
        )}
    </HomeCard>
  )
}

/** Provas e trabalhos atrasados e dos próximos 7 dias da Escola (só aparece com algum), com o "entregue". */
function SchoolCard({ today }: { today: string }) {
  const { data, isError } = useSchool()
  const done = useAssessmentDone()
  if (isError || !data || !data.week.length) return null
  const late = data.week.filter((w) => w.overdue).length
  return (
    <HomeCard title="Escola" to="/escola"
      description={`${data.week.length} para entregar${late ? ` · ${late} atrasada${late === 1 ? '' : 's'}` : ''}`}>
      <ul className="divide-y">
        {data.week.slice(0, SHOWN).map((item) => (
          <li key={item.id} className="flex items-center gap-2 py-2 text-sm">
            <Checkbox aria-label={`Marcar ${item.title} como entregue`} disabled={done.isPending}
              className="relative after:absolute after:-inset-2"
              onCheckedChange={() => done.mutate({ courseId: item.courseId, id: item.id, done: true }, {
                onSuccess: () => toast.success(`${item.title} entregue.`),
                onError: (e) => toast.error(e instanceof ApiError ? e.message : 'Não foi possível marcar.'),
              })} />
            <Link to={`/escola/materias/${item.courseId}`} className="min-w-0 flex-1 hover:underline">
              <span className="block truncate">{item.title}</span>
              <span className="flex min-w-0 items-center gap-1.5 text-xs text-muted-foreground">
                <span className="size-2 shrink-0 rounded-full" style={{ background: item.color }} aria-hidden />
                <span className="truncate">{item.courseCode ?? item.courseName}</span>
              </span>
            </Link>
            <span className={cn('flex shrink-0 items-center gap-1 text-xs tabular-nums', item.overdue ? 'text-destructive' : 'text-muted-foreground')}>
              {item.overdue && <AlarmClockIcon className="size-3.5" aria-label="Atrasada" />}
              {item.dueDate === today ? 'Hoje' : formatDate(item.dueDate).slice(0, 5)}
            </span>
          </li>
        ))}
        {data.week.length > SHOWN && (
          <li className="pt-2 text-xs text-muted-foreground">
            e mais {data.week.length - SHOWN}, <Link to="/escola" className="underline underline-offset-2">ver todas</Link>
          </li>
        )}
      </ul>
    </HomeCard>
  )
}

/** Concursos: meta do dia, revisões vencidas, dias para a prova e simulado em andamento (só aparece depois de começar). */
function ContestCard() {
  const { data } = useContestSummary()
  if (!data || (!data.plan && !data.today && !data.reviewsDue && !data.openAttemptId)) return null
  const pct = data.dailyGoal ? Math.min(100, (data.today / data.dailyGoal) * 100) : 0
  return (
    <HomeCard title="Concursos" to="/escola/concursos"
      description={data.plan?.daysLeft != null && data.plan.daysLeft >= 0 ? `${data.plan.daysLeft} dias para ${data.plan.name}` : 'Questões e simulados'}>
      <div className="space-y-3 text-sm">
        <div className="space-y-1">
          <div className="flex justify-between">
            <span>Questões hoje</span>
            <span className="tabular-nums">{data.today}/{data.dailyGoal}</span>
          </div>
          <div className="h-1.5 overflow-hidden rounded-full bg-track" aria-hidden>
            <div className={cn('h-full rounded-full', pct >= 100 ? 'bg-income' : TONE_CLASS.pink.mark)} style={{ width: `${pct}%` }} />
          </div>
        </div>
        {data.reviewsDue > 0 && (
          <Link to="/escola/concursos?aba=revisao" className="block hover:underline">{data.reviewsDue} questão(ões) para revisar hoje</Link>
        )}
        {data.openAttemptId && (
          <Button asChild size="sm" variant="outline"><Link to={`/escola/concursos/simulados/${data.openAttemptId}`}>Continuar simulado</Link></Button>
        )}
      </div>
    </HomeCard>
  )
}

function FinanceCard() {
  const { formatCurrency } = useMoney()
  const month = currentYearMonth()
  const { data, isLoading, isError } = useSummary(month)
  const rows = data && [
    { label: 'Entradas', value: data.total.income, sign: '+', className: 'text-income' },
    { label: 'Saídas', value: data.total.expense, sign: '−', className: 'text-expense' },
  ]
  return (
    <HomeCard title="Financeiro" to="/financeiro" description={formatMonth(month)} className="lg:col-span-2">
      {isError ? <p className="text-sm text-destructive">Não foi possível carregar o resumo.</p>
        : isLoading || !data || !rows ? <Skeleton className="h-16 w-full" />
        : data.total.income === 0 && data.total.expense === 0 ? (
          <div className="flex flex-col items-start gap-3">
            <p className="flex items-center gap-2 text-sm text-muted-foreground">
              <WalletIcon className="size-4" aria-hidden /> Nada lançado neste mês.
            </p>
            <Button asChild variant="outline" size="sm"><Link to="/financeiro/lancamentos">Lançar</Link></Button>
          </div>
        ) : (
          <dl className="grid grid-cols-2 gap-3 sm:grid-cols-3">
            {rows.map((r) => (
              <div key={r.label} className="min-w-0 space-y-0.5">
                <dt className="text-xs text-muted-foreground">{r.label}</dt>
                <dd className={cn('truncate font-semibold tabular-nums sm:text-lg', r.className)}>{r.sign} {formatCurrency(r.value)}</dd>
              </div>
            ))}
            <div className="col-span-2 min-w-0 space-y-0.5 sm:col-span-1">
              <dt className="text-xs text-muted-foreground">Saldo</dt>
              <dd className={cn('truncate font-semibold tabular-nums text-foreground sm:text-lg', data.total.balance < 0 && 'text-destructive')}>
                {formatCurrency(data.total.balance)}
              </dd>
            </div>
          </dl>
        )}
    </HomeCard>
  )
}

/** Financiamentos em andamento (pessoais e dos grupos): próxima parcela e quanto já foi quitado. */
function FinancingsCard() {
  const { formatCurrency } = useMoney()
  const { data, isLoading, isError } = useFinancingOverview()
  const active = (data ?? []).filter((f) => f.progress.next).slice(0, 3)
  return (
    <HomeCard title="Financiamentos" to="/financiamentos" description="Próximas parcelas">
      {isError ? <p className="text-sm text-destructive">Não foi possível carregar os financiamentos.</p>
        : isLoading || !data ? <Skeleton className="h-32 w-full" />
        : active.length === 0 ? (
          <div className="flex flex-col items-start gap-3">
            <p className="text-sm text-muted-foreground">Simule a compra de uma casa, carro ou moto com as taxas médias dos bancos.</p>
            <Button asChild variant="outline" size="sm"><Link to="/financiamentos/simular">Simular financiamento</Link></Button>
          </div>
        ) : (
          <ul className="space-y-3">
            {active.map((f) => {
              const next = f.progress.next!
              const amount = f.groupId && f.myShare !== null ? (next.amount * f.myShare) / 100 : next.amount
              return (
                <li key={f.id}>
                  <Link to={f.groupId ? `/grupos/${f.groupId}/financiamentos/${f.id}` : `/financiamentos/${f.id}`}
                    className="block space-y-1.5 rounded-lg text-sm hover:underline">
                    <span className="flex items-center gap-2">
                      <span className="min-w-0 flex-1 truncate font-medium">{f.name}</span>
                      <span className="shrink-0 tabular-nums">{formatCurrency(amount)}</span>
                    </span>
                    <span className="flex items-center gap-2 text-xs text-muted-foreground">
                      <span className="h-1.5 flex-1 overflow-hidden rounded-full bg-track" role="presentation">
                        <span className="block h-full rounded-full bg-cat-teal" style={{ width: `${f.progress.percent}%` }} />
                      </span>
                      <span className="shrink-0">vence {formatDate(next.date)}</span>
                    </span>
                  </Link>
                </li>
              )
            })}
          </ul>
        )}
    </HomeCard>
  )
}

/** Notas fixadas primeiro e depois as editadas por último (ordem da API). */
function NotesCard() {
  const { data, isLoading, isError } = useNotes(null, NOTE_FILTERS, { page: 0, size: SHOWN, sort: 'updatedAt,desc' })
  return (
    <HomeCard title="Notas" to="/notas" description="Fixadas e editadas por último">
      {isError ? <p className="text-sm text-destructive">Não foi possível carregar as notas.</p>
        : isLoading || !data ? <Skeleton className="h-32 w-full" />
        : data.items.length === 0 ? (
          <div className="flex flex-col items-start gap-3">
            <p className="text-sm text-muted-foreground">Anote ideias, aulas, reuniões e listas em um lugar só.</p>
            <Button asChild variant="outline" size="sm"><Link to="/notas">Criar nota</Link></Button>
          </div>
        ) : (
          <ul className="space-y-2">
            {data.items.map((n) => (
              <li key={n.id}>
                <Link to={`/notas/${n.id}`} className="flex items-center gap-2 rounded-lg text-sm hover:underline">
                  <span aria-hidden>{n.icon ?? '📄'}</span>
                  <span className="min-w-0 flex-1 truncate">{n.title}</span>
                  {n.pinned && <PinIcon className="size-3.5 shrink-0 fill-current text-muted-foreground" aria-label="Fixada" />}
                  <span className="shrink-0 text-xs text-muted-foreground">{formatRelative(n.updatedAt)}</span>
                </Link>
              </li>
            ))}
          </ul>
        )}
    </HomeCard>
  )
}

function DevCard() {
  const { data, isLoading, isError } = useDevToday()
  if (data && data.projects === 0) return null
  const rows = data ? [
    { label: 'Reuniões hoje', value: data.events.length },
    { label: 'Revisões pedidas', value: data.reviews.length },
    { label: 'Seus MRs abertos', value: data.myMergeRequests.length },
    { label: 'Pipelines quebradas', value: data.failing.length, danger: data.failing.length > 0 },
  ] : []
  return (
    <HomeCard title="Dev" to="/dev" description="Hoje no trabalho">
      {isError ? <p className="text-sm text-destructive">Não foi possível carregar o Dev.</p>
        : isLoading || !data ? <Skeleton className="h-32 w-full" />
        : (
          <div className="space-y-3">
            <dl className="grid grid-cols-2 gap-2">
              {rows.map((r) => (
                <div key={r.label} className="rounded-xl border px-3 py-2">
                  <dt className="text-xs text-muted-foreground">{r.label}</dt>
                  <dd className={cn('text-lg font-semibold tabular-nums', r.danger && 'text-destructive')}>{r.value}</dd>
                </div>
              ))}
            </dl>
            {data.events[0] && (
              <p className="truncate text-xs text-muted-foreground">
                Próxima: {data.events.find((e) => !e.allDay)?.title ?? data.events[0].title}
              </p>
            )}
          </div>
        )}
    </HomeCard>
  )
}

/** Manutenção, revisão ou documento perto de vencer nos veículos (só aparece com algum). */
function VehiclesCard() {
  const { data, isError } = useVehicleSummary()
  if (isError || !data || !data.upcoming.length) return null
  return (
    <HomeCard title="Veículos" to="/veiculos"
      description={`${data.upcoming.length} ${data.upcoming.length === 1 ? 'item pede atenção' : 'itens pedem atenção'}`}>
      <ul className="space-y-1.5 text-sm">
        {data.upcoming.map((u) => (
          <li key={`${u.vehicleId}-${u.upcoming.kind}-${u.upcoming.id}`}>
            <Link to={`/veiculos/${u.vehicleId}`} className="flex items-start gap-2 hover:underline">
              <WrenchIcon className={cn('mt-0.5 size-4 shrink-0', u.upcoming.due.stage === 'DUE' ? 'text-destructive' : 'text-cat-yellow-icon')} aria-hidden />
              <span className="min-w-0 flex-1">
                <span className="block truncate">{u.upcoming.name} ({u.vehicleName})</span>
                <span className="block truncate text-xs text-muted-foreground">
                  {STAGE_LABEL[u.upcoming.due.stage]}{dueText(u.upcoming.due) ? ` · ${dueText(u.upcoming.due)}` : ''}
                </span>
              </span>
            </Link>
          </li>
        ))}
      </ul>
    </HomeCard>
  )
}

/** Entregas a caminho (só aparece com alguma): as que chegam hoje, taxa pendente e problemas. */
function DeliveriesCard() {
  const { data, isError } = useDeliverySummary()
  if (isError || !data || data.active === 0) return null
  return (
    <HomeCard title="Entregas" to="/entregas"
      description={`${data.active} ${data.active === 1 ? 'entrega a caminho' : 'entregas a caminho'}`}>
      <div className="space-y-2 text-sm">
        {data.today.length > 0 ? (
          <ul className="space-y-1.5">
            {data.today.slice(0, 4).map((d) => (
              <li key={d.id}>
                <Link to={`/entregas/${d.id}`} className="flex items-center gap-2 hover:underline">
                  <TruckIcon className="size-4 shrink-0 text-cat-yellow-icon" aria-hidden />
                  <span className="truncate">{d.name}</span>
                  <span className="ml-auto shrink-0 text-xs text-muted-foreground">
                    {d.status === 'OUT_FOR_DELIVERY' ? 'saiu para entrega' : 'chega hoje'}
                  </span>
                </Link>
              </li>
            ))}
          </ul>
        ) : <p className="text-muted-foreground">Nada chega hoje.</p>}
        {data.taxes > 0 && (
          <p className="flex items-center gap-1.5 text-destructive">
            <BanknoteIcon className="size-4" aria-hidden />
            {data.taxes} {data.taxes === 1 ? 'aguarda' : 'aguardam'} pagamento de taxa.
          </p>
        )}
        {data.problems > 0 && (
          <p className="flex items-center gap-1.5 text-destructive">
            <AlertTriangleIcon className="size-4" aria-hidden />
            {data.problems} com problema na entrega.
          </p>
        )}
      </div>
    </HomeCard>
  )
}

/** Contas ligadas (só aparece com alguma): ofensiva do Duolingo e contas que pararam de sincronizar. */
function AccountsCard() {
  const { data } = useIntegrationSummary()
  if (!data || data.connected === 0) return null
  return (
    <HomeCard title="Contas ligadas" to="/integracoes"
      description={`${data.connected} ${data.connected === 1 ? 'conta ligada' : 'contas ligadas'}`}>
      <div className="space-y-3 text-sm">
        {data.duolingo && (
          <div className="flex items-center gap-3">
            <FlameIcon className={cn('size-8', data.duolingo.doneToday ? 'text-cat-orange' : 'text-muted-foreground')} aria-hidden />
            <div>
              <p className="font-semibold">Ofensiva de {data.duolingo.streak} {data.duolingo.streak === 1 ? 'dia' : 'dias'}</p>
              <p className="text-xs text-muted-foreground">
                {data.duolingo.doneToday ? 'Lição de hoje feita.' : 'Falta a lição de hoje no Duolingo.'}
                {' '}{data.duolingo.totalXp.toLocaleString('pt-BR')} XP
              </p>
            </div>
          </div>
        )}
        {data.problems > 0 ? (
          <p className="flex items-center gap-1.5 text-destructive">
            <AlertTriangleIcon className="size-4" aria-hidden />
            {data.problems} {data.problems === 1 ? 'conta parou' : 'contas pararam'} de sincronizar.
          </p>
        ) : !data.duolingo && <p className="text-muted-foreground">Tudo sincronizando.</p>}
      </div>
    </HomeCard>
  )
}
