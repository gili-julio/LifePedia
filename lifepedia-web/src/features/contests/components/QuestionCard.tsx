import { EyeIcon, Loader2Icon, PenLineIcon, RotateCcwIcon } from 'lucide-react'
import { useState } from 'react'
import { toast } from 'sonner'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { ApiError } from '@/lib/api'
import { formatDate } from '@/lib/format'
import { useAnswer } from '../api'
import { answerLabel } from '../labels'
import type { AnswerResult, QuestionView } from '../types'
import { Choices, LockedNotice, QuestionMeta, QuestionText, RevealPanel } from './parts'

type Props = {
  question: QuestionView
  index?: number
  onEssay: (id: string) => void
}

/** Questão para resolver na hora: escolhe, responde e vê gabarito, explicação e quanto cada alternativa foi marcada. */
export function QuestionCard({ question, index, onEssay }: Props) {
  const answer = useAnswer()
  const [choice, setChoice] = useState<string | null>(null)
  const [result, setResult] = useState<AnswerResult | null>(null)
  const mine = question.mine
  const essay = question.kind === 'ESSAY'
  const lockedAttemptId = mine?.lockedAttemptId ?? null

  function submit() {
    if (!choice) return
    answer.mutate({ id: question.id, answer: choice }, {
      onSuccess: (r) => {
        setResult(r)
        if (r.reviewDue) toast.message(`Volta na revisão em ${formatDate(r.reviewDue)}.`)
      },
      onError: (e) => toast.error(e instanceof ApiError ? e.message : 'Não foi possível responder.'),
    })
  }

  return (
    <Card>
      <CardContent className="space-y-4">
        <QuestionMeta question={question}>
          {index != null && <span className="ml-auto text-xs text-muted-foreground tabular-nums">#{index}</span>}
        </QuestionMeta>
        {mine && (mine.answered > 0 || mine.essayDone) && !result && (
          <p className="flex flex-wrap items-center gap-2 text-xs text-muted-foreground">
            {mine.lastCorrect != null && (
              <Badge variant="secondary" className={mine.lastCorrect ? 'border-0 bg-income/15 text-income-text' : 'border-0 bg-expense/15 text-expense'}>
                {mine.lastCorrect ? 'Acertou' : 'Errou'} na última ({answerLabel(question.kind, mine.lastAnswer)})
              </Badge>
            )}
            {mine.essayDone && <Badge variant="secondary">Já corrigida pela IA</Badge>}
            {mine.inReview && <span>Na fila de revisão</span>}
            {mine.answered > 1 && <span>Respondida {mine.answered} vezes</span>}
          </p>
        )}
        <QuestionText question={question} />
        {lockedAttemptId && !result ? (
          <>
            {!essay && <Choices question={question} value={null} onChange={() => {}} disabled />}
            <LockedNotice attemptId={lockedAttemptId} compact />
          </>
        ) : essay ? (
          <div className="flex flex-wrap items-center gap-2">
            <Button onClick={() => onEssay(question.id)}><PenLineIcon /> Responder discursiva</Button>
            {question.maxLines && <span className="text-xs text-muted-foreground">Até {question.maxLines} linhas · {question.maxPoints ?? '-'} pontos</span>}
          </div>
        ) : (
          <>
            <Choices question={question} value={choice} onChange={(l) => !result && setChoice(l)}
              reveal={result?.reveal} disabled={!!result || answer.isPending} />
            {result ? (
              <>
                <RevealPanel question={question} reveal={result.reveal} correct={result.correct} />
                <Button variant="outline" size="sm" onClick={() => { setResult(null); setChoice(null) }}>
                  <RotateCcwIcon /> Resolver de novo
                </Button>
              </>
            ) : (
              <div className="flex flex-wrap gap-2">
                <Button onClick={submit} disabled={!choice || answer.isPending}>
                  {answer.isPending && <Loader2Icon className="animate-spin" />} Responder
                </Button>
                <Button variant="ghost" onClick={() => onEssay(question.id)}><EyeIcon /> Ver gabarito</Button>
              </div>
            )}
          </>
        )}
      </CardContent>
    </Card>
  )
}
