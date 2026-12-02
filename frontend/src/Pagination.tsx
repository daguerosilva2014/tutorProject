import type { PageResult } from './api'

type Props = { result: PageResult<unknown>; itemLabel: string; onPageChange: (page: number) => void }

export default function Pagination({ result, itemLabel, onPageChange }: Props) {
  if (result.totalPages <= 1) return null
  return <nav className="panel-actions list-pagination" aria-label="Paginación">
    <button className="secondary-button" type="button" disabled={result.page === 0} onClick={() => onPageChange(result.page - 1)}>Anterior</button>
    <span>Página {result.page + 1} de {result.totalPages} · {result.totalItems} {itemLabel}</span>
    <button className="secondary-button" type="button" disabled={result.page + 1 >= result.totalPages} onClick={() => onPageChange(result.page + 1)}>Siguiente</button>
  </nav>
}
