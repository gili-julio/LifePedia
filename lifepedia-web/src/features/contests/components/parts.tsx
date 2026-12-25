import { CheckIcon, CircleAlertIcon, ExternalLinkIcon, LockIcon, PlayIcon, SparklesIcon, XIcon } from 'lucide-react'
import { Fragment, type ReactNode } from 'react'
import { Link } from 'react-router'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Textarea } from '@/components/ui/textarea'
import { cn } from '@/lib/utils'
import {
  answerLabel, DIFFICULTY_LABEL, DIFFICULTY_TONE, estimateLines, formatPoints, KIND_LABEL, ORIGIN_LABEL, sourceLabel, TRUE_FALSE_OPTIONS,
} from '../labels'
import type { EssayView, OptionItem, QuestionView, Reveal } from '../types'

const isSafe = (url: string | null): url is string => !!url && /^https?:\/\//i.test(url)

/** Texto da questão: quebras de linha mantidas e trechos ⟦assim⟧ sublinhados (destaque da prova). */
export function RichText({ text, className }: { text: string; className?: string }) {
  const parts = text.split(/(⟦[^⟧]*⟧)/g)
  return (
    <p className={cn('whitespace-pre-wrap', className)}>
      {parts.map((part, i) => part.startsWith('⟦') && part.endsWith('⟧')
        ? <u key={i} className="decoration-2 underline-offset-2">{part.slice(1, -1)}</u>
        : <Fragment key={i}>{part}</Fragment>)}
    </p>
  )
}

export function DifficultyBadge({ value }: { value: QuestionView['difficulty'] }) {
  return <Badge variant="secondary" className={cn('border-0', DIFFICULTY_TONE[value])}>{DIFFICULTY_LABEL[value]}</Badge>
}

/** Cabeçalho da questão: disciplina, assuntos, dificuldade, tipo e de onde veio. */
export function QuestionMeta({ question, children }: { question: QuestionView; children?: ReactNode }) {
  const q = question
  return (
    <div className="space-y-1.5">
      <div className="flex flex-wrap items-center gap-1.5">
        <DifficultyBadge value={q.difficulty} />
        <Badge variant="outline">{KIND_LABEL[q.kind]}</Badge>
        <Badge variant="outline" className={cn(q.origin === 'GENERATED' && 'gap-1')}>
          {q.origin === 'GENERATED' && <SparklesIcon aria-hidden />}{ORIGIN_LABEL[q.origin]}
        </Badge>
        {q.cancelled && <Badge variant="destructive">Anulada</Badge>}
        {q.outdated && <Badge variant="secondary">Desatualizada</Badge>}
        {q.status === 'DRAFT' && <Badge variant="secondary">Rascunho</Badge>}
        {children}
      </div>
      <p className="text-sm font-medium">
        {q.discipline}
        {q.subjects.length > 0 && <span className="font-normal text-muted-foreground"> · {q.subjects.join(', ')}</span>}
      </p>
      <p className="flex flex-wrap items-center gap-x-2 text-xs text-muted-foreground">
        <span>{sourceLabel(q)}</span>
        {q.correctRate != null && <span>· {q.correctRate}% de acerto em {q.answersCount} resposta{q.answersCount === 1 ? '' : 's'}</span>}
        {isSafe(q.exam?.examUrl ?? null) && (
          <a href={q.exam!.examUrl!} target="_blank" rel="noopener noreferrer" className="inline-flex items-center gap-0.5 underline underline-offset-2">
            Prova <ExternalLinkIcon className="size-3" aria-hidden />
          </a>
        )}
      </p>
    </div>
  )
}

export function QuestionText({ question }: { question: QuestionView }) {
  return (
    <div className="space-y-3 text-sm leading-relaxed">
      {question.supportText && <RichText text={question.supportText} className="rounded-md border bg-muted/40 p-3" />}
      <RichText text={question.statement} />
    </div>
  )
}

/** Alternativas clicáveis; com {@code reveal}, marca a certa e a escolhida errada. */
export function Choices({ question, value, onChange, reveal, disabled }: {
  question: QuestionView
  value: string | null
  onChange: (letter: string) => void
  reveal?: Reveal | null
  disabled?: boolean
}) {
  const options: OptionItem[] = question.kind === 'TRUE_FALSE' ? TRUE_FALSE_OPTIONS : question.options
  const answer = reveal?.answer ?? null
  const total = reveal?.distribution ? Object.values(reveal.distribution).reduce((a, b) => a + b, 0) : 0
  return (
    <div role="radiogroup" aria-label="Alternativas" className={cn('grid gap-2', question.kind === 'TRUE_FALSE' && 'sm:grid-cols-2')}>
      {options.map((o) => {
        const chosen = value === o.letter
        const right = !!reveal && (answer === o.letter || answer === 'X')
        const wrong = !!reveal && chosen && !right
        const share = total && reveal?.distribution ? Math.round(((reveal.distribution[o.letter] ?? 0) / total) * 100) : null
        return (
          <button key={o.letter} type="button" role="radio" aria-checked={chosen} disabled={disabled}
            onClick={() => onChange(o.letter)}
            className={cn(
              'flex w-full items-start gap-3 rounded-md border p-3 text-left text-sm outline-none transition-colors',
              'focus-visible:ring-[3px] focus-visible:ring-ring/50 disabled:cursor-default',
              !reveal && 'hover:bg-muted/60',
              chosen && !reveal && 'border-primary bg-primary/5',
              right && 'border-income bg-income/10',
              wrong && 'border-expense bg-expense/10',
            )}>
            <span className={cn('flex size-6 shrink-0 items-center justify-center rounded-full border text-xs font-semibold',
              chosen && !reveal && 'border-primary bg-primary text-primary-foreground',
              right && 'border-income bg-income text-background', wrong && 'border-expense bg-expense text-background')}>
              {right ? <CheckIcon className="size-3.5" aria-label="Certa" /> : wrong ? <XIcon className="size-3.5" aria-label="Errada" /> : o.letter}
            </span>
            <RichText text={o.text} className="min-w-0 flex-1 pt-0.5" />
            {share != null && <span className="shrink-0 pt-0.5 text-xs text-muted-foreground tabular-nums">{share}%</span>}
          </button>
        )
      })}
    </div>
  )
}

/** Gabarito, explicação e padrão de resposta (discursiva). */
export function RevealPanel({ question, reveal, correct }: { question: QuestionView; reveal: Reveal; correct?: boolean | null }) {
  return (
    <div className="space-y-2 rounded-md border bg-muted/30 p-3 text-sm">
      {question.kind !== 'ESSAY' && (
        <p className={cn('flex items-center gap-1.5 font-medium', correct === true && 'text-income', correct === false && 'text-expense')}>
          {correct === true ? <CheckIcon className="size-4" aria-hidden /> : correct === false ? <XIcon className="size-4" aria-hidden /> : null}
          {correct === true ? 'Você acertou. ' : correct === false ? 'Você errou. ' : ''}Gabarito: {answerLabel(question.kind, reveal.answer)}
        </p>
      )}
      {reveal.explanation && <RichText text={reveal.explanation} className="text-muted-foreground" />}
      {reveal.expectedAnswer && (
        <div className="space-y-1">
          <p className="font-medium">Padrão de resposta</p>
          <RichText text={reveal.expectedAnswer} className="text-muted-foreground" />
        </div>
      )}
      {reveal.criteria.length > 0 && (
        <ul className="space-y-0.5 text-xs text-muted-foreground">
          {reveal.criteria.map((c) => <li key={c.name}>{c.name}: {formatPoints(c.points)} ponto(s)</li>)}
        </ul>
      )}
    </div>
  )
}

/** Correção da IA: nota por critério, pontos fortes, o que faltou e o resumo. */
export function EssayFeedbackView({ essay }: { essay: EssayView }) {
  const f = essay.feedback
  return (
    <div className="space-y-3 rounded-md border p-3 text-sm">
      <div className="flex flex-wrap items-baseline justify-between gap-2">
        <p className="font-medium">Correção da IA</p>
        <p className="text-lg font-semibold tabular-nums">{formatPoints(essay.score)} <span className="text-sm font-normal text-muted-foreground">de {formatPoints(essay.maxPoints)}</span></p>
      </div>
      <ul className="space-y-2">
        {f.criteria.map((c) => (
          <li key={c.name} className="space-y-0.5">
            <div className="flex justify-between gap-2">
              <span>{c.name}</span>
              <span className="shrink-0 tabular-nums">{formatPoints(c.score)} / {formatPoints(c.max)}</span>
            </div>
            <div className="h-1.5 overflow-hidden rounded-full bg-track" aria-hidden>
              <div className="h-full rounded-full bg-cat-pink" style={{ width: `${c.max ? Math.min(100, (c.score / c.max) * 100) : 0}%` }} />
            </div>
            {c.comment && <p className="text-xs text-muted-foreground">{c.comment}</p>}
          </li>
        ))}
      </ul>
      {f.strengths.length > 0 && <FeedbackList title="Pontos fortes" items={f.strengths} />}
      {f.missing.length > 0 && <FeedbackList title="Faltou" items={f.missing} />}
      {f.summary && <p className="text-muted-foreground">{f.summary}</p>}
      <p className="flex items-center gap-1 text-xs text-muted-foreground">
        <CircleAlertIcon className="size-3.5 shrink-0" aria-hidden /> Nota estimada pela IA, como treino. A banca pode corrigir diferente.
      </p>
    </div>
  )
}

function FeedbackList({ title, items }: { title: string; items: string[] }) {
  return (
    <div>
      <p className="font-medium">{title}</p>
      <ul className="list-disc pl-5 text-muted-foreground">{items.map((s, i) => <li key={i}>{s}</li>)}</ul>
    </div>
  )
}

/** Área da discursiva com contagem de linhas (~70 caracteres por linha, como na folha de resposta). */
export function EssayEditor({ value, onChange, maxLines, disabled, id }: {
  value: string
  onChange: (text: string) => void
  maxLines: number | null
  disabled?: boolean
  id?: string
}) {
  const lines = estimateLines(value)
  const over = maxLines != null && lines > maxLines
  return (
    <div className="space-y-1">
      <Textarea id={id} value={value} onChange={(e) => onChange(e.target.value)} disabled={disabled} maxLength={8000}
        rows={12} placeholder="Escreva sua resposta como na folha da prova."
        className="min-h-64 resize-y font-serif leading-6" />
      <p className={cn('text-right text-xs tabular-nums', over ? 'text-destructive' : 'text-muted-foreground')}>
        ~{lines} linha{lines === 1 ? '' : 's'}{maxLines ? ` de ${maxLines}` : ''} · {value.trim().split(/\s+/).filter(Boolean).length} palavras
      </p>
    </div>
  )
}

/** Links da prova e do gabarito oficiais; com `locked` (simulado em andamento) o gabarito fica de fora. */
export function SourceLinks({ question, locked = false }: { question: QuestionView; locked?: boolean }) {
  const e = question.exam
  const answers = !locked && isSafe(e?.answersUrl ?? null)
  if (!e || (!isSafe(e.examUrl) && !answers)) return null
  return (
    <div className="flex flex-wrap gap-2">
      {isSafe(e.examUrl) && <Button variant="outline" size="sm" asChild><a href={e.examUrl} target="_blank" rel="noopener noreferrer"><ExternalLinkIcon /> Prova</a></Button>}
      {answers && <Button variant="outline" size="sm" asChild><a href={e.answersUrl!} target="_blank" rel="noopener noreferrer"><ExternalLinkIcon /> Gabarito</a></Button>}
    </div>
  )
}

/** Aviso de questão num simulado em andamento: gabarito e correção só depois de terminar. */
export function LockedNotice({ attemptId, compact = false }: { attemptId: string | null; compact?: boolean }) {
  return (
    <div className="flex flex-wrap items-center gap-x-3 gap-y-2 rounded-lg border bg-muted/50 px-3 py-2 text-sm text-muted-foreground">
      <p className="flex min-w-0 flex-1 basis-60 gap-2">
        <LockIcon className="mt-0.5 size-4 shrink-0" aria-hidden />
        {compact ? 'Está no seu simulado em andamento. O gabarito abre quando você terminar.'
          : 'Essa questão está num simulado em andamento. O gabarito e a correção abrem quando você terminar o simulado.'}
      </p>
      {attemptId && (
        <Button variant="outline" size="sm" asChild>
          <Link to={`/escola/concursos/simulados/${attemptId}`}><PlayIcon /> Ir para o simulado</Link>
        </Button>
      )}
    </div>
  )
}
