# ADR-007: Calendario mensual con FullCalendar

## Estado

Aceptada.

## Contexto

Se pidió una sección **Calendario** con una grilla mensual grande: al elegir un día se abre la agenda de ese día con los horarios, el profesor y los alumnos de cada clase. El frontend solo dependía de React. La API ya permite filtrar clases por rango de fechas, aunque con un máximo de 100 por página.

## Alternativas consideradas

- **Grilla propia con CSS Grid:** sin dependencias y con estilo nativo de la aplicación, pero con el cálculo de semanas, bordes de mes y fechas a nuestro cargo, y sin vistas semanales ni arrastrar y soltar si se piden más adelante.
- **FullCalendar:** la librería de calendario más difundida. Trae vistas de mes, semana y día, interacción y localización ya probadas. Agrega peso al bundle y su propio CSS.
- **react-big-calendar:** vistas parecidas, pero necesita un adaptador de fechas (`date-fns`), es más difícil de estilizar y su mantenimiento es más lento.

## Decisión

Usar FullCalendar con `@fullcalendar/react`, `core`, `daygrid` e `interaction` en la versión **6.1.22**. La v7 (junio de 2026) todavía no tiene `daygrid` ni `interaction` publicados en 7.x y exige `temporal-polyfill`; la línea 6.1 tiene los cuatro paquetes alineados y declara compatibilidad con React 19.

- La vista del día es un componente propio (`CalendarDay.tsx`) que reutiliza los endpoints existentes: las clases del día y luego los participantes de cada una. "Ver detalle" abre el `ClassPanel` ya existente, sin duplicar la lógica de asistencia, pagos y recuperaciones.
- `getClassesInRange` recorre todas las páginas del rango visible para que el calendario no oculte clases cuando un mes supera las 100.
- Las fechas se manejan como fecha y hora local, igual que la API (`LocalDate`/`LocalTime`), sin conversión a UTC.
- La sección se carga con `React.lazy`.

## Consecuencias

- FullCalendar agrega 234 kB (70 kB gzip). Con la carga diferida, el bundle inicial se mantiene en 298 kB y el calendario se descarga al abrir la sección.
- La vista del día hace 1 + N pedidos (uno por clase). Es aceptable con pocas clases por día; si deja de serlo, convendrá un endpoint de backend que devuelva clases con participantes.
- Una vista semanal por horas o reprogramar arrastrando se pueden incorporar con plugins de la misma librería.
- Migrar a la v7 queda como trabajo futuro, cuando todos sus plugins estén publicados.
