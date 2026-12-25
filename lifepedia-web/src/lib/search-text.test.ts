import { describe, expect, it } from 'vitest'
import { matchRanges, matchesSearch, normalizeText, searchWords } from './search-text'

describe('busca no navegador', () => {
  it('ignora acento e maiúscula sem mudar o tamanho', () => {
    expect(normalizeText('Ação Única')).toBe('acao unica')
    expect(searchWords('  Café  café leite ')).toEqual(['cafe', 'leite'])
  })

  it('exige todas as palavras, em qualquer texto', () => {
    expect(matchesSearch('café leite', 'Compra de café', 'e leite')).toBe(true)
    expect(matchesSearch('café pão', 'Compra de café')).toBe(false)
    expect(matchesSearch('   ', 'qualquer')).toBe(true)
  })

  it('tolera um erro só em palavras de 5 letras ou mais', () => {
    expect(matchesSearch('mercdo', 'Ida ao mercado')).toBe(true)
    expect(matchesSearch('mercaod', 'Ida ao mercado')).toBe(true)
    expect(matchesSearch('pao', 'Compra de pau')).toBe(false)
  })

  it('junta os trechos que se sobrepõem', () => {
    expect(matchRanges('Café com café', 'cafe')).toEqual([[0, 4], [9, 13]])
    expect(matchRanges('abcdef', 'abc bcd')).toEqual([[0, 4]])
  })
})
