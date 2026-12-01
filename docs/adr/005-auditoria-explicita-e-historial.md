# ADR-005: Auditoría explícita e historial operativo

## Estado

Aceptada.

## Contexto

E8 necesita conservar actor, fecha y valores anterior/nuevo de cambios relevantes. El esquema previo conserva entidades operativas, pero no valores anteriores de sus cambios. El cierre automático también modifica clases, participaciones y paquetes.

## Decisión

Cada servicio registra explícitamente sus cambios relevantes en `audit_entries`, dentro de la misma transacción. Una operación fallida revierte también la entrada. Se guardan únicamente campos de negocio seleccionados; contraseñas, contacto y notas libres quedan excluidos. Los cambios automáticos tienen actor `SYSTEM`. La API de auditoría es solo de lectura y exclusiva de `ADMIN`.

El historial del alumno se consulta desde participaciones, asistencias, recuperaciones y pagos existentes. Así incluye los datos anteriores a E8 y permanece disponible para alumnos inactivos. Se distingue del registro de cambios: refleja el estado operativo actual.

## Alternativa considerada

Listeners JPA o AOP podrían generar entradas automáticamente, pero ocultarían qué operación se registra y complicarían identificar actor y límites de transacción. Un historial basado únicamente en auditoría omitiría los datos anteriores a E8.

## Consecuencias

Cada nueva operación de escritura relevante deberá llamar al servicio de auditoría y tener una prueba. El historial actual reúne los movimientos en memoria antes de paginar; si el volumen crece, convendrá pasar la unión y paginación a SQL. No se pueden reconstruir valores anteriores a E8.
