import { describe, expect, it } from 'vitest'
import { DEFAULT_ORDER, completeOrder, moduleHidden, readLayout, sameLayout } from './layout'

describe('layout do Início', () => {
  it('mantém os salvos na ordem, sem repetir nem desconhecidos, e completa com o padrão', () => {
    const order = completeOrder(['NOTES', 'TASKS', 'NOTES', 'NAO_EXISTE'])
    expect(order.slice(0, 2)).toEqual(['NOTES', 'TASKS'])
    expect(order).toHaveLength(DEFAULT_ORDER.length)
    expect(new Set(order).size).toBe(DEFAULT_ORDER.length)
    expect(completeOrder([])).toEqual(DEFAULT_ORDER)
  })

  it('sem layout salvo usa o padrão e escondidos seguem a ordem padrão', () => {
    expect(readLayout(undefined)).toEqual({ order: DEFAULT_ORDER, hidden: [] })
    expect(readLayout({ order: [], hidden: ['PRICES', 'TASKS'], custom: true }).hidden).toEqual(['TASKS', 'PRICES'])
  })

  it('compara escondidos como conjunto e ordem como lista', () => {
    expect(sameLayout({ order: DEFAULT_ORDER, hidden: ['TASKS', 'NOTES'] }, { order: DEFAULT_ORDER, hidden: ['NOTES', 'TASKS'] })).toBe(true)
    expect(sameLayout({ order: DEFAULT_ORDER, hidden: [] }, { order: [...DEFAULT_ORDER].reverse(), hidden: [] })).toBe(false)
  })

  it('cartão de módulo escondido no perfil some; sem módulo, nunca', () => {
    expect(moduleHidden('TASKS', new Set(['TASKS']))).toBe(true)
    expect(moduleHidden('DAY_DIGEST', new Set(['TASKS']))).toBe(false)
  })
})
