import { useEffect, useRef } from 'react'
import { useLocation, useNavigationType } from 'react-router'

const HASH_TRIES = 30

/**
 * Ao trocar de página vai para o topo (ou para o `#id` do link, esperando a tela montar; também ao abrir o app direto
 * num link com `#id`); voltar e avançar ficam com o navegador. Só o caminho conta: mudar `?aba=`/`?mes=` não mexe na rolagem.
 */
export function ScrollReset() {
  const { pathname, hash } = useLocation()
  const navigationType = useNavigationType()
  const landing = useRef(`${pathname}${hash}`)

  useEffect(() => {
    const landed = hash !== '' && landing.current === `${pathname}${hash}`
    if (navigationType === 'POP' && !landed) return
    if (!hash) {
      window.scrollTo({ top: 0 })
      return
    }
    let frame = 0
    let tries = 0
    const find = () => {
      const target = document.getElementById(decodeURIComponent(hash.slice(1)))
      if (target) target.scrollIntoView({ block: 'start' })
      else if (++tries < HASH_TRIES) frame = requestAnimationFrame(find)
    }
    find()
    return () => cancelAnimationFrame(frame)
  }, [pathname, hash, navigationType])

  return null
}
