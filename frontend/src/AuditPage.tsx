import { useEffect, useState, type FormEvent } from 'react'
import { ApiError, getAuditEntries, type AuditEntry, type AuditFilters, type PageResult } from './api'

const initial: AuditFilters = { entityType: '', entityId: '', userId: '', from: '', to: '', page: 0 }

export default function AuditPage({ token, onLogout }: { token: string; onLogout: () => void }) {
  const [form, setForm] = useState(initial)
  const [filters, setFilters] = useState(initial)
  const [result, setResult] = useState<PageResult<AuditEntry> | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [retry, setRetry] = useState(0)

  useEffect(() => {
    let active = true
    getAuditEntries(token, filters).then(data => { if (active) setResult(data) })
      .catch(caught => {
        if (!active) return
        if (caught instanceof ApiError && caught.status === 401) { onLogout(); return }
        setError(caught instanceof ApiError && caught.status === 400 ? 'Revisá los filtros ingresados.' : 'No se pudo cargar la auditoría.')
      }).finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [token, filters, retry, onLogout])

  function search(event: FormEvent) {
    event.preventDefault()
    setLoading(true)
    setError('')
    setFilters({ ...form, page: 0 })
  }

  return <main className="content"><div className="page-heading"><div><span className="eyebrow">Administración</span><h1>Auditoría</h1><p className="muted">Consultá quién modificó datos y cuándo.</p></div></div>
    <section className="list-card"><div className="list-toolbar"><h2>Movimientos</h2></div>
      <form className="filters audit-filters" onSubmit={search}>
        <label className="field">Entidad<select value={form.entityType} onChange={event => setForm({ ...form, entityType: event.target.value })}>
          <option value="">Todas</option>{['STUDENT', 'SUBJECT', 'USER', 'CLASS', 'PARTICIPATION', 'PACKAGE', 'PAYMENT', 'PER_CLASS_PAYMENT'].map(value => <option key={value}>{value}</option>)}
        </select></label>
        <label className="field">ID de entidad<input value={form.entityId} onChange={event => setForm({ ...form, entityId: event.target.value })} placeholder="UUID" /></label>
        <label className="field">ID de usuario<input value={form.userId} onChange={event => setForm({ ...form, userId: event.target.value })} placeholder="UUID" /></label>
        <label className="field">Desde<input type="date" value={form.from} onChange={event => setForm({ ...form, from: event.target.value })} /></label>
        <label className="field">Hasta<input type="date" value={form.to} onChange={event => setForm({ ...form, to: event.target.value })} /></label>
        <button className="secondary-button" type="submit">Filtrar</button>
      </form>
      {loading ? <div className="list-message" role="status">Cargando movimientos…</div> : error ? <div className="list-message" role="alert"><p>{error}</p><button className="secondary-button" type="button" onClick={() => { setLoading(true); setError(''); setRetry(value => value + 1) }}>Reintentar</button></div> :
        result && (result.items.length === 0 ? <div className="list-message">No hay movimientos para estos filtros.</div> : <>
          <div className="table-scroll"><table><thead><tr><th>Fecha</th><th>Actor</th><th>Entidad</th><th>Operación</th><th>Cambios</th></tr></thead><tbody>
            {result.items.map(entry => <tr key={entry.id}><td>{new Intl.DateTimeFormat('es-AR', { dateStyle: 'medium', timeStyle: 'short' }).format(new Date(entry.occurredAt))}</td>
              <td>{entry.actorName}</td><td><strong>{entry.entityType}</strong><br /><small className="muted">{entry.entityId}</small></td><td>{entry.operation}</td>
              <td><details><summary>Ver valores</summary><div className="audit-values"><div><strong>Anterior</strong><pre>{entry.before ? JSON.stringify(entry.before, null, 2) : '—'}</pre></div><div><strong>Nuevo</strong><pre>{entry.after ? JSON.stringify(entry.after, null, 2) : '—'}</pre></div></div></details></td></tr>)}
          </tbody></table></div>
          <div className="panel-actions audit-pagination"><button className="secondary-button" type="button" disabled={filters.page === 0} onClick={() => { setLoading(true); setFilters(value => ({ ...value, page: value.page - 1 })) }}>Anterior</button>
            <span>Página {filters.page + 1} de {result.totalPages} · {result.totalItems} movimientos</span>
            <button className="secondary-button" type="button" disabled={filters.page + 1 >= result.totalPages} onClick={() => { setLoading(true); setFilters(value => ({ ...value, page: value.page + 1 })) }}>Siguiente</button></div>
        </>)}
    </section>
  </main>
}
