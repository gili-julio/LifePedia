import { Loader2Icon, PlusIcon, XIcon } from 'lucide-react'
import { useState } from 'react'
import { useNavigate } from 'react-router'
import { toast } from 'sonner'
import { DialogBody, DialogScrollContent } from '@/components/DialogLayout'
import { Button } from '@/components/ui/button'
import { Checkbox } from '@/components/ui/checkbox'
import { Dialog, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { Field, FieldDescription, FieldGroup, FieldLabel } from '@/components/ui/field'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { ApiError } from '@/lib/api'
import { useContestOptions, useCreateAttempt } from '../api'
import { DIFFICULTY_LABEL } from '../labels'
import type { Difficulty, Kind } from '../types'

type Block = { discipline: string; count: string }
const ANY = '__any__'
const MAX_BLOCKS = 10

/** Simulado montado pela pessoa: blocos por disciplina, discursivas, tempo, tipo e dificuldade. */
export function CustomAttemptDialog({ open, onOpenChange }: { open: boolean; onOpenChange: (open: boolean) => void }) {
  const options = useContestOptions()
  const create = useCreateAttempt()
  const navigate = useNavigate()
  const [name, setName] = useState('')
  const [blocks, setBlocks] = useState<Block[]>([{ discipline: '', count: '10' }])
  const [essays, setEssays] = useState('0')
  const [minutes, setMinutes] = useState('60')
  const [kind, setKind] = useState<Kind | typeof ANY>(ANY)
  const [difficulty, setDifficulty] = useState<Difficulty | typeof ANY>(ANY)
  const [onlyNew, setOnlyNew] = useState(true)
  const disciplines = options.data?.disciplines ?? []
  const valid = blocks.every((b) => b.discipline && Number(b.count) >= 1)

  function submit() {
    create.mutate({
      name: name.trim() || undefined,
      blocks: blocks.map((b) => ({ disciplines: [b.discipline], count: Number(b.count) })),
      essays: Number(essays) || 0,
      durationMinutes: Number(minutes),
      kind: kind === ANY ? null : kind,
      penalty: kind === 'TRUE_FALSE',
      difficulty: difficulty === ANY ? null : difficulty,
      onlyNew,
    }, {
      onSuccess: (a) => {
        onOpenChange(false)
        navigate(`/escola/concursos/simulados/${a.id}`)
      },
      onError: (e) => toast.error(e instanceof ApiError ? e.message : 'Não foi possível montar o simulado.'),
    })
  }

  const setBlock = (i: number, patch: Partial<Block>) => setBlocks((bs) => bs.map((b, j) => (j === i ? { ...b, ...patch } : b)))

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogScrollContent className="sm:max-w-lg">
        <DialogHeader>
          <DialogTitle>Montar simulado</DialogTitle>
          <DialogDescription>Escolha as disciplinas e quantas questões de cada; o sorteio prefere as que você ainda não fez.</DialogDescription>
        </DialogHeader>
        <DialogBody>
          <FieldGroup>
            <Field>
              <FieldLabel htmlFor="attempt-name">Nome</FieldLabel>
              <Input id="attempt-name" value={name} onChange={(e) => setName(e.target.value)} maxLength={160} placeholder="Ex.: Banco de dados e segurança" />
            </Field>
            <div className="space-y-2">
              <Label>Blocos</Label>
              {blocks.map((b, i) => (
                <div key={i} className="flex items-center gap-2">
                  <Select value={b.discipline} onValueChange={(v) => setBlock(i, { discipline: v })}>
                    <SelectTrigger className="min-w-0 flex-1" aria-label={`Disciplina do bloco ${i + 1}`}><SelectValue placeholder="Disciplina" /></SelectTrigger>
                    <SelectContent>
                      {disciplines.map((d) => <SelectItem key={d.value} value={d.value}>{d.value} ({d.count})</SelectItem>)}
                    </SelectContent>
                  </Select>
                  <Input type="number" min={1} max={100} value={b.count} onChange={(e) => setBlock(i, { count: e.target.value })}
                    className="w-20" aria-label={`Questões do bloco ${i + 1}`} />
                  <Button variant="ghost" size="icon-sm" aria-label="Tirar bloco" disabled={blocks.length === 1}
                    onClick={() => setBlocks((bs) => bs.filter((_, j) => j !== i))}><XIcon /></Button>
                </div>
              ))}
              {blocks.length < MAX_BLOCKS && (
                <Button variant="outline" size="sm" onClick={() => setBlocks((bs) => [...bs, { discipline: '', count: '10' }])}>
                  <PlusIcon /> Bloco
                </Button>
              )}
            </div>
            <div className="grid grid-cols-2 gap-3">
              <Field>
                <FieldLabel htmlFor="attempt-essays">Discursivas</FieldLabel>
                <Input id="attempt-essays" type="number" min={0} max={5} value={essays} onChange={(e) => setEssays(e.target.value)} />
              </Field>
              <Field>
                <FieldLabel htmlFor="attempt-minutes">Tempo (min)</FieldLabel>
                <Input id="attempt-minutes" type="number" min={5} max={600} value={minutes} onChange={(e) => setMinutes(e.target.value)} />
              </Field>
              <Field>
                <FieldLabel>Tipo</FieldLabel>
                <Select value={kind} onValueChange={(v) => setKind(v as Kind | typeof ANY)}>
                  <SelectTrigger className="w-full"><SelectValue /></SelectTrigger>
                  <SelectContent>
                    <SelectItem value={ANY}>Os dois</SelectItem>
                    <SelectItem value="MULTIPLE_CHOICE">Múltipla escolha</SelectItem>
                    <SelectItem value="TRUE_FALSE">Certo ou errado</SelectItem>
                  </SelectContent>
                </Select>
              </Field>
              <Field>
                <FieldLabel>Dificuldade</FieldLabel>
                <Select value={difficulty} onValueChange={(v) => setDifficulty(v as Difficulty | typeof ANY)}>
                  <SelectTrigger className="w-full"><SelectValue /></SelectTrigger>
                  <SelectContent>
                    <SelectItem value={ANY}>Qualquer</SelectItem>
                    {(Object.keys(DIFFICULTY_LABEL) as Difficulty[]).map((d) => <SelectItem key={d} value={d}>{DIFFICULTY_LABEL[d]}</SelectItem>)}
                  </SelectContent>
                </Select>
              </Field>
            </div>
            {kind === 'TRUE_FALSE' && <FieldDescription>Certo ou errado no estilo CESPE: cada erro anula um acerto.</FieldDescription>}
            <Field orientation="horizontal">
              <Checkbox id="attempt-new" checked={onlyNew} onCheckedChange={(v) => setOnlyNew(v === true)} />
              <FieldLabel htmlFor="attempt-new" className="font-normal">Só questões que eu ainda não respondi</FieldLabel>
            </Field>
          </FieldGroup>
        </DialogBody>
        <DialogFooter>
          <Button variant="outline" onClick={() => onOpenChange(false)}>Cancelar</Button>
          <Button onClick={submit} disabled={!valid || create.isPending}>
            {create.isPending && <Loader2Icon className="animate-spin" />} Começar
          </Button>
        </DialogFooter>
      </DialogScrollContent>
    </Dialog>
  )
}
