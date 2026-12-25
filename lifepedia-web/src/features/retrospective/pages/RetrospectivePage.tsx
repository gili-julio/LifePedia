import { ArrowRightIcon, ListTodoIcon, Share2Icon, SparklesIcon, WalletIcon, ZapIcon } from 'lucide-react'
import { useMemo, useState, type CSSProperties } from 'react'
import { Link, useSearchParams } from 'react-router'
import { PageHeader } from '@/components/PageHeader'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { Skeleton } from '@/components/ui/skeleton'
import { ApiError } from '@/lib/api'
import { useMoney } from '@/lib/hide-values'
import { TONE_CLASS } from '@/lib/tones'
import { cn } from '@/lib/utils'
import { useRetrospective } from '../api'
import { buildBlocks, formatCount, monthLabel, type RetroBlock } from '../blocks'
import { ShareDialog } from '../components/ShareDialog'
import type { RetroFinance, RetroTasks, Retrospective } from '../types'

const dayMonth = new Intl.DateTimeFormat('pt-BR', { day: 'numeric', month: 'long', timeZone: 'UTC' })

function dayLabel(iso: string) {
  const [y, m, d] = iso.split('-').map(Number)
  return dayMonth.format(new Date(Date.UTC(y, m - 1, d)))
}

/** Entrada leve e curta de cada cartão, para a página não ficar vazia esperando (desligada com "reduzir movimento"). */
function appear(index: number): { className: string; style: CSSProperties } {
  return {
    className: 'animate-in fade-in slide-in-from-bottom-2 fill-mode-backwards duration-300 motion-reduce:animate-none',
    style: { animationDelay: `${Math.min(index, 6) * 40}ms` },
  }
}

/** Retrospectiva do ano: um cartão por módulo usado, o destaque primeiro, e a imagem para compartilhar. */
export function RetrospectivePage() {
  const [params, setParams] = useSearchParams()
  const asked = Number(params.get('ano'))
  const year = Number.isInteger(asked) && asked > 1900 ? asked : null
  const { data, isLoading, isError, error } = useRetrospective(year)
  const [sharing, setSharing] = useState(false)
  const blocks = useMemo(() => (data ? buildBlocks(data) : []), [data])

  function pickYear(value: string) {
    const next = new URLSearchParams(params)
    next.set('ano', value)
    setParams(next, { replace: true })
  }

  const yearSelect = data && data.years.length > 1 && (
    <Select value={String(data.year)} onValueChange={pickYear}>
      <SelectTrigger className="w-full sm:w-36" aria-label="Ano da retrospectiva"><SelectValue /></SelectTrigger>
      <SelectContent>
        {data.years.map((y) => <SelectItem key={y} value={String(y)}>{y}</SelectItem>)}
      </SelectContent>
    </Select>
  )

  return (
    <div className="space-y-6">
      <PageHeader
        title="Retrospectiva"
        description="Seu ano no LifePedia em números."
        hideValues
        toolbar={yearSelect || undefined}
        actions={blocks.length > 0 ? [{ label: 'Compartilhar imagem', icon: Share2Icon, primary: true, onSelect: () => setSharing(true) }] : []}
      />

      {isError ? (
        <Card>
          <CardContent className="space-y-3">
            <p className="text-sm text-destructive">
              {error instanceof ApiError ? error.message : 'Não foi possível carregar a retrospectiva.'}
            </p>
            {year != null && (
              <Button variant="outline" size="sm" onClick={() => setParams(new URLSearchParams(), { replace: true })}>
                Ver o ano atual
              </Button>
            )}
          </CardContent>
        </Card>
      ) : isLoading || !data ? (
        <div className="space-y-4">
          <Skeleton className="h-44 w-full rounded-2xl" />
          <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
            <Skeleton className="h-56 rounded-2xl md:col-span-2" />
            <Skeleton className="h-56 rounded-2xl" />
          </div>
        </div>
      ) : (
        <>
          <Hero retro={data} modules={blocks.length} />
          {blocks.length === 0 ? <Empty year={data.year} /> : (
            <div className="grid items-start gap-4 md:grid-cols-2 xl:grid-cols-3">
              {blocks.map((block, index) => (
                <BlockCard key={block.key} block={block} retro={data} highlight={index === 0} index={index + 1} />
              ))}
            </div>
          )}
          <ShareDialog retro={data} blocks={blocks} open={sharing} onOpenChange={setSharing} />
        </>
      )}
    </div>
  )
}

function Hero({ retro, modules }: { retro: Retrospective; modules: number }) {
  const motion = appear(0)
  return (
    <section aria-labelledby="retro-title"
      className={cn('relative overflow-hidden rounded-2xl border bg-card p-6 sm:p-8', motion.className)} style={motion.style}>
      <div aria-hidden className="pointer-events-none absolute -top-24 -right-24 size-72 rounded-full bg-brand/15 blur-3xl" />
      <div className="relative space-y-4">
        <span className="flex size-11 items-center justify-center rounded-xl bg-primary text-primary-foreground">
          <ZapIcon className="size-6 fill-current" aria-hidden />
        </span>
        <h2 id="retro-title" className="text-4xl font-extrabold tracking-tight text-balance tabular-nums sm:text-5xl">
          Seu {retro.year} no LifePedia
        </h2>
        <p className="max-w-2xl text-sm text-muted-foreground sm:text-base">
          {retro.complete ? 'O ano inteiro, do primeiro ao último dia.' : `De 1º de janeiro até ${dayLabel(retro.to)}. Os números continuam subindo até o fim do ano.`}
          {modules > 0 && ` ${modules}\u00a0${modules === 1 ? 'módulo fez' : 'módulos fizeram'} parte do seu ano.`}
        </p>
      </div>
    </section>
  )
}

function Empty({ year }: { year: number }) {
  return (
    <Card>
      <CardContent className="flex flex-col items-start gap-3">
        <p className="flex items-center gap-2 text-sm text-muted-foreground">
          <SparklesIcon className="size-4" aria-hidden /> Ainda não há números de {year} para mostrar.
        </p>
        <div className="flex flex-wrap gap-2">
          <Button asChild variant="outline" size="sm"><Link to="/tarefas"><ListTodoIcon /> Planejar tarefas</Link></Button>
          <Button asChild variant="outline" size="sm"><Link to="/financeiro"><WalletIcon /> Abrir o financeiro</Link></Button>
        </div>
      </CardContent>
    </Card>
  )
}

function BlockCard({ block, retro, highlight, index }: { block: RetroBlock; retro: Retrospective; highlight: boolean; index: number }) {
  const { formatCurrency } = useMoney()
  const tone = TONE_CLASS[block.tone]
  const motion = appear(index)
  return (
    <Card className={cn('relative', highlight && 'md:col-span-2', motion.className)} style={motion.style}>
      {highlight && <span aria-hidden className={cn('pointer-events-none absolute inset-0', tone.soft)} />}
      <CardContent className="relative flex flex-col gap-4">
        <div className="flex items-center justify-between gap-2">
          <h3 className="flex min-w-0 items-center gap-2 text-sm font-semibold">
            <span className={cn('flex size-7 shrink-0 items-center justify-center rounded-lg', highlight ? ['bg-card', tone.text] : tone.chip)}>
              <block.icon className="size-4" aria-hidden />
            </span>
            <span className="truncate">{block.title}</span>
            {highlight && (
              <span className={cn('shrink-0 rounded-full bg-card px-2 py-0.5 text-xs font-medium ring-1 ring-foreground/10', tone.text)}>
                Destaque do ano
              </span>
            )}
          </h3>
          <Button asChild variant="ghost" size="icon-sm">
            <Link to={block.to} aria-label={`Abrir ${block.title.toLowerCase()}`}><ArrowRightIcon /></Link>
          </Button>
        </div>
        <div>
          <p className={cn('font-extrabold leading-none tracking-tight tabular-nums', highlight ? 'text-6xl sm:text-7xl' : 'text-5xl')}>
            {block.value}
          </p>
          <p className={cn('mt-2 text-muted-foreground', highlight ? 'text-base' : 'text-sm')}>{block.label}</p>
        </div>
        {block.key === 'tasks' && retro.tasks && retro.tasks.done > 0 && <MonthBars tasks={retro.tasks} className={tone.mark} />}
        {block.key === 'finance' && retro.finance && <CategoryBars finance={retro.finance} />}
        {block.details.length > 0 && (
          <dl className="divide-y border-t text-sm">
            {block.details.map((d) => (
              <div key={d.label} className="flex items-baseline justify-between gap-3 py-2">
                <dt className="min-w-0 truncate text-muted-foreground" title={d.label}>{d.label}</dt>
                <dd className={cn('shrink-0 font-medium tabular-nums', 'money' in d && d.sign === '+' && (highlight ? 'text-income-text' : 'text-income'),
                  'money' in d && d.sign === '−' && 'text-expense')}>
                  {'money' in d ? `${d.sign ?? ''}${formatCurrency(d.money)}` : d.value}
                </dd>
              </div>
            ))}
          </dl>
        )}
      </CardContent>
    </Card>
  )
}

/** Tarefas por mês (altura proporcional ao maior mês), com o número de cada mês para leitor de tela e ao passar o mouse. */
function MonthBars({ tasks, className }: { tasks: RetroTasks; className: string }) {
  const max = Math.max(...tasks.byMonth, 1)
  const year = tasks.bestMonth?.slice(0, 4) ?? ''
  return (
    <div>
      <ol className="grid h-20 grid-cols-12 items-end gap-1" aria-label="Tarefas concluídas por mês">
        {tasks.byMonth.map((count, i) => {
          const month = `${year}-${String(i + 1).padStart(2, '0')}`
          const label = `${monthLabel(month)}: ${formatCount(count)}`
          return (
            <li key={month} className="flex h-full flex-col justify-end" title={label}>
              <span className="sr-only">{label}</span>
              <span className={cn('block w-full rounded-sm', count > 0 ? className : 'bg-track')}
                style={{ height: `${count > 0 ? Math.max(8, (count / max) * 100) : 4}%` }} />
            </li>
          )
        })}
      </ol>
      <div className="mt-1 grid grid-cols-12 gap-1 text-[11px] whitespace-nowrap text-muted-foreground" aria-hidden>
        <span className="col-start-1 justify-self-start">jan</span>
        <span className="col-start-6 justify-self-center">jun</span>
        <span className="col-start-12 justify-self-end">dez</span>
      </div>
    </div>
  )
}

/** Maiores categorias de gasto: barra com a cor da categoria + nome e % em texto. */
function CategoryBars({ finance }: { finance: RetroFinance }) {
  if (finance.categories.length === 0) return null
  return (
    <ul className="space-y-2" aria-label="Maiores gastos do ano">
      {finance.categories.map((c) => (
        <li key={c.name} className="space-y-1">
          <div className="flex items-baseline justify-between gap-3 text-sm">
            <span className="flex min-w-0 items-center gap-2">
              <span className="size-2.5 shrink-0 rounded-full" style={{ background: c.color }} aria-hidden />
              <span className="truncate">{c.name}</span>
            </span>
            <span className="shrink-0 tabular-nums text-muted-foreground">{c.percent}% dos gastos</span>
          </div>
          <div className="h-1.5 overflow-hidden rounded-full bg-track">
            <div className="h-full rounded-full" style={{ width: `${Math.max(c.percent, 2)}%`, background: c.color }} />
          </div>
        </li>
      ))}
    </ul>
  )
}
