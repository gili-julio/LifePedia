import type { ComponentType, ReactNode } from 'react'
import { Card, CardContent } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import { TONE_CLASS, type Tone } from '@/lib/tones'
import { cn } from '@/lib/utils'

/** Ganho (verde), perda (vermelho) ou dado/indicador (neutro, chip azul ou na cor do módulo). */
export type StatTone = 'income' | 'expense' | 'data'

const TONE: Record<StatTone, { value: string; icon: string }> = {
  income: { value: 'text-income', icon: 'bg-income/15 text-income' },
  expense: { value: 'text-expense', icon: 'bg-expense/15 text-expense' },
  data: { value: 'text-foreground', icon: 'bg-data/15 text-data' },
}

type Props = {
  label: string
  tone: StatTone
  icon?: ComponentType<{ className?: string }>
  /** Cor do módulo no chip do ícone (só em `data`; ganho e perda ficam com a cor de status). */
  accent?: Tone
  /** Sem valor (`undefined`) mostra carregando. */
  children?: ReactNode
  hint?: ReactNode
}

/** Total ou indicador: card neutro, chip do ícone colorido e valor na cor de status (ganho/perda). */
export function StatCard({ label, tone, icon: Icon, accent, children, hint }: Props) {
  const style = TONE[tone]
  const iconClass = tone === 'data' && accent ? TONE_CLASS[accent].chip : style.icon
  return (
    <Card size="sm">
      <CardContent className="space-y-1">
        <div className="flex items-center gap-2 text-sm font-medium text-muted-foreground">
          {Icon && (
            <span className={cn('flex size-6 shrink-0 items-center justify-center rounded-md', iconClass)}>
              <Icon className="size-3.5" aria-hidden />
            </span>
          )}
          <span className="min-w-0">{label}</span>
        </div>
        {children === undefined ? <Skeleton className="h-8 w-32" /> : (
          <div className={cn('text-2xl font-bold tracking-tight tabular-nums', style.value)}>{children}</div>
        )}
        {hint && <p className="text-xs text-muted-foreground">{hint}</p>}
      </CardContent>
    </Card>
  )
}
