import type { EventInput } from '@fullcalendar/core'
import type { AcademyClass, Participation } from './api'

/**
 * Fecha local en formato YYYY-MM-DD. No usa toISOString(), que convierte a UTC:
 * en Argentina (UTC-3) una medianoche local se transformaría en el día anterior.
 */
export function toLocalDate(date: Date): string {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

/**
 * En `moreLinkClick`, FullCalendar entrega su marcador interno: la medianoche del día en UTC, sin convertir
 * a la zona local (a diferencia de `dateClick` y `eventClick`). Se lee con los métodos UTC para no
 * retroceder un día en zonas al oeste de Greenwich.
 */
export function moreLinkDate(marker: Date): string {
  const year = marker.getUTCFullYear()
  const month = String(marker.getUTCMonth() + 1).padStart(2, '0')
  const day = String(marker.getUTCDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

/**
 * FullCalendar informa el rango visible con fin exclusivo (la medianoche posterior al último día);
 * la API de clases espera `to` inclusivo, por eso se resta un día.
 */
export function visibleRange(start: Date, end: Date): { from: string; to: string } {
  const lastVisibleDay = new Date(end.getFullYear(), end.getMonth(), end.getDate() - 1)
  return { from: toLocalDate(start), to: toLocalDate(lastVisibleDay) }
}

export const classStatusLabel: Record<AcademyClass['status'], string> = {
  SCHEDULED: 'Programada',
  FINALIZED: 'Finalizada',
  CANCELLED: 'Cancelada',
}

export const attendanceLabel: Record<Participation['attendanceStatus'], string> = {
  PENDING: 'Pendiente',
  PRESENT: 'Presente',
  ABSENT: 'Ausente',
  JUSTIFIED_ABSENCE: 'Ausencia justificada',
}

/** La API usa fecha y hora local sin zona; el evento se crea igual, sin conversión a UTC. */
export function toCalendarEvent(academyClass: AcademyClass): EventInput {
  return {
    id: academyClass.id,
    title: academyClass.teacher.name,
    start: `${academyClass.date}T${academyClass.startTime}`,
    end: `${academyClass.date}T${academyClass.endTime}`,
    classNames: ['calendar-class', academyClass.status.toLowerCase()],
  }
}
