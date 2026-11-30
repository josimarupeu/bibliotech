# Guía de despliegue y configuración externa

Estos pasos se hacen en páginas web con tu cuenta (GitHub, SonarCloud, Render); no los puede hacer el código.
Orden recomendado: 1 → 2 → 3 → 4.

---

## 1. GitHub: repositorio, protección de `main` y 3 Pull Requests

### 1.1 Subir el repositorio

```powershell
cd D:\bibliotech
gh repo create bibliotech --public --source . --remote origin
git push -u origin main
git push -u origin develop
```

(Sin `gh`: crea el repositorio vacío en github.com → *New repository* y luego
`git remote add origin https://github.com/<usuario>/bibliotech.git`.)

### 1.2 Proteger `main` (y `develop`)

GitHub → repositorio → **Settings → Rules → Rulesets → New ruleset → New branch ruleset**:

1. Nombre: `proteger-main`; *Enforcement status*: **Active**.
2. *Target branches* → **Add target → Include by pattern** → `main` (repite luego para `develop`).
3. Marca:
   - **Restrict deletions**
   - **Block force pushes**
   - **Require a pull request before merging** → *Required approvals*: **1**; marca *Dismiss stale approvals* y *Require conversation resolution*.
   - **Require status checks to pass** → *Add checks*: `Backend (mvn verify)`, `Frontend (ng test + ng build)`,
     `SonarCloud (quality gate)`, `Docker build (validación, sin publicar)`. (Los nombres aparecen después de la primera ejecución del CI.)
4. **Create**. Agrega a tu compañero en *Settings → Collaborators* para que pueda revisar.

### 1.3 Tres PR para que los revise un compañero

Ideas de PR pequeños y reales (cada uno desde `develop`):

| PR | Rama | Contenido |
|---|---|---|
| 1 | `feature/concurrencia-prestamos` | Prueba concurrente del último ejemplar + `@Version` en `Libro` (riesgo H3 de docs/hallazgos.md) |
| 2 | `feature/listar-prestamos` | `GET /api/prestamos` + prueba de integración + request en Postman |
| 3 | `release/1.0.0` → `main` | PR de `develop` a `main` para publicar la versión 1.0.0 |

```powershell
git checkout develop
git checkout -b feature/listar-prestamos
# ... cambios + pruebas ...
git add -A
git commit -m "Listar préstamos: endpoint GET /api/prestamos con pruebas"
git push -u origin feature/listar-prestamos
gh pr create --base develop --title "Listar préstamos" --body-file .github/pull_request_template.md --reviewer <usuario-del-compañero>
```

El compañero revisa en *Files changed*, comenta y pulsa **Review changes → Approve**. Con el CI en verde se
fusiona con **Create a merge commit**. Para la versión: PR `develop → main`, y tras el merge
`git tag v1.0.0; git push origin v1.0.0`.

---

## 2. SonarCloud (quality gate)

1. Entra a <https://sonarcloud.io> → **Log in with GitHub**.
2. **+ → Analyze new project → Import an organization** → elige tu cuenta de GitHub e instala la app de
   SonarCloud solo para el repositorio `bibliotech`. Plan **Free** (repositorio público).
3. La *organization key* debe ser igual a tu usuario de GitHub (el CI usa `github.repository_owner`). Si es distinta,
   cámbiala en `.github/workflows/ci.yml` (`-Dsonar.organization=` y `-Dsonar.projectKey=`).
4. Selecciona el proyecto `bibliotech` → **Set up**. En **Administration → Analysis Method**, **desactiva
   Automatic Analysis** (si no, choca con el análisis desde GitHub Actions).
5. **My Account → Security → Generate token** (nombre `github-actions`). Cópialo.
6. GitHub → repositorio → **Settings → Secrets and variables → Actions → New repository secret**:
   `SONAR_TOKEN` = el token.
7. (Opcional) En SonarCloud, **Quality Gates**: usa *Sonar way* (cobertura de código nuevo ≥ 80 %).
8. Haz un push: el job `SonarCloud (quality gate)` espera el resultado (`sonar.qualitygate.wait=true`) y falla si el gate no pasa.

---

## 3. Despliegue gratuito con HTTPS en Render

Arquitectura: **Render PostgreSQL** (gestionada) ← **backend** (imagen GHCR) ← **frontend** (imagen GHCR con Nginx
que reenvía `/api` al backend). El navegador solo habla con el frontend, así que no hay problemas de CORS; aun
así el backend acepta los orígenes de `APP_CORS_ALLOWED_ORIGINS`.

### 3.1 Publicar las imágenes por primera vez

Haz merge a `main` (o crea la etiqueta `v1.0.0`). El workflow **CD** publica:
`ghcr.io/<usuario>/bibliotech-backend:<versión>` y `…-frontend:<versión>` (más `latest`). El paso de
despliegue mostrará una advertencia porque aún no existen los hooks: es normal.

En GitHub → tu perfil → **Packages** → cada paquete → **Package settings → Change visibility → Public**
(así Render puede descargarlas sin credenciales). Si prefieres privado, en Render agrega una *Registry Credential*
con un token de GitHub con permiso `read:packages`.

### 3.2 Opción rápida: Blueprint (`render.yaml`) — recomendada

El repositorio trae `render.yaml`, que crea la base `bibliotech-db` y los servicios `bibliotech-backend` y
`bibliotech-frontend` (plan Free). Las credenciales de la base las genera Render y se pasan al backend con
`fromDatabase` (`DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`): **no hay que copiar contraseñas**.

1. <https://dashboard.render.com> → inicia sesión con GitHub y autoriza el acceso al repositorio `bibliotech`.
2. **New → Blueprint** → elige `josimarupeu/bibliotech` (rama `main`) → Render lee `render.yaml`.
3. Te pide `BACKEND_URL` para el frontend: escribe `https://bibliotech-backend.onrender.com`. Si Render le asigna
   otro nombre al backend (por ejemplo con sufijo), corrígelo después en *bibliotech-frontend → Environment*.
4. **Apply**. Espera a que la base y los dos servicios queden en *Live*.
5. Prueba `https://<backend>.onrender.com/api/libros` y `https://<frontend>.onrender.com/libros`.

Luego sigue con [3.5 Deploy hooks](#35-deploy-hooks-para-el-cd). Las secciones siguientes (base y servicios
creados a mano) son la alternativa si no usas el Blueprint.

### 3.2b Alternativa manual: base de datos

Render → **New → Postgres** → nombre `bibliotech-db`, región la misma que usarás para los servicios, plan **Free**.
Al crearse, en *Connections* copia **Hostname** (interno), **Port**, **Database**, **Username** y **Password**.
(Revisa la vigencia del plan gratuito de Postgres en Render: suele caducar a los 30 días.)

### 3.3 Backend

Render → **New → Web Service → Existing image** → `ghcr.io/<usuario>/bibliotech-backend:latest`

- Nombre: `bibliotech-backend` · Plan **Free** · *Health Check Path*: `/actuator/health`
- Variables de entorno:

| Variable | Valor |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `prod` |
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://<hostname-interno>:5432/<database>` (formato JDBC, no el `postgresql://…` que muestra Render) |
| `SPRING_DATASOURCE_USERNAME` | usuario de la BD |
| `SPRING_DATASOURCE_PASSWORD` | contraseña de la BD |
| `APP_CORS_ALLOWED_ORIGINS` | `https://bibliotech-frontend.onrender.com` |

Render inyecta `PORT` y la aplicación lo usa (`server.port: ${PORT:8080}`). Prueba:
`https://bibliotech-backend.onrender.com/api/libros` → `[]`.

### 3.4 Frontend

Render → **New → Web Service → Existing image** → `ghcr.io/<usuario>/bibliotech-frontend:latest`

| Variable | Valor |
|---|---|
| `BACKEND_URL` | `https://bibliotech-backend.onrender.com` (sin `/` final) |

Nginx escucha en el `PORT` que da Render y reenvía `/api/` a `BACKEND_URL` (con SNI para HTTPS).
Abre `https://bibliotech-frontend.onrender.com/libros`.

### 3.5 Deploy hooks para el CD

En cada servicio: **Settings → Deploy Hook → copiar URL**. En GitHub → *Settings → Secrets → Actions*:

- `RENDER_DEPLOY_HOOK_BACKEND` = hook del backend
- `RENDER_DEPLOY_HOOK_FRONTEND` = hook del frontend

Desde ahora cada merge a `main` o etiqueta `vX.Y.Z` publica las imágenes y llama a los hooks con
`&imgURL=ghcr.io/…:<versión>`, así Render despliega exactamente esa versión.

Nota: los servicios gratuitos se duermen tras ~15 min sin tráfico; la primera petición tarda cerca de un minuto.

---

## 4. Probar Docker localmente (si instalas Docker Desktop)

```powershell
winget install Docker.DockerDesktop      # luego reinicia sesión y abre Docker Desktop
cd D:\bibliotech
copy .env.example .env                   # cambia POSTGRES_PASSWORD
docker compose up -d --build
docker compose ps                        # db y backend deben verse "healthy"
curl.exe http://localhost:8080/actuator/health
curl.exe http://localhost:8081/api/libros    # pasa por Nginx del frontend
start http://localhost:8081
docker compose logs -f backend
docker compose down                      # agrega -v para borrar también los datos
```

Comprobaciones para el informe: `docker images | Select-String bibliotech` (tamaño de las imágenes),
`docker compose exec backend whoami` → `bibliotech` (usuario sin privilegios).

---

## 5. JMeter (no instalado en la máquina de desarrollo)

```powershell
winget install --id Apache.JMeter        # o descargar el zip de https://jmeter.apache.org y descomprimir
# con el backend levantado (mvnw spring-boot:run):
cd D:\bibliotech
jmeter -n -t performance/bibliotech.jmx -l performance/resultados/resultados.jtl -e -o performance/reporte
start performance\reporte\index.html
```

En el reporte HTML: *Statistics* da por petición **Average**, **95th pct**, **Throughput** y **Error %**.
Contra Render: `-Jprotocol=https -Jhost=bibliotech-backend.onrender.com -Jport=443`.
