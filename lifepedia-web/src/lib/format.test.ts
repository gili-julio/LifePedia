import { describe, expect, it } from 'vitest'
import { addMonths, amountToInput, formatBytes, formatDate, isYearMonth, parseAmount } from './format'

describe('parseAmount', () => {
  it('aceita vírgula decimal, milhar com ponto e ponto decimal', () => {
    expect(parseAmount('1.234,56')).toBe(1234.56)
    expect(parseAmount('1.500')).toBe(1500)
    expect(parseAmount('1234.56')).toBe(1234.56)
    expect(parseAmount(' R$ 12,5 ')).toBe(12.5)
  })

  it('devolve NaN para vazio, letras ou mais de 2 casas', () => {
    expect(parseAmount('')).toBeNaN()
    expect(parseAmount('abc')).toBeNaN()
    expect(parseAmount('1,234')).toBeNaN()
    expect(parseAmount('-5')).toBeNaN()
  })
})

describe('meses e datas', () => {
  it('soma meses atravessando o ano', () => {
    expect(addMonths('2026-12', 1)).toBe('2027-01')
    expect(addMonths('2026-01', -1)).toBe('2025-12')
    expect(addMonths('2026-03', 13)).toBe('2027-04')
  })

  it('valida o formato da API', () => {
    expect(isYearMonth('2026-09')).toBe(true)
    expect(isYearMonth('2026-13')).toBe(false)
    expect(isYearMonth('2026-9')).toBe(false)
    expect(isYearMonth(null)).toBe(false)
  })

  it('formata dia sem fuso e valor para o campo', () => {
    expect(formatDate('2026-09-15')).toBe('15/09/2026')
    expect(amountToInput(1234.5)).toBe('1234,50')
  })

  it('formata bytes', () => {
    expect(formatBytes(512)).toBe('512 B')
    expect(formatBytes(1536)).toBe('1,5 KB')
    expect(formatBytes(5 * 1024 * 1024)).toBe('5 MB')
  })
})
