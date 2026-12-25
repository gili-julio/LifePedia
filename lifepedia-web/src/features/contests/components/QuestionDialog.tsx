import { EyeIcon, Loader2Icon, SparklesIcon } from 'lucide-react'
import { useState } from 'react'
import { toast } from 'sonner'
import { DialogBody, DialogScrollContent } from '@/components/DialogLayout'
import { Button } from '@/components/ui/button'
import { Dialog, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { Skeleton } from '@/components/ui/skeleton'
import { ApiError } from '@/lib/api'
import { formatInstantDate } from '@/lib/format'
import { useCorrectEssay, useQuestion } from '../api'
import { canCorrect, formatPoints, quotaText } from '../labels'
import { EssayEditor, EssayFeedbackView, LockedNotice, QuestionMeta, QuestionText, RevealPanel, SourceLinks } from './parts'

const MIN_CHARS = 30

type Props = { questionId: string | null; onOpenChange: (open: boolean) => void }

/** Questão inteira: discursiva com a correção da IA (e as correções anteriores) ou o gabarito da objetiva. */
export function QuestionDialog({ questionId, onOpenChange }: Props) {
  return (
    <Dialog open={!!questionId} onOpenChange={onOpenChange}>
      <DialogScrollContent className="sm:max-w-3xl">
        {questionId && <Content key={questionId} questionId={questionId} />}
      </DialogScrollContent>
    </Dialog>
  )
}

function Content({ questionId }: { questionId: string }) {
  const [reveal, setReveal] = useState(false)
  const detail = useQuestion(questionId, reveal)
  const correct = useCorrectEssay()
  const [text, setText] = useState('')
  const q = detail.data?.question
  const essay = q?.kind === 'ESSAY'
  const quota = detail.data?.quota ?? null
  const locked = detail.data?.revealLocked ?? false
  const lockedAttemptId = q?.mine?.lockedAttemptId ?? null

  function send() {
    correct.mutate({ id: questionId, text }, {
      onSuccess: (r) => toast.success(`Corrigida: ${formatPoints(r.essay.score)} de ${formatPoints(r.essay.maxPoints)}.`),
      onError: (e) => toast.error(e instanceof ApiError ? e.message : 'Não foi possível corrigir.'),
    })
  }

  const essays = detail.data?.essays ?? []
  const shownReveal = correct.data?.reveal ?? detail.data?.reveal ?? null

  return (
    <>
      <DialogHeader>
        <DialogTitle>{essay ? 'Questão discursiva' : 'Questão'}</DialogTitle>
        <DialogDescription>
          {locked ? 'Questão do seu simulado em andamento.'
            : essay ? 'Escreva a resposta e peça a correção da IA pelos critérios da questão.' : 'Gabarito e explicação.'}
        </DialogDescription>
      </DialogHeader>
      <DialogBody>
        {detail.isError ? <p className="text-sm text-destructive">Não foi possível carregar a questão.</p>
          : !q ? <Skeleton className="h-64" />
          : (
            <>
              <QuestionMeta question={q} />
              <QuestionText question={q} />
              <SourceLinks question={q} locked={locked} />
              {locked && <LockedNotice attemptId={lockedAttemptId} />}
              {essay && !locked && (
                <div className="space-y-2">
                  <EssayEditor id="essay" value={text} onChange={setText} maxLines={q.maxLines} disabled={correct.isPending} />
                  {quota && <p className="text-xs text-muted-foreground">{quotaText(quota)}</p>}
                </div>
              )}
              {correct.data && <EssayFeedbackView essay={correct.data.essay} />}
              {shownReveal && <RevealPanel question={q} reveal={shownReveal} />}
              {essays.filter((e) => e.id !== correct.data?.essay.id).length > 0 && (
                <section className="space-y-2">
                  <h3 className="text-sm font-medium">Suas correções anteriores</h3>
                  {essays.filter((e) => e.id !== correct.data?.essay.id).map((e) => (
                    <details key={e.id} className="rounded-md border p-3 text-sm">
                      <summary className="cursor-pointer">
                        {formatInstantDate(e.createdAt)} · {formatPoints(e.score)} de {formatPoints(e.maxPoints)}
                      </summary>
                      <div className="mt-3 space-y-3">
                        <p className="whitespace-pre-line font-serif text-muted-foreground">{e.text}</p>
                        <EssayFeedbackView essay={e} />
                        <Button variant="outline" size="sm" onClick={() => setText(e.text)}>Reescrever a partir desta</Button>
                      </div>
                    </details>
                  ))}
                </section>
              )}
            </>
          )}
      </DialogBody>
      <DialogFooter>
        {q && !shownReveal && !locked && (
          <Button variant="ghost" onClick={() => setReveal(true)}><EyeIcon /> {essay ? 'Ver padrão de resposta' : 'Ver gabarito'}</Button>
        )}
        {essay && quota && !locked && (
          <Button onClick={send} disabled={correct.isPending || text.trim().length < MIN_CHARS || !canCorrect(quota)}>
            {correct.isPending ? <Loader2Icon className="animate-spin" /> : <SparklesIcon />}
            {correct.isPending ? 'Corrigindo...' : 'Corrigir com a IA'}
          </Button>
        )}
      </DialogFooter>
    </>
  )
}
