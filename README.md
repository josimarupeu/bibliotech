# BiblioTech

Sistema de préstamo de libros para el curso **Pruebas y Despliegue del Software** (UPeU, Ingeniería de Sistemas).
Backend Spring Boot 3 + JPA, frontend Angular, y pruebas en todos los niveles: unitarias (JUnit 5), camino
básico, Mockito, integración (MockMvc + H2), frontend (Karma + Jasmine), E2E (Cypress) y API (Postman/Newman).

Resultados reales de cada ejecución: [docs/resultados.md](docs/resultados.md).

## Estructura

```
bibliotech/
├── backend/        Spring Boot 3.5, Java 17 (bytecode), Maven Wrapper
│   └── src/test/java/pe/edu/upeu/bibliotech/{unitarias,mockito,integracion}
├── frontend/       Angular 20 (componentes standalone), Karma + Jasmine
├── e2e/            Cypress 16 (proyecto propio)
├── postman/        coleccion.json (v2.1, 22 requests) y entorno.json
├── performance/    plan JMeter bibliotech.jmx
├── docs/           casos de prueba, camino básico, hallazgos, política de ramas, estrategia, resultados
├── .github/workflows/  ci.yml y cd.yml
└── docker-compose.yml, .env.example
```

## Requisitos

| Herramienta | Versión usada | Nota |
|---|---|---|
| JDK | 17 o superior (probado con 21.0.12) | el pom compila con `release 17` |
| Maven | no es necesario | usar `backend/mvnw` (wrapper) |
| Node.js / npm | 24.20 / 11.19 | Angular 20 admite Node 20.19+, 22.12+, 24 |
| Angular CLI | 20.3 (local del proyecto) | usar `npx ng ...` dentro de `frontend/` |
| Chrome | cualquiera reciente | Karma y Cypress |
| Docker | opcional | para `docker compose` |
| JMeter | opcional (5.6+) | pruebas de rendimiento |

## Cómo ejecutar

### Backend (puerto 8080)

```powershell
cd backend
.\mvnw.cmd spring-boot:run                                   # perfil dev: H2 en memoria, consola en /h2-console
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=postgres"   # PostgreSQL local
```

Perfil `prod`: todo por variables de entorno `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`,
`SPRING_DATASOURCE_PASSWORD`, `APP_CORS_ALLOWED_ORIGINS` y `PORT`; sin consola H2.

Endpoints: `GET/POST /api/libros`, `GET /api/libros/{id}`, `GET/POST /api/estudiantes`,
`POST /api/prestamos`, `PUT /api/prestamos/{id}/devolucion`. Errores: `{"mensaje": "..."}`.

### Frontend (puerto 4200, reenvía `/api` a 8080 con `proxy.conf.json`)

```powershell
cd frontend
npm ci
npx ng serve
```

## Comandos del docente

```powershell
cd backend;  .\mvnw.cmd test          # unitarias + camino básico + Mockito (*Test, Surefire)
cd backend;  .\mvnw.cmd verify        # + integración (*IT, Failsafe) + JaCoCo con regla del 80 %
cd frontend; npx ng test --watch=false --code-coverage            # abre Chrome
cd frontend; npx ng test --watch=false --code-coverage --browsers=ChromeHeadlessCI   # sin ventana (CI)
cd e2e;      npx cypress run          # requiere backend y frontend levantados
newman run postman/coleccion.json -e postman/entorno.json         # requiere backend levantado
```

Si `newman` no está instalado globalmente: `npm i -g newman`, o sin instalar:
`npx -y newman run postman/coleccion.json -e postman/entorno.json`. (Newman se quitó de `e2e/package.json`
por las vulnerabilidades de sus dependencias; ver [docs/seguridad-dependencias.md](docs/seguridad-dependencias.md).)

## Docker, CI/CD y despliegue

- `backend/Dockerfile`: Maven → JRE 17 Alpine con usuario `bibliotech` sin privilegios y healthcheck.
- `frontend/Dockerfile`: Node → Nginx; sirve Angular y reenvía `/api` a `BACKEND_URL`.
- `docker-compose.yml`: `db` (postgres:16 con volumen y healthcheck) → `backend` (perfil prod) → `frontend`.
  Variables en `.env` (copiar de `.env.example`).
- `.github/workflows/ci.yml`: backend, frontend, E2E y API (Cypress + Newman con los servidores levantados en el
  runner), SonarCloud, construcción de imágenes + prueba de humo con Compose, y escaneo de dependencias
  (Trivy con `.trivyignore` + npm audit).
- `.github/workflows/cd.yml`: con etiqueta `vX.Y.Z` o merge a `main` publica en GHCR y llama a los deploy hooks de Render.
- Guía paso a paso (GitHub, SonarCloud, Render, Docker local, JMeter): [docs/despliegue.md](docs/despliegue.md).

Reportes: `backend/target/site/jacoco/index.html` y `frontend/coverage/frontend/index.html`.

## Decisiones donde la instrucción chocó con la herramienta real

| Instrucción | Qué se hizo y por qué |
|---|---|
| Java 17 | En la máquina solo hay JDK 21. Se compila con `maven.compiler.release=17` (el bytecode y la API son de Java 17); CI usa Java 17 real. |
| `@MockBean` | Deprecado desde Spring Boot 3.4. Se usa `@MockitoBean` (`org.springframework.test.context.bean.override.mockito`). |
| `ng test` con Karma | Angular 21+ crea proyectos con Vitest. Se fijó **Angular CLI 20** (`npx -p @angular/cli@20 ng new`), que genera Karma + Jasmine con el builder `@angular/build:karma`. |
| `ng` global | No estaba instalado; se usa el CLI local (`npx ng`). Para instalarlo: `npm i -g @angular/cli@20`. |
| `npm install` en el `ng new` | npm 11 bloquea `--allow-scripts` en instalaciones de proyecto; se ejecutó `npm install` a mano. |
| mermaid-cli | npm 11 no descarga el Chrome de Puppeteer; se usa el Chrome instalado vía `docs/puppeteer-config.json`. |
| Mockito | En JDK 21+ Mockito avisa que pronto no podrá auto-adjuntarse. Se carga como agente (`-javaagent` en Surefire y Failsafe, con la ruta que expone `dependency:properties`), así el aviso desaparece. |
| `Invoke-RestMethod` | PowerShell 5.1 no envía el cuerpo en UTF-8 (las tildes dan 400). Usar `curl.exe --data-binary @archivo.json`. |

## Documentación

- [Casos de prueba RN-01](docs/casos_prueba_RN01.csv) (también `.xlsx`)
- [Camino básico](docs/camino-basico.md) con grafos PNG y fuentes `.mmd`
- [Hallazgos](docs/hallazgos.md)
- [Política de ramas](docs/politica-ramas.md)
- [Estrategia de entrega](docs/estrategia-entrega.md)
- [Despliegue](docs/despliegue.md)
- [Escaneo de dependencias](docs/seguridad-dependencias.md)
- [Resultados](docs/resultados.md)
