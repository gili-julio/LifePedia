import { describe, expect, it } from 'vitest'
import { parseInstallment } from './installments'

describe('parseInstallment', () => {
  it('lê a parcela no fim do nome', () => {
    expect(parseInstallment('Loja (3/10)')).toEqual({ number: 3, total: 10 })
    expect(parseInstallment('Loja(1 / 2) ')).toEqual({ number: 1, total: 2 })
  })

  it('recusa parcela fora do total, total 1 ou sem nome', () => {
    expect(parseInstallment('Loja (11/10)')).toBeNull()
    expect(parseInstallment('Loja (0/10)')).toBeNull()
    expect(parseInstallment('Loja (1/1)')).toBeNull()
    expect(parseInstallment('(3/10)')).toBeNull()
    expect(parseInstallment('Loja 3/10')).toBeNull()
  })
})
