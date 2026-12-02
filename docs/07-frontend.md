# Frontend

## Alcance actual

La interfaz React permite iniciar y cerrar sesión, administrar alumnos y materias, programar y consultar clases y, para el rol administrador, crear y editar usuarios. En el detalle de un alumno se pueden crear paquetes, consultar saldos y registrar pagos. En el detalle de una clase se pueden asignar alumnos con modalidad `PACKAGE` o `PER_CLASS`, elegir materias, registrar asistencia o ausencia, consultar pagos individuales y asignar recuperaciones cuando la ausencia cumple los requisitos.

La interfaz consume los endpoints existentes del backend. Las reglas de permisos, cobro, cierre de clases, consumo de paquetes y recuperación siguen siendo responsabilidad del backend. El detalle de alumno muestra su historial operativo con filtro por tipo y paginación. El administrador dispone de una pantalla de auditoría con filtros por entidad, usuario y fechas, y puede consultar los valores anterior y nuevo.

## Calendario

La sección **Calendario** muestra una grilla mensual hecha con FullCalendar 6.1 (en español, la semana empieza el lunes), con botones para el mes anterior, el actual y el siguiente. Cada clase aparece en su día con la hora de inicio y el profesor, con un color según su estado; las canceladas se ven tachadas. Si un día tiene más de tres clases, la celda muestra "+N más".

Al hacer clic en un día, en una de sus clases o en "+N más", se abre la agenda de ese día: las clases ordenadas por horario, con profesor, estado y alumnos con su asistencia. "Ver detalle" abre el mismo panel de la sección Clases; al guardar cambios se recargan el calendario y la agenda del día. El profesor ve solo sus clases, porque la restricción la aplica el backend.

Las clases del rango visible se obtienen con `getClassesInRange`, que recorre todas las páginas de `GET /classes`. La sección se descarga recién al abrirla (`React.lazy`). La decisión está registrada en [ADR-007](adr/007-calendario-con-fullcalendar.md).

## Organización

El proyecto vive en `frontend/`. `src/api.ts` reúne los contratos y las llamadas HTTP; `src/App.tsx` contiene el ingreso y la navegación; las pantallas y paneles de cada recurso están en archivos separados. `PaymentForm.tsx` se usa tanto para pagos de paquetes como para pagos por clase. No se agregó un router: cambiar de sección desmonta la pantalla anterior y reinicia sus filtros.

En desarrollo, Vite dirige `/api` a `http://localhost:8080`. Para iniciar el sistema:

```bash
docker compose up -d postgres
./scripts/dev-backend.sh
```

En otra terminal:

```bash
cd frontend
npm ci
npm run dev
```

Abrir la URL de Vite, habitualmente `http://localhost:5173`. El backend usa la base separada `academia_pruebas`. El usuario administrador inicial y su contraseña local se encuentran en `.env`, ignorado por Git.

## Reglas visibles en la interfaz

- Solo el administrador ve **Usuarios** y **Auditoría**. La contraseña inicial se ingresa al crear la cuenta y no se puede consultar después. El frontend impide que el administrador cambie su propio rol o deshabilite su cuenta desde esa pantalla.
- El administrador debe elegir un profesor activo al programar una clase. Un profesor programa sus propias clases. Solo las clases `SCHEDULED` pueden editarse, cancelarse o recibir alumnos y marcas de asistencia.
- La modalidad `PACKAGE` requiere que el alumno tenga clases disponibles en algún paquete. `PER_CLASS` requiere un precio individual. Las materias son opcionales.
- Un aviso de ausencia se envía sin fecha ni hora aportadas por el navegador. El backend decide si llega con la anticipación suficiente para justificarla. La marca de asistencia ya registrada no se cambia.
- Los pagos por clase aparecen cuando la clase está `FINALIZED` y la participación es `PER_CLASS`. Una recuperación se ofrece solo para una participación con ausencia justificada, sin consumo y con clase original finalizada; el backend verifica también la clase destino.
- Los listados de alumnos, materias, clases y usuarios están paginados de a 20 elementos; cambiar un filtro vuelve a la primera página y la tarjeta de total muestra `totalItems`. Los filtros de usuarios por rol y estado se aplican en el backend.
- Los selectores (alumnos y materias al asignar participantes, profesores, clases destino de una recuperación) piden hasta 100 opciones, el máximo de la API. Si existen más, muestran un aviso para refinar la búsqueda en lugar de ocultarlas sin avisar.
- Los formularios muestran carga, errores y confirmación. El frontend limita el importe de un pago al saldo mostrado, y el backend vuelve a validarlo antes de guardar.

## Sesión y verificación

El JWT se guarda solo en memoria. Al recargar, salir o recibir `401`, hay que iniciar sesión de nuevo. No se guardan credenciales en `localStorage` ni se imprimen en consola.

Desde `frontend/`, ejecutar `npm test`, `npm run lint` y `npm run build`. Para una revisión manual completa: crear un alumno, agregarle un paquete, registrar un pago, programar una clase, asignar al alumno, elegir materias y registrar asistencia. Para comprobar pagos individuales y recuperaciones hay que esperar a que una clase se cierre; el frontend no fuerza su finalización.

Para servir el frontend compilado en otro entorno, el servidor web debe dirigir `/api` al backend. Esa configuración de despliegue queda para E9.
