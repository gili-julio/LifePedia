/** Cor da paleta categórica do tema (`--cat-*` no `index.css`), na ordem fixa. */
export type Tone = 'blue' | 'orange' | 'pink' | 'teal' | 'yellow' | 'gray'

export const TONES: Tone[] = ['blue', 'orange', 'pink', 'teal', 'yellow', 'gray']

export const TONE_LABEL: Record<Tone, string> = {
  blue: 'Azul',
  orange: 'Laranja',
  pink: 'Rosa',
  teal: 'Turquesa',
  yellow: 'Amarelo',
  gray: 'Cinza',
}

type ToneClasses = {
  /** Ícone na cor (`cat-*-icon`: cor de marca no claro, >= 3:1; texto de chip no escuro). Para texto use `chip`. */
  icon: string
  /** Texto na cor (texto de chip, AA sobre o card e sobre o fundo tingido). */
  text: string
  /** Fundo tingido (caixas de destaque), sem cor de texto. */
  soft: string
  /** Chip: fundo com alfa + texto de chip. */
  chip: string
  /** Marca: barras, bolinhas e preenchimentos. */
  mark: string
  /** Ícone dentro de `SidebarMenuSubButton` (vence a cor padrão do subitem). */
  subIcon: string
}

/** Classes Tailwind de cada cor (literais, para o Tailwind gerar). Cor nunca aparece sozinha: sempre com nome ou ícone. */
export const TONE_CLASS: Record<Tone, ToneClasses> = {
  blue: {
    icon: 'text-cat-blue-icon',
    text: 'text-cat-blue-text',
    soft: 'bg-cat-blue/12 dark:bg-cat-blue/15',
    chip: 'bg-cat-blue/12 text-cat-blue-text dark:bg-cat-blue/15',
    mark: 'bg-cat-blue',
    subIcon: '[&>svg]:text-cat-blue-icon',
  },
  orange: {
    icon: 'text-cat-orange-icon',
    text: 'text-cat-orange-text',
    soft: 'bg-cat-orange/12 dark:bg-cat-orange/15',
    chip: 'bg-cat-orange/12 text-cat-orange-text dark:bg-cat-orange/15',
    mark: 'bg-cat-orange',
    subIcon: '[&>svg]:text-cat-orange-icon',
  },
  pink: {
    icon: 'text-cat-pink-icon',
    text: 'text-cat-pink-text',
    soft: 'bg-cat-pink/12 dark:bg-cat-pink/15',
    chip: 'bg-cat-pink/12 text-cat-pink-text dark:bg-cat-pink/15',
    mark: 'bg-cat-pink',
    subIcon: '[&>svg]:text-cat-pink-icon',
  },
  teal: {
    icon: 'text-cat-teal-icon',
    text: 'text-cat-teal-text',
    soft: 'bg-cat-teal/12 dark:bg-cat-teal/15',
    chip: 'bg-cat-teal/12 text-cat-teal-text dark:bg-cat-teal/15',
    mark: 'bg-cat-teal',
    subIcon: '[&>svg]:text-cat-teal-icon',
  },
  yellow: {
    icon: 'text-cat-yellow-icon',
    text: 'text-cat-yellow-text',
    soft: 'bg-cat-yellow/12 dark:bg-cat-yellow/15',
    chip: 'bg-cat-yellow/12 text-cat-yellow-text dark:bg-cat-yellow/15',
    mark: 'bg-cat-yellow',
    subIcon: '[&>svg]:text-cat-yellow-icon',
  },
  gray: {
    icon: 'text-cat-gray-icon',
    text: 'text-cat-gray-text',
    soft: 'bg-cat-gray/12 dark:bg-cat-gray/25',
    chip: 'bg-cat-gray/12 text-cat-gray-text dark:bg-cat-gray/25',
    mark: 'bg-cat-gray',
    subIcon: '[&>svg]:text-cat-gray-icon',
  },
}
