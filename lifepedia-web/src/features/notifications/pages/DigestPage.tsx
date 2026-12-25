import {
  AlertTriangleIcon,
  BookOpenCheckIcon,
  CircleCheckIcon,
  FlameIcon,
  NotebookPenIcon,
  ReceiptTextIcon,
  SlidersHorizontalIcon,
  type LucideIcon,
} from 'lucide-react'
import { useEffect } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router'
import { PageHeader } from '@/components/PageHeader'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import { ApiError } from '@/lib/api'
import { formatInstantDate, formatRelative } from '@/lib/format'
import { useMoney } from '@/lib/hide-values'
import { TONE_CLASS, type Tone } from '@/lib/tones'
import { cn } from '@/lib/utils'
import { useDigest, useDigestToday, useDigestWeek, useMarkNotificationRead } from '../api'
import { shortDay } from '../digest'
import { DigestSectionCard } from '../DigestSectionCard'
import { notificationContent } from '../notification-content'
import { moduleMeta, moduleOrder, noticeCount } from '../preferences'
import type { AppNotification, DigestView, WeekRecap } from '../types'

const PREFERENCES = '/notificacoes/preferencias'
const TODAY = 'hoje'
const WEEK = 'semana'
const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i

/** Resumo do dia ou da semana: as partes por módulo (calculadas na hora) e os avisos guardados, cada um com o link dele. */
export function DigestPage() {
  const { digestId = '' } = useParams()
  const navigate = useNavigate()
  const { hash } = useLocation()
  const live = digestId === TODAY || digestId === WEEK
  const valid = live || UUID.test(digestId)
  const today = useDigestToday(digestId === TODAY)
  const week = useDigestWeek(digestId === WEEK)
  const saved = useDigest(digestId, !live && valid)
  const { data, isLoading, error } = digestId === TODAY ? today : digestId === WEEK ? week : saved
  const { mutate: markRead } = useMarkNotificationRead()
  const unread = data?.id && !data.read
  const notFound = !valid || (error instanceof ApiError && (error.status === 404 || error.status === 400))

  useEffect(() => {
    if (unread) markRead(digestId)
  }, [unread, digestId, markRead])

  useEffect(() => {
    if (data && hash) document.getElementById(decodeURIComponent(hash.slice(1)))?.scrollIntoView({ block: 'start' })
  }, [data, hash])

  const isWeek = data ? data.kind === 'WEEK' : digestId === WEEK

  return (
    <div className="mx-auto max-w-3xl space-y-6">
      <PageHeader title={isWeek ? 'Sua semana' : 'Seu dia'} description={!live && data ? savedDescription(data) : undefined} hideValues
        actions={[{ label: 'Preferências', icon: SlidersHorizontalIcon, to: PREFERENCES }]} />
      {live && (
        <div className="space-y-2">
          <LiveSwitch current={digestId} />
          <p className="min-h-5 text-sm text-muted-foreground">{data ? liveDescription(data) : null}</p>
        </div>
      )}
      {notFound ? (
        <Card>
          <CardContent className="flex flex-col items-start gap-3">
            <p className="flex items-center gap-2 text-sm">
              <AlertTriangleIcon className="size-4 text-warning" aria-hidden />
              Resumo não encontrado.
            </p>
            <Button variant="outline" onClick={() => navigate('/')}>Voltar ao início</Button>
          </CardContent>
        </Card>
      ) : isLoading ? (
        <div className="space-y-4">
          {Array.from({ length: 3 }, (_, i) => <Skeleton key={i} className="h-32" />)}
        </div>
      ) : error || !data ? (
        <Card>
          <CardContent className="flex flex-col items-start gap-3">
            <p className="flex items-center gap-2 text-sm">
              <AlertTriangleIcon className="size-4 text-warning" aria-hidden />
              Não foi possível abrir o resumo.
            </p>
            <Button variant="outline" onClick={() => navigate('/')}>Voltar ao início</Button>
          </CardContent>
        </Card>
      ) : (
        <DigestContent data={data} />
      )}
    </div>
  )
}

function liveDescription(data: DigestView) {
  const period = data.kind === 'WEEK' ? `De ${shortDay(data.from)} a ${shortDay(data.to)}` : shortDay(data.from)
  return `${period}. Atualizado agora, com o que está nos seus módulos.`
}

function savedDescription(data: DigestView) {
  const sent = data.createdAt ? formatInstantDate(data.createdAt) : shortDay(data.from)
  return data.kind === 'WEEK'
    ? `Os 7 dias a partir do aviso de ${sent}. As partes mostram como está agora.`
    : `Aviso de ${sent}. As partes mostram como está agora.`
}

function LiveSwitch({ current }: { current: string }) {
  return (
    <nav aria-label="Período do resumo" className="inline-grid grid-cols-2 gap-0.5 rounded-full border p-0.5">
      {[{ id: TODAY, label: 'Hoje' }, { id: WEEK, label: 'Próximos 7 dias' }].map((option) => (
        <Link key={option.id} to={`/notificacoes/resumo/${option.id}`} replace aria-current={current === option.id ? 'page' : undefined}
          className={cn(
            'flex min-h-11 items-center justify-center rounded-full border border-transparent px-4 text-sm font-medium text-muted-foreground transition-colors motion-reduce:transition-none sm:min-h-9',
            'hover:bg-muted focus-visible:ring-3 focus-visible:ring-ring/50 focus-visible:outline-none',
            current === option.id && 'border-brand-border bg-brand-soft font-semibold text-brand-soft-foreground hover:bg-brand-soft',
          )}>
          {option.label}
        </Link>
      ))}
    </nav>
  )
}

function DigestContent({ data }: { data: DigestView }) {
  const navigate = useNavigate()
  const { mutate: markRead } = useMarkNotificationRead()
  const week = data.kind === 'WEEK'
  const groups = [...data.groups].sort((a, b) => moduleOrder(a.module) - moduleOrder(b.module))
  const empty = !data.sections.length && !groups.length

  function view(n: AppNotification) {
    if (!n.read) markRead(n.id)
    navigate(notificationContent(n).link)
  }

  return (
    <div className="space-y-6">
      {data.recap && <RecapCard recap={data.recap} />}
      {data.pending > 0 && (
        <p className="rounded-xl bg-muted px-3 py-2 text-sm">
          {noticeCount(data.pending)} {data.pending === 1 ? 'guardado espera' : 'guardados esperam'} o próximo resumo.
        </p>
      )}
      {week && data.sections.length > 0 && <h2 className="text-lg font-semibold">Vem aí</h2>}
      {data.sections.map((section) => (
        <DigestSectionCard key={section.section} section={section} day={data.from} week={week} days={days(data)} />
      ))}
      {empty && (
        <Card>
          <CardContent className="flex flex-col items-start gap-3">
            <p className="text-sm text-muted-foreground">
              {week ? 'Nada marcado para os próximos 7 dias.' : 'Nada marcado para hoje nos módulos que entram no resumo.'}
            </p>
            <Button variant="outline" asChild><Link to={PREFERENCES}>Escolher o que entra no resumo</Link></Button>
          </CardContent>
        </Card>
      )}
      {groups.length > 0 && (
        <section className="space-y-3" aria-labelledby="digest-notices">
          <h2 id="digest-notices" className="text-lg font-semibold">
            Avisos guardados <span className="text-sm font-normal text-muted-foreground">({data.count})</span>
          </h2>
          {groups.map((group) => {
            const meta = moduleMeta(group.module)
            const tone = TONE_CLASS[meta.tone]
            return (
              <Card key={group.module ?? 'system'}>
                <CardHeader>
                  <CardTitle className="flex items-center gap-2">
                    <span className={cn('flex size-8 shrink-0 items-center justify-center rounded-full', tone.chip)} aria-hidden>
                      <meta.icon className={cn('size-4', tone.icon)} />
                    </span>
                    {meta.label}
                    <span className="text-sm font-normal text-muted-foreground">({group.items.length})</span>
                  </CardTitle>
                </CardHeader>
                <CardContent>
                  <ul className="divide-y">
                    {group.items.map((n) => {
                      const content = notificationContent(n)
                      return (
                        <li key={n.id} className="flex items-start gap-3 py-3 first:pt-0 last:pb-0">
                          <content.icon className="mt-0.5 size-4 shrink-0 text-muted-foreground" aria-hidden />
                          <div className="min-w-0 flex-1 space-y-1">
                            <p className="text-sm leading-snug">{content.text}</p>
                            <p className="text-xs text-muted-foreground">{formatRelative(n.createdAt)}</p>
                          </div>
                          <Button size="sm" variant="outline" className="min-h-11 shrink-0 sm:min-h-8" onClick={() => view(n)}>
                            Ver
                          </Button>
                        </li>
                      )
                    })}
                  </ul>
                </CardContent>
              </Card>
            )
          })}
        </section>
      )}
    </div>
  )
}

/** Dias do período (de `from` a `to`, inclusive). */
function days(data: DigestView) {
  return Math.round((Date.parse(data.to) - Date.parse(data.from)) / 86_400_000) + 1
}

type Stat = { label: string; value: string; icon: LucideIcon; tone: Tone }

function RecapCard({ recap }: { recap: WeekRecap }) {
  const { formatCurrency } = useMoney()
  const spent = (value: number) => `${value > 0 ? '− ' : ''}${formatCurrency(value)}`
  const stats: Stat[] = []
  if (recap.tasksDone !== null) stats.push({ label: 'Tarefas concluídas', value: String(recap.tasksDone), icon: CircleCheckIcon, tone: 'blue' })
  if (recap.habitsDone !== null) stats.push({ label: 'Hábitos feitos', value: String(recap.habitsDone), icon: FlameIcon, tone: 'blue' })
  if (recap.questions !== null) {
    stats.push({
      label: 'Questões de Concursos',
      value: recap.questions ? `${recap.questions} (${recap.correct ?? 0} certas)` : '0',
      icon: BookOpenCheckIcon,
      tone: 'pink',
    })
  }
  if (recap.notesCreated !== null) stats.push({ label: 'Notas criadas', value: String(recap.notesCreated), icon: NotebookPenIcon, tone: 'yellow' })
  if (recap.spent !== null) {
    stats.push({
      label: 'Gastos ocasionais',
      value: `${spent(recap.spent)} (${spent(recap.monthSpent ?? 0)} no mês)`,
      icon: ReceiptTextIcon,
      tone: 'teal',
    })
  }

  return (
    <Card>
      <CardHeader>
        <CardTitle>Semana que passou</CardTitle>
        <CardDescription>De {shortDay(recap.from)} a {shortDay(recap.to)}.</CardDescription>
      </CardHeader>
      <CardContent>
        {stats.length ? (
          <dl className="grid gap-3 sm:grid-cols-2">
            {stats.map((stat) => {
              const tone = TONE_CLASS[stat.tone]
              return (
                <div key={stat.label} className="flex items-center gap-3 rounded-xl border px-3 py-2">
                  <span className={cn('flex size-8 shrink-0 items-center justify-center rounded-full', tone.chip)} aria-hidden>
                    <stat.icon className={cn('size-4', tone.icon)} />
                  </span>
                  <div className="min-w-0">
                    <dt className="text-xs text-muted-foreground">{stat.label}</dt>
                    <dd className="text-sm font-semibold tabular-nums">{stat.value}</dd>
                  </div>
                </div>
              )
            })}
          </dl>
        ) : (
          <p className="text-sm text-muted-foreground">Os módulos desta parte estão escondidos no seu perfil.</p>
        )}
      </CardContent>
    </Card>
  )
}
