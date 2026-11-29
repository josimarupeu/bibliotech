# Escaneo de dependencias (2026-11-29)

| Parte | Herramienta usada aquí | Por qué | En CI |
|---|---|---|---|
| Backend (Maven) | Consulta de las 73–74 dependencias de `mvnw dependency:list -DincludeScope=runtime` contra la base pública **OSV** (`api.osv.dev/v1/querybatch`, incluye GitHub Advisories) | No hay Trivy ni Docker en la máquina; OWASP Dependency-Check sin API key de NVD tarda horas en descargar la base | Job `seguridad` con **Trivy** (`trivy fs`) |
| Frontend | `npm audit` | — | `npm audit --omit=dev --audit-level=high` |
| E2E | `npm audit` | — | — |

Instalar Trivy localmente: `winget install AquaSecurity.Trivy` y luego `trivy fs --scanners vuln D:\bibliotech`.
OWASP Dependency-Check: `.\mvnw.cmd org.owasp:dependency-check-maven:check -DnvdApiKey=<clave gratuita de nvd.nist.gov>`.

## Hallazgos y acción

### Backend (antes: 6 dependencias afectadas → después: 1)

| Dependencia (versión de Boot 3.5.16) | Avisos | Severidad máx. | Acción | Resultado |
|---|---|---|---|---|
| `tomcat-embed-core` 10.1.55 | 7 (p. ej. CVE-2026-65905, CVE-2026-65637, CVE-2026-55276) | Crítica | `<tomcat.version>10.1.62</tomcat.version>` | Sin avisos |
| `jackson-databind` / `jackson-core` 2.21.4 | 9 + 2 (p. ej. CVE-2026-91777, CVE-2026-89407) | Alta | `<jackson-bom.version>2.21.9</jackson-bom.version>` | Sin avisos |
| `postgresql` 42.7.11 | CVE-2026-54291 | Alta | `<postgresql.version>42.7.15</postgresql.version>` | Sin avisos |
| `log4j-api` 2.24.3 | CVE-2026-49844 | Moderada | `<log4j2.version>2.25.5</log4j2.version>` | Sin avisos |
| `spring-webmvc` 6.2.19 | CVE-2026-47890 (SSE con fragmentos), CVE-2026-47884 (`XsltView`) | Crítica | **Riesgo aceptado temporalmente**: la corrección solo existe en Spring Framework 7.0.9 (Spring Boot 4). BiblioTech no usa Server-Sent Events ni `XsltView`, así que las funciones afectadas no son alcanzables. Plan: migrar a Spring Boot 4 en una rama propia. Registrado en `.trivyignore` para que el CI no lo repita como pendiente. | Aceptado |

Tras los cambios se volvió a ejecutar: OSV → `Dependencias analizadas: 74; con vulnerabilidades: 1` y
`mvnw clean verify` → 44 + 21 pruebas en verde, `All coverage checks have been met`.

### Frontend (`npm audit`)

| Paquetes | Severidad | Dónde | Acción |
|---|---|---|---|
| `glob`, `minimatch` y 14 paquetes que dependen de ellos (`pacote`, `sigstore`, `cacache`, …) | 16 moderadas | Solo dentro de `@angular/cli` (herramienta de desarrollo) | **Riesgo aceptado**: `npm audit --omit=dev` → **0 vulnerabilidades**; nada de esto llega al bundle ni a la imagen Nginx. El arreglo que propone npm es Angular CLI 22, que cambia el ejecutor de pruebas a Vitest y rompe el requisito de Karma. Revisar al migrar de versión mayor. |

### E2E

| Paquete | Severidad | Acción | Resultado |
|---|---|---|---|
| `newman` 6.2.3 (ya es la última) y sus dependencias (`handlebars`, `node-forge`, `lodash`, `@faker-js/faker`, …) | 1 crítica, 12 altas, 6 moderadas | Se **quitó newman de `e2e/package.json`** (no forma parte de la aplicación); se ejecuta aparte con `npx newman` o `npm i -g newman` solo en la máquina que corre las pruebas de API. La "corrección" que sugiere npm (newman 4.6.1) es una versión más antigua, no se aplica. | `npm audit` en e2e → **0 vulnerabilidades** |
