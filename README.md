# Symplifica Dashboard

Dashboard unificado de Empleados y Beneficios, con geolocalización vía
OpenStreetMap Nominatim y autenticación JWT — prueba técnica.

```
/
├── backend/            Spring Boot 3.3.2 / Java 17 — API REST + auth JWT (ver backend/README.md)
│   └── Dockerfile
├── frontend/           Vue 3 + Vite + TypeScript — SPA (ver frontend/README.md)
│   ├── Dockerfile
│   └── nginx.conf
├── docker-compose.yml  Levanta postgres + backend + frontend con un solo comando
├── .env.example        Variables que docker-compose.yml necesita — copiar a .env
└── docs/
    ├── REPORTE_REFINAMIENTO_COMPLETO.md
    └── screenshots/    Capturas de la verificación end-to-end con Playwright
```

Cada carpeta tiene su propio README con el detalle completo (endpoints,
decisiones de diseño, variables de entorno, tests). Esto es solo la vista de
conjunto. Hay dos formas de levantar el proyecto — **Docker** (un solo
comando, recomendado) o **manual** (más control durante desarrollo) — elige
una de las dos secciones siguientes.

## Levantar con Docker (recomendado)

```bash
cp .env.example .env   # completa DB_PASSWORD, JWT_SECRET, NOMINATIM_USER_AGENT, etc.
docker compose up --build
```

Levanta PostgreSQL + backend (`:8080`) + frontend (`:5173`) con un solo
comando — verificado en vivo (los 3 servicios arrancan y el login funciona).
Variables sensibles vienen de `.env` (gitignored), nunca hardcodeadas en
`docker-compose.yml`.

## Cómo levantar el proyecto manualmente

**Orden: PostgreSQL → backend → frontend.**

### 1. PostgreSQL

```bash
# cualquier instancia de PostgreSQL accesible en localhost:5432 sirve;
# por defecto el backend espera:
#   DB_NAME=symplifica_dashboard  DB_USERNAME=postgres  DB_PASSWORD=postgres
createdb symplifica_dashboard   # si no existe todavía
```

### 2. Backend (puerto `8080`)

```bash
cd backend
cp .env.example .env   # opcional, documenta las variables — exportarlas o editar application.yml
mvn spring-boot:run
```

Al arrancar por primera vez (base de datos vacía) se crea un usuario admin de
prueba automáticamente — ver `backend/README.md` → "Autenticación (JWT)"
para las credenciales por defecto y cómo obtener un token con `curl`.

### 3. Frontend (puerto `5173`)

```bash
cd frontend
npm install
cp .env.example .env   # valor por defecto ya apunta a http://localhost:8080/api
npm run dev
```

Abre `http://localhost:5173` — redirige a `/login` si no hay sesión.

## Puertos

| Servicio    | Puerto | URL                          |
|-------------|--------|-------------------------------|
| PostgreSQL  | 5432   | `localhost:5432`              |
| Backend     | 8080   | `http://localhost:8080/api`   |
| Frontend    | 5173   | `http://localhost:5173`       |

## Alcance de esta entrega

**Implementado:** CRUD completo de empleados (incluye editar/eliminar) y
beneficios, autocompletado real de ciudades contra Nominatim en el formulario
de empleado, formateo de moneda "tipo banco" mientras se escribe, validaciones
más estrictas (nombre solo letras, email en tiempo real, complejidad de
contraseña), integración con Nominatim para el mapa de beneficios (XML, JAXB,
cache, desambiguación por país, degradación elegante si Nominatim falla),
autenticación JWT completa (backend + frontend), perfil de usuario + cambio de
contraseña, gestión de usuarios (crear/listar/eliminar, con salvaguardas
contra auto-eliminación y contra dejar el sistema sin usuarios), CORS cerrado
al origen real del frontend, manejo de errores consistente en ambas capas,
tests automatizados en ambos proyectos (backend: JUnit/Mockito/JaCoCo, 124
tests / 96.2% cobertura; frontend: verificación end-to-end real con
Playwright contra el stack completo), Docker Compose (postgres + backend +
frontend, un solo comando), UI cuidada con estados de carga/vacío/error
propios.

**Fuera de alcance de esta entrega** (opcionales según el enunciado original):
extracción del módulo de geolocalización a un microservicio en Ruby on Rails,
roles adicionales más allá de `ADMIN`, tests unitarios de componentes Vue con
Vitest.

Detalle completo de decisiones de diseño, endpoints, y cómo correr los tests
de cada proyecto: `backend/README.md` y `frontend/README.md`.
