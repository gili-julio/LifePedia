import { CalendarCheckIcon } from 'lucide-react'
import { useState } from 'react'
import { Skeleton } from '@/components/ui/skeleton'
import { formatDate } from '@/lib/format'
import { useReviews } from '../api'
import { QuestionCard } from './QuestionCard'
import { QuestionDialog } from './QuestionDialog'

const STAGE_DAYS = [1, 3, 7, 15]

/** Fila de revisão: questões erradas voltam em 1, 3, 7 e 15 dias até acertar em todas. */
export function ReviewTab() {
  const reviews = useReviews()
  const [open, setOpen] = useState<string | null>(null)

  if (reviews.isError) return <p className="text-sm text-destructive">Não foi possível carregar a revisão.</p>
  if (!reviews.data) return <Skeleton className="h-96" />
  const { due, upcoming, items } = reviews.data

  return (
    <div className="space-y-4">
      <p className="text-sm text-muted-foreground">
        Errou, a questão volta para você em {STAGE_DAYS.join(', ')} dias; acertou na data, ela avança. {upcoming > 0 && `${upcoming} nos próximos dias.`}
      </p>
      {due === 0 ? (
        <div className="flex flex-col items-center gap-2 rounded-md border border-dashed p-8 text-center text-sm text-muted-foreground">
          <CalendarCheckIcon className="size-6" aria-hidden />
          Nada para revisar hoje.
        </div>
      ) : (
        <div className="space-y-4">
          {items.map((r, i) => (
            <div key={r.question.id} className="space-y-1">
              <p className="text-xs text-muted-foreground">
                Etapa {r.stage + 1} de {STAGE_DAYS.length} · desde {formatDate(r.dueOn)}
              </p>
              <QuestionCard question={r.question} index={i + 1} onEssay={setOpen} />
            </div>
          ))}
        </div>
      )}
      <QuestionDialog questionId={open} onOpenChange={(v) => { if (!v) setOpen(null) }} />
    </div>
  )
}
