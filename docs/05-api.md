# Contratos de la API REST

## 1. Convenciones generales

La API será REST y utilizará la siguiente base URL:

```text
/api/v1
```

El versionado se justifica porque los contratos podrían ser consumidos posteriormente por una aplicación móvil o un portal de alumnos.

Headers comunes:

```http
Authorization: Bearer <jwt>
Content-Type: application/json
Accept: application/json
```

Las fechas utilizarán ISO-8601, por ejemplo `2026-11-06` y `2026-11-06T18:30:00-03:00`. Los identificadores se expondrán como UUID. La API no expondrá directamente entidades JPA.

Los importes se expresan como números en pesos argentinos (ARS). La API no recibe ni devuelve un campo de divisa.

## 2. Recursos principales

| Recurso | Concepto de dominio |
|---|---|
| `/auth` | Autenticación y JWT |
| `/users` | Usuario administrador o profesor |
| `/students` | Alumno |
| `/subjects` | Materia |
| `/classes` | Clase concreta |
| `/class-participations` | Participación de un alumno en una clase |
| `/packages` | Paquete de clases |
| `/payments` | Pago asociado a un paquete |
| `/audit-entries` | Registro de auditoría |

## 3. Autenticación y autorización

Se utilizará Spring Security con JWT Bearer. Todas las operaciones requieren autenticación, excepto el login.

### Iniciar sesión

```http
POST /api/v1/auth/login
```

Request:

```json
{
  "username": "profesor1",
  "password": "password-seguro"
}
```

Response `200 OK`:

```json
{
  "accessToken": "jwt-firmado",
  "tokenType": "Bearer",
  "expiresIn": 3600,
  "user": {
    "id": "7b3a9f1e-6c1f-4a1b-9e23-1d7c7d9b1c10",
    "name": "Ana Pérez",
    "role": "TEACHER"
  }
}
```

Errores: `400 Bad Request` para campos faltantes y `401 Unauthorized` para credenciales inválidas.

### Usuario autenticado

```http
GET /api/v1/auth/me
```

El administrador puede gestionar todos los recursos. Los profesores pueden administrar sus propias clases, asignar alumnos activos, registrar asistencia y programar recuperaciones entre clases propias; pueden consultar o registrar pagos de paquetes de cualquier alumno. Los pagos por clase individual se limitan a sus propias clases. La administración de usuarios queda reservada al administrador.

## 4. Usuarios

Acceso recomendado: administrador.

```http
GET    /api/v1/users?role=TEACHER&status=ACTIVE
POST   /api/v1/users
GET    /api/v1/users/{userId}
PATCH  /api/v1/users/{userId}
```

Los filtros `role` y `status` son opcionales. `status` acepta `ACTIVE` o `INACTIVE`. La respuesta es una página (`PageResponse`, ver §14) de usuarios ordenada por nombre e identificador; acepta `page` y `size`.

Ejemplo de respuesta:

```json
[
  {
    "id": "7f211f5a-461a-4f3d-9c23-c2ccac2ad922",
    "name": "Ana Pérez",
    "username": "ana.perez",
    "role": "TEACHER",
    "enabled": true,
    "createdAt": "2026-11-08T14:00:00Z"
  }
]
```

Request de creación:

```json
{
  "name": "Ana Pérez",
  "username": "ana.perez",
  "password": "password-seguro",
  "role": "TEACHER"
}
```

## 5. Alumnos

```http
GET    /api/v1/students
POST   /api/v1/students
GET    /api/v1/students/{studentId}
PATCH  /api/v1/students/{studentId}
PATCH  /api/v1/students/{studentId}/status
```

Filtros implementados: `status` (`ACTIVE` o `INACTIVE`) y `search` (coincidencia parcial del nombre). La respuesta es una página (`PageResponse`, ver §14) ordenada por nombre e identificador; acepta `page` y `size`.

Request:

```json
{
  "name": "Juan Gómez",
  "contactNumber": "1122334455",
  "notes": "Alumno nuevo"
}
```

Response `201 Created`:

```json
{
  "id": "b7f63c7e-9e31-4cb9-88b9-8de9d2eb3a21",
  "name": "Juan Gómez",
  "contactNumber": "1122334455",
  "notes": "Alumno nuevo",
  "status": "ACTIVE",
  "createdAt": "2026-11-06T15:00:00-03:00"
}
```

Cambio de estado:

```json
{
  "status": "INACTIVE"
}
```

No se utilizará `DELETE` para alumnos con historial.

`PATCH /students/{studentId}` requiere `name`. Los campos `contactNumber` y `notes` son opcionales; omitirlos o enviarlos como `null` borra su valor anterior. `PATCH /status` conserva el identificador y los demás datos.

## 6. Materias

```http
GET    /api/v1/subjects?status=ACTIVE&search=mat
POST   /api/v1/subjects
GET    /api/v1/subjects/{subjectId}
PATCH  /api/v1/subjects/{subjectId}
PATCH  /api/v1/subjects/{subjectId}/status
```

Request:

```json
{
  "name": "Matemática",
  "description": "Apoyo escolar"
}
```

Response `201 Created`:

```json
{
  "id": "1d9e52c4-3f6a-4ed2-bab5-9d4e1e7b8e12",
  "name": "Matemática",
  "description": "Apoyo escolar",
  "status": "ACTIVE"
}
```

`GET /subjects` devuelve una página (`PageResponse`, ver §14) ordenada por nombre e identificador. `status` (`ACTIVE` o `INACTIVE`) y `search` (coincidencia parcial del nombre) son filtros opcionales; `page` y `size` controlan la paginación. `PATCH /subjects/{subjectId}` requiere `name`; omitir `description` o enviarla como `null` borra su valor anterior. El cambio de estado recibe `{"status":"INACTIVE"}` o `{"status":"ACTIVE"}`. Una materia es opcional en una participación y nunca obligatoria en una clase; la asignación a participaciones llegará en E4.

## 7. Clases

```http
GET    /api/v1/classes
POST   /api/v1/classes
GET    /api/v1/classes/{classId}
PATCH  /api/v1/classes/{classId}
POST   /api/v1/classes/{classId}/cancel
```

Filtros opcionales: `from` y `to` (fechas inclusivas, formato `YYYY-MM-DD`), `teacherId` y `status` (`SCHEDULED`, `FINALIZED` o `CANCELLED`). La respuesta es una página (`PageResponse`, ver §14) ordenada por fecha, hora de inicio e identificador; acepta `page` y `size`. La restricción del profesor se aplica antes de paginar, así que `totalItems` cuenta solo sus clases. Un profesor solo ve sus clases; el administrador puede ver todas o filtrar por profesor. Un profesor que solicite explícitamente otro `teacherId` recibe `403`.

Request de creación:

```json
{
  "date": "2026-11-10",
  "startTime": "18:00:00",
  "endTime": "20:00:00",
  "teacherId": "7b3a9f1e-6c1f-4a1b-9e23-1d7c7d9b1c10",
  "notes": "Clase de apoyo"
}
```

Response `201 Created`:

```json
{
  "id": "e15c73e7-4555-4f4a-a31c-efc9923f9eb5",
  "date": "2026-11-10",
  "startTime": "18:00:00",
  "endTime": "20:00:00",
  "teacher": {
    "id": "7b3a9f1e-6c1f-4a1b-9e23-1d7c7d9b1c10",
    "name": "Ana Pérez"
  },
  "status": "SCHEDULED",
  "notes": "Clase de apoyo"
}
```

Un administrador debe enviar `teacherId` de un usuario `TEACHER` activo. El profesor puede omitir `teacherId` (se usa su propio usuario) o enviar su identificador; no puede elegir a otro profesor. El horario usa hora local de la academia y debe cumplir `startTime < endTime` dentro de la misma fecha. No se permite un horario que cruce medianoche en E3.

`PATCH /classes/{classId}` requiere `date`, `startTime` y `endTime`; `notes` se puede omitir o enviar como `null` para borrarlo. El profesor de una clase no se cambia mediante ese endpoint. Solo las clases `SCHEDULED` pueden modificarse o cancelarse. `POST /classes/{classId}/cancel` devuelve la clase con estado `CANCELLED`; repetirlo devuelve `409`. Una clase de otro profesor devuelve `403` al consultar, editar o cancelar.

La respuesta de clase no incluye `participantsCount`; el listado de participantes está disponible en `GET /classes/{classId}/participants`. Las clases vencidas pasan automáticamente a `FINALIZED` mediante el proceso de cierre de E6.

### Cierre automático

No existirá un endpoint público para finalizar clases. Una tarea programada del backend buscará periódicamente clases `SCHEDULED` cuyo horario haya terminado y las pasará a `FINALIZED`.

Cada clase se cierra en una transacción que resuelve asistencia, consumo de paquete o deuda por clase individual, incluidas las clases usadas como recuperación. El proceso es idempotente y no produce consumos duplicados si se ejecuta nuevamente.

Cancelar una clase continúa siendo explícito:

```http
POST /api/v1/classes/{classId}/cancel
```

## 8. Participaciones y asistencia

### Listar participantes

```http
GET /api/v1/classes/{classId}/participants
```

### Asignar alumno

```http
POST /api/v1/classes/{classId}/participants
```

Request:

```json
{
  "studentId": "b7f63c7e-9e31-4cb9-88b9-8de9d2eb3a21",
  "billingMode": "PACKAGE",
  "subjectIds": [
    "1d9e52c4-3f6a-4ed2-bab5-9d4e1e7b8e12"
  ]
}
```

`subjectIds` puede omitirse o ser una lista vacía. `billingMode` es obligatorio: `PACKAGE` exige un paquete del alumno con clases disponibles y no acepta `unitPrice`; `PER_CLASS` exige `unitPrice` (ARS, no negativo, hasta dos decimales) y no crea un paquete.

Response `201 Created`:

```json
{
  "id": "2fd16d2a-a24b-41e6-8d5d-0bf123e1770f",
  "classId": "e15c73e7-4555-4f4a-a31c-efc9923f9eb5",
  "student": {
    "id": "b7f63c7e-9e31-4cb9-88b9-8de9d2eb3a21",
    "name": "Juan Gómez"
  },
  "billingMode": "PACKAGE",
  "unitPrice": null,
  "attendanceStatus": "PENDING",
  "absenceNotifiedAt": null,
  "consumptionStatus": "PENDING",
  "consumedPackageId": null,
  "paidAmount": 0.00,
  "outstandingAmount": 0.00,
  "recoveryTargetId": null,
  "subjects": [
    {
      "id": "1d9e52c4-3f6a-4ed2-bab5-9d4e1e7b8e12",
      "name": "Matemática"
    }
  ]
}
```

`GET /classes/{classId}/participants` devuelve un array ordenado por nombre del alumno. Los profesores solo pueden consultar y modificar participaciones de sus clases; el administrador puede hacerlo en todas. La consulta sigue disponible si la clase se cancela. La asignación requiere una clase `SCHEDULED` y un alumno `ACTIVE`.

Errores: `400` si se repite una materia en la solicitud, `403` si la clase pertenece a otro profesor, `404` si falta la clase, el alumno o una materia, `409` si el alumno ya está asignado o la clase no está programada, y `422` si el alumno está inactivo o se intenta agregar una materia inactiva.

### Modificar materias de una participación

```http
PATCH /api/v1/class-participations/{participationId}
```

Request:

```json
{
  "subjectIds": [
    "1d9e52c4-3f6a-4ed2-bab5-9d4e1e7b8e12",
    "3cbf1d67-4dcb-4f2a-86e5-75e5dfb0d290"
  ]
}
```

En este `PATCH`, `subjectIds` es obligatorio: reemplaza la lista completa. Una lista vacía quita todas las materias. Se puede conservar una materia ya asociada aunque luego se desactive, pero no agregar una materia inactiva por primera vez. La clase debe seguir `SCHEDULED`. Si no existe la participación se devuelve `404`.

La respuesta incluye `billingMode`, `unitPrice`, `attendanceStatus`, `absenceNotifiedAt`, `consumptionStatus`, `consumedPackageId`, `paidAmount`, `outstandingAmount` y `recoveryTargetId`. Este último es `null` hasta que se programa una recuperación. En `PER_CLASS`, el saldo comienza en cero y pasa al precio acordado cuando se cierra la clase, salvo ausencia justificada.

### Registrar asistencia o ausencia

```http
PUT /api/v1/class-participations/{participationId}/attendance
```

Presencia:

```json
{
  "status": "PRESENT"
}
```

Ausencia:

```json
{
  "status": "ABSENT"
}
```

Response de ausencia justificada:

```json
{
  "id": "2fd16d2a-a24b-41e6-8d5d-0bf123e1770f",
  "attendanceStatus": "JUSTIFIED_ABSENCE",
  "absenceNotifiedAt": "2026-11-09T15:00:00Z",
  "consumptionStatus": "PENDING"
}
```

El servidor registra `absenceNotifiedAt` al recibir `ABSENT`: no acepta una hora suministrada por el cliente. Si el aviso llega al menos 12 horas antes del inicio, el estado pasa a `JUSTIFIED_ABSENCE`; si llega después, pasa a `ABSENT`. La operación es idempotente para la misma marca (`PRESENT` o `ABSENT`); cambiarla devuelve `409 ATTENDANCE_CONFLICT`. Solo se registra asistencia mientras la clase siga `SCHEDULED`; un profesor solo accede a sus clases. Al cerrar, una asistencia pendiente se resuelve como `ABSENT` sin aviso. La ausencia justificada no consume paquete ni genera deuda por clase; puede vincularse a una recuperación posterior.

### Pagos por clase individual

```http
GET  /api/v1/class-participations/{participationId}/payments
POST /api/v1/class-participations/{participationId}/payments
```

Se usa el mismo request de pagos de paquete (`amount`, `paidAt`, `method`, `notes`). Solo aplica a `PER_CLASS` y se puede pagar cuando la clase está `FINALIZED` y existe saldo. Se admiten pagos parciales, positivos y hasta el saldo pendiente. La respuesta incluye `id`, `participationId`, `amount`, `paidAt`, `method`, `notes`, `registeredBy` y `outstandingAmount` actual. El listado se ordena por fecha e identificador. Un profesor solo opera sobre sus clases; el administrador puede operar sobre todas. Un exceso de pago devuelve `409 PAYMENT_EXCEEDS_BALANCE`.

### Asignar recuperación

```http
POST /api/v1/class-participations/{participationId}/recovery
```

Request:

```json
{
  "targetClassId": "a0127b3d-2fc3-4627-a2bf-66069d46b91f"
}
```

Response `201 Created`:

```json
{
  "originalParticipationId": "2fd16d2a-a24b-41e6-8d5d-0bf123e1770f",
  "targetParticipationId": "8f9d2ae0-a26f-4ff3-a375-d0bdb6bc5e4a",
  "status": "RECOVERED"
}
```

La participación original debe estar `JUSTIFIED_ABSENCE` y `NOT_CONSUMED`, y su clase debe estar `FINALIZED`. La clase destino debe estar `SCHEDULED`, comenzar después de la clase original y no haber empezado todavía. Se crea una participación nueva del mismo alumno, sin materias iniciales, con la misma modalidad de cobro y el mismo precio individual si corresponde. La clase recuperada consume una de las clases restantes del paquete o genera deuda individual **cuando se cierra**. La clase original no consume ni cobra.

En la respuesta, `RECOVERED` indica que el vínculo quedó registrado; no confirma asistencia ni consumo de la clase destino.

Repetir la misma solicitud devuelve el mismo destino mientras siga vigente, sin crear otro. Una ausencia no puede tener dos recuperaciones vigentes. Si se cancela la clase destino, se puede asignar una nueva. El profesor debe tener acceso tanto a la clase original como a la de destino; el administrador puede operar en ambas.

Errores relevantes: `409 INVALID_RECOVERY` si la ausencia o la clase destino no cumplen las condiciones, `409 DUPLICATE_PARTICIPATION` si el alumno ya está asignado a esa clase, `409 NO_PACKAGE_BALANCE` si la modalidad requiere paquete y no hay saldo, y `403` si falta permiso sobre alguna clase.

## 9. Paquetes

```http
GET  /api/v1/students/{studentId}/packages
POST /api/v1/students/{studentId}/packages
GET  /api/v1/packages/{packageId}
```

`GET /students/{studentId}/packages` acepta los filtros opcionales `usageStatus` (`PENDING`, `IN_USE`, `EXHAUSTED`) y `paymentStatus` (`PENDING`, `PARTIAL`, `PAID`). Devuelve un array ordenado por fecha de compra e identificador. No hay paginación en E5. `GET /packages/{packageId}` devuelve un paquete o `404`.

Request:

```json
{
  "totalClasses": 8,
  "price": 32000.00,
  "purchasedAt": "2026-11-06"
}
```

Response `201 Created`:

```json
{
  "id": "f2f9f58d-9b59-4ec9-80df-c22d37c1f8e4",
  "studentId": "b7f63c7e-9e31-4cb9-88b9-8de9d2eb3a21",
  "totalClasses": 8,
  "usedClasses": 0,
  "remainingClasses": 8,
  "price": 32000.00,
  "paidAmount": 0.00,
  "outstandingAmount": 32000.00,
  "usageStatus": "PENDING",
  "paymentStatus": "PENDING",
  "purchasedAt": "2026-11-06"
}
```

`totalClasses` debe ser positivo y `price` puede ser cero o positivo, con hasta dos decimales. Todos los importes del sistema son pesos argentinos (ARS): el cliente no envía ni puede modificar una divisa. `purchasedAt` es obligatorio. Un paquete gratuito comienza `PAID` y no admite pagos. `usedClasses` comienza en cero y aumenta al cerrar participaciones `PACKAGE` consumibles. Administrador y profesor autenticados pueden crear y consultar paquetes de cualquier alumno.

## 10. Pagos

```http
GET  /api/v1/packages/{packageId}/payments
POST /api/v1/packages/{packageId}/payments
```

Request:

```json
{
  "amount": 20000.00,
  "paidAt": "2026-11-06",
  "method": "CASH",
  "notes": "Pago inicial"
}
```

Response `201 Created`:

```json
{
  "id": "77d82d38-77b9-4ea9-9016-5b2c7c1e8d11",
  "packageId": "f2f9f58d-9b59-4ec9-80df-c22d37c1f8e4",
  "amount": 20000.00,
  "paidAt": "2026-11-06",
  "method": "CASH",
  "notes": "Pago inicial",
  "registeredBy": "7b3a9f1e-6c1f-4a1b-9e23-1d7c7d9b1c10",
  "paymentStatus": "PARTIAL",
  "outstandingAmount": 12000.00
}
```

`GET /packages/{packageId}/payments` devuelve un array ordenado por fecha e identificador. `amount` debe ser positivo y tener hasta dos decimales; se interpreta siempre en ARS. `paidAt` es obligatorio. `method` y `notes` son opcionales; `method` acepta `CASH` o `TRANSFER`. El usuario autenticado queda registrado en `registeredBy`. `paymentStatus` y `outstandingAmount` muestran el **estado actual del paquete** al consultar un pago; para conocer el importe de cada pago se usa `amount`. No hay edición ni borrado de pagos en E5. Administrador y profesor autenticados pueden registrar y consultar pagos de cualquier alumno.

Errores: `400` por importe inválido, `404` por paquete inexistente, `409` si el importe supera el saldo pendiente o si el paquete cambió por una operación concurrente. Una operación fallida no guarda el pago ni aumenta el total abonado.

## 11. Historial y auditoría

Historial operativo:

```http
GET /api/v1/students/{studentId}/history
```

Filtros: `from` y `to` como instantes ISO-8601 inclusivos; `type` (`CLASS`, `ATTENDANCE`, `RECOVERY`, `PACKAGE_PAYMENT` o `PER_CLASS_PAYMENT`); `page` desde 0; `size` entre 1 y 100; `sort` `asc` o `desc` (predeterminado). Disponible para administrador y profesor, incluso si el alumno está inactivo. El profesor ve solo clases y pagos individuales de sus propias clases; los pagos de paquetes siguen los permisos existentes. Responde `{ "items": [{ "type", "occurredAt", "entityId", "title", "detail" }], "page", "size", "totalItems", "totalPages" }`. Los pagos se sitúan al inicio de `paidAt`, pues el sistema solo guarda la fecha del pago. El historial reconstruye el estado operativo actual a partir de las tablas existentes; no representa cada cambio pasado de esos datos.

Auditoría administrativa, recomendada para administrador:

```http
GET /api/v1/audit-entries
```

Solo `ADMIN`. Filtros: `entityType`, `entityId`, `userId`, `from`, `to`, `page`, `size`; fechas como instantes ISO-8601 inclusivos, página desde 0 y tamaño entre 1 y 100. Orden fijo por `occurredAt` e `id` descendentes. Responde `{ "items": [{ "id", "occurredAt", "actorUserId", "actorName", "studentId", "entityType", "entityId", "operation", "before", "after" }], "page", "size", "totalItems", "totalPages" }`. `before` es `null` en altas. Las operaciones automáticas usan `actorName: "SYSTEM"` y `actorUserId: null`. No hay endpoints de edición o borrado de auditoría. Solo se registran campos de negocio seleccionados: las contraseñas, los contactos y las notas libres se excluyen. Si cambia uno de esos campos de texto, `after.redactedFieldsChanged` indica cuál sin guardar su contenido. Las entradas comienzan con la migración E8; los cambios anteriores no pueden reconstruirse.

## 12. Formato de errores

Todas las respuestas de error utilizarán el mismo formato:

```json
{
  "timestamp": "2026-11-06T16:30:00-03:00",
  "status": 409,
  "code": "NO_PACKAGE_BALANCE",
  "message": "El alumno no tiene clases disponibles en un paquete."
}
```

Error de validación:

```json
{
  "timestamp": "2026-11-06T16:30:00-03:00",
  "status": 400,
  "code": "VALIDATION_ERROR",
  "message": "name: must not be blank"
}
```

| Situación | Código HTTP |
|---|---:|
| Datos inválidos | 400 |
| JWT ausente o inválido | 401 |
| Rol insuficiente | 403 |
| Recurso inexistente | 404 |
| Regla de negocio incumplida | 409 o 422 |
| Error inesperado | 500 |

## 13. Validaciones

- Alumno: nombre obligatorio; número de contacto opcional.
- Materia: nombre obligatorio.
- Clase: profesor, fecha, inicio y finalización obligatorios.
- Clase: la finalización debe ser posterior al inicio.
- Participación: alumno obligatorio y único por clase.
- Participación: materias opcionales; deben existir y estar activas.
- Paquete: cantidad mayor que cero; precio no negativo, siempre en ARS.
- Pago: importe mayor que cero y no superior al saldo pendiente.
- Recuperación: ausencia justificada, clase destino futura y alumno no duplicado.

## 14. Paginación, filtrado y ordenamiento

`GET /users`, `/students`, `/subjects`, `/classes`, `/students/{id}/history` y `/audit-entries` están paginados con el mismo formato:

```text
?page=0&size=20
```

```json
{ "items": [ ... ], "page": 0, "size": 20, "totalItems": 42, "totalPages": 3 }
```

- `page` comienza en 0 y su valor predeterminado es 0; `size` acepta de 1 a 100 y su valor predeterminado es 20.
- En usuarios, alumnos, materias y clases, un valor fuera de rango responde `400` con código `INVALID_PAGE`. Historial y auditoría responden `400` sin ese código; unificarlos queda pendiente en E9.
- Una página posterior a la última devuelve `items` vacío con los totales correctos.
- El orden es fijo por recurso y siempre termina en `id`, para que dos elementos con el mismo nombre o fecha no se repitan ni se salteen entre páginas. No hay parámetro `sort`.
- Las colecciones anidadas y acotadas —paquetes de un alumno, pagos de un paquete, participantes de una clase y pagos por clase— siguen devolviendo un array completo.

Filtros principales:

- alumnos: estado y nombre;
- materias: estado y nombre;
- clases: rango de fechas, profesor y estado;
- paquetes: estado de uso y pago;
- auditoría: entidad, usuario y rango temporal.

## 15. Idempotencia y concurrencia

Son idempotentes las operaciones `PUT /class-participations/{id}/attendance`, `PATCH /students/{id}/status` y `PATCH /subjects/{id}/status`. Repetir el mismo estado no debe generar un consumo adicional.

Una recuperación repetida con la misma clase destino devuelve el vínculo existente. No se implementó soporte general para `Idempotency-Key`; se puede considerar en E9:

```http
Idempotency-Key: 7dcb0bbf-ccf5-44e1-a7c2-6de53cf06e3a
```

Las transacciones y restricciones de PostgreSQL deben verificar que el paquete tenga saldo, la participación no esté resuelta, la recuperación no haya sido utilizada, el pago no supere el saldo pendiente y el alumno no esté duplicado.

## 16. Trazabilidad de requisitos

| Requisito | Endpoints o proceso |
|---|---|
| RF-01 Gestionar alumnos | `GET/POST /students`, `GET/PATCH /students/{id}` |
| RF-02 Estados de alumnos | `PATCH /students/{id}/status` |
| RF-03 Reactivar alumnos | `PATCH /students/{id}/status` |
| RF-04 Gestionar usuarios | `GET/POST /users`, `PATCH /users/{id}` |
| RF-05 Gestionar materias | `GET/POST /subjects`, `PATCH /subjects/{id}` |
| RF-06 Crear clases | `GET/POST /classes`, `GET/PATCH /classes/{id}` |
| RF-07 Asignar alumnos | `GET/POST /classes/{id}/participants`, `PATCH /class-participations/{id}` |
| RF-08 Registrar asistencia | `PUT /class-participations/{id}/attendance` |
| RF-08.1 Cierre automático | tarea programada interna, sin endpoint público |
| RF-09 Gestionar recuperaciones | `PUT /class-participations/{id}/attendance` |
| RF-10 Usar recuperación | `POST /class-participations/{id}/recovery` |
| RF-11 Gestionar paquetes | `GET/POST /students/{id}/packages`, `GET /packages/{id}` |
| RF-12 Registrar pagos | `GET/POST /packages/{id}/payments` |
| RF-13 Consultar saldos | `GET /packages/{id}`, `GET /students/{id}/packages` |
| RF-14 Consultar historial | `GET /students/{id}/history` |
| RF-15 Auditar cambios | `GET /audit-entries` |
