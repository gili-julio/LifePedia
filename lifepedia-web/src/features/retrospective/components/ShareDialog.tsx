import { DownloadIcon, Share2Icon } from 'lucide-react'
import { useEffect, useMemo, useState } from 'react'
import { toast } from 'sonner'
import { DialogBody, DialogScrollContent } from '@/components/DialogLayout'
import { Button } from '@/components/ui/button'
import { Dialog, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { Label } from '@/components/ui/label'
import { Skeleton } from '@/components/ui/skeleton'
import { Switch } from '@/components/ui/switch'
import { useHideValues } from '@/lib/hide-values'
import type { RetroBlock } from '../blocks'
import { hasPrivateTiles, renderShareImage, shareTiles } from '../share-image'
import type { Retrospective } from '../types'

const dayMonth = new Intl.DateTimeFormat('pt-BR', { day: 'numeric', month: 'long', timeZone: 'UTC' })

/** Data `yyyy-MM-dd` como "24 de dezembro" (sem fuso). */
function untilLabel(iso: string) {
  const [y, m, d] = iso.split('-').map(Number)
  return dayMonth.format(new Date(Date.UTC(y, m - 1, d)))
}

function download(blob: Blob, name: string) {
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = name
  document.body.appendChild(link)
  link.click()
  link.remove()
  setTimeout(() => URL.revokeObjectURL(url), 1000)
}

/**
 * Compartilhar a retrospectiva como imagem gerada no aparelho (sem link público). Valores em reais e nomes (categoria, curso)
 * só se a pessoa pedir. O miolo fica montado enquanto o diálogo anima ao fechar.
 */
export function ShareDialog({ retro, blocks, open, onOpenChange }: {
  retro: Retrospective
  blocks: RetroBlock[]
  open: boolean
  onOpenChange: (open: boolean) => void
}) {
  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogScrollContent className="sm:max-w-lg">
        <DialogHeader>
          <DialogTitle>Compartilhar seu {retro.year}</DialogTitle>
          <DialogDescription>A imagem é montada aqui no aparelho e não cria nenhum link público.</DialogDescription>
        </DialogHeader>
        <ShareBody retro={retro} blocks={blocks} onDone={() => onOpenChange(false)} />
      </DialogScrollContent>
    </Dialog>
  )
}

function ShareBody({ retro, blocks, onDone }: { retro: Retrospective; blocks: RetroBlock[]; onDone: () => void }) {
  const hidden = useHideValues()
  const [withPrivate, setWithPrivate] = useState(false)
  const [image, setImage] = useState<{ blob: Blob; url: string } | null>(null)
  const [failed, setFailed] = useState(false)
  const [busy, setBusy] = useState(false)
  const includePrivate = withPrivate && !hidden
  const hasPrivate = hasPrivateTiles(retro, blocks)
  const tiles = useMemo(() => shareTiles(retro, blocks, includePrivate), [retro, blocks, includePrivate])
  const fileName = `lifepedia-${retro.year}.png`
  const canShareFiles = useMemo(() => {
    if (typeof navigator.canShare !== 'function') return false
    return navigator.canShare({ files: [new File([new Blob()], fileName, { type: 'image/png' })] })
  }, [fileName])

  useEffect(() => {
    let alive = true
    let url: string | null = null
    renderShareImage(retro.year, tiles, retro.complete ? null : untilLabel(retro.to))
      .then((blob) => {
        if (!alive) return
        url = URL.createObjectURL(blob)
        setFailed(false)
        setImage({ blob, url })
      })
      .catch(() => alive && setFailed(true))
    return () => {
      alive = false
      if (url) URL.revokeObjectURL(url)
    }
  }, [retro.year, retro.complete, retro.to, tiles])

  async function share() {
    if (!image) return
    setBusy(true)
    try {
      await navigator.share({ files: [new File([image.blob], fileName, { type: 'image/png' })], title: `Meu ${retro.year} no LifePedia` })
      onDone()
    } catch (error) {
      if (!(error instanceof DOMException && error.name === 'AbortError')) {
        download(image.blob, fileName)
        toast.info('O navegador não compartilhou; a imagem foi baixada.')
      }
    } finally {
      setBusy(false)
    }
  }

  function save() {
    if (!image) return
    download(image.blob, fileName)
    toast.success('Imagem baixada.')
  }

  return (
    <>
      <DialogBody>
        <div className="relative mx-auto aspect-[4/5] w-full max-w-72 shrink-0 overflow-hidden rounded-xl border bg-muted">
          {image ? (
            <img src={image.url} alt={`Prévia da imagem: meu ${retro.year} no LifePedia`} className="absolute inset-0 size-full object-cover" />
          ) : failed ? (
            <p className="absolute inset-0 flex items-center justify-center p-4 text-center text-sm text-destructive">
              Não foi possível montar a imagem neste navegador.
            </p>
          ) : (
            <Skeleton className="absolute inset-0 rounded-none motion-reduce:animate-none" role="status" aria-label="Montando a imagem" />
          )}
        </div>
        {hasPrivate && (
          <div className="space-y-1.5 rounded-lg border p-3">
            <div className="flex items-center justify-between gap-3">
              <Label htmlFor="share-private" className="text-sm font-medium">Incluir valores e nomes</Label>
              <Switch id="share-private" checked={includePrivate} disabled={hidden} onCheckedChange={setWithPrivate}
                className="after:-inset-y-3.5" />
            </div>
            <p className="text-xs text-muted-foreground" aria-live="polite">
              {hidden
                ? 'Os valores estão ocultos. Mostre os valores no olhinho para poder incluir.'
                : includePrivate
                  ? 'Ligado, a imagem leva o saldo em reais e nomes como categoria e curso.'
                  : 'Desligado, a imagem mostra só contagens e porcentagens, sem valores nem nomes.'}
            </p>
          </div>
        )}
      </DialogBody>
      <DialogFooter>
        <Button variant={canShareFiles ? 'outline' : 'default'} onClick={save} disabled={!image}><DownloadIcon /> Baixar imagem</Button>
        {canShareFiles && (
          <Button onClick={share} disabled={!image || busy}><Share2Icon /> Compartilhar</Button>
        )}
      </DialogFooter>
    </>
  )
}
