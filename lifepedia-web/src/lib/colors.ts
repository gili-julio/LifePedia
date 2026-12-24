/** Paleta categórica do tema numa cor só (legível como marca no claro e no escuro), na ordem fixa: azul, laranja, rosa, turquesa, amarelo e cinza. */
export const CATEGORY_SWATCHES = ['#3b82f6', '#ea580c', '#ec4899', '#0d9488', '#ca8a04', '#71717a']

/** Nome de cada cor da paleta (leitor de tela e dica). */
export const SWATCH_NAME: Record<string, string> = {
  '#3b82f6': 'Azul',
  '#ea580c': 'Laranja',
  '#ec4899': 'Rosa',
  '#0d9488': 'Turquesa',
  '#ca8a04': 'Amarelo',
  '#71717a': 'Cinza',
}

/** Paleta sugerida no seletor de cor: só a categórica; qualquer outra cor (inclusive as antigas) entra por "Outra". */
export const COLOR_SWATCHES = CATEGORY_SWATCHES

/** Chip a partir de uma cor salva pelo usuário: fundo com alfa e texto puxado para a cor do texto do tema (contraste AA nos dois temas). */
export function colorChipStyle(color: string) {
  return {
    background: `color-mix(in srgb, ${color} 15%, transparent)`,
    color: `color-mix(in oklab, ${color} 35%, var(--foreground))`,
  }
}
