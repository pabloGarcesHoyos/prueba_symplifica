# Symplifica Dashboard

Dashboard unificado de Empleados y Beneficios — prueba técnica.

> **Estado actual (Refinamiento completo):** CRUD completo de Empleados
> (incluye `PUT`/`DELETE`) y Beneficios, autocompletado real de ciudades
> contra Nominatim, autenticación JWT (Spring Security 6 + JJWT, BCrypt,
> expiración, stateless) protegiendo todo `/api/**` salvo `POST /api/auth/login`,
> perfil de usuario + cambio de contraseña, gestión de usuarios (crear/listar/
> eliminar, con `@PreAuthorize("hasRole('ADMIN')")` en cada endpoint), y
> validaciones más estrictas en nombre/email/username/password. CORS
> configurado con el origen real del frontend Vue. Docker Compose implementado
> y verificado (`docker compose up --build` levanta los 3 servicios y el login
> funciona) — ver `README.md` en la raíz. Fuera de alcance: el microservicio
> opcional en Ruby on Rails — ver "Próximos pasos".

## Stack

- Java 17
- Spring Boot 3.3.x (`spring-boot-starter-web`, `spring-boot-starter-data-jpa`,
  `spring-boot-starter-validation`, `spring-boot-starter-cache`,
  `spring-boot-starter-security`)
- JJWT (`jjwt-api`/`jjwt-impl`/`jjwt-jackson`) para firmar y validar JWT
- Maven
- PostgreSQL (runtime), H2 en memoria (tests)
- JAXB (`jakarta.xml.bind-api` + `jaxb-runtime`) para parsear XML
- JUnit 5 + Mockito + AssertJ + `spring-security-test` (vía `spring-boot-starter-test`)
- JaCoCo para cobertura de pruebas

## Cómo levantar el proyecto

> Esto es para correr el backend solo, fuera de Docker (útil para desarrollo
> iterativo con recarga rápida). Para levantar todo el stack con un solo
> comando, ver "Levantar con Docker" en el `README.md` de la raíz.

Requisitos: JDK 17+, Maven 3.9+, una instancia de PostgreSQL accesible (para
`mvn spring-boot:run`; los tests no la necesitan).

```bash
cp .env.example .env   # opcional, documenta las variables — Spring no lo lee directamente
export DB_HOST=localhost
export DB_PORT=5432
export DB_NAME=symplifica_dashboard
export DB_USERNAME=postgres
export DB_PASSWORD=postgres
export NOMINATIM_USER_AGENT="Symplifica-Dashboard/1.0 (tu-email@dominio.com)"

mvn spring-boot:run
```

Todas las variables tienen valores por defecto razonables en `application.yml`
(ver tabla abajo), así que el comando anterior también arranca sin exportar nada,
siempre que exista un PostgreSQL corriendo en `localhost:5432` con las
credenciales por defecto. Hibernate crea/actualiza el esquema automáticamente
(`ddl-auto: update`), no hay migraciones manuales que correr en este paso.

Al arrancar por primera vez (tabla `users` vacía), se crea automáticamente un
usuario admin de prueba — ver "Autenticación (JWT)" más abajo para las
credenciales y cómo obtener un token.

### Variables de entorno

| Variable                        | Default                                              | Descripción                                   |
|----------------------------------|-------------------------------------------------------|------------------------------------------------|
| `DB_HOST`                        | `localhost`                                            | Host de PostgreSQL                              |
| `DB_PORT`                        | `5432`                                                 | Puerto de PostgreSQL                            |
| `DB_NAME`                        | `symplifica_dashboard`                                 | Nombre de la base de datos                      |
| `DB_USERNAME`                    | `postgres`                                             | Usuario de la base de datos                     |
| `DB_PASSWORD`                    | `postgres`                                             | Password de la base de datos                    |
| `SERVER_PORT`                    | `8080`                                                 | Puerto HTTP de la aplicación                    |
| `FRONTEND_ORIGIN`                | `http://localhost:5173`                                | Origen exacto permitido por CORS (Vite dev server) |
| `NOMINATIM_BASE_URL`             | `https://nominatim.openstreetmap.org`                  | URL base de la API de Nominatim                 |
| `NOMINATIM_USER_AGENT`           | `Symplifica-Dashboard/1.0 (contacto@symplifica.com)`   | **Debe ser específico**; Nominatim bloquea headers genéricos o ausentes |
| `NOMINATIM_CONNECT_TIMEOUT_MS`   | `5000`                                                 | Timeout de conexión al llamar a Nominatim       |
| `NOMINATIM_READ_TIMEOUT_MS`      | `5000`                                                 | Timeout de lectura al llamar a Nominatim        |
| `NOMINATIM_COUNTRY_CODES`        | `co`                                                   | Filtro `countrycodes` de Nominatim; vacío = sin filtrar por país |
| `JWT_SECRET`                     | *(secreto dev de 384 bits, ver `.env.example`)*        | Clave de firma HS256. **Cambiar en cualquier entorno real** — ver "Autenticación (JWT)" |
| `JWT_EXPIRATION_MS`              | `3600000` (1 hora)                                     | Vigencia del token emitido en el login          |
| `ADMIN_SEED_USERNAME`            | `admin`                                                | Usuario admin creado en el primer arranque      |
| `ADMIN_SEED_PASSWORD`            | `ChangeMe123!Dev`                                      | Password del admin de seed. **Cambiar en cualquier entorno real** |

## Cómo correr los tests

```bash
mvn test
```

Los tests usan el perfil de test (`src/test/resources/application.yml`), que
apunta a una base H2 en memoria — no requieren PostgreSQL real. Las pruebas de
`NominatimClient` mockean la capa HTTP con `MockRestServiceServer`, y las de
`EmployeeServiceImpl`/`BenefitServiceImpl` mockean los repositorios y el
`GeolocationClient` con Mockito — ningún test de este proyecto requiere red ni
una base de datos real.

### Cobertura (JaCoCo)

`mvn test` genera el reporte automáticamente. Para verlo:

```bash
open target/site/jacoco/index.html
```

`mvn verify` además falla la build si la cobertura de línea cae por debajo del
mínimo configurado por paquete en `pom.xml`: 80% para `geolocation`, 75% para
`employee`, `benefit` y `auth`.

Estado tras el refinamiento completo: **124 tests, 0 fallos**, cobertura total
96.2%. Por paquete: `geolocation` 95.3%, `auth` 95.3%, `employee` 100%,
`benefit` 100%, `config` 100% — todos por encima de su mínimo configurado.

## Estructura de paquetes

```
com.symplifica.dashboard
├── DashboardApplication.java
├── auth/
│   ├── User.java                        (entidad JPA — password siempre hash BCrypt)
│   ├── Role.java                        (enum — hoy solo ADMIN)
│   ├── UserRepository.java
│   ├── UserSeeder.java                  (CommandLineRunner — crea el admin si la tabla está vacía)
│   ├── JwtProperties.java               (@ConfigurationProperties: secret, expiration-ms)
│   ├── JwtService.java                  (interfaz — puerto de firma/validación de tokens)
│   ├── JwtServiceImpl.java              (implementación JJWT, package-private)
│   ├── JwtAuthenticationFilter.java     (OncePerRequestFilter, nunca lanza — ver Decisiones)
│   ├── SecurityConfig.java              (SecurityFilterChain — Spring Security 6, no WebSecurityConfigurerAdapter)
│   ├── RestAuthenticationEntryPoint.java (401 del filtro de seguridad, mismo ErrorResponse)
│   ├── RestAccessDeniedHandler.java     (403 del filtro de seguridad, mismo ErrorResponse)
│   ├── AuthService.java                 (interfaz)
│   ├── AuthServiceImpl.java             (implementación, package-private)
│   ├── AuthController.java              (POST /api/auth/login, público)
│   ├── UserController.java              (GET /me, PUT /me/password, POST/GET/DELETE /usuarios)
│   ├── UserService.java / UserServiceImpl.java   (perfil, cambio de password sin restricción de rol; alta/listado/baja de usuarios con @PreAuthorize("hasRole('ADMIN')"))
│   ├── dto/
│   │   ├── LoginRequest.java / LoginResponse.java
│   │   ├── UserResponse.java
│   │   ├── CreateUserRequest.java        (record, username/password/role — role explícito, nunca asumido)
│   │   └── ChangePasswordRequest.java    (record, currentPassword/newPassword/confirmNewPassword)
│   └── exception/
│       ├── InvalidCredentialsException.java   (401 — mismo mensaje para user inexistente o password incorrecto)
│       ├── UsernameAlreadyExistsException.java (409)
│       ├── UserNotFoundException.java          (404)
│       ├── InvalidPasswordChangeException.java (400 — password actual incorrecta / confirmación no coincide / igual a la actual)
│       └── UserDeletionNotAllowedException.java (409 — auto-eliminación / último usuario restante)
├── employee/
│   ├── Employee.java                      (entidad JPA)
│   ├── EmployeeRepository.java             (extends JpaRepository)
│   ├── EmployeeService.java                 (interfaz)
│   ├── EmployeeServiceImpl.java              (implementación, package-private — create/update/delete, delete limpia beneficios primero)
│   ├── EmployeeController.java               (GET/POST/PUT/DELETE)
│   ├── dto/
│   │   ├── EmployeeRequest.java              (record, validado con Bean Validation)
│   │   └── EmployeeResponse.java             (record, nunca expone la entidad JPA)
│   └── exception/
│       └── EmployeeNotFoundException.java
├── benefit/
│   ├── Benefit.java
│   ├── BenefitRepository.java                 (+ findByEmployeeId, deleteByEmployeeId)
│   ├── BenefitService.java                    (interfaz)
│   ├── BenefitServiceImpl.java                 (implementación, package-private)
│   ├── BenefitController.java                  (incluye GET /api/empleados/{id}/beneficios)
│   ├── dto/
│   │   ├── BenefitRequest.java
│   │   ├── BenefitResponse.java
│   │   └── EmployeeBenefitsResponse.java       (empleado + beneficios + coordenadas)
│   └── exception/
│       ├── BenefitNotFoundException.java
│       └── BenefitEmployeeMismatchException.java   (409 — employeeId no coincide en PUT)
├── geolocation/
│   ├── GeolocationClient.java         (interfaz — puerto del módulo; findByCity + suggestCities)
│   ├── GeolocationCoordinates.java    (DTO de salida, agnóstico de proveedor)
│   ├── CitySuggestion.java            (DTO de salida del autocompletado: city, displayName, latitude, longitude)
│   ├── NominatimClient.java           (implementación concreta, package-private)
│   ├── NominatimProperties.java       (config externalizada, @ConfigurationProperties)
│   ├── NominatimXmlParser.java        (parseo JAXB, separado de la lógica HTTP)
│   ├── GeolocationController.java     (GET /api/geolocation/ciudades/sugerencias)
│   ├── dto/
│   │   ├── NominatimSearchResults.java (raíz <searchresults>)
│   │   └── NominatimPlace.java         (elemento <place>, incluye addressdetails)
│   └── exception/
│       └── GeolocationServiceException.java
├── validation/
│   └── ValidationPatterns.java        (regex compartidos entre entidades y DTOs: nombre de persona, nombre con dígitos, username, complejidad de password)
├── config/
│   ├── RestClientConfig.java          (bean de RestClient con timeouts y User-Agent)
│   ├── CacheConfig.java               (CacheManager en memoria — incluye "city-suggestions")
│   ├── CorsConfig.java                (bean CorsConfigurationSource — usado por Spring Security)
│   └── SecurityHeadersFilter.java     (X-Content-Type-Options, X-Frame-Options, Referrer-Policy)
└── exception/
    └── GlobalExceptionHandler.java    (@RestControllerAdvice, incluye handler genérico 500)
```

## Autenticación (JWT)

Todo `/api/**` requiere un JWT válido en el header `Authorization: Bearer {token}`,
**excepto** `POST /api/auth/login`. Un usuario admin se crea automáticamente en
el primer arranque (ver `ADMIN_SEED_USERNAME`/`ADMIN_SEED_PASSWORD` arriba;
por defecto `admin` / `ChangeMe123!Dev`).

### Obtener un token

```bash
curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"ChangeMe123!Dev"}'
# => {"token":"eyJhbGciOiJIUzUxMiJ9...","expiresAt":"2026-07-18T03:39:33.345552Z"}
```

### Usarlo en peticiones subsecuentes

```bash
TOKEN="eyJhbGciOiJIUzUxMiJ9..."   # el valor de "token" de la respuesta anterior

curl -s http://localhost:8080/api/empleados \
  -H "Authorization: Bearer $TOKEN"
```

Credenciales incorrectas (usuario inexistente **o** password incorrecto — a
propósito el mismo mensaje en ambos casos, ver "Decisiones de diseño") →
`401`:
```json
{ "status": 401, "message": "Credenciales inválidas", "timestamp": "..." }
```

Petición a un endpoint protegido sin token, con token inválido/manipulado, o
con token expirado → `401`:
```json
{ "status": 401, "message": "No autenticado. Inicia sesión para continuar.", "timestamp": "..." }
```

## Endpoints

Todas las respuestas de error siguen el formato:
```json
{ "status": 404, "message": "Employee not found with id: 99", "timestamp": "2026-07-17T20:00:00Z" }
```
y los errores de validación (`400`) incluyen además un mapa `errors` con el
detalle por campo:
```json
{ "status": 400, "message": "Validation failed", "errors": { "email": "must be a well-formed email address" }, "timestamp": "..." }
```

> Todos los endpoints de esta sección requieren `Authorization: Bearer {token}`
> (ver "Autenticación (JWT)" arriba) — se omite en cada ejemplo de request/response
> por brevedad, pero sin él la respuesta es `401`.

### `GET /api/empleados`
Lista todos los empleados.

Respuesta `200 OK`:
```json
[
  {
    "id": 1,
    "name": "Ana Gomez",
    "city": "Bogota",
    "position": "Backend Engineer",
    "email": "ana@symplifica.com",
    "createdAt": "2026-07-17T20:00:00Z"
  }
]
```

### `GET /api/empleados/{id}`
Detalle de un empleado. `404` si no existe.

Respuesta `200 OK`: mismo shape que un elemento de la lista anterior.

### `POST /api/empleados`
Crea un nuevo empleado.

Request:
```json
{
  "name": "Ana Gomez",
  "city": "Bogota",
  "position": "Backend Engineer",
  "email": "ana@symplifica.com"
}
```

Respuesta `201 Created` (con header `Location: /api/empleados/{id}`): el
empleado creado, mismo shape que en `GET /api/empleados/{id}`.

### `GET /api/empleados/{id}/beneficios`
Lista los beneficios del empleado enriquecidos con las coordenadas de su
ciudad (invoca `GeolocationClient`). `404` si el empleado no existe.

Respuesta `200 OK`:
```json
{
  "employee": {
    "id": 1,
    "name": "Ana Gomez",
    "city": "Bogota",
    "position": "Backend Engineer",
    "email": "ana@symplifica.com",
    "createdAt": "2026-07-17T20:00:00Z"
  },
  "benefits": [
    { "id": 1, "employeeId": 1, "benefitName": "Seguro de vida", "amount": 150000, "createdAt": "2026-07-17T20:05:00Z" }
  ],
  "coordinates": { "latitude": 4.6533740, "longitude": -74.0836100, "displayName": "Bogotá, Colombia" }
}
```

Si Nominatim no puede resolver la ciudad (o falla la red), `coordinates` viene
en `null` pero la respuesta sigue siendo `200 OK` con los beneficios completos
— ver "Decisiones de diseño" para el porqué.

### `POST /api/beneficios`
Crea un beneficio asociado a un empleado existente. `404` si el
`employeeId` no existe.

Request:
```json
{ "employeeId": 1, "benefitName": "Seguro de vida", "amount": 150000 }
```

Respuesta `201 Created` (con header `Location: /api/beneficios/{id}`):
```json
{ "id": 1, "employeeId": 1, "benefitName": "Seguro de vida", "amount": 150000, "createdAt": "2026-07-17T20:05:00Z" }
```

### `PUT /api/beneficios/{id}`
Actualiza `benefitName` y `amount` de un beneficio existente. `404` si no
existe. El `employeeId` del body **debe coincidir** con el dueño real del
beneficio — si no coincide, la petición se rechaza con `409 Conflict` en vez
de reasignar el beneficio o ignorar el campo en silencio (ver "Decisiones de
diseño").

Request: mismo shape que `POST /api/beneficios`.

Respuesta `200 OK`: el beneficio actualizado.

Respuesta `409 Conflict` (si `employeeId` no coincide con el dueño real):
```json
{ "status": 409, "message": "El beneficio 7 pertenece al empleado 1, no a 2. Reasignar beneficios entre empleados no está soportado.", "timestamp": "..." }
```

### `DELETE /api/beneficios/{id}`
Elimina un beneficio. `404` si no existe. Respuesta `204 No Content`.

### `PUT /api/empleados/{id}`
Actualiza un empleado existente (mismos campos que `POST`). `404` si no
existe, `400` si falla la validación. Respuesta `200 OK` con el empleado
actualizado.

### `DELETE /api/empleados/{id}`
Elimina un empleado **y todos sus beneficios asociados**. `404` si no existe.
Respuesta `204 No Content`. `benefits.employee_id` no tiene `ON DELETE CASCADE`
a nivel de base de datos, así que `EmployeeServiceImpl.delete` borra
explícitamente los beneficios del empleado (`BenefitRepository.deleteByEmployeeId`)
antes de borrar el empleado — sin esto, la operación fallaba con un `500`
(`ConstraintViolationException` por la FK) en cuanto el empleado tenía al
menos un beneficio, encontrado ejecutando el flujo completo end-to-end, no
solo con tests unitarios que mockean el repositorio.

### `GET /api/geolocation/ciudades/sugerencias?query={texto}`
Autocompletado de ciudades (Colombia) para el formulario de empleado, contra
Nominatim en tiempo real. Requiere `query` de al menos 3 caracteres; con menos,
o si Nominatim falla, responde `200 OK` con una lista vacía — **nunca un
error** (ver "Decisiones de diseño").

Respuesta `200 OK`:
```json
[
  { "city": "Medellín", "displayName": "Medellín, Antioquia, Colombia", "latitude": 6.2476376, "longitude": -75.5658153 }
]
```

> **Nota importante verificada contra la API real:** Nominatim hace
> coincidencia por **palabra completa**, no por prefijo. `query=Medel` no
> devuelve nada; `query=Medellin` (la palabra completa) sí. No hay una
> longitud mínima de `query` que resuelva esto — el frontend se lo explica al
> usuario en el estado vacío del autocompletado en vez de sugerir que la
> ciudad no existe.

### `GET /api/auth/me`
Perfil del usuario autenticado (a partir del JWT, no de un `id` en la URL).

Respuesta `200 OK`:
```json
{ "id": 1, "username": "admin", "role": "ADMIN", "createdAt": "2026-07-17T20:00:00Z" }
```

### `PUT /api/auth/me/password`
Cambia la contraseña del usuario autenticado.

Request:
```json
{ "currentPassword": "ChangeMe123!Dev", "newPassword": "NuevaPass1", "confirmNewPassword": "NuevaPass1" }
```

Respuesta `204 No Content`. Reglas (todas `400`, en este orden):
1. `currentPassword` no coincide con la contraseña actual.
2. `newPassword` no cumple la complejidad mínima: **8+ caracteres, al menos
   una letra y al menos un dígito**.
3. `confirmNewPassword` no coincide con `newPassword`.
4. `newPassword` es igual a `currentPassword`.

> **Limitación conocida, documentada a propósito:** cambiar la contraseña no
> invalida tokens JWT ya emitidos — al ser stateless (sin lista de revocación
> ni versión de token en el `User`), cualquier JWT emitido antes del cambio
> sigue siendo válido hasta su expiración natural (`JWT_EXPIRATION_MS`, 1 hora
> por defecto). Implementar revocación real requeriría estado del lado del
> servidor (una lista negra o un campo `tokenVersion`), lo que contradice el
> diseño stateless actual — decisión consciente para el alcance de esta
> entrega, no un descuido.

### `POST /api/auth/usuarios` — requiere rol `ADMIN`
Crea un nuevo usuario. `role` es **obligatorio y explícito** en el body (nunca
asumido por defecto), para no ocultar una decisión de autorización real.

Request:
```json
{ "username": "jperez", "password": "ContraseñaFuerte1", "role": "ADMIN" }
```

Respuesta `201 Created`: el usuario creado (sin el hash de password).
`username`: 3-50 caracteres, letras/dígitos/`.`/`_`/`-`, sin espacios.
`409 Conflict` si el username ya existe.

### `GET /api/auth/usuarios` — requiere rol `ADMIN`
Lista todos los usuarios (sin el hash de password).

### `DELETE /api/auth/usuarios/{id}` — requiere rol `ADMIN`
Elimina un usuario. `404` si no existe. `409 Conflict` en dos casos, ambos con
mensaje explícito:
- El usuario intenta eliminarse a sí mismo.
- Es el único usuario restante en el sistema (evita dejar la aplicación sin
  ningún usuario con quien iniciar sesión).

> Aunque hoy solo existe el rol `ADMIN`, los tres métodos de `UserServiceImpl`
> detrás de estos endpoints (`createUser`/`listUsers`/`deleteUser`) ya están
> protegidos con `@PreAuthorize("hasRole('ADMIN')")` (+ `@EnableMethodSecurity`
> en `SecurityConfig`) — preparado para restringir por rol el día que exista
> un segundo rol, sin tener que tocar `UserController` ni la lógica de negocio
> de nuevo. `GET /api/auth/me` y `PUT /api/auth/me/password` no llevan esta
> anotación a propósito: cualquier usuario autenticado puede ver/editar su
> propio perfil, sin importar su rol.

## Probar manualmente con `curl`

```bash
# 0. Obtener un token (una sola vez, reutilizar en todo lo siguiente)
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"ChangeMe123!Dev"}' | python3 -c "import json,sys; print(json.load(sys.stdin)['token'])")
AUTH="Authorization: Bearer $TOKEN"

# Crear un empleado
curl -s -X POST http://localhost:8080/api/empleados \
  -H "Content-Type: application/json" -H "$AUTH" \
  -d '{"name":"Ana Gomez","city":"Bogota","position":"Backend Engineer","email":"ana@symplifica.com"}'

# Listar empleados
curl -s http://localhost:8080/api/empleados -H "$AUTH"

# Detalle de un empleado
curl -s http://localhost:8080/api/empleados/1 -H "$AUTH"

# Crear un beneficio para ese empleado
curl -s -X POST http://localhost:8080/api/beneficios \
  -H "Content-Type: application/json" -H "$AUTH" \
  -d '{"employeeId":1,"benefitName":"Seguro de vida","amount":150000}'

# Beneficios del empleado + coordenadas de su ciudad
curl -s http://localhost:8080/api/empleados/1/beneficios -H "$AUTH"

# Actualizar un beneficio
curl -s -X PUT http://localhost:8080/api/beneficios/1 \
  -H "Content-Type: application/json" -H "$AUTH" \
  -d '{"employeeId":1,"benefitName":"Seguro dental","amount":200000}'

# Eliminar un beneficio
curl -s -X DELETE http://localhost:8080/api/beneficios/1 -H "$AUTH" -w "%{http_code}\n"

# Forzar el caso de fallo de geolocalización (ciudad inventada)
curl -s -X POST http://localhost:8080/api/empleados \
  -H "Content-Type: application/json" -H "$AUTH" \
  -d '{"name":"Test","city":"CiudadInexistenteXYZ123","email":"test@symplifica.com"}'
curl -s http://localhost:8080/api/empleados/2/beneficios -H "$AUTH"   # "coordinates": null, benefits igual presentes

# Intentar reasignar un beneficio a otro empleado -> 409 Conflict
curl -s -w "\n%{http_code}\n" -X PUT http://localhost:8080/api/beneficios/1 \
  -H "Content-Type: application/json" -H "$AUTH" \
  -d '{"employeeId":999,"benefitName":"Seguro dental","amount":200000}'

# Payload con un campo de texto absurdamente largo -> 400 (Bean Validation @Size)
curl -s -w "\n%{http_code}\n" -X POST http://localhost:8080/api/empleados \
  -H "Content-Type: application/json" -H "$AUTH" \
  -d "{\"name\":\"$(python3 -c 'print("A"*5000)')\",\"city\":\"Bogota\",\"email\":\"ana@symplifica.com\"}"

# Sin token -> 401
curl -s -w "\n%{http_code}\n" http://localhost:8080/api/empleados

# Token manipulado -> 401
curl -s -w "\n%{http_code}\n" http://localhost:8080/api/empleados -H "Authorization: Bearer manipulado.no.valido"
```

## Reglas de validación

Compartidas entre entidad JPA y DTO de request (`ValidationPatterns`), para
que Hibernate revalide en el flush sin importar qué código construyó la
entidad:

| Campo                          | Regla                                                                 |
|---------------------------------|------------------------------------------------------------------------|
| `Employee.name`                 | Solo letras (incluye tildes/ñ), espacios y guiones — sin dígitos ni símbolos |
| `Benefit.benefitName`           | Letras, dígitos, espacios y guiones (p. ej. "Bono Q1 2026")            |
| `User.username`                 | 3-50 caracteres: letras, dígitos, `.`, `_`, `-` — sin espacios          |
| Nueva contraseña (`changePassword`/`createUser`) | Mínimo 8 caracteres, al menos una letra y un dígito    |
| `email` (empleado)              | `@Email` + `@Size(max=255)`, obligatorio                               |
| `amount` (beneficio)            | Positivo, sin decimales (`@Digits(fraction=0)`) — coincide con el formateo "tipo banco" sin decimales del frontend |

Todos los campos de texto además recortan (`trim`) espacios en los
constructores compactos de los `record` de request, antes de llegar a
cualquier validación.

## Decisiones de diseño

**Dependency Inversion en el módulo de geolocalización.** El resto del sistema
(el módulo `benefit`) depende únicamente de la interfaz `GeolocationClient` y
del DTO agnóstico `GeolocationCoordinates` — nunca de `NominatimClient`, que es
package-private a propósito. Esto permite:
- Mockear el cliente en tests de otros módulos sin tocar red ni XML.
- Cambiar de proveedor (otro geocoder) implementando la interfaz de nuevo, sin
  tocar código cliente.
- Extraer esta lógica a un microservicio independiente (p. ej. en Ruby on Rails,
  bonus mencionado en el enunciado) reemplazando esta implementación por un
  cliente HTTP hacia ese servicio, sin romper el contrato.

**`RestClient` en vez de `RestTemplate`.** `RestTemplate` está en modo
mantenimiento desde Spring 5.0. `RestClient` (Spring Framework 6) ofrece el
mismo estilo síncrono e imperativo que el resto del código usa, con una API
fluida más moderna y sin necesidad de traer WebFlux/Reactor al classpath.

**Parseo XML separado de la llamada HTTP.** `NominatimXmlParser` no sabe nada
de HTTP, y `NominatimClient` delega en él en vez de mezclar ambas
responsabilidades — permite testear el parseo JAXB de forma aislada
(`NominatimXmlParserTest`) con fixtures `.xml`, sin levantar ningún mock de red.

**Parseo XML endurecido contra XXE.** El `Unmarshaller` de JAXB no procesa el
XML directamente desde un `Reader`; en su lugar, usa un `XMLInputFactory`
(StAX) configurado explícitamente con `IS_SUPPORTING_EXTERNAL_ENTITIES=false` y
`SUPPORT_DTD=false`. El XML de Nominatim es contenido de un tercero recibido
por HTTP, así que se trata como no confiable por defecto — sin esto, JAXB es
vulnerable a inyección de entidades externas (XXE).

**Caché en memoria (`ConcurrentMapCacheManager`) y no Redis.** Nominatim limita
a ~1 request/seg en su uso anónimo, y el mapeo ciudad → coordenadas es
prácticamente estático. Para una única instancia (alcance de esta prueba
técnica), un caché en memoria es suficiente y no agrega infraestructura. Al
depender solo de la abstracción `@Cacheable` de Spring, cambiar a Redis más
adelante (para despliegues multi-instancia) es un cambio de un solo bean, sin
tocar `NominatimClient`.

**Excepción de dominio única (`GeolocationServiceException`, unchecked).**
Ningún error técnico de bajo nivel (`RestClientException`, `JAXBException`,
`XMLStreamException`) se propaga fuera del módulo — todos se capturan y
re-envuelven, logueando el detalle técnico con SLF4J (`log.warn`/`log.error`)
pero exponiendo en el mensaje de la excepción solo lo necesario para el
llamador (p. ej. la ciudad consultada).

**Restricción por país (`countrycodes=co`).** Se detectó probando la API real
que buscar solo por nombre de ciudad (`city=Bogota`) es ambiguo: Nominatim
devuelve resultados de ciudades homónimas en distintos países (p. ej. Bogotá,
Colombia *y* Bogota, New Jersey, EE. UU.), ordenados por `importance`, y tomar
el primer resultado (`place[0]`) es un riesgo real de coordenadas incorrectas.
Dado que Symplifica opera en Colombia, se restringe la búsqueda agregando
`countrycodes=co` a la petición. El valor es 100% configurable
(`symplifica.nominatim.country-codes` / `NOMINATIM_COUNTRY_CODES`), nunca
hardcodeado en `NominatimClient` — si Symplifica opera en otro país en el
futuro, o se necesita buscar sin restricción, basta con cambiar o vaciar esa
propiedad; un valor en blanco omite el parámetro por completo.

**Resiliencia: un fallo de Nominatim no tumba el endpoint de beneficios.**
`BenefitServiceImpl.findBenefitsByEmployee` captura `GeolocationServiceException`
puntualmente alrededor de la llamada a `geolocationClient.findByCity(...)`,
loguea el fallo con `log.warn` (incluyendo el id del empleado y la ciudad) y
devuelve la respuesta igual, con `coordinates = null`. La información
principal solicitada por este endpoint son los beneficios del empleado; la
geolocalización es un enriquecimiento best-effort de un servicio de terceros,
y su indisponibilidad no debería impedir que el frontend reciba los datos que
sí están disponibles. `GlobalExceptionHandler` conserva el manejo de
`GeolocationServiceException` → `503` como red de seguridad, por si algún otro
punto de entrada futuro llama a `GeolocationClient` sin capturarla.

**Las coordenadas nunca se persisten en base de datos.** Ni `employees` ni
`benefits` tienen columnas `latitude`/`longitude`. Se consultan al vuelo
(con el caché en memoria del módulo `geolocation`) en cada llamada a
`GET /api/empleados/{id}/beneficios`. Esto evita coordenadas obsoletas si un
empleado cambia de ciudad, y respeta el enunciado literal de entregar esos
datos "dentro de la respuesta de beneficios", no como un atributo persistido
del empleado.

**`EmployeeRepository` inyectado en `BenefitServiceImpl`, no `EmployeeService`.**
`BenefitServiceImpl` necesita la entidad JPA `Employee` real — para fijar la
asociación `@ManyToOne` de un `Benefit` nuevo y para leer `city` al consultar
geolocalización —, no el DTO `EmployeeResponse` orientado a presentación que
devuelve `EmployeeService`. Ir directo al repositorio evita un round-trip
innecesario por DTOs y mantiene el contrato de `EmployeeService` enfocado en
la capa de controladores.

**`GET /api/empleados/{id}/beneficios` vive en `BenefitController`.** La
lógica de negocio principal del endpoint (buscar beneficios + resolver
geolocalización) reside en `BenefitService`, así que el controlador que la
expone es el de `benefit`, no el de `employee`, evitando que `EmployeeController`
dependa de `BenefitService`.

**Bean Validation en las entidades JPA, además de en los DTOs de request.**
`Employee` y `Benefit` mantienen anotaciones `@NotBlank`/`@Email`/`@Positive`/
`@Size` propias, aunque la validación de entrada "oficial" vive en
`EmployeeRequest`/`BenefitRequest` (patrón estándar de Spring, vía `@Valid`).
Hibernate integra Bean Validation automáticamente y revalida la entidad en
cada flush, dando una última línea de defensa contra estado inválido en base
de datos sin importar qué código haya construido la entidad.

**`PUT /api/beneficios/{id}` rechaza un `employeeId` que no coincide, en vez
de ignorarlo en silencio.** La primera versión de este endpoint aceptaba
cualquier `employeeId` en el body y simplemente lo ignoraba (solo actualizaba
`benefitName`/`amount`). Eso es indistinguible de un bug para quien audite el
código. Ahora `BenefitServiceImpl.update` compara el `employeeId` recibido
contra el dueño real del beneficio y, si no coincide, lanza
`BenefitEmployeeMismatchException` → `409 Conflict` con un mensaje explícito.
Reasignar beneficios entre empleados simplemente no es una operación que este
endpoint soporte; el error lo dice en vez de fingir que no pasó nada.

**`@Transactional` explícito en `BenefitServiceImpl` y `EmployeeServiceImpl`,
pese a que cada llamada a un `JpaRepository` ya es transaccional por sí sola.**
Cada clase declara `@Transactional(readOnly = true)` a nivel de clase (permite
a Hibernate saltarse el dirty-checking en las rutas de solo lectura) y
sobrescribe con `@Transactional` de lectura-escritura los métodos que
persisten datos (`create`, `update`, `delete`). La razón de hacerlo explícito:
`update`/`delete` combinan un `findById` con una escritura en la misma
operación de negocio; sin un límite transaccional explícito que envuelva
ambas llamadas, hoy son dos mini-transacciones independientes que *funcionan*
porque no hay nada más en medio — pero es un bug latente esperando a que
alguien agregue una segunda escritura a uno de esos métodos en el futuro.
Declararlo explícitamente documenta la intención y blinda ese caso.

**Equivalencia de nombres con el enunciado original.** El enunciado pide un
CRUD de beneficios con los campos `id_empleado`, `nombre_beneficio` y `monto`.
El código usa `employeeId`, `benefitName` y `amount` — es una traducción a
convención de nombres Java/JSON (camelCase, en inglés, como el resto del
codebase), no una desviación semántica: son exactamente los mismos tres
campos, con la misma cardinalidad y las mismas reglas de validación
(`id_empleado` → FK obligatoria, `nombre_beneficio` → texto obligatorio,
`monto` → numérico obligatorio y mayor a cero). La equivalencia es consistente
en todas las capas: DTOs (`BenefitRequest`/`BenefitResponse`), la entidad JPA
(`Benefit`) y las columnas reales de la tabla `benefits`
(`employee_id`, `benefit_name`, `amount` — ver el DDL generado por Hibernate
en los logs de arranque).

**Validación de longitud máxima (`@Size(max = 255)`) en todos los campos de
texto de entrada.** `name`, `city`, `email`, `position` (en `EmployeeRequest`)
y `benefitName` (en `BenefitRequest`) tienen un tope explícito de 255
caracteres. Sin esto, un payload con un string absurdamente largo llega hasta
la capa de persistencia y falla ahí con una excepción de bajo nivel del driver
JDBC (columna `varchar(255)` desbordada) en vez de con un `400` claro y
temprano — además de ser, en el peor caso, un vector de abuso barato (payloads
gigantes que desperdician memoria/ancho de banda antes de ser rechazados).

**Handler genérico de última instancia (`@ExceptionHandler(Exception.class)`)
en `GlobalExceptionHandler`.** Cualquier excepción no prevista (un bug, un
error de driver, lo que sea) ahora se loguea completa server-side con
`log.error` (stack trace incluido, para poder diagnosticar) pero el cliente
HTTP solo recibe `{"status":500,"message":"Ha ocurrido un error interno",...}`
— nunca el mensaje real de la excepción ni el stack trace. Antes de este
cambio, una excepción no prevista caía en el manejador por defecto de Spring
Boot, que en algunos casos puede filtrar más detalle del que conviene exponer
a un cliente no confiable.

**Handlers específicos para `MethodArgumentTypeMismatchException` y
`HttpMessageNotReadableException`, para no romper el `400` que Spring da por
defecto.** Al agregar el catch-all de arriba se descubrió, probando
manualmente, un efecto secundario real: sin estos dos handlers, un
`GET /api/empleados/abc` (id no numérico) o un JSON malformado en el body
—que Spring maneja con un `400` por defecto— quedaban atrapados por el
`@ExceptionHandler(Exception.class)` y respondían `500`, un regreso engañoso
para lo que en realidad es un error de entrada del cliente. Se agregaron
handlers dedicados para ambos casos, devolviendo `400` explícitamente, antes
de que el catch-all pudiera interceptarlos. Cubierto por
`findById_nonNumericId_returnsBadRequestNotServerError` y
`create_malformedJsonBody_returnsBadRequestNotServerError` en
`EmployeeControllerTest`.

**CORS cerrado con el origen real del frontend (`CorsConfig`).** Ya no es un
TODO: `CorsConfig` expone un bean `CorsConfigurationSource` (no un
`WebMvcConfigurer` — ver por qué en el siguiente punto), restringido a
`/api/**`, un único origen explícito (`http://localhost:5173` por defecto,
externalizado vía `FRONTEND_ORIGIN`) y los headers/métodos que el frontend
realmente necesita (`Authorization`, `Content-Type`; `GET/POST/PUT/DELETE/OPTIONS`).
Nunca `allowedOrigins("*")` — combinarlo con un JWT en el header
`Authorization` sería un hueco de seguridad real, no una simplificación
inofensiva.

**`CorsConfigurationSource` en vez de `WebMvcConfigurer` para CORS.** Con
Spring Security en el classpath, el filtro de seguridad se ejecuta *antes*
que Spring MVC — si CORS solo estuviera configurado a nivel de MVC
(`WebMvcConfigurer`), una petición `OPTIONS` de preflight nunca llegaría a
esa configuración, porque `SecurityConfig` la rechazaría primero por no traer
un JWT. Exponer un bean `CorsConfigurationSource` y registrarlo explícitamente
en `SecurityConfig` (`http.cors(cors -> cors.configurationSource(...))`)
resuelve esto: Spring Security conoce la política CORS y deja pasar el
preflight sin exigir autenticación.

**JWT con HS256 (secreto compartido), no RS256 (par de claves).** Este
backend es a la vez el único emisor y el único verificador de sus tokens —
nadie más necesita validar un JWT sin también tener el secreto. Ese es
exactamente el caso para el que HS256 basta: un secreto de 384 bits
(`Keys.hmacShaKeyFor`, ver `JwtServiceImpl`) generado una vez con
`openssl rand -base64 48`. RS256 se justifica cuando un servicio *distinto*
necesita verificar tokens que no emitió — no es la forma de este sistema.

**`JwtAuthenticationFilter` nunca lanza, nunca deja pasar un 500.** Un token
ausente, malformado, expirado o con firma inválida simplemente no autentica
la petición — el filtro siempre llama a `filterChain.doFilter(...)` al final,
pase lo que pase. Es `authorizeHttpRequests` + `RestAuthenticationEntryPoint`
quienes convierten "sin autenticación" en un `401` limpio para los endpoints
que la requieren. Mantener toda la lógica de validación dentro de
`JwtService.validateToken` (que atrapa `JwtException` e
`IllegalArgumentException` y devuelve `Optional.empty()`) es lo que hace esta
garantía posible sin un `try/catch` disperso en el filtro.

**Mensaje de error idéntico para usuario inexistente y password incorrecto.**
`AuthServiceImpl.login` hace una sola comprobación booleana
(`user != null && passwordEncoder.matches(...)`) y lanza
`InvalidCredentialsException` con el mismo texto fijo ("Credenciales
inválidas") en ambos casos. Devolver mensajes distintos permitiría a un
atacante enumerar nombres de usuario válidos un intento de login a la vez.

**Handler genérico (`Exception.class`) vs `RestAuthenticationEntryPoint`/`RestAccessDeniedHandler`
— dos mecanismos distintos para dos capas distintas.** `GlobalExceptionHandler`
solo ve excepciones lanzadas *dentro* de un método de controlador (por eso
maneja `InvalidCredentialsException`, que `AuthServiceImpl` lanza durante una
llamada normal a `/api/auth/login`). Un `401`/`403` que ocurre *en el filtro
de seguridad*, antes de que la petición llegue a cualquier controlador
(token ausente/inválido, rol insuficiente), nunca pasa por un
`@ExceptionHandler` — de ahí `RestAuthenticationEntryPoint`/
`RestAccessDeniedHandler`, registrados directamente en `SecurityConfig`.
Ambos mecanismos reutilizan `GlobalExceptionHandler.ErrorResponse` para que
el cliente vea el mismo formato JSON sin importar en qué capa falló la
petición.

**CSRF deshabilitado — decisión correcta para esta arquitectura, no un
descuido.** Esta es una API stateless consumida por una SPA que manda el JWT
en el header `Authorization`, no en una cookie de sesión. CSRF explota que el
navegador adjunta cookies automáticamente a cualquier origen; sin cookies de
sesión ni estado en el servidor, no hay nada que un sitio malicioso pueda
"forzar" a enviar en nombre del usuario. `SessionCreationPolicy.STATELESS`
confirma que Spring Security nunca crea ni depende de una `HttpSession`.

**`Role` como enum, no como `String` libre.** Solo existe `ADMIN` hoy, pero
modelarlo como enum (columna `@Enumerated(EnumType.STRING)` en `User`) cierra
el conjunto de valores válidos a nivel de compilador — agregar un segundo rol
más adelante es un cambio de una línea en el enum, no una migración de datos
para corregir strings inconsistentes.

**Sin Actuator, nada que decidir sobre `/actuator/**`.** Este proyecto no
trae `spring-boot-starter-actuator`; la única superficie HTTP real es
`/api/**`, y `SecurityConfig` la cubre por completo (público solo
`/api/auth/**`).

**Headers de seguridad básicos vía filtro (`SecurityHeadersFilter`), ahora
complementarios a Spring Security, no un sustituto.** Cuando este filtro se
escribió (antes de JWT) se decidió explícitamente no traer
`spring-boot-starter-security` solo por estos tres headers
(`X-Content-Type-Options`, `X-Frame-Options`, `Referrer-Policy`). Ahora que
Spring Security sí está presente por JWT, el filtro se mantiene tal cual —
sigue siendo la forma más simple de agregar esos headers a toda respuesta, y
no hay razón para migrarlo a la configuración de Spring Security.

**Sin SQL nativo concatenado en ningún repositorio.** `EmployeeRepository` y
`BenefitRepository` son interfaces `JpaRepository` puras — `findByEmployeeId`
es un query method derivado (Spring Data genera la consulta parametrizada a
partir del nombre del método), no hay ningún `@Query` con concatenación de
strings ni acceso a `EntityManager`/JDBC crudo en ningún punto del código.
Esto es lo mismo que ya prevenía inyección SQL antes de esta auditoría; se
confirma explícitamente aquí porque es un punto de la lista de seguridad.

**`created_at` en `User` con `@ColumnDefault`, no `columnDefinition` crudo.**
Al agregar la columna `created_at` a `users` (tabla ya poblada por el seed del
admin en cualquier entorno con datos previos), `ddl-auto: update` generó un
`ALTER TABLE ... ADD COLUMN created_at ... NOT NULL` sin default, que
PostgreSQL rechazó (la fila existente no tiene valor para la columna nueva) —
encontrado reiniciando contra un Postgres real, no solo con los tests contra
H2. Un primer intento con `columnDefinition = "timestamptz DEFAULT now() NOT NULL"`
arregló Postgres pero rompió el perfil de test (`timestamptz` no es sintaxis
válida en H2). La solución final usa `@ColumnDefault("CURRENT_TIMESTAMP")`
(anotación de Hibernate) junto con un `@Column` normal — `CURRENT_TIMESTAMP`
es SQL estándar que ambos dialectos entienden, y deja que Hibernate elija el
tipo de columna apropiado para cada uno. `Employee`/`Benefit` nunca tuvieron
este problema porque sus tablas se crean nuevas, con la columna presente desde
el inicio.

**`DELETE /api/empleados/{id}` borra los beneficios del empleado
explícitamente, antes de borrar el empleado.** `Benefit.employee` es un
`@ManyToOne` sin `cascade` ni `ON DELETE CASCADE` en la FK — un intento de
borrar un empleado con beneficios asociados fallaba con `500`
(`ConstraintViolationException`), a pesar de que el diálogo de confirmación
del frontend ya le avisa al usuario que también se eliminarán sus beneficios.
Encontrado ejecutando el flujo de borrado end-to-end contra Postgres real
(el test unitario con repositorios mockeados no lo detectaba, porque no hay
FK real que violar en un mock). `EmployeeServiceImpl.delete` ahora llama a
`BenefitRepository.deleteByEmployeeId(id)` antes de `employeeRepository.delete(...)`,
dentro de la misma transacción.

**`GeolocationClient.suggestCities` nunca lanza, `findByCity` sí.** Son dos
contratos distintos a propósito dentro de la misma interfaz: `findByCity`
(usado al mostrar el mapa de un beneficio) se trata como una operación que
puede fallar de forma significativa; `suggestCities` (usado en cada
keystroke de un autocompletado) degrada a lista vacía ante cualquier fallo
—red, timeout, respuesta inesperada de Nominatim— porque una excepción ahí
rompería la experiencia de escritura del usuario por un problema de un
servicio de terceros que ni siquiera es crítico para poder guardar el
formulario manualmente.

**Restricción por país también en el autocompletado, con `q=` (búsqueda
libre) en vez de `city=` (búsqueda estructurada).** Probando la API real se
confirmó que `city=` de Nominatim solo hace match con nombres completos o
casi completos — inútil para un autocompletado que debe responder mientras el
usuario escribe. `q=` sí hace coincidencia difusa por palabra, pero **no por
prefijo**: escribir "Medel" no da resultados hasta completar "Medellin". Es
una limitación real de la API, no un bug del backend — documentada en el
mensaje de estado vacío del frontend en vez de ocultarla.

**Password del usuario: `400`, no `401`, cuando `currentPassword` es
incorrecta.** Un `401` en este endpoint sugeriría que el JWT en sí es
inválido (forzando un logout en el frontend), cuando en realidad la sesión
sigue siendo válida — el usuario simplemente escribió mal su contraseña
actual en un formulario. `400 Bad Request` (mismo código que el resto de
errores de validación de este endpoint) es coherente con que se trata de un
error de *entrada*, no de *autenticación*.

**Auto-eliminación y "último usuario" como `409`, no `400` ni `403`.** Ambos
son casos de "la petición está bien formada y el usuario tiene permiso para
eliminar usuarios, pero el estado actual del sistema hace la operación
inválida" — la definición exacta de `409 Conflict`, no un error de validación
de payload (`400`) ni de autorización (`403`, que sí tendría permiso).

## Tests

- **Geolocalización:** `NominatimXmlParserTest` (parseo JAXB puro contra
  fixtures `.xml`, incluye un test dedicado de XXE — ver más abajo),
  `NominatimClientTest` (HTTP mockeado con `MockRestServiceServer`, incluye la
  verificación de `countrycodes=co` en la URL y del header `User-Agent`).
- **`EmployeeServiceImplTest`** — `EmployeeRepository` mockeado con Mockito:
  creación válida, búsqueda por id inexistente (`EmployeeNotFoundException`),
  listado vacío y con elementos.
- **`BenefitServiceImplTest`** — el más importante del proyecto:
  `BenefitRepository`, `EmployeeRepository` y `GeolocationClient` mockeados,
  sin base de datos ni red reales. Cubre creación/actualización/eliminación
  (incluyendo casos "no encontrado"), y en particular:
  - `findBenefitsByEmployee` caso feliz, con `GeolocationClient` devolviendo
    coordenadas fijas.
  - `findBenefitsByEmployee` cuando `GeolocationClient` lanza
    `GeolocationServiceException`: confirma que la excepción **no** se propaga
    y que la respuesta trae los beneficios completos con `coordinates = null`.
  - `update` con `employeeId` coincidente → actualiza; con `employeeId` que no
    coincide → `BenefitEmployeeMismatchException`, sin llamar a `save`.
- **`EmployeeControllerTest` / `BenefitControllerTest`** (`@WebMvcTest`,
  `@AutoConfigureMockMvc(addFilters = false)`) — el servicio correspondiente
  mockeado con `@MockBean`; verifican status codes, el shape del JSON, el
  caso de `@Valid` fallando (`amount` negativo, o un `name` de 5000
  caracteres violando `@Size` → `400`), el `409` del conflicto de
  `employeeId` en `PUT`, y un caso de excepción no prevista confirmando que
  el cliente recibe el `500` genérico sin el mensaje real de la excepción.
  Los filtros de seguridad se desactivan a propósito en esta suite — verifica
  lógica de controlador, no autenticación (eso vive en `SecurityIntegrationTest`);
  sin `addFilters = false`, `@WebMvcTest` cae en la autoconfiguración de
  seguridad *por defecto* de Spring Boot (no en el `SecurityConfig` real de
  la app), que exige Basic Auth y CSRF — produciendo `401`/`403` que no
  tienen nada que ver con lo que esta suite intenta probar.
- **`BenefitRepositoryTest`** (`@DataJpaTest`) — corre contra H2 en memoria;
  confirma que `findByEmployeeId` filtra correctamente entre varios empleados.
- **`DashboardApplicationTests`** — smoke test que confirma que el contexto de
  Spring levanta correctamente contra H2 (perfil de test), sin PostgreSQL real.
- **`JwtServiceImplTest`** — round-trip real de JJWT (sin mocks): emisión +
  validación, expiración configurable, token expirado, firma manipulada,
  token firmado con otro secreto, token malformado/vacío → todos
  `Optional.empty()`, nunca una excepción.
- **`JwtAuthenticationFilterTest`** — unitario, con `JwtService` mockeado:
  sin header, header sin prefijo `Bearer`, token rechazado, token válido
  (confirma `SecurityContextHolder` poblado con el `username` y la autoridad
  `ROLE_ADMIN` correctos) — en los cuatro casos, `filterChain.doFilter(...)`
  se invoca siempre.
- **`AuthServiceImplTest`** — `UserRepository`/`PasswordEncoder`/`JwtService`
  mockeados: login correcto, usuario inexistente y password incorrecto (con
  aserción explícita de que ambos lanzan la **misma** excepción con el
  **mismo** mensaje).
- **`AuthControllerTest`** (`@WebMvcTest`, filtros desactivados) — 200 con
  token, 401 con mensaje genérico (usuario inexistente y password incorrecto
  por separado, mismo texto en ambos), 400 con body vacío.
- **`UserServiceImplTest`** — `UserRepository`/`PasswordEncoder` mockeados:
  perfil, cambio de password (los tres motivos de rechazo por separado, en el
  orden en que se evalúan), creación de usuario (feliz + username duplicado),
  listado, eliminación (feliz + auto-eliminación + último usuario restante,
  cada caso verificando que `deleteById` **no** se llama).
- **`UserControllerTest`** (`@WebMvcTest`, filtros desactivados) — status
  codes y shape del JSON para los cinco endpoints de `UserController`.
- **`NominatimClientTest`** (ampliado) — `suggestCities`: caso feliz filtrando
  solo límites administrativos (`class="boundary" type="administrative"`) y
  normalizando el nombre de ciudad con la cadena de fallback
  city→town→village→municipality→primer segmento de `display_name`; query
  menor al mínimo no llama a HTTP; fallo de Nominatim devuelve lista vacía en
  vez de propagar la excepción.
- **`GeolocationControllerTest`** — status codes y shape del JSON del
  endpoint de sugerencias.
- **`SecurityIntegrationTest`** (`@SpringBootTest` + `@AutoConfigureMockMvc`,
  **sin mocks**, `SecurityFilterChain` real) — el más importante del proyecto:
  cada endpoint de negocio, sin excepción — `GET`/`POST`/`PUT`/`DELETE
  /api/empleados`, `GET /api/empleados/{id}/beneficios`,
  `POST`/`PUT`/`DELETE /api/beneficios`, sugerencias de geolocalización,
  `/api/auth/me` y `/api/auth/usuarios` — cubierto por la misma matriz: sin
  token → `401`; token manipulado → `401`; token expirado (firmado con el
  mismo secreto del perfil de test, expiración forzada al pasado) → `401`;
  token válido → `200`; `/api/auth/login` alcanzable sin token, distinguiendo
  por el mensaje exacto que sí llegó al controlador (no que el filtro lo
  bloqueó antes). Incluye una regresión de codificación (ver más abajo).

**Test de XXE dedicado.** `NominatimXmlParserTest` incluye
`xxePayloadIsRejectedAndSecretFileContentNeverLeaks`: construye un payload XML
con un `<!DOCTYPE>` y una entidad externa `SYSTEM "file://..."` apuntando a un
archivo temporal con contenido "secreto" conocido, y confirma que (a) el
parseo falla con `GeolocationServiceException` (el `DOCTYPE` ya es rechazado
por `SUPPORT_DTD=false`, antes de siquiera intentar resolver la entidad) y (b)
el contenido del archivo nunca aparece en la cadena de causas de la excepción.

**Bug real encontrado probando manualmente: encoding roto en las respuestas
401.** `RestAuthenticationEntryPoint`/`RestAccessDeniedHandler` escriben el
JSON de error manualmente con `objectMapper.writeValue(response.getWriter(), body)`,
fuera de la conversión de mensajes normal de Spring MVC — sin
`response.setCharacterEncoding("UTF-8")` explícito, `response.getWriter()`
usa el default de la spec de Servlet (ISO-8859-1), y "sesión" salía como
"sesi?n" en la respuesta real. Detectado con un `curl` manual contra el
backend real (no lo hubiera atrapado un test que solo mirara el `status`),
corregido, y cubierto ahora por
`SecurityIntegrationTest#unauthenticatedResponse_bodyIsCorrectlyEncodedAsUtf8`,
que hace una aserción exacta sobre el texto con tilde.

## Próximos pasos

Todo lo demás mencionado en pasos anteriores (JWT, CORS con el origen real,
Docker Compose) ya está implementado. Lo que queda explícitamente fuera de
esta entrega:

- (Bonus) extracción del módulo `geolocation` a un microservicio en Ruby on
  Rails, manteniendo el mismo contrato `GeolocationCoordinates`.
- Roles adicionales más allá de `ADMIN` (el enum `Role` ya está preparado
  para ello, pero no hay un segundo rol que modelar todavía).
- Tests unitarios de componentes Vue con Vitest (el frontend se verificó con
  Playwright end-to-end contra el backend real, no con tests unitarios de
  componente — ver el README del frontend).
