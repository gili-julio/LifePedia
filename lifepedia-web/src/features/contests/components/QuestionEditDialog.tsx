import { Loader2Icon, PlusIcon, XIcon } from 'lucide-react'
import { useState } from 'react'
import { toast } from 'sonner'
import { DialogBody, DialogScrollContent } from '@/components/DialogLayout'
import { Button } from '@/components/ui/button'
import { Checkbox } from '@/components/ui/checkbox'
import { Dialog, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { Field, FieldDescription, FieldGroup, FieldLabel } from '@/components/ui/field'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { Textarea } from '@/components/ui/textarea'
import { ApiError } from '@/lib/api'
import { useSaveQuestion } from '../api'
import { DIFFICULTY_LABEL, KIND_LABEL } from '../labels'
import type { AdminQuestion, Criterion, Difficulty, Kind, OptionItem } from '../types'

const LETTERS = ['A', 'B', 'C', 'D', 'E']

type Props = { open: boolean; onOpenChange: (open: boolean) => void; question?: AdminQuestion | null }

/** Cria ou edita uma questão da base (objetiva ou discursiva com padrão de resposta e critérios). */
export function QuestionEditDialog({ open, onOpenChange, question }: Props) {
  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogScrollContent className="sm:max-w-2xl">
        {open && <Form question={question ?? null} onClose={() => onOpenChange(false)} />}
      </DialogScrollContent>
    </Dialog>
  )
}

function Form({ question, onClose }: { question: AdminQuestion | null; onClose: () => void }) {
  const q = question?.question
  const save = useSaveQuestion()
  const [kind, setKind] = useState<Kind>(q?.kind ?? 'MULTIPLE_CHOICE')
  const [discipline, setDiscipline] = useState(q?.discipline ?? '')
  const [subjects, setSubjects] = useState(q?.subjects.join(', ') ?? '')
  const [supportText, setSupportText] = useState(q?.supportText ?? '')
  const [statement, setStatement] = useState(q?.statement ?? '')
  const [options, setOptions] = useState<OptionItem[]>(q?.options.length ? q.options : LETTERS.map((letter) => ({ letter, text: '' })))
  const [answer, setAnswer] = useState(question?.reveal.answer ?? '')
  const [explanation, setExplanation] = useState(question?.reveal.explanation ?? '')
  const [expected, setExpected] = useState(question?.reveal.expectedAnswer ?? '')
  const [criteria, setCriteria] = useState<{ name: string; points: string }[]>(
    question?.reveal.criteria.map((c) => ({ name: c.name, points: String(c.points) })) ?? [{ name: '', points: '5' }])
  const [maxLines, setMaxLines] = useState(String(q?.maxLines ?? 30))
  const [difficulty, setDifficulty] = useState<Difficulty>(question?.baseDifficulty ?? 'MEDIUM')
  const [cancelled, setCancelled] = useState(q?.cancelled ?? false)
  const [outdated, setOutdated] = useState(q?.outdated ?? false)
  const [sourceNote, setSourceNote] = useState(q?.sourceNote ?? '')
  const [errors, setErrors] = useState<Record<string, string>>({})
  const filled = options.filter((o) => o.text.trim())

  function submit() {
    const body = {
      id: q?.id,
      kind,
      discipline: discipline.trim(),
      subjects: subjects.split(',').map((s) => s.trim()).filter(Boolean),
      supportText: supportText.trim() || null,
      statement: statement.trim(),
      options: kind === 'MULTIPLE_CHOICE' ? filled.map((o) => ({ letter: o.letter, text: o.text.trim() })) : [],
      answer: kind === 'ESSAY' ? null : answer || null,
      explanation: explanation.trim() || null,
      expectedAnswer: kind === 'ESSAY' ? expected.trim() : null,
      criteria: kind === 'ESSAY' ? criteria.filter((c) => c.name.trim()).map((c): Criterion => ({ name: c.name.trim(), points: Number(c.points) })) : [],
      maxLines: kind === 'ESSAY' ? Number(maxLines) : null,
      difficulty,
      cancelled,
      outdated,
      sourceNote: sourceNote.trim() || (q ? '' : null),
    }
    save.mutate(body, {
      onSuccess: () => { toast.success('Questão salva.'); onClose() },
      onError: (e) => {
        if (e instanceof ApiError) setErrors(e.fieldErrors)
        toast.error(e instanceof ApiError ? e.message : 'Não foi possível salvar.')
      },
    })
  }

  const answerOptions = kind === 'TRUE_FALSE' ? [{ letter: 'C', text: 'Certo' }, { letter: 'E', text: 'Errado' }] : filled

  return (
    <>
      <DialogHeader>
        <DialogTitle>{q ? 'Editar questão' : 'Nova questão'}</DialogTitle>
        <DialogDescription>Use ⟦trecho⟧ para sublinhar, como nos destaques da prova.</DialogDescription>
      </DialogHeader>
      <DialogBody>
        <FieldGroup>
          <div className="grid gap-3 sm:grid-cols-3">
            <Field>
              <FieldLabel>Tipo</FieldLabel>
              <Select value={kind} onValueChange={(v) => { setKind(v as Kind); setAnswer('') }}>
                <SelectTrigger className="w-full"><SelectValue /></SelectTrigger>
                <SelectContent>{(Object.keys(KIND_LABEL) as Kind[]).map((k) => <SelectItem key={k} value={k}>{KIND_LABEL[k]}</SelectItem>)}</SelectContent>
              </Select>
            </Field>
            <Field>
              <FieldLabel>Dificuldade</FieldLabel>
              <Select value={difficulty} onValueChange={(v) => setDifficulty(v as Difficulty)}>
                <SelectTrigger className="w-full"><SelectValue /></SelectTrigger>
                <SelectContent>{(Object.keys(DIFFICULTY_LABEL) as Difficulty[]).map((d) => <SelectItem key={d} value={d}>{DIFFICULTY_LABEL[d]}</SelectItem>)}</SelectContent>
              </Select>
            </Field>
            <Field data-invalid={!!errors.discipline}>
              <FieldLabel htmlFor="q-discipline">Disciplina</FieldLabel>
              <Input id="q-discipline" value={discipline} onChange={(e) => setDiscipline(e.target.value)} maxLength={80} />
            </Field>
          </div>
          <Field>
            <FieldLabel htmlFor="q-subjects">Assuntos</FieldLabel>
            <Input id="q-subjects" value={subjects} onChange={(e) => setSubjects(e.target.value)} placeholder="Separados por vírgula" />
          </Field>
          <Field>
            <FieldLabel htmlFor="q-support">Texto de apoio</FieldLabel>
            <Textarea id="q-support" value={supportText} onChange={(e) => setSupportText(e.target.value)} rows={3} maxLength={20000} />
          </Field>
          <Field data-invalid={!!errors.statement}>
            <FieldLabel htmlFor="q-statement">Enunciado</FieldLabel>
            <Textarea id="q-statement" value={statement} onChange={(e) => setStatement(e.target.value)} rows={4} maxLength={20000} />
          </Field>
          {kind === 'MULTIPLE_CHOICE' && (
            <div className="space-y-2">
              <Label>Alternativas</Label>
              {options.map((o, i) => (
                <div key={o.letter} className="flex items-start gap-2">
                  <span className="mt-2 w-4 text-sm font-semibold">{o.letter}</span>
                  <Textarea value={o.text} rows={1} aria-label={`Alternativa ${o.letter}`} className="min-h-9"
                    onChange={(e) => setOptions((os) => os.map((x, j) => (j === i ? { ...x, text: e.target.value } : x)))} />
                </div>
              ))}
            </div>
          )}
          {kind !== 'ESSAY' && (
            <div className="grid gap-3 sm:grid-cols-2">
              <Field data-invalid={!!errors.answer}>
                <FieldLabel>Gabarito</FieldLabel>
                <Select value={answer} onValueChange={setAnswer} disabled={cancelled}>
                  <SelectTrigger className="w-full"><SelectValue placeholder="Escolha" /></SelectTrigger>
                  <SelectContent>{answerOptions.map((o) => <SelectItem key={o.letter} value={o.letter}>{o.letter} · {o.text.slice(0, 50)}</SelectItem>)}</SelectContent>
                </Select>
              </Field>
              <div className="flex flex-col justify-end gap-2">
                <Field orientation="horizontal">
                  <Checkbox id="q-cancelled" checked={cancelled} onCheckedChange={(v) => setCancelled(v === true)} />
                  <FieldLabel htmlFor="q-cancelled" className="font-normal">Anulada (conta como acerto)</FieldLabel>
                </Field>
              </div>
            </div>
          )}
          {kind === 'ESSAY' && (
            <>
              <Field data-invalid={!!errors.expectedAnswer}>
                <FieldLabel htmlFor="q-expected">Padrão de resposta</FieldLabel>
                <Textarea id="q-expected" value={expected} onChange={(e) => setExpected(e.target.value)} rows={6} maxLength={20000} />
                <FieldDescription>A IA corrige comparando com este texto e os critérios.</FieldDescription>
              </Field>
              <div className="space-y-2">
                <Label>Critérios e pontos</Label>
                {criteria.map((c, i) => (
                  <div key={i} className="flex items-center gap-2">
                    <Input value={c.name} aria-label={`Critério ${i + 1}`} placeholder="Ex.: Domínio do conteúdo" className="min-w-0 flex-1"
                      onChange={(e) => setCriteria((cs) => cs.map((x, j) => (j === i ? { ...x, name: e.target.value } : x)))} />
                    <Input type="number" min={0.25} step={0.25} value={c.points} aria-label={`Pontos do critério ${i + 1}`} className="w-24"
                      onChange={(e) => setCriteria((cs) => cs.map((x, j) => (j === i ? { ...x, points: e.target.value } : x)))} />
                    <Button variant="ghost" size="icon-sm" aria-label="Tirar critério" disabled={criteria.length === 1}
                      onClick={() => setCriteria((cs) => cs.filter((_, j) => j !== i))}><XIcon /></Button>
                  </div>
                ))}
                {criteria.length < 10 && (
                  <Button variant="outline" size="sm" onClick={() => setCriteria((cs) => [...cs, { name: '', points: '5' }])}><PlusIcon /> Critério</Button>
                )}
              </div>
              <Field>
                <FieldLabel htmlFor="q-lines">Máximo de linhas</FieldLabel>
                <Input id="q-lines" type="number" min={5} max={200} value={maxLines} onChange={(e) => setMaxLines(e.target.value)} className="w-28" />
              </Field>
            </>
          )}
          <Field>
            <FieldLabel htmlFor="q-explanation">{kind === 'ESSAY' ? 'Comentário' : 'Explicação'}</FieldLabel>
            <Textarea id="q-explanation" value={explanation} onChange={(e) => setExplanation(e.target.value)} rows={3} maxLength={20000} />
          </Field>
          {!q?.exam && (
            <Field>
              <FieldLabel htmlFor="q-source">Origem</FieldLabel>
              <Input id="q-source" value={sourceNote} onChange={(e) => setSourceNote(e.target.value)} maxLength={200}
                placeholder="Ex.: Questão inédita - LifePedia" />
            </Field>
          )}
          <Field orientation="horizontal">
            <Checkbox id="q-outdated" checked={outdated} onCheckedChange={(v) => setOutdated(v === true)} />
            <FieldLabel htmlFor="q-outdated" className="font-normal">Desatualizada (lei ou tecnologia mudou)</FieldLabel>
          </Field>
        </FieldGroup>
      </DialogBody>
      <DialogFooter>
        <Button variant="outline" onClick={onClose}>Cancelar</Button>
        <Button onClick={submit} disabled={save.isPending}>{save.isPending && <Loader2Icon className="animate-spin" />} Salvar</Button>
      </DialogFooter>
    </>
  )
}
