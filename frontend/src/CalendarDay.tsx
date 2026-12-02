import { useEffect, useState } from 'react'
import { ApiError, getClassesInRange, getParticipants, type AcademyClass, type Participation } from './api'
import { attendanceLabel, classStatusLabel } from './calendar'
import { describeApiError } from './ui'

type ClassWithParticipants = { academyClass: AcademyClass; participants: Participation[] }

type Props = {
  token: string
  date: string
  onOpenClass: (classId: string) => void
  onClose: () => void
  onLogout: () => void
}

export default function CalendarDay({ token, date, onOpenClass, onClose, onLogout }: Props) {
  const [classes, setClasses] = useState<ClassWithParticipants[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    const controller = new AbortController()
    getClassesInRange(token, date, date, controller.signal)
      .then(dayClasses => Promise.all(dayClasses.map(async academyClass =>
        ({ academyClass, participants: await getParticipants(token, academyClass.id) }))))
      .then(result => { if (!controller.signal.aborted) setClasses(result) })
      .catch(caught => {
        if (controller.signal.aborted) return
        if (caught instanceof ApiError && caught.status === 401) { onLogout(); return }
        setError(describeApiError(caught))
      })
      .finally(() => { if (!controller.signal.aborted) setLoading(false) })
    return () => controller.abort()
  }, [token, date, onLogout])

  const title = new Intl.DateTimeFormat('es-AR', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' })
    .format(new Date(`${date}T00:00`))

  return <section className="entity-panel calendar-day" aria-labelledby="calendar-day-title">
    <div className="panel-heading"><div><span className="eyebrow">Agenda del día</span><h2 id="calendar-day-title" className="calendar-day-title">{title}</h2></div>
      <button className="text-button" type="button" onClick={onClose}>Cerrar</button></div>
    {loading ? <p role="status">Cargando clases del día…</p> :
      error ? <p className="form-error" role="alert">{error}</p> :
      classes.length === 0 ? <p className="muted">No hay clases este día.</p> :
      <ol className="calendar-day-list">{classes.map(({ academyClass, participants }) => <li key={academyClass.id} className="calendar-day-class">
        <div className="calendar-day-class-heading">
          <div><strong>{academyClass.startTime.slice(0, 5)} a {academyClass.endTime.slice(0, 5)}</strong>
            <span className="muted"> · {academyClass.teacher.name}</span></div>
          <span className={`status-badge ${academyClass.status.toLowerCase()}`}>{classStatusLabel[academyClass.status]}</span>
        </div>
        {participants.length === 0 ? <p className="muted">Sin alumnos asignados.</p> :
          <ul className="calendar-day-students">{participants.map(participant => <li key={participant.id}>
            <span>{participant.student.name}</span>
            <span className={`attendance-tag ${participant.attendanceStatus.toLowerCase()}`}>{attendanceLabel[participant.attendanceStatus]}</span>
          </li>)}</ul>}
        <div className="panel-actions"><button className="secondary-button" type="button" onClick={() => onOpenClass(academyClass.id)}
          aria-label={`Ver detalle de la clase de las ${academyClass.startTime.slice(0, 5)} con ${academyClass.teacher.name}`}>Ver detalle</button></div>
      </li>)}</ol>}
  </section>
}
