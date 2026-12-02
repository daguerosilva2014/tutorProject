import { useCallback, useRef, useState } from 'react'
import FullCalendar from '@fullcalendar/react'
import dayGridPlugin from '@fullcalendar/daygrid'
import interactionPlugin from '@fullcalendar/interaction'
import esLocale from '@fullcalendar/core/locales/es'
import type { EventSourceFuncArg } from '@fullcalendar/core'
import { ApiError, getClassesInRange, type Session } from './api'
import { moreLinkDate, toCalendarEvent, toLocalDate, visibleRange } from './calendar'
import CalendarDay from './CalendarDay'
import ClassPanel from './ClassPanel'

export default function CalendarPage({ session, onLogout }: { session: Session; onLogout: () => void }) {
  const calendarRef = useRef<FullCalendar>(null)
  const [selectedDate, setSelectedDate] = useState<string | null>(null)
  const [openClassId, setOpenClassId] = useState<string | null>(null)
  const [dayReloadKey, setDayReloadKey] = useState(0)
  const [error, setError] = useState('')

  const loadEvents = useCallback(async (info: EventSourceFuncArg) => {
    const { from, to } = visibleRange(info.start, info.end)
    try {
      setError('')
      const classes = await getClassesInRange(session.accessToken, from, to, new AbortController().signal)
      return classes.map(toCalendarEvent)
    } catch (caught) {
      if (caught instanceof ApiError && caught.status === 401) onLogout()
      else setError('No se pudieron cargar las clases del calendario. Cambiá de mes o recargá para reintentar.')
      return []
    }
  }, [session.accessToken, onLogout])

  function openDay(date: string) {
    setOpenClassId(null)
    setSelectedDate(date)
  }

  function refreshAfterSave() {
    calendarRef.current?.getApi().refetchEvents()
    setDayReloadKey(key => key + 1)
  }

  return <main className="content">
    <div className="page-heading"><div><span className="eyebrow">Agenda</span><h1>Calendario</h1>
      <p className="muted">Elegí un día para ver sus clases, horarios y alumnos.</p></div></div>
    {error && <p className="form-error page-notice" role="alert">{error}</p>}
    {openClassId && <ClassPanel key={openClassId} session={session} classId={openClassId}
      teachers={[]} teachersLoading={false} teachersError={false}
      onClose={() => setOpenClassId(null)} onLogout={onLogout} onSaved={refreshAfterSave} onRetryTeachers={() => {}} />}
    {selectedDate && !openClassId && <CalendarDay key={`${selectedDate}-${dayReloadKey}`} token={session.accessToken} date={selectedDate}
      onOpenClass={setOpenClassId} onClose={() => setSelectedDate(null)} onLogout={onLogout} />}
    <section className="list-card calendar-card" aria-label="Calendario mensual de clases">
      <FullCalendar
        ref={calendarRef}
        plugins={[dayGridPlugin, interactionPlugin]}
        initialView="dayGridMonth"
        locale={esLocale}
        firstDay={1}
        height="auto"
        headerToolbar={{ start: 'title', center: '', end: 'prev,today,next' }}
        dayMaxEvents={3}
        eventTimeFormat={{ hour: '2-digit', minute: '2-digit', hour12: false }}
        displayEventEnd={false}
        events={loadEvents}
        dateClick={info => openDay(info.dateStr)}
        eventClick={info => { if (info.event.start) openDay(toLocalDate(info.event.start)) }}
        // Devolver una vista evita el popover propio de FullCalendar; se usa la misma vista mensual.
        moreLinkClick={info => { openDay(moreLinkDate(info.date)); return 'dayGridMonth' }}
      />
    </section>
  </main>
}
