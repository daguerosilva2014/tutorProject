# ADR-006: Pruebas sobre PostgreSQL con Testcontainers

## Estado

Aceptada.

## Contexto

Hasta E8 la suite corría sobre H2 en modo PostgreSQL. Las migraciones V5 a V14 nunca se habían verificado en PostgreSQL real, y algunas consultas JPQL usan parámetros opcionales (`:status is null`, `coalesce(:fromDate, ...)`) que H2 tolera pero que PostgreSQL puede rechazar si no infiere su tipo. E9 exige una suite de integración con PostgreSQL y la revisión de las migraciones desde una base vacía (decisión técnica 7 del plan de desarrollo).

## Decisión

Toda la suite usa PostgreSQL 16 mediante Testcontainers y se elimina H2. El perfil `test` declara la URL JDBC `jdbc:tc:postgresql:16-alpine:///academia_test`: el driver de Testcontainers levanta un contenedor desechable al abrir la primera conexión y lo comparte entre los contextos de Spring de la misma ejecución. Se usa la misma imagen que `docker-compose.yml`.

`testcontainers.version` se fija en 1.21.4 porque la 1.21.3, gestionada por Spring Boot 3.5.7, usa una API de Docker que Docker Engine 29 rechaza.

## Alternativas consideradas

- **Mantener H2:** rápido y sin Docker, pero prueba un motor distinto al de producción y no detecta incompatibilidades de SQL ni de migraciones.
- **PostgreSQL de Docker Compose:** sin dependencias nuevas, pero exige levantar y limpiar la base antes de cada ejecución y complica la integración continua.
- **H2 para `mvn test` y un grupo `*IT` sobre PostgreSQL con Failsafe:** conserva pruebas rápidas, pero mantiene dos motores y la mayoría de los flujos seguirían probándose solo en H2.
- **`@ServiceConnection` con un bean `PostgreSQLContainer`:** es el mecanismo integrado de Spring Boot, pero obliga a importar una configuración en cada clase de prueba. La URL JDBC deja la configuración en un único archivo.

## Consecuencias

- `mvn test` requiere Docker en ejecución; la primera vez descarga la imagen `postgres:16-alpine`.
- El arranque agrega unos segundos por ejecución, no por prueba.
- Las pruebas comparten una base durante la ejecución, igual que con H2 en memoria: cada prueba debe crear sus propios datos y no depender de un estado vacío.
- `FlywayMigrationTest` verifica las migraciones desde cero y `NullFilterQueryTest` cubre las consultas con filtros nulos que la API no ejercita.
