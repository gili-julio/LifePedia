import {
  ArrowLeftIcon, ChevronLeftIcon, ChevronRightIcon, FlagIcon, Loader2Icon, SendIcon, SparklesIcon, TimerIcon, TriangleAlertIcon,
} from 'lucide-react'
import { useEffect, useRef, useState } from 'react'
import { Link, useParams } from 'react-router'
import { toast } from 'sonner'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import {
  AlertDialog, AlertDialogAction, AlertDialogCancel, AlertDialogContent, AlertDialogDescription, AlertDialogFooter, AlertDialogHeader, AlertDialogTitle,
} from '@/components/ui/alert-dialog'
import { Skeleton } from '@/components/ui/skeleton'
import { Switch } from '@/components/ui/switch'
import { Label } from '@/components/ui/label'
import { ApiError } from '@/lib/api'
import { cn } from '@/lib/utils'
import { useAttempt, useCorrectItem, useFinishAttempt, useUpdateItem } from '../api'
import { canCorrect, formatClock, formatPoints, quotaText } from '../labels'
import type { AttemptDetail, ItemView } from '../types'
import { Choices, EssayEditor, EssayFeedbackView, QuestionMeta, QuestionText, RevealPanel } from '../components/parts'

/** Simulado: modo prova com cronômetro do servidor e folha de respostas; terminado, o resultado por bloco e a revisão. */
export function AttemptPage() {
  const { attemptId = '' } = useParams()
  const attempt = useAttempt(attemptId)

  if (attempt.isError) {
    return (
      <div className="space-y-4">
        <BackLink />
        <p className="text-sm text-destructive">Simulado não encontrado.</p>
      </div>
    )
  }
  if (!attempt.data) return <Skeleton className="h-[70vh]" />
  return attempt.data.finishedAt ? <ResultView attempt={attempt.data} /> : <ExamView attempt={attempt.data} />
}

function BackLink() {
  return (
    <Button asChild variant="ghost" size="sm" className="-ml-2">
      <Link to="/escola/concursos?aba=simulados"><ArrowLeftIcon /> Simulados</Link>
    </Button>
  )
}

/** Segundos que faltam, pelo relógio do servidor (o do aparelho pode estar adiantado). */
function useRemaining(attempt: AttemptDetail) {
  const offset = Date.parse(attempt.now) - (attempt.receivedAt ?? Date.parse(attempt.now))
  const deadline = Date.parse(attempt.deadline)
  const [left, setLeft] = useState<number | null>(null)
  useEffect(() => {
    const tick = () => setLeft((deadline - (Date.now() + offset)) / 1000)
    const first = window.setTimeout(tick, 0)
    const timer = window.setInterval(tick, 1000)
    return () => { window.clearTimeout(first); window.clearInterval(timer) }
  }, [deadline, offset])
  return left
}

function ExamView({ attempt }: { attempt: AttemptDetail }) {
  const update = useUpdateItem(attempt.id)
  const finish = useFinishAttempt()
  const [index, setIndex] = useState(0)
  const [confirm, setConfirm] = useState(false)
  const left = useRemaining(attempt)
  const finishing = useRef(false)
  const item = attempt.items[index]
  const answered = attempt.items.filter((i) => (i.question.kind === 'ESSAY' ? !!i.essayText : !!i.answer)).length

  function end() {
    if (finishing.current) return
    finishing.current = true
    finish.mutate(attempt.id, {
      onSuccess: () => window.scrollTo({ top: 0 }),
      onError: (e) => {
        finishing.current = false
        toast.error(e instanceof ApiError ? e.message : 'Não foi possível terminar.')
      },
    })
  }

  const over = left != null && left <= 0
  useEffect(() => {
    if (over) end()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [over])

  function save(patch: { answer?: string; marked?: boolean; essayText?: string }) {
    update.mutate({ itemId: item.id, ...patch }, {
      onError: (e) => toast.error(e instanceof ApiError ? e.message : 'Não foi possível salvar a resposta.'),
    })
  }

  if (!item) return <p className="text-sm text-muted-foreground">Este simulado ficou sem questões.</p>

  return (
    <div className="space-y-4">
      <div className="sticky top-0 z-10 -mx-4 flex flex-wrap items-center gap-3 border-b bg-background/95 px-4 py-2 backdrop-blur md:-mx-6 md:px-6">
        <BackLink />
        <h1 className="min-w-0 flex-1 truncate font-semibold">{attempt.name}</h1>
        <span className={cn('flex items-center gap-1.5 font-mono text-sm tabular-nums', left != null && left < 600 && 'text-expense')}>
          <TimerIcon className="size-4" aria-hidden /> {left == null ? '--:--:--' : formatClock(left)}
        </span>
        <span className="text-sm text-muted-foreground tabular-nums">{answered}/{attempt.items.length}</span>
        <Button size="sm" onClick={() => setConfirm(true)} disabled={finish.isPending}>
          {finish.isPending ? <Loader2Icon className="animate-spin" /> : <SendIcon />} Terminar
        </Button>
      </div>

      {attempt.warnings.length > 0 && (
        <div className="flex items-start gap-2 rounded-md border p-3 text-xs text-muted-foreground">
          <TriangleAlertIcon className="mt-0.5 size-4 shrink-0" aria-hidden />
          <ul>{attempt.warnings.map((w, i) => <li key={i}>{w}</li>)}</ul>
        </div>
      )}

      <div className="grid gap-4 lg:grid-cols-[minmax(0,1fr)_16rem]">
        <Card>
          <CardContent className="space-y-4">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <p className="text-sm font-medium">Questão {index + 1} <span className="font-normal text-muted-foreground">· {item.block}</span></p>
              <Button variant={item.marked ? 'secondary' : 'ghost'} size="sm" onClick={() => save({ marked: !item.marked })}>
                <FlagIcon className={cn(item.marked && 'fill-current')} /> {item.marked ? 'Marcada' : 'Marcar para voltar'}
              </Button>
            </div>
            <QuestionMeta question={item.question} />
            <QuestionText question={item.question} />
            {item.question.kind === 'ESSAY'
              ? <EssayItem key={item.id} item={item} onSave={(text) => save({ essayText: text })} />
              : <Choices question={item.question} value={item.answer} onChange={(l) => save({ answer: item.answer === l ? '' : l })} />}
            <div className="flex justify-between gap-2 pt-2">
              <Button variant="outline" onClick={() => setIndex((i) => i - 1)} disabled={index === 0}><ChevronLeftIcon /> Anterior</Button>
              {index < attempt.items.length - 1
                ? <Button variant="outline" onClick={() => setIndex((i) => i + 1)}>Próxima <ChevronRightIcon /></Button>
                : <Button onClick={() => setConfirm(true)}>Terminar <SendIcon /></Button>}
            </div>
          </CardContent>
        </Card>
        <AnswerSheet items={attempt.items} current={index} onSelect={setIndex} />
      </div>

      <AlertDialog open={confirm} onOpenChange={setConfirm}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>Terminar o simulado?</AlertDialogTitle>
            <AlertDialogDescription>
              {answered < attempt.items.length
                ? `${attempt.items.length - answered === 1 ? 'Falta 1 questão' : `Faltam ${attempt.items.length - answered} questões`} sem resposta. Depois de terminar não dá para mudar.`
                : 'Depois de terminar não dá para mudar as respostas.'}
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel>Voltar</AlertDialogCancel>
            <AlertDialogAction onClick={end}>Terminar</AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </div>
  )
}

/** Discursiva no modo prova: salva sozinha depois de uma pausa na digitação e ao sair do campo. */
function EssayItem({ item, onSave }: { item: ItemView; onSave: (text: string) => void }) {
  const [text, setText] = useState(item.essayText ?? '')
  const saved = useRef(item.essayText ?? '')
  const flush = () => {
    if (text === saved.current) return
    saved.current = text
    onSave(text)
  }
  useEffect(() => {
    const timer = window.setTimeout(flush, 1500)
    return () => window.clearTimeout(timer)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [text])
  return (
    <div onBlur={flush}>
      <EssayEditor value={text} onChange={setText} maxLines={item.question.maxLines} />
      <p className="text-xs text-muted-foreground">A correção pela IA fica disponível quando o simulado terminar.</p>
    </div>
  )
}

function AnswerSheet({ items, current, onSelect }: { items: ItemView[]; current: number; onSelect: (i: number) => void }) {
  const blocks = [...new Set(items.map((i) => i.block))]
  return (
    <Card size="sm" className="h-fit lg:sticky lg:top-16">
      <CardHeader>
        <CardTitle className="text-sm">Folha de respostas</CardTitle>
      </CardHeader>
      <CardContent className="space-y-3">
        {blocks.map((b) => (
          <div key={b} className="space-y-1">
            <p className="truncate text-xs text-muted-foreground">{b}</p>
            <div className="grid grid-cols-6 gap-1">
              {items.map((it, i) => it.block === b && (
                <button key={it.id} type="button" onClick={() => onSelect(i)}
                  aria-label={`Questão ${i + 1}${it.answer || it.essayText ? ', respondida' : ''}${it.marked ? ', marcada' : ''}`}
                  aria-current={i === current}
                  className={cn('relative flex h-8 items-center justify-center rounded border text-xs font-semibold tabular-nums text-muted-foreground outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50',
                    (it.answer || it.essayText) && 'border-brand-border bg-brand-soft text-brand-soft-foreground',
                    it.marked && 'border-warning',
                    i === current && 'border-primary bg-primary text-primary-foreground',
                    i === current && it.marked && 'ring-2 ring-warning ring-offset-2 ring-offset-card')}>
                  {it.question.kind === 'ESSAY' ? 'D' : ''}{i + 1}
                  {it.answer && <span className="sr-only"> {it.answer}</span>}
                  {it.marked && <FlagIcon className="absolute -top-1 -right-1 size-3 fill-current text-warning" aria-hidden />}
                </button>
              ))}
            </div>
          </div>
        ))}
        <ul className="flex flex-wrap gap-x-3 gap-y-1 text-xs text-muted-foreground" aria-label="Legenda">
          <li className="flex items-center gap-1.5"><span className="size-2.5 rounded-sm border border-brand-border bg-brand-soft" aria-hidden />Respondida</li>
          <li className="flex items-center gap-1.5"><span className="size-2.5 rounded-sm bg-primary" aria-hidden />Atual</li>
          <li className="flex items-center gap-1.5"><FlagIcon className="size-3 fill-current text-warning" aria-hidden />Marcada para voltar</li>
        </ul>
      </CardContent>
    </Card>
  )
}

function ResultView({ attempt }: { attempt: AttemptDetail }) {
  const r = attempt.result
  const [onlyWrong, setOnlyWrong] = useState(false)
  const items = attempt.items.filter((i) => !onlyWrong || (i.question.kind !== 'ESSAY' && i.correct !== true))
  if (!r) return null
  const verdict = r.passed == null
    ? (r.essays > r.essaysCorrected ? 'Corrija as discursivas para ver se passaria.' : null)
    : r.passed ? 'Aprovado pelas regras do edital.' : `Reprovado: ${r.failed.join('; ')}.`

  return (
    <div className="space-y-6">
      <BackLink />
      <Card>
        <CardHeader>
          <CardTitle>{attempt.name}</CardTitle>
          <CardDescription>{verdict}</CardDescription>
        </CardHeader>
        <CardContent className="space-y-4">
          <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
            <Metric label="Nota" value={`${formatPoints(r.score)} / ${formatPoints(r.maxScore)}`}
              tone={r.passed == null ? undefined : r.passed ? 'text-income' : 'text-expense'} />
            <Metric label="Acertos" value={`${r.correct} de ${r.total}`} />
            <Metric label="Em branco" value={String(r.total - r.answered)} />
            <Metric label="Discursivas" value={r.essays ? `${formatPoints(r.essayScore)} / ${formatPoints(r.essayMax)}` : '-'}
              hint={r.essays ? `${r.essaysCorrected} de ${r.essays} corrigidas` : undefined} />
          </div>
          {attempt.penalty && <p className="text-xs text-muted-foreground">Um erro anula um acerto: objetivas valem {formatPoints(r.objectiveScore)}.</p>}
          <ul className="divide-y rounded-md border text-sm">
            {r.blocks.map((b) => (
              <li key={b.label} className="flex items-center gap-3 px-3 py-2">
                <span className="min-w-0 flex-1 truncate">{b.label}</span>
                {b.minCorrect != null && <span className="text-xs text-muted-foreground">mínimo {b.minCorrect}</span>}
                <span className={cn('w-16 text-right font-medium tabular-nums', b.minCorrect != null && (b.passed ? 'text-income' : 'text-expense'))}>
                  {b.correct}/{b.total}
                </span>
              </li>
            ))}
          </ul>
        </CardContent>
      </Card>

      <div className="flex items-center justify-between gap-2">
        <h2 className="text-base font-semibold">Revisão</h2>
        <div className="flex items-center gap-2">
          <Switch id="only-wrong" checked={onlyWrong} onCheckedChange={setOnlyWrong} />
          <Label htmlFor="only-wrong">Só erradas e em branco</Label>
        </div>
      </div>
      <div className="space-y-4">
        {items.map((item) => <ReviewItemCard key={item.id} attempt={attempt} item={item} index={attempt.items.indexOf(item)} />)}
        {items.length === 0 && <p className="text-sm text-muted-foreground">Nenhuma errada. Mandou bem.</p>}
      </div>
    </div>
  )
}

function Metric({ label, value, hint, tone }: { label: string; value: string; hint?: string; tone?: string }) {
  return (
    <div className="rounded-md border p-3">
      <p className="text-xs text-muted-foreground">{label}</p>
      <p className={cn('text-lg font-semibold tabular-nums', tone)}>{value}</p>
      {hint && <p className="text-xs text-muted-foreground">{hint}</p>}
    </div>
  )
}

function ReviewItemCard({ attempt, item, index }: { attempt: AttemptDetail; item: ItemView; index: number }) {
  const correct = useCorrectItem()
  const essay = item.question.kind === 'ESSAY'
  return (
    <Card>
      <CardContent className="space-y-3">
        <div className="flex flex-wrap items-center gap-2">
          <p className="text-sm font-medium">Questão {index + 1}</p>
          {!essay && (item.answer
            ? <Badge variant="secondary" className={cn('border-0', item.correct ? 'bg-income/15 text-income-text' : 'bg-expense/15 text-expense')}>
                {item.correct ? 'Acertou' : 'Errou'}
              </Badge>
            : <Badge variant="outline">Em branco</Badge>)}
          {item.marked && <FlagIcon className="size-3.5 fill-current text-expense" aria-label="Marcada" />}
        </div>
        <QuestionMeta question={item.question} />
        <QuestionText question={item.question} />
        {essay ? (
          <>
            {item.essayText
              ? <p className="whitespace-pre-line rounded-md border p-3 font-serif text-sm">{item.essayText}</p>
              : <p className="text-sm text-muted-foreground">Sem resposta.</p>}
            {item.essay ? <EssayFeedbackView essay={item.essay} /> : item.essayText && (
              <div className="space-y-1">
                <Button disabled={correct.isPending || !canCorrect(attempt.quota)}
                  onClick={() => correct.mutate({ id: attempt.id, itemId: item.id }, {
                    onSuccess: () => toast.success('Discursiva corrigida.'),
                    onError: (e) => toast.error(e instanceof ApiError ? e.message : 'Não foi possível corrigir.'),
                  })}>
                  {correct.isPending ? <Loader2Icon className="animate-spin" /> : <SparklesIcon />}
                  {correct.isPending ? 'Corrigindo...' : 'Corrigir com a IA'}
                </Button>
                <p className="text-xs text-muted-foreground">{quotaText(attempt.quota)}</p>
              </div>
            )}
          </>
        ) : (
          <Choices question={item.question} value={item.answer} onChange={() => undefined} reveal={item.reveal} disabled />
        )}
        {item.reveal && <RevealPanel question={item.question} reveal={item.reveal} correct={essay ? undefined : item.answer ? item.correct : null} />}
      </CardContent>
    </Card>
  )
}
