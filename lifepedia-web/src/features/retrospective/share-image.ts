import type { Tone } from '@/lib/tones'
import type { RetroBlock } from './blocks'
import type { Retrospective } from './types'

/** Quadro da imagem: número grande + legenda, com a cor e o nome do módulo. */
export type ShareTile = { tone: Tone; title: string; value: string; label: string }

const WIDTH = 1080
const HEIGHT = 1350
const PAD = 72
const FONT = '"Manrope Variable", Manrope, system-ui, sans-serif'
const MAX_TILES = 5
/** Reais compactos cortando para baixo (em módulo), como as porcentagens: 9.970 vira "R$ 9,9 mil", nunca "R$ 10 mil". */
const compactDown = new Intl.NumberFormat('pt-BR', {
  style: 'currency', currency: 'BRL', notation: 'compact', maximumFractionDigits: 1, roundingMode: 'trunc',
})
const GAP = 24
/** Faixa dos quadros: abaixo do título até antes do rodapé. */
const AREA_TOP = 456
const AREA_BOTTOM = HEIGHT - 106
/** Quadro sozinho na última linha: largo, então mais baixo (título, número e uma linha de legenda). */
const ALONE_H = 180
/** Raio do lucide (ZapIcon), na caixa de 24 px. */
const ZAP = 'M4 14a1 1 0 0 1-.78-1.63l9.9-10.2a.5.5 0 0 1 .86.46l-1.92 6.02A1 1 0 0 0 13 10h7a1 1 0 0 1 .78 1.63l-9.9 10.2a.5.5 0 0 1-.86-.46l1.92-6.02A1 1 0 0 0 11 14z'

/** Se algum quadro da imagem muda com "Incluir valores e nomes" (saldo em reais, categoria, curso). */
export function hasPrivateTiles(retro: Retrospective, blocks: RetroBlock[]) {
  return blocks.slice(0, MAX_TILES).some((b) => b.anonymous || (b.key === 'finance' && retro.finance))
}

/**
 * Quadros da imagem: por padrão sem dinheiro e sem nomes (categoria, curso); com `withPrivate`, o do financeiro mostra o
 * saldo em reais e as legendas levam os nomes.
 */
export function shareTiles(retro: Retrospective, blocks: RetroBlock[], withPrivate: boolean): ShareTile[] {
  return blocks.slice(0, MAX_TILES).map((b) => {
    if (b.key === 'finance' && withPrivate && retro.finance) {
      const { balance } = retro.finance
      return { tone: b.tone, title: b.title, value: `${balance < 0 ? '−' : '+'}${compactDown.format(Math.abs(balance))}`, label: 'de saldo no ano' }
    }
    const shown = withPrivate || !b.anonymous ? b : b.anonymous
    return { tone: b.tone, title: b.title, value: shown.value, label: shown.label }
  })
}

/** Cores do tema atual (variáveis do `index.css`), para a imagem seguir o claro ou o escuro. */
function palette() {
  const css = getComputedStyle(document.documentElement)
  const v = (name: string) => css.getPropertyValue(name).trim()
  return {
    background: v('--background'),
    card: v('--card'),
    border: v('--border'),
    foreground: v('--foreground'),
    muted: v('--muted-foreground'),
    primary: v('--primary'),
    primaryForeground: v('--primary-foreground'),
    mark: (tone: Tone) => v(`--cat-${tone}`),
    text: (tone: Tone) => v(`--cat-${tone}-text`),
  }
}

/** Tamanho de fonte que cabe na largura (a partir de `size`, diminuindo). */
function fit(ctx: CanvasRenderingContext2D, text: string, width: number, size: number, weight: number) {
  let current = size
  ctx.font = `${weight} ${current}px ${FONT}`
  while (current > 20 && ctx.measureText(text).width > width) {
    current -= 4
    ctx.font = `${weight} ${current}px ${FONT}`
  }
  return current
}

/** Quebra em até `lines` linhas; o que sobra vira reticências. */
function wrap(ctx: CanvasRenderingContext2D, text: string, width: number, lines: number) {
  const words = text.split(/\s+/)
  const result: string[] = []
  let line = ''
  for (const word of words) {
    const next = line ? `${line} ${word}` : word
    if (ctx.measureText(next).width <= width || !line) {
      line = next
      continue
    }
    result.push(line)
    line = word
    if (result.length === lines) break
  }
  if (result.length < lines && line) result.push(line)
  if (result.length === lines && words.join(' ') !== result.join(' ')) {
    let last = result[lines - 1]
    while (last.length > 1 && ctx.measureText(`${last}…`).width > width) last = last.slice(0, -1)
    result[lines - 1] = `${last.trimEnd()}…`
  }
  return result
}

function tile(ctx: CanvasRenderingContext2D, colors: ReturnType<typeof palette>, t: ShareTile,
  x: number, y: number, w: number, h: number, big: boolean) {
  ctx.save()
  ctx.beginPath()
  ctx.roundRect(x, y, w, h, big ? 36 : 28)
  ctx.fillStyle = colors.card
  ctx.fill()
  ctx.globalAlpha = big ? 0.16 : 0.1
  ctx.fillStyle = colors.mark(t.tone)
  ctx.fill()
  ctx.globalAlpha = 1
  ctx.lineWidth = 2
  ctx.strokeStyle = colors.border
  ctx.stroke()
  ctx.restore()

  const inner = w - (big ? 96 : 64)
  const left = x + (big ? 48 : 32)
  let cursor = y + (big ? 64 : 48)
  ctx.fillStyle = colors.mark(t.tone)
  ctx.beginPath()
  ctx.arc(left + 9, cursor - 11, 9, 0, Math.PI * 2)
  ctx.fill()
  ctx.fillStyle = colors.text(t.tone)
  ctx.font = `700 ${big ? 34 : 28}px ${FONT}`
  ctx.textBaseline = 'alphabetic'
  ctx.fillText(t.title, left + 30, cursor)

  const valueSize = fit(ctx, t.value, inner, big ? 132 : 64, 800)
  cursor += valueSize + (big ? 14 : 8)
  ctx.fillStyle = colors.foreground
  ctx.fillText(t.value, left, cursor)

  const labelSize = big ? 36 : 24
  ctx.font = `500 ${labelSize}px ${FONT}`
  ctx.fillStyle = colors.muted
  for (const line of wrap(ctx, t.label, inner, h < ALONE_H + 20 ? 1 : 2)) {
    cursor += labelSize + (big ? 12 : 10)
    ctx.fillText(line, left, cursor)
  }
}

/** Cor do tema com alfa 0, para o brilho sumir no mesmo tom (o `transparent` puxa para o cinza). */
function transparent(color: string) {
  const hex = /^#([0-9a-f]{6})$/i.exec(color)?.[1]
  if (!hex) return 'rgba(124, 58, 237, 0)'
  const n = Number.parseInt(hex, 16)
  return `rgba(${(n >> 16) & 255}, ${(n >> 8) & 255}, ${n & 255}, 0)`
}

/**
 * Destaque em cima e os outros em 2 colunas; com menos quadros eles crescem e o conjunto fica centralizado na faixa.
 * Quadro sozinho na última linha ocupa as 2 colunas.
 */
function layout(ctx: CanvasRenderingContext2D, colors: ReturnType<typeof palette>, tiles: ShareTile[]) {
  const [first, ...others] = tiles
  if (!first) return
  const rest = others.slice(0, MAX_TILES - 1)
  const rows = Math.ceil(rest.length / 2)
  const bigH = rows === 0 ? 420 : 320
  const smallH = rows === 1 && rest.length === 2 ? 280 : 210
  const lastAlone = rest.length % 2 === 1
  const total = bigH + rows * (smallH + GAP) - (lastAlone ? smallH - ALONE_H : 0)
  const inner = WIDTH - PAD * 2
  const half = (inner - GAP) / 2
  let y = AREA_TOP + Math.max(0, (AREA_BOTTOM - AREA_TOP - total) / 2)
  tile(ctx, colors, first, PAD, y, inner, bigH, true)
  y += bigH + GAP
  rest.forEach((t, i) => {
    const alone = i === rest.length - 1 && i % 2 === 0
    const x = PAD + (i % 2) * (half + GAP)
    tile(ctx, colors, t, x, y + Math.floor(i / 2) * (smallH + GAP), alone ? inner : half, alone ? ALONE_H : smallH, false)
  })
}

/** Desenha a retrospectiva numa imagem PNG (1080 x 1350), só no navegador: nada sai do aparelho até a pessoa compartilhar. */
export async function renderShareImage(year: number, tiles: ShareTile[], until: string | null): Promise<Blob> {
  await Promise.all([
    document.fonts.load(`800 64px ${FONT}`),
    document.fonts.load(`500 32px ${FONT}`),
  ]).catch(() => undefined)
  const canvas = document.createElement('canvas')
  canvas.width = WIDTH
  canvas.height = HEIGHT
  const ctx = canvas.getContext('2d')
  if (!ctx) throw new Error('Seu navegador não conseguiu montar a imagem.')
  const colors = palette()

  ctx.fillStyle = colors.background
  ctx.fillRect(0, 0, WIDTH, HEIGHT)
  const glow = ctx.createRadialGradient(WIDTH - 120, 80, 0, WIDTH - 120, 80, 640)
  glow.addColorStop(0, colors.primary)
  glow.addColorStop(1, transparent(colors.primary))
  ctx.globalAlpha = 0.22
  ctx.fillStyle = glow
  ctx.fillRect(0, 0, WIDTH, HEIGHT)
  ctx.globalAlpha = 1

  ctx.beginPath()
  ctx.roundRect(PAD, PAD, 72, 72, 20)
  ctx.fillStyle = colors.primary
  ctx.fill()
  ctx.save()
  ctx.translate(PAD + 12, PAD + 12)
  ctx.scale(2, 2)
  ctx.fillStyle = colors.primaryForeground
  ctx.fill(new Path2D(ZAP))
  ctx.restore()
  ctx.fillStyle = colors.foreground
  ctx.font = `700 38px ${FONT}`
  ctx.fillText('LifePedia', PAD + 96, PAD + 50)

  ctx.font = `800 132px ${FONT}`
  ctx.fillText(`Meu ${year}`, PAD, 330)
  ctx.fillStyle = colors.muted
  const subtitle = until ? `no LifePedia, até ${until}` : 'no LifePedia'
  fit(ctx, subtitle, WIDTH - PAD * 2, 52, 600)
  ctx.fillText(subtitle, PAD, 404)

  layout(ctx, colors, tiles)

  ctx.fillStyle = colors.muted
  ctx.font = `500 26px ${FONT}`
  ctx.fillText('Feito no LifePedia', PAD, HEIGHT - 52)

  return new Promise((resolve, reject) => {
    canvas.toBlob((blob) => (blob ? resolve(blob) : reject(new Error('Não foi possível gerar a imagem.'))), 'image/png')
  })
}
