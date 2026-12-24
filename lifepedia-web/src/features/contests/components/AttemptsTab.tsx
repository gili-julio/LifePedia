import { ClockIcon, Loader2Icon, PlayIcon, PlusIcon, Trash2Icon, TriangleAlertIcon } from 'lucide-react'
import { useState } from 'react'
import { Link, useNavigate } from 'react-router'
import { toast } from 'sonner'
import { ConfirmDelete } from '@/components/ConfirmDelete'
import { useListState } from '@/components/data-table/list-state'
import { DataTablePagination } from '@/components/data-table/DataTablePagination'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardAction, CardContent, CardDescription, CardFooter, CardHeader, CardTitle } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import { ApiError } from '@/lib/api'
import { formatInstantDate } from '@/lib/format'
import { useAttempts, useCreateAttempt, useDeleteAttempt, useModels } from '../api'
import { formatDuration, formatPoints } from '../labels'
import type { AttemptSummary, ModelView } from '../types'
import { CustomAttemptDialog } from './CustomAttemptDialog'

/** Simulados no modelo da banca (sorteio por bloco), montados pela pessoa e o histórico com a nota. */
export function AttemptsTab() {
  const models = useModels()
  const list = useListState({ field: 'startedAt', direction: 'desc' })
  const attempts = useAttempts(list.page)
  const create = useCreateAttempt()
  const remove = useDeleteAttempt()
  const navigate = useNavigate()
  const [custom, setCustom] = useState(false)
  const [deleting, setDeleting] = useState<AttemptSummary | null>(null)

  function start(model: ModelView) {
    create.mutate({ modelId: model.id }, {
      onSuccess: (a) => navigate(`/escola/concursos/simulados/${a.id}`),
      onError: (e) => toast.error(e instanceof ApiError ? e.message : 'Não foi possível montar o simulado.'),
    })
  }

  return (
    <div className="space-y-6">
      <section className="space-y-3">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <h2 className="text-base font-semibold">Modelos de prova</h2>
          <Button variant="outline" size="sm" onClick={() => setCustom(true)}><PlusIcon /> Montar o meu</Button>
        </div>
        {models.isError ? <p className="text-sm text-destructive">Não foi possível carregar os modelos.</p>
          : !models.data ? <Skeleton className="h-48" />
          : (
            <div className="grid gap-4 lg:grid-cols-2">
              {models.data.map((m) => {
                const total = m.blocks.reduce((s, b) => s + b.count, 0)
                const short = m.blocks.filter((b) => b.available < b.count)
                return (
                  <Card key={m.id}>
                    <CardHeader>
                      <CardTitle>{m.name}</CardTitle>
                      <CardDescription>{m.description}</CardDescription>
                      <CardAction><Badge variant="outline">{m.board}</Badge></CardAction>
                    </CardHeader>
                    <CardContent className="space-y-3 text-sm">
                      <ul className="divide-y rounded-md border">
                        {m.blocks.map((b) => (
                          <li key={b.label} className="flex items-center justify-between gap-2 px-3 py-1.5">
                            <span className="min-w-0 truncate">{b.label}</span>
                            <span className="shrink-0 text-xs text-muted-foreground tabular-nums">
                              {b.count} questões{b.minCorrect ? ` · mínimo ${b.minCorrect}` : ''}
                              {b.available < b.count && <span className="text-expense"> · base tem {b.available}</span>}
                            </span>
                          </li>
                        ))}
                        {m.essays > 0 && (
                          <li className="flex items-center justify-between gap-2 px-3 py-1.5">
                            <span>Discursivas</span>
                            <span className="text-xs text-muted-foreground tabular-nums">
                              {m.essays} × {formatPoints(m.essayPoints)} pontos{m.essayMin ? ` · mínimo ${formatPoints(m.essayMin)}` : ''}
                              {m.essaysAvailable < m.essays && <span className="text-expense"> · base tem {m.essaysAvailable}</span>}
                            </span>
                          </li>
                        )}
                      </ul>
                      <p className="flex flex-wrap items-center gap-x-3 gap-y-1 text-xs text-muted-foreground">
                        <span className="flex items-center gap-1"><ClockIcon className="size-3.5" aria-hidden /> {formatDuration(m.durationMinutes)}</span>
                        <span>{total} objetivas</span>
                        {m.minCorrect != null && <span>Aprovação: {m.minCorrect} acertos no total</span>}
                        {m.penalty && <span>Um erro anula um acerto</span>}
                      </p>
                      {short.length > 0 && (
                        <p className="flex items-start gap-1.5 text-xs text-muted-foreground">
                          <TriangleAlertIcon className="mt-0.5 size-3.5 shrink-0" aria-hidden />
                          A base ainda não tem questões para tudo: o simulado sai com o que houver.
                        </p>
                      )}
                    </CardContent>
                    <CardFooter>
                      <Button onClick={() => start(m)} disabled={create.isPending}>
                        {create.isPending && create.variables?.modelId === m.id ? <Loader2Icon className="animate-spin" /> : <PlayIcon />} Começar
                      </Button>
                    </CardFooter>
                  </Card>
                )
              })}
            </div>
          )}
      </section>

      <section className="space-y-3">
        <h2 className="text-base font-semibold">Meus simulados</h2>
        {attempts.isError ? <p className="text-sm text-destructive">Não foi possível carregar os simulados.</p>
          : !attempts.data ? <Skeleton className="h-32" />
          : attempts.data.items.length === 0 ? <p className="text-sm text-muted-foreground">Nenhum simulado ainda.</p>
          : (
            <ul className="divide-y rounded-md border">
              {attempts.data.items.map((a) => <AttemptRow key={a.id} attempt={a} onDelete={() => setDeleting(a)} />)}
            </ul>
          )}
        {(attempts.data?.totalPages ?? 0) > 1 && <DataTablePagination data={attempts.data} list={list} />}
      </section>

      <CustomAttemptDialog open={custom} onOpenChange={setCustom} />
      <ConfirmDelete open={!!deleting} onOpenChange={(v) => { if (!v) setDeleting(null) }}
        title="Excluir simulado?" description="As respostas continuam contando no desempenho; some só o simulado."
        onConfirm={() => deleting && remove.mutate(deleting.id, {
          onSuccess: () => toast.success('Simulado excluído.'),
          onError: (e) => toast.error(e instanceof ApiError ? e.message : 'Não foi possível excluir.'),
        })} />
    </div>
  )
}

function AttemptRow({ attempt: a, onDelete }: { attempt: AttemptSummary; onDelete: () => void }) {
  const r = a.result
  return (
    <li className="flex items-center gap-3 px-3 py-2 text-sm">
      <Link to={`/escola/concursos/simulados/${a.id}`} className="min-w-0 flex-1 hover:underline">
        <span className="block truncate font-medium">{a.name}</span>
        <span className="text-xs text-muted-foreground">
          {formatInstantDate(a.startedAt)} · {a.answered} de {a.questions} respondidas
        </span>
      </Link>
      {!a.finishedAt ? <Badge className="bg-brand-soft text-brand-soft-foreground">Em andamento</Badge>
        : r && (
          <span className="flex shrink-0 flex-col items-end text-xs">
            <span className="font-medium tabular-nums">{r.correct}/{r.total} · {formatPoints(r.score)} pts</span>
            {r.passed != null && (
              <span className={r.passed ? 'text-income' : 'text-expense'}>{r.passed ? 'Aprovado' : 'Reprovado'}</span>
            )}
            {r.passed == null && r.essays > r.essaysCorrected && <span className="text-muted-foreground">Falta corrigir discursiva</span>}
          </span>
        )}
      <Button variant="ghost" size="icon-sm" aria-label={`Excluir ${a.name}`} onClick={onDelete}><Trash2Icon /></Button>
    </li>
  )
}
