import { ChevronRightIcon } from 'lucide-react'
import type { ReactNode } from 'react'
import { Link } from 'react-router'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { useMoney } from '@/lib/hide-values'
import { TONE_CLASS } from '@/lib/tones'
import { cn } from '@/lib/utils'
import { groupWeek, isPayable, itemDetail, itemLink, itemWhen, SECTIONS, shortDay } from './digest'
import type { DigestItem, DigestView } from './types'

type Props = {
  section: DigestView['sections'][number]
  /** Dia do resumo: item de outro dia mostra a data (vencimentos) */
  day: string
  /** Semana: itens por dia, o que se repete uma vez só */
  week: boolean
  /** Quantos dias tem o período (semana) */
  days?: number
}

/** Uma parte do resumo: cartão com a cor do módulo e um link para cada item (`id` = a parte, para o link do Início). */
export function DigestSectionCard({ section, day, week, days = 7 }: Props) {
  const meta = SECTIONS[section.section]
  const tone = TONE_CLASS[meta.tone]
  const grouped = week ? groupWeek(section.items, days) : null
  const rows = grouped ? grouped.repeated.length + grouped.byDay.reduce((n, g) => n + g.items.length, 0) : section.items.length
  const count = rows === section.total ? String(section.total) : `${section.total} no total`

  return (
    <Card id={section.section} className="scroll-mt-20">
      <CardHeader>
        <CardTitle className="flex items-center gap-2">
          <span className={cn('flex size-8 shrink-0 items-center justify-center rounded-full', tone.chip)} aria-hidden>
            <meta.icon className={cn('size-4', tone.icon)} />
          </span>
          <span className="min-w-0">
            {meta.label}{' '}
            <span className="text-sm font-normal whitespace-nowrap text-muted-foreground">({count})</span>
          </span>
        </CardTitle>
      </CardHeader>
      <CardContent className="space-y-4">
        {grouped ? (
          <>
            {grouped.repeated.length > 0 && (
              <DayBlock title="Na semana toda">
                {grouped.repeated.map(({ item, when }) => (
                  <DigestItemRow key={`${item.kind}-${item.refId}-${item.time}`} item={item} when={when} />
                ))}
              </DayBlock>
            )}
            {grouped.byDay.map((group) => (
              <DayBlock key={group.date} title={group.date === day ? `Hoje, ${shortDay(group.date)}` : shortDay(group.date)}>
                {group.items.map((item) => (
                  <DigestItemRow key={`${item.kind}-${item.refId}-${item.date}`} item={item} when={itemWhen(item, day, true)} />
                ))}
              </DayBlock>
            ))}
          </>
        ) : (
          <ul className="-my-1 divide-y">
            {section.items.map((item) => (
              <DigestItemRow key={`${item.kind}-${item.refId}-${item.date}`} item={item} when={itemWhen(item, day)} />
            ))}
          </ul>
        )}
        {section.total > section.items.length && (
          <p className="text-xs text-muted-foreground">
            Mostrando {section.items.length} de {section.total}. Os outros estão na tela do módulo.
          </p>
        )}
      </CardContent>
    </Card>
  )
}

function DayBlock({ title, children }: { title: string; children: ReactNode }) {
  return (
    <section>
      <h3 className="text-xs font-semibold text-muted-foreground first-letter:uppercase">{title}</h3>
      <ul className="mt-1 divide-y">{children}</ul>
    </section>
  )
}

function DigestItemRow({ item, when }: { item: DigestItem; when: string }) {
  const { formatCurrency } = useMoney()
  const detail = itemDetail(item)
  const amount = item.amount === null ? null : (
    <span className="whitespace-nowrap tabular-nums">
      {isPayable(item) ? '− ' : ''}{formatCurrency(item.amount)}
      {isPayable(item) && <span className="sr-only"> a pagar</span>}
    </span>
  )

  return (
    <li>
      <Link to={itemLink(item)}
        className="-mx-2 flex min-h-11 items-center gap-3 rounded-xl px-2 py-2 transition-colors hover:bg-muted focus-visible:ring-3 focus-visible:ring-ring/50 focus-visible:outline-none motion-reduce:transition-none">
        <span className="hidden w-32 shrink-0 text-xs leading-snug text-muted-foreground tabular-nums sm:block">{when}</span>
        <span className="min-w-0 flex-1">
          <span className="block truncate text-sm font-medium">{item.title}</span>
          {detail && <span className="block truncate text-xs text-muted-foreground">{detail}</span>}
          <span className="flex flex-wrap gap-x-1.5 text-xs text-muted-foreground tabular-nums sm:hidden">
            <span>{when}</span>
            {amount && <><span aria-hidden>·</span>{amount}</>}
          </span>
        </span>
        {amount && <span className="hidden shrink-0 text-sm sm:block">{amount}</span>}
        <ChevronRightIcon className="size-4 shrink-0 text-muted-foreground" aria-hidden />
      </Link>
    </li>
  )
}
