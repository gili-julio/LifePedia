/**
 * Ano da retrospectiva em destaque no Início: de 1º de dezembro (o ano atual) a 31 de janeiro (o que acabou). Nulo fora
 * desse período ou quando a conta ainda não existia naquele ano.
 */
export function featuredYear(today: string, createdAt: string): number | null {
  const [year, month] = today.split('-').map(Number)
  const featured = month === 12 ? year : month === 1 ? year - 1 : null
  if (featured == null) return null
  return new Date(createdAt).getFullYear() <= featured ? featured : null
}

const DISMISSED_KEY = 'lifepedia.retroBanner.dismissed'

/** Ano cujo cartão do Início a pessoa fechou (lembrado no aparelho; o do ano seguinte volta a aparecer). */
export function dismissedBannerYear(): number | null {
  try {
    const value = Number(localStorage.getItem(DISMISSED_KEY))
    return Number.isInteger(value) && value > 0 ? value : null
  } catch {
    return null
  }
}

export function dismissBanner(year: number) {
  try {
    localStorage.setItem(DISMISSED_KEY, String(year))
  } catch {
    // sem armazenamento: some só até recarregar
  }
}
