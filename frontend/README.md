# Symplifica Dashboard — Frontend

Dashboard de Empleados y Beneficios (Vue 3 + Vite + TypeScript), consumiendo
el backend Spring Boot en `../backend`.

## Stack

- **Vue 3** con Composition API (`<script setup>`)
- **Vite** como bundler
- **Vue Router** — vistas + guard de navegación para las rutas protegidas
- **Pinia** — estado compartido (`employees`, `benefits`, `auth`)
- **Axios** — instancia única con interceptores centralizados (auth header,
  normalización de errores, manejo de `401`)
- **TypeScript**
- CSS propio con variables (sin framework de componentes) — ver
  `src/style.css` para la paleta, tipografía y escala de espaciado

No se usa `localStorage`/`sessionStorage` para el estado real de la app
(empleados, beneficios) — siempre viene del backend. La única excepción es el
token JWT, en `sessionStorage` (ver "Autenticación" abajo).

## Cómo correr en desarrollo

> Para levantar todo el stack (incluido este frontend) con un solo comando
> vía Docker, ver "Levantar con Docker" en el `README.md` de la raíz. Lo de
> abajo es para desarrollo iterativo con recarga rápida (Vite dev server).

Requiere el backend corriendo — ver `../backend/README.md` (en resumen:
PostgreSQL → `mvn spring-boot:run` en `../backend`, puerto `8080`).

```bash
npm install
cp .env.example .env   # valor por defecto ya apunta a http://localhost:8080/api
npm run dev
```

Abre `http://localhost:5173`. Al entrar sin sesión, redirige automáticamente
a `/login` — usa las credenciales del admin de seed del backend (por defecto
`admin` / `ChangeMe123!Dev`, ver `../backend/README.md`).

### Variable de entorno

| Variable               | Default                          | Descripción                     |
|-------------------------|-----------------------------------|-----------------------------------|
| `VITE_API_BASE_URL`     | `http://localhost:8080/api`       | URL base del backend, usada en `src/services/api.ts` |

## Build de producción

```bash
npm run build   # type-checks con vue-tsc y compila a dist/
npm run preview # sirve el build localmente para probarlo
```

## Estructura

```
src/
├── main.ts
├── App.vue                    (shell: header, logout, <RouterView>, toasts)
├── style.css                  (design system: variables CSS, utilidades)
├── router/index.ts            (rutas + guard global de autenticación)
├── stores/
│   ├── auth.ts                (token en memoria + sessionStorage; perfil + cambio de password)
│   ├── employees.ts           (lista de empleados; create/update/delete)
│   ├── benefits.ts            (empleado activo + sus beneficios + coordenadas)
│   └── users.ts               (listado/creación/eliminación de usuarios)
├── services/api.ts            (instancia Axios, interceptores, funciones de API)
├── composables/
│   ├── useToast.ts            (cola de notificaciones compartida, apila varios toasts)
│   └── useCurrencyInput.ts    (formateo "tipo banco" con Intl.NumberFormat('es-CO'), sin librería externa)
├── utils/
│   ├── avatar.ts              (iniciales + color determinístico por nombre)
│   └── format.ts              (moneda COP, fecha en español)
├── types/index.ts             (tipos que reflejan los DTOs del backend)
├── components/
│   ├── EmployeeCard.vue       (texto de ciudad con overflow: ellipsis + tooltip title)
│   ├── EmployeeFormModal.vue  (crear/editar, integra CityAutocomplete, validación en tiempo real)
│   ├── CityAutocomplete.vue   (autocompletado real contra Nominatim, debounce ~400ms, navegación por teclado)
│   ├── BenefitCard.vue
│   ├── BenefitFormModal.vue   (usa useCurrencyInput para el campo de monto)
│   ├── ConfirmDialog.vue
│   ├── ModalShell.vue         (chrome compartido por los *FormModal)
│   ├── LocationMap.vue        (iframe de OSM o estado "no disponible")
│   ├── SkeletonCard.vue
│   ├── EmptyState.vue
│   └── ToastNotification.vue
└── views/
    ├── LoginView.vue
    ├── EmployeeListView.vue
    ├── EmployeeDetailView.vue   (editar/eliminar empleado, agregar/editar/eliminar beneficios)
    ├── ProfileView.vue          (/perfil — datos propios + cambio de password con checklist en vivo)
    └── UserManagementView.vue   (/usuarios — alta/listado/baja de usuarios)
```

## Autenticación

- `LoginView.vue` (`/login`) — formulario de usuario/contraseña. Un `401` del
  backend (credenciales incorrectas) se muestra inline, sin redirigir.
- `stores/auth.ts` — guarda el token en un `ref` reactivo (fuente de verdad
  para la app en ejecución) y lo espeja en `sessionStorage` **solo** para que
  un refresh de página durante desarrollo/demo no fuerce un re-login.
  **Nunca `localStorage`**: un token ahí persiste indefinidamente y es un
  objetivo mucho más atractivo para un robo vía XSS. `sessionStorage` se
  limpia al cerrar la pestaña. Ninguna de las dos opciones es tan segura como
  una cookie `httpOnly` + `Secure` + `SameSite=Strict` puesta por el backend
  (inmune a robo por JS), que sería la opción correcta en un despliegue real
  — se optó por el enfoque más simple aquí dado el alcance de la prueba.
- `services/api.ts` — un interceptor de *request* agrega
  `Authorization: Bearer {token}` a toda petición si hay token; un
  interceptor de *response* detecta un `401` que **no** venga de
  `/auth/login` (es decir, un token que expiró o se volvió inválido a media
  sesión), limpia el store de auth, muestra un toast ("Tu sesión expiró...")
  y redirige a `/login`.
- `router/index.ts` — un `beforeEach` global redirige a `/login` cualquier
  ruta que no sea pública (`meta: { public: true }`, solo `/login` la tiene)
  si no hay token; y redirige lo contrario (de `/login` a la lista) si ya hay
  sesión activa.
- Botón "Cerrar sesión" en `App.vue` (visible solo autenticado) — limpia el
  store y redirige a `/login`.

## Notas de diseño

**Formularios con `novalidate`.** Los `<input type="email">`/`type="number"`
tienen validación nativa del navegador que, sin `novalidate` en el `<form>`,
intercepta el evento `submit` *antes* de que `@submit.prevent` de Vue
llegue a ejecutarse — el formulario simplemente no hace nada visible (ni
error propio, ni petición HTTP), en vez de mostrar el mensaje de validación
propio con el estilo del resto de la app. Se encontró probando manualmente
con Playwright: un email inválido no producía ningún error, ni de la app ni
de red. `novalidate` en `EmployeeFormModal`/`BenefitFormModal` deja el 100%
de la validación en manos de `validate()` (JS propio), consistente en estilo
y comportamiento en ambos formularios.

**`employeeId` nunca es un campo editable en la UI.** El formulario de
beneficio siempre recibe el `employeeId` como prop fijo desde el contexto del
empleado que se está viendo — el usuario no puede escribirlo ni cambiarlo.
Esto es justamente lo que hace imposible, desde esta UI, generar el `409` que
el backend devuelve si `PUT /api/beneficios/{id}` trae un `employeeId` que no
coincide con el dueño real; el frontend igual maneja ese error por robustez
(mensaje del backend mostrado tal cual), pero no debería poder dispararse en
uso normal.

**`coordinates: null` es un estado informativo, no un error.** Cuando
Nominatim no resuelve la ciudad del empleado, `LocationMap.vue` muestra un
ícono neutro y un mensaje ("No pudimos ubicar esta ciudad en el mapa"), nunca
en rojo ni junto a los demás errores — el resto de los datos del empleado
siguen disponibles con normalidad.

## Autocompletado de ciudades

`CityAutocomplete.vue` consulta `GET /api/geolocation/ciudades/sugerencias`
con debounce (~400ms) mientras el usuario escribe (mínimo 3 caracteres). El
formulario de empleado **no permite guardar** con una ciudad escrita pero no
seleccionada de la lista — `cityConfirmed` se resetea a `false` en cada
keystroke y solo vuelve a `true` al elegir una sugerencia. En modo edición, la
ciudad ya guardada se considera confirmada de entrada (no fuerza una nueva
búsqueda).

El campo emite `update:modelValue` en cada keystroke (no solo al seleccionar
una sugerencia) — igual que un `v-model` normal. Sin esto, el valor del
formulario padre se quedaba vacío mientras el usuario escribía sin
seleccionar, y el mensaje de validación decía "la ciudad es obligatoria" en
vez de "selecciona una ciudad de la lista" — encontrado ejecutando el
escenario de "ciudad sin confirmar" end-to-end, no con una prueba que solo
mirara el estado interno del componente.

> **Limitación conocida, no un bug:** Nominatim hace coincidencia por palabra
> completa, no por prefijo — escribir "Medel" no devuelve nada hasta terminar
> de escribir "Medellin". El estado vacío del autocompletado se lo explica al
> usuario en vez de sugerir que la ciudad no existe. No hay ninguna decisión
> de UX (mínimo de caracteres, debounce, etc.) de este lado que pueda resolver
> esto — es una característica de la API externa.

## Formateo de moneda y validaciones

**`useCurrencyInput`** envuelve `Intl.NumberFormat('es-CO', { maximumFractionDigits: 0 })`
para mostrar separadores de miles mientras se escribe (p. ej. `1.500.000`),
sin decimales — coincide con `@Digits(fraction=0)` del backend. El campo de
monto es `type="text" inputmode="numeric"` (no `type="number"`), porque un
input numérico nativo no puede mostrar separadores de miles ni texto no
numérico mientras el usuario escribe.

**Validación en tiempo real** en los campos de texto de los formularios de
empleado/beneficio/usuario (`onFieldBlur` + validadores por campo, mensajes en
español específicos por regla) — mismos patrones que el backend
(`ValidationPatterns` allá, regex espejo acá): nombre de empleado solo letras/
espacios/guiones, nombre de beneficio permite dígitos, username 3-50
caracteres alfanumérico + `.`/`_`/`-`.

**Checklist de complejidad de contraseña en vivo** (`ProfileView.vue` al
cambiar la propia contraseña, `UserManagementView.vue` al crear un usuario) —
tres requisitos (`✓`/`○`): mínimo 8 caracteres, al menos una letra, al menos
un dígito. Se recalcula en cada keystroke con un `computed`, sin esperar al
submit.

## Perfil y gestión de usuarios

`ProfileView.vue` (`/perfil`) muestra los datos propios y permite cambiar la
contraseña. `UserManagementView.vue` (`/usuarios`) permite crear/listar/
eliminar usuarios. Ambas rutas están detrás del guard de autenticación
(ninguna tiene `meta: { public: true }`).

El botón "Eliminar" de la propia fila en `UserManagementView.vue` está
deshabilitado en la UI (`isCurrentUser(user)`) — defensa en profundidad, ya
que el backend igual rechaza la auto-eliminación con `409`. Lo mismo aplica
al intentar dejar el sistema sin ningún usuario: el backend lo rechaza y el
frontend muestra el mensaje exacto que devuelve (no uno genérico), porque el
punto de ese `409` es explicar con precisión por qué se rechazó la acción.

> **Limitación conocida, heredada del backend:** cambiar la contraseña propia
> no invalida el JWT actual ni ningún otro token emitido antes del cambio —
> siguen siendo válidos hasta su expiración natural. Ver `backend/README.md`
> → `PUT /api/auth/me/password` para el razonamiento completo.

## Verificación

Todo el flujo (CRUD de empleados y beneficios, autocompletado de ciudades,
formateo de moneda, validaciones, perfil y gestión de usuarios) se probó
end-to-end con Playwright contra el backend real (PostgreSQL + Spring Boot
corriendo, sin datos mockeados) — ver `../docs/REPORTE_REFINAMIENTO_COMPLETO.md`
para el detalle de cada escenario y las capturas en `../docs/screenshots/`. No
se agregaron tests unitarios de componentes con Vitest en esta entrega (el
tiempo se priorizó en profundizar la verificación E2E real, que cubre
integración con el backend de una forma que un test de componente aislado no
cubre); queda como posible mejora futura.

**Los toasts se apilan, no reemplazan al anterior** (`useToast.ts`, cola
reactiva con auto-dismiss de 3.2s por toast). Relevante si se automatiza
cualquier flujo que dispare dos acciones con toast de éxito en menos de 3.2s:
esperar genéricamente por `.toast--success` puede resolver sobre un toast
*anterior* que todavía no se cerró, no sobre el de la acción que se acaba de
disparar — hay que esperar por el texto específico de la acción en curso.
