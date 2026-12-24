import { ArrowDownRightIcon, ArrowUpRightIcon } from 'lucide-react'
import { colorChipStyle } from '@/lib/colors'
import { cn } from '@/lib/utils'
import { TYPE_LABEL } from '../categories'
import type { EntryType } from '../types'

/** Ícone de ganho/despesa com rótulo acessível; com `color`, o círculo leva a cor da categoria (a seta continua dizendo o tipo). */
export function TypeIcon({ type, color, className }: { type: EntryType; color?: string; className?: string }) {
  const Icon = type === 'INCOME' ? ArrowUpRightIcon : ArrowDownRightIcon
  return (
    <span
      title={TYPE_LABEL[type]}
      style={color ? colorChipStyle(color) : undefined}
      className={cn(
        'inline-flex size-8 shrink-0 items-center justify-center rounded-full',
        !color && (type === 'INCOME' ? 'bg-income/12 text-income' : 'bg-expense/12 text-expense'),
        className,
      )}
    >
      <Icon className="size-4" aria-hidden />
      <span className="sr-only">{TYPE_LABEL[type]}</span>
    </span>
  )
}
