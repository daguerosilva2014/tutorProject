import { useEffect, useState } from 'react'
import { ApiError, getStudentHistory, type PageResult, type StudentHistoryItem } from './api'

const labels: Record<StudentHistoryItem['type'], string> = {
  CLASS: 'Clase', ATTENDANCE: 'Asistencia', RECOVERY: 'Recuperación',
  PACKAGE_PAYMENT: 'Pago de paquete', PER_CLASS_PAYMENT: 'Pago por clase',
}

export default function StudentHistory({ token, studentId, reloadKey, onLogout }: { token: string; studentId: string; reloadKey: number; onLogout: () => void }) {
  const [type, setType] = useState('')
  const [page, setPage] = useState(0)
  const [result, setResult] = useState<PageResult<StudentHistoryItem> | null>(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  const [retry, setRetry] = useState(0)

  useEffect(() => {
    let active = true
    getStudentHistory(token, studentId, type, page).then(data => { if (active) setResult(data) })
      .catch(caught => {
        if (!active) return
        if (caught instanceof ApiError && caught.status === 401) { onLogout(); return }
        setError('No se pudo cargar el historial.')
      }).finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [token, studentId, type, page, retry, reloadKey, onLogout])

  return <section className="related-section" aria-labelledby="history-title">
    <div className="related-heading"><div><h3 id="history-title">Historial</h3><p className="muted">Clases, asistencias, recuperaciones y pagos.</p></div>
      <label className="field">Tipo
        <select value={type} onChange={event => { setLoading(true); setError(''); setType(event.target.value); setPage(0) }}>
          <option value="">Todos</option>{Object.entries(labels).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
        </select>
      </label></div>
    {loading ? <p role="status">Cargando historial…</p> : error ? <div role="alert"><p>{error}</p><button className="secondary-button" type="button" onClick={() => { setLoading(true); setError(''); setRetry(value => value + 1) }}>Reintentar</button></div> :
      result && (result.items.length === 0 ? <p className="muted">No hay movimientos para este filtro.</p> : <>
        <div className="table-scroll"><table><thead><tr><th>Fecha</th><th>Tipo</th><th>Detalle</th></tr></thead><tbody>
          {result.items.map((item, index) => <tr key={`${item.type}-${item.entityId}-${index}`}><td>{new Intl.DateTimeFormat('es-AR', { dateStyle: 'medium', timeStyle: 'short' }).format(new Date(item.occurredAt))}</td><td>{labels[item.type]}</td><td><strong>{item.title}</strong><br /><span className="muted">{item.detail}</span></td></tr>)}
        </tbody></table></div>
        <div className="panel-actions"><button className="secondary-button" type="button" disabled={page === 0} onClick={() => { setLoading(true); setPage(value => value - 1) }}>Anterior</button>
          <span>Página {page + 1} de {result.totalPages}</span><button className="secondary-button" type="button" disabled={page + 1 >= result.totalPages} onClick={() => { setLoading(true); setPage(value => value + 1) }}>Siguiente</button></div>
      </>)}
  </section>
}
