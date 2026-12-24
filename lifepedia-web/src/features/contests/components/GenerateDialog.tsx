import { Loader2Icon, SparklesIcon } from 'lucide-react'
import { useState } from 'react'
import { toast } from 'sonner'
import { DialogBody, DialogScrollContent } from '@/components/DialogLayout'
import { Button } from '@/components/ui/button'
import { Dialog, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { Field, FieldDescription, FieldGroup, FieldLabel } from '@/components/ui/field'
import { Input } from '@/components/ui/input'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { ApiError } from '@/lib/api'
import { useContestOptions, useGenerateQuestions } from '../api'
import { BOARDS, DIFFICULTY_LABEL, KIND_LABEL } from '../labels'
import type { Difficulty, Kind } from '../types'

/** Gera questões inéditas com a IA no estilo da banca; entram como rascunho para o admin revisar. */
export function GenerateDialog({ open, onOpenChange }: { open: boolean; onOpenChange: (open: boolean) => void }) {
  const options = useContestOptions()
  const generate = useGenerateQuestions()
  const [kind, setKind] = useState<Kind>('MULTIPLE_CHOICE')
  const [discipline, setDiscipline] = useState('')
  const [subject, setSubject] = useState('')
  const [difficulty, setDifficulty] = useState<Difficulty>('MEDIUM')
  const [board, setBoard] = useState('FGV')
  const [count, setCount] = useState('5')
  const max = kind === 'ESSAY' ? 3 : 10

  function submit() {
    generate.mutate({ kind, discipline: discipline.trim(), subject: subject.trim() || null, difficulty, board, count: Math.min(max, Number(count)) }, {
      onSuccess: (r) => {
        toast.success(`${r.created} questão(ões) em rascunho. Revise antes de publicar.`)
        onOpenChange(false)
      },
      onError: (e) => toast.error(e instanceof ApiError ? e.message : 'Não foi possível gerar.'),
    })
  }

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogScrollContent className="sm:max-w-lg">
        <DialogHeader>
          <DialogTitle>Gerar questões com a IA</DialogTitle>
          <DialogDescription>Questões inéditas no estilo da banca. Entram como rascunho e só aparecem para todos depois de publicadas.</DialogDescription>
        </DialogHeader>
        <DialogBody>
          <FieldGroup>
            <div className="grid grid-cols-2 gap-3">
              <Field>
                <FieldLabel>Tipo</FieldLabel>
                <Select value={kind} onValueChange={(v) => setKind(v as Kind)}>
                  <SelectTrigger className="w-full"><SelectValue /></SelectTrigger>
                  <SelectContent>{(Object.keys(KIND_LABEL) as Kind[]).map((k) => <SelectItem key={k} value={k}>{KIND_LABEL[k]}</SelectItem>)}</SelectContent>
                </Select>
              </Field>
              <Field>
                <FieldLabel>Banca (estilo)</FieldLabel>
                <Select value={board} onValueChange={setBoard}>
                  <SelectTrigger className="w-full"><SelectValue /></SelectTrigger>
                  <SelectContent>{BOARDS.map((b) => <SelectItem key={b} value={b}>{b}</SelectItem>)}</SelectContent>
                </Select>
              </Field>
            </div>
            <Field>
              <FieldLabel htmlFor="gen-discipline">Disciplina</FieldLabel>
              <Input id="gen-discipline" list="gen-disciplines" value={discipline} onChange={(e) => setDiscipline(e.target.value)} maxLength={80} />
              <datalist id="gen-disciplines">{options.data?.disciplines.map((d) => <option key={d.value} value={d.value} />)}</datalist>
            </Field>
            <Field>
              <FieldLabel htmlFor="gen-subject">Assunto</FieldLabel>
              <Input id="gen-subject" value={subject} onChange={(e) => setSubject(e.target.value)} maxLength={160} placeholder="Opcional. Ex.: Kafka, OAuth2, LGPD" />
            </Field>
            <div className="grid grid-cols-2 gap-3">
              <Field>
                <FieldLabel>Dificuldade</FieldLabel>
                <Select value={difficulty} onValueChange={(v) => setDifficulty(v as Difficulty)}>
                  <SelectTrigger className="w-full"><SelectValue /></SelectTrigger>
                  <SelectContent>{(Object.keys(DIFFICULTY_LABEL) as Difficulty[]).map((d) => <SelectItem key={d} value={d}>{DIFFICULTY_LABEL[d]}</SelectItem>)}</SelectContent>
                </Select>
              </Field>
              <Field>
                <FieldLabel htmlFor="gen-count">Quantas</FieldLabel>
                <Input id="gen-count" type="number" min={1} max={max} value={count} onChange={(e) => setCount(e.target.value)} />
              </Field>
            </div>
            <FieldDescription>Conta no limite diário da IA do servidor. Confira gabarito e explicação de cada uma antes de publicar.</FieldDescription>
          </FieldGroup>
        </DialogBody>
        <DialogFooter>
          <Button variant="outline" onClick={() => onOpenChange(false)}>Cancelar</Button>
          <Button onClick={submit} disabled={generate.isPending || !discipline.trim() || Number(count) < 1}>
            {generate.isPending ? <Loader2Icon className="animate-spin" /> : <SparklesIcon />} {generate.isPending ? 'Gerando...' : 'Gerar'}
          </Button>
        </DialogFooter>
      </DialogScrollContent>
    </Dialog>
  )
}
