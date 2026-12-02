import { describe, expect, it } from 'vitest'
import type { AcademyClass } from './api'
import { moreLinkDate, toCalendarEvent, toLocalDate, visibleRange } from './calendar'

const academyClass: AcademyClass = {
  id: 'clase-1', date: '2026-12-03', startTime: '17:00:00', endTime: '18:30:00',
  teacher: { id: 'profesor-1', name: 'Ana' }, status: 'SCHEDULED', notes: null,
}

describe('calendario', () => {
  it('formatea la fecha local sin convertir a UTC', () => {
    expect(toLocalDate(new Date(2026, 11, 1, 0, 0))).toBe('2026-12-01')
    expect(toLocalDate(new Date(2026, 11, 1, 23, 59))).toBe('2026-12-01')
  })

  it('lee el marcador UTC de "+N más" sin retroceder un día', () => {
    // Medianoche UTC del 15/12: en Argentina (UTC-3) son las 21:00 del 14/12.
    expect(moreLinkDate(new Date(Date.UTC(2026, 11, 15)))).toBe('2026-12-15')
    expect(moreLinkDate(new Date(Date.UTC(2027, 0, 1)))).toBe('2027-01-01')
  })

  it('convierte el fin exclusivo de FullCalendar en un "to" inclusivo', () => {
    // Diciembre 2026 empezando el lunes: la grilla va del 30/11 al 10/01 (fin exclusivo 11/01).
    expect(visibleRange(new Date(2026, 10, 30), new Date(2027, 0, 11))).toEqual({ from: '2026-11-30', to: '2027-01-10' })
  })

  it('resuelve el fin exclusivo en el borde de mes y en febrero bisiesto', () => {
    expect(visibleRange(new Date(2026, 2, 1), new Date(2026, 3, 1))).toEqual({ from: '2026-03-01', to: '2026-03-31' })
    expect(visibleRange(new Date(2028, 1, 1), new Date(2028, 2, 1))).toEqual({ from: '2028-02-01', to: '2028-02-29' })
  })

  it('crea el evento con fecha y hora locales y una clase CSS por estado', () => {
    expect(toCalendarEvent(academyClass)).toEqual({
      id: 'clase-1', title: 'Ana', start: '2026-12-03T17:00:00', end: '2026-12-03T18:30:00',
      classNames: ['calendar-class', 'scheduled'],
    })
    expect(toCalendarEvent({ ...academyClass, status: 'CANCELLED' }).classNames).toEqual(['calendar-class', 'cancelled'])
  })
})
