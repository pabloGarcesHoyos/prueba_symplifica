# Panel de empleados y beneficios

Prueba técnica full stack. Un administrador inicia sesión, registra empleados, les asigna beneficios y ve en un mapa la ciudad de cada uno.

![Detalle de un empleado con el mapa de su ciudad y sus beneficios](docs/captura.jpg)

## Qué hace

- Crear, consultar, editar y eliminar empleados y beneficios.
- Autocompletar ciudades de Colombia y mostrarlas en un mapa, con datos de OpenStreetMap (Nominatim).
- Inicio de sesión con JWT, perfil, cambio de contraseña y administración de usuarios.
- Montos con separador de miles mientras se escriben, y validaciones en el navegador y en la API.

## Tecnologías

- **Backend:** Java 17, Spring Boot 3.3, Spring Security, JWT (jjwt), Spring Data JPA, PostgreSQL y JAXB.
- **Frontend:** Vue 3, TypeScript, Pinia, Vue Router, Axios y Vite.
- **Pruebas:** JUnit 5, Mockito, H2 y JaCoCo.
- **Ejecución:** Docker Compose.

## Arquitectura

```mermaid
flowchart LR
    UI[Vue 3] -->|HTTP + JWT| API[API Spring Boot]
    API --> E[employee]
    API --> B[benefit]
    API --> A[auth]
    B --> P[GeolocationClient]
    P --> N[NominatimClient]
    N -->|XML| OSM[(Nominatim)]
    E --> DB[(PostgreSQL)]
    B --> DB
    A --> DB
```

El código está organizado por módulo de negocio. Decisiones principales:

- **La geolocalización está detrás de una interfaz.** Los beneficios solo conocen `GeolocationClient`, así que se puede cambiar de proveedor sin tocarlos.
- **Si Nominatim falla, la respuesta sigue llegando.** El empleado y sus beneficios se devuelven con `coordinates: null` y la pantalla lo explica.
- **El XML externo no se da por confiable.** El lector rechaza DTD y entidades externas (XXE), y hay una prueba para eso.
- **Las consultas de ciudades se guardan en caché** en memoria, porque Nominatim limita el uso a cerca de una petición por segundo.

El detalle de cada decisión está en el [README del backend](backend/README.md) y en el [del frontend](frontend/README.md).

## Cómo ejecutarlo

Requiere Docker.

```bash
cp .env.example .env
# en .env, asignar a JWT_SECRET el resultado de: openssl rand -base64 48
docker compose up --build
```

- Aplicación: `http://localhost:5173`
- API: `http://localhost:8080/api`

El primer arranque crea el usuario `admin`, con la contraseña definida en `ADMIN_SEED_PASSWORD` del archivo `.env`.

<details>
<summary>Sin Docker</summary>

Requiere Java 17, Maven 3.9, Node.js 20.19 o superior y PostgreSQL con una base `symplifica_dashboard`.

```bash
# backend
cd backend
cp .env.example .env      # completar JWT_SECRET
set -a; source .env; set +a
mvn spring-boot:run

# frontend, en otra terminal
cd frontend
npm ci
npm run dev
```

</details>

## Pruebas

```bash
cd backend
mvn verify
```

Son 124 pruebas del backend, con un 96 % de cobertura de líneas. No necesitan PostgreSQL ni internet. `mvn verify` también exige una cobertura mínima por módulo: 80 % en geolocalización y 75 % en empleados, beneficios y autenticación.

GitHub Actions ejecuta estas pruebas y compila el frontend en cada cambio.

## API

Todas las rutas necesitan `Authorization: Bearer <token>`, menos el inicio de sesión.

| Método | Ruta | Qué hace |
|---|---|---|
| `POST` | `/api/auth/login` | Inicia sesión |
| `GET` | `/api/auth/me` | Perfil propio |
| `PUT` | `/api/auth/me/password` | Cambia la contraseña |
| `GET`, `POST` | `/api/auth/usuarios` | Lista y crea usuarios |
| `DELETE` | `/api/auth/usuarios/{id}` | Elimina un usuario |
| `GET`, `POST` | `/api/empleados` | Lista y crea empleados |
| `GET`, `PUT`, `DELETE` | `/api/empleados/{id}` | Consulta, edita y elimina un empleado |
| `GET` | `/api/empleados/{id}/beneficios` | Beneficios y coordenadas de la ciudad |
| `POST` | `/api/beneficios` | Crea un beneficio |
| `PUT`, `DELETE` | `/api/beneficios/{id}` | Edita y elimina un beneficio |
| `GET` | `/api/geolocation/ciudades/sugerencias` | Sugiere ciudades |

## Alcance

- Existe un solo rol, `ADMIN`.
- Cambiar la contraseña no invalida los tokens ya emitidos; vencen en una hora.
- Nominatim busca por palabra completa: `Medellin` da resultados y `Medel` no.
- El frontend no tiene pruebas unitarias. Se compila con verificación de tipos.
