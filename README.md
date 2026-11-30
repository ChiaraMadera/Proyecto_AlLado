# AlLado

> Plataforma de trabajo vecinal: conecta a quien necesita resolver una tarea con los profesionales de su propia zona.

![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.5-6DB33F)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-Flyway-336791)
![Next.js](https://img.shields.io/badge/Next.js-16-black)
![Expo](https://img.shields.io/badge/Expo-SDK%2057-000020)
![Tests](https://img.shields.io/badge/backend%20tests-218%20OK-brightgreen)

Proyecto integrador de **Práctica Profesionalizante II** — Tecnicatura en Desarrollo de Software, Universidad Provincial de Córdoba. Desarrollado en equipo durante todo el año bajo el modelo **Software Factory**, con sprints de Scrum.



---

## Índice

- [¿Qué es AlLado?](#qué-es-allado)
- [Funcionalidades](#funcionalidades)
- [Arquitectura](#arquitectura)
- [Estructura del repositorio](#estructura-del-repositorio)
- [Cómo levantarlo en local](#cómo-levantarlo-en-local)
- [Testing](#testing)
- [Documentación](#documentación)
- [Metodología de trabajo](#metodología-de-trabajo)
- [Estado del proyecto](#estado-del-proyecto)
- [Equipo](#equipo)

---

## ¿Qué es AlLado?

AlLado apuesta por la **proximidad**: le da visibilidad a técnicos, artesanos y profesionales independientes del barrio, y les permite a los vecinos resolver necesidades cotidianas rápido y con confianza.

### La dinámica de "postulación inversa"

En vez de que el trabajador busque ofertas, **la necesidad sale a buscar al trabajador**:

1. **El Empleador publica una necesidad** — p. ej. _"Necesito reparar una persiana este sábado"_ — con ubicación, modalidad, rango salarial estimado y **etiquetas de especialidad**.
2. **El sistema avisa dentro de la app** a los Trabajadores cuyas especialidades coinciden.
3. **El Trabajador se postula** con un mensaje y su remuneración pretendida.
4. **El Empleador compara, selecciona y, al terminar, valora** al profesional. Esa valoración alimenta su reputación en la comunidad.

```
PENDIENTE ──► SELECCIONADA ──► COMPLETADA
    │               │
    ├──► RECHAZADA ◄┤
    └──► RETIRADA ◄─┘   (retiro por el trabajador)
```

### Roles

| Rol | Qué puede hacer |
|---|---|
| **Visitante** | Registrarse, iniciar sesión y recuperar contraseña |
| **Empleador** | Publicar oportunidades, gestionar postulaciones, guardar favoritos, valorar; con PRO: ofertas ilimitadas, perfil empresarial y publicidad |
| **Trabajador** | Postularse, armar su perfil, disponibilidad y preferencias, ver sus estadísticas; con PRO: portafolio y Propuestas PRO |
| **Administrador** | Moderación, gestión de usuarios y etiquetas, verificación de aportes y empresas, métricas globales |

Detalle completo y matriz de capacidades en [`Especificaciones/Roles Principales.md`](Especificaciones/Roles%20Principales.md).

---

## Funcionalidades

- 🔐 Registro, login con **JWT**, logout con revocación de token y recuperación de contraseña
- 📋 Oportunidades laborales con filtros por texto, modalidad y etiquetas (plan Básico: 3 por mes · PRO: ilimitadas)
- 📨 Postulaciones con máquina de estados e historial inmutable
- ⭐ Valoraciones y reseñas (1 a 5 estrellas)
- 🏷️ Taxonomía de especialidades (etiquetas)
- ❤️ Favoritos, 🔔 notificaciones in-app, 💬 foro vecinal y comunicados institucionales
- 💳 Suscripciones, aportes y donaciones con verificación administrativa
- 📊 Panel de estadísticas del trabajador y panel de métricas para administración
- 🚩 Reportes de comportamiento inapropiado con flujo de moderación

---

## Arquitectura

```
┌──────────────────────┐     ┌──────────────────────┐
│  Web (Next.js 16)    │     │  Mobile (Expo 57)    │
│  Frontend/al_lado-app│     │  Frontend/al-lado-   │
│                      │     │  mobile              │
└──────────┬───────────┘     └──────────┬───────────┘
           │        REST + JWT          │
           └─────────────┬──────────────┘
                         ▼
          ┌──────────────────────────────┐
          │  Backend · Spring Boot 3.2   │
          │  controller → service →      │
          │  repository  (+ DTO/mappers) │
          └──────────────┬───────────────┘
                         ▼
               ┌───────────────────┐
               │ PostgreSQL+Flyway │
               └───────────────────┘
```

| Capa | Tecnologías |
|---|---|
| **Backend** | Java 21, Spring Boot 3.2.5, Spring Security + JWT (jjwt), Spring Data JPA / Hibernate, Flyway, Lombok, springdoc-openapi, Maven |
| **Base de datos** | PostgreSQL (DBeaver para inspección) |
| **Web** | Next.js 16, React 19, TypeScript, Tailwind CSS 4, TanStack Query, React Hook Form + Zod, Axios |
| **Mobile** | Expo SDK 57, React Native, Expo Router, TypeScript, SecureStore |
| **Testing** | JUnit 5, Mockito, MockMvc, JaCoCo · Vitest, Testing Library, Playwright + axe-core · Jest · Postman |

**Decisiones de diseño destacadas** (más detalle en [`Backend/README.md`](Backend/README.md)):

- Herencia `JOINED`: `Usuario` → `Trabajador` / `Empleador` / `Administrador`.
- DTOs para no exponer entidades; mappers manuales.
- Control de **titularidad**: cada recurso exige ser su dueño o `ADMIN`, además de `@PreAuthorize` por rol.
- Cupo mensual del plan Básico protegido con bloqueo pesimista.
- Postulaciones sin borrado físico: el historial no se pierde.

---

## Estructura del repositorio

```
Proyecto_AlLado/
├── Backend/                 API REST (Spring Boot) — ver Backend/README.md
├── Frontend/
│   ├── al_lado-app/         App web (Next.js) — ver su README
│   └── al-lado-mobile/      App móvil (Expo) — ver su README
├── datos/                   Esquema SQL y seed de pruebas
├── Diseño/                  Diagramas UML (PlantUML), diseño de la API, bocetos Figma/Penpot
├── Especificaciones/        Requerimientos, historias de usuario, roles, modelo de negocio, backlog
├── Testing/                 Plan de pruebas, guías, E2E y accesibilidad
├── plan_de_pruebas/         Informe de resultados y evidencias por caso de prueba
└── Postman_Collection.json  Colección para probar la API
```

---

## Cómo levantarlo en local

### Requisitos

- JDK 21 y Maven 3.9+
- PostgreSQL (local o en Docker)
- Node.js LTS y npm
- (Mobile) Expo Go en el teléfono o un emulador

### 1. Base de datos

```bash
docker run --name al_lado_db -e POSTGRES_PASSWORD=postgres \
  -e POSTGRES_DB=al_lado_db -p 5432:5432 -d postgres
```

Flyway crea el esquema al iniciar el backend. Para cargar datos de prueba, ejecutá [`datos/seed_tc_db_005.sql`](datos/seed_tc_db_005.sql) sobre una base de pruebas.

### 2. Backend → `http://localhost:8080`

```bash
cd Backend
# Definí en tu entorno las variables de .env.example (DB_URL, DB_USERNAME, DB_PASSWORD, JWT_SECRET...)
SPRING_PROFILES_ACTIVE=dev mvn spring-boot:run
```

Swagger UI: `http://localhost:8080/swagger-ui.html`

### 3. Web → `http://localhost:3000`

```bash
cd Frontend/al_lado-app
npm install
NEXT_PUBLIC_API_URL=http://localhost:8080 npm run dev
```

### 4. Mobile

```bash
cd Frontend/al-lado-mobile
npm install
# En un teléfono físico usá la IP de tu PC en la misma red WiFi
EXPO_PUBLIC_API_URL=http://192.168.1.10:8080 npx expo start
```

---

## Testing

| Parte | Comando | Qué cubre |
|---|---|---|
| Backend | `mvn -f Backend/pom.xml verify` | Unitarios (Mockito) y slices MockMvc con seguridad real. **218 tests, 0 fallos** (29/10/2026). Cobertura JaCoCo en `Backend/target/site/jacoco/` |
| Web | `npm test` (en `al_lado-app`) | Vitest + Testing Library |
| Web E2E | Playwright (ver [`Testing/`](Testing)) | Recorridos completos y accesibilidad con axe-core |
| Mobile | `npm test` (en `al-lado-mobile`) | Jest + Testing Library |
| API | [`Postman_Collection.json`](Postman_Collection.json) | Casos positivos, negativos, límites y seguridad |

El plan de pruebas, la planilla de casos y el informe de resultados con evidencias están en [`Testing/`](Testing) y [`plan_de_pruebas/`](plan_de_pruebas).

---

## Documentación

| Tema | Dónde |
|---|---|
| Visión y alcance funcional | [`Especificaciones/Proyecto AlLado.md`](Especificaciones/Proyecto%20AlLado.md) · [`Alcance_Plataformas.md`](Especificaciones/Alcance_Plataformas.md) |
| Requerimientos e historias de usuario | [`Requerimientos Funcionales .md`](Especificaciones/Requerimientos%20Funcionales%20.md) · [`Historia de usuario.md`](Especificaciones/Historia%20de%20usuario.md) |
| Modelo de negocio | [`Modelo de negocio.md`](Especificaciones/Modelo%20de%20negocio.md) |
| Referencia de la API | [`Backend/README.md`](Backend/README.md) · [`Diseño de la API REST.md`](Diseño/Diagramas/Dise%C3%B1o%20de%20la%20API%20REST.md) |
| Diagramas UML | [`Diseño/Diagramas/`](Diseño/Diagramas) (clases, DTO, secuencia, actividad, casos de uso) |
| Rutas de la web | [`Frontend/al_lado-app/README.md`](Frontend/al_lado-app/README.md) |

---

## Metodología de trabajo

El proyecto se desarrolló bajo el modelo **Software Factory**: el equipo trabajó como una pequeña fábrica de software, siguiendo el ciclo completo de un producto real — relevamiento y especificación de requerimientos, diseño, desarrollo, testing y documentación — con roles y entregables definidos.

La gestión se organizó en **sprints de Scrum** a lo largo del año:

- **Primer cuatrimestre:** análisis, diseño de la arquitectura, modelo de entidades y backend.
- **Segundo cuatrimestre:** desarrollo del frontend web y mobile, integración con la API y testing.

El backlog y las historias de usuario están en [`Especificaciones/Issues_Backlog.md`](Especificaciones/Issues_Backlog.md) y [`Especificaciones/Historia de usuario.md`](Especificaciones/Historia%20de%20usuario.md).

---

## Estado del proyecto

| Aplicación | Estado |
|---|---|
| Backend | ✅ Soportado |
| Web | ✅ Soportada (visitante, trabajador, empleador y admin) |
| Mobile | ✅ Soportada (trabajador, empleador y admin) |

**Limitaciones conocidas**

- La verificación de email genera el token, pero **todavía no se envía por correo** (se devuelve en la respuesta del registro).
- Las notificaciones son **in-app** y se basan en coincidencia de etiquetas; no hay push, SMS ni filtro por radio geográfico.

---

## Equipo

- Chiara Madera
- Silvio Riveros
- Julio Lasa
- Williams Gonzalez
