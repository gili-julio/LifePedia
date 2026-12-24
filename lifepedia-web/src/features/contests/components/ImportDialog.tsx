import { FileJsonIcon, Loader2Icon } from 'lucide-react'
import { useState } from 'react'
import { toast } from 'sonner'
import { DialogBody, DialogScrollContent } from '@/components/DialogLayout'
import { Button } from '@/components/ui/button'
import { Dialog, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { ApiError } from '@/lib/api'
import { formatBytes } from '@/lib/format'
import { useImportQuestions } from '../api'
import type { ImportResult } from '../types'

const MAX_BYTES = 20 * 1024 * 1024

type Loaded = { name: string; size: number; data: unknown }

/** Importa arquivos JSON de provas e questões (formato do TechConcursos, com os extras da discursiva): prévia e depois grava. */
export function ImportDialog({ open, onOpenChange }: { open: boolean; onOpenChange: (open: boolean) => void }) {
  const importer = useImportQuestions()
  const [files, setFiles] = useState<Loaded[]>([])
  const [preview, setPreview] = useState<ImportResult | null>(null)
  const [error, setError] = useState<string | null>(null)

  function reset(next: boolean) {
    if (!next) {
      setFiles([])
      setPreview(null)
      setError(null)
    }
    onOpenChange(next)
  }

  async function pick(list: FileList | null) {
    setPreview(null)
    setError(null)
    const picked = [...(list ?? [])]
    if (picked.reduce((s, f) => s + f.size, 0) > MAX_BYTES) {
      setError(`Até ${formatBytes(MAX_BYTES)} por vez. Envie em partes.`)
      return
    }
    try {
      const loaded = await Promise.all(picked.map(async (f) => ({ name: f.name, size: f.size, data: JSON.parse(await f.text()) as unknown })))
      setFiles(loaded)
      run(loaded, true)
    } catch {
      setError('Algum arquivo não é um JSON válido.')
    }
  }

  function run(list: Loaded[], dryRun: boolean) {
    importer.mutate({ files: list.map((f) => f.data), dryRun }, {
      onSuccess: (r) => {
        if (dryRun) setPreview(r)
        else {
          toast.success(`${r.created} novas e ${r.updated} atualizadas.`)
          reset(false)
        }
      },
      onError: (e) => setError(e instanceof ApiError ? e.message : 'Não foi possível ler os arquivos.'),
    })
  }

  return (
    <Dialog open={open} onOpenChange={reset}>
      <DialogScrollContent className="sm:max-w-lg">
        <DialogHeader>
          <DialogTitle>Importar questões</DialogTitle>
          <DialogDescription>
            Arquivos .json com <code>prova</code> (ou <code>fonte</code>) e <code>questoes</code>. A mesma questão não entra duas vezes:
            a da prova pelo número, as outras pelo texto.
          </DialogDescription>
        </DialogHeader>
        <DialogBody>
          <label className="flex cursor-pointer flex-col items-center gap-2 rounded-md border border-dashed p-6 text-center text-sm hover:bg-muted/40">
            <FileJsonIcon className="size-6 text-muted-foreground" aria-hidden />
            <span>Escolher arquivos JSON</span>
            <input type="file" accept="application/json,.json" multiple className="sr-only" onChange={(e) => void pick(e.target.files)} />
          </label>
          {files.length > 0 && (
            <ul className="text-xs text-muted-foreground">
              {files.map((f) => <li key={f.name}>{f.name} · {formatBytes(f.size)}</li>)}
            </ul>
          )}
          {importer.isPending && <p className="flex items-center gap-2 text-sm"><Loader2Icon className="size-4 animate-spin" /> Lendo...</p>}
          {error && <p className="text-sm text-destructive">{error}</p>}
          {preview && (
            <div className="space-y-2 rounded-md border p-3 text-sm">
              <p><strong>{preview.created}</strong> novas · <strong>{preview.updated}</strong> atualizadas · {preview.skipped} ignoradas · {preview.exams} prova(s)</p>
              {preview.warnings.length > 0 && (
                <ul className="max-h-40 list-disc space-y-0.5 overflow-y-auto pl-5 text-xs text-muted-foreground">
                  {preview.warnings.map((w, i) => <li key={i}>{w}</li>)}
                </ul>
              )}
            </div>
          )}
        </DialogBody>
        <DialogFooter>
          <Button variant="outline" onClick={() => reset(false)}>Cancelar</Button>
          <Button onClick={() => run(files, false)} disabled={!preview || importer.isPending || preview.created + preview.updated === 0}>
            Importar
          </Button>
        </DialogFooter>
      </DialogScrollContent>
    </Dialog>
  )
}
