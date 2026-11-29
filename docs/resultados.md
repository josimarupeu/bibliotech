# Resultados de ejecución — BiblioTech

Todos los números de este archivo salen de ejecuciones reales en la máquina de desarrollo
(Windows 11, PowerShell 5.1). Zona horaria: America/Lima.

## Fase 0 · Entorno (2026-11-29)

| Herramienta | Comando | Resultado |
|---|---|---|
| Java | `java -version` | OpenJDK 21.0.12.1 (Temurin). **No hay JDK 17**: se compila con `maven.compiler.release=17` (bytecode Java 17) |
| Maven | `mvn -v` | Apache Maven 3.9.16 (además se generó el wrapper `mvnw`) |
| Node | `node -v` | v24.20.0 |
| npm | `npm -v` | 11.19.0 |
| Angular CLI | `ng version` | **No instalado globalmente** → se usa el CLI local del proyecto (`npx ng ...`) |
| Git | `git --version` | 2.55.0.windows.5 |
| Chrome | versión de `chrome.exe` | 158.0.8127.37 |
| JMeter | `Get-Command jmeter` | **No instalado** |
| Graphviz | `Get-Command dot` | **No instalado** (los grafos se generan con mermaid-cli) |
| Docker | `Get-Command docker` | **No instalado** |

## Fase 1 · Backend: arranque y prueba de humo (2026-11-29)

Comando: `.\mvnw.cmd -DskipTests package` y `java -jar target\bibliotech-backend-1.0.0.jar`
(perfil por defecto `dev`, H2 en memoria). Log: `No active profile set, falling back to 1 default profile: "dev"` · `Tomcat started on port 8080`.

| Petición (curl.exe) | Código | Respuesta resumida |
|---|---|---|
| POST /api/libros (978001, "Programación Java", "Juan Pérez", 5) | 201 | `{"id":1,...,"ejemplaresDisponibles":5,"estado":"DISPONIBLE"}` |
| POST /api/libros (mismo ISBN) | 409 | `{"mensaje":"Ya existe un libro con el ISBN 978001"}` |
| GET /api/libros | 200 | lista con 1 libro |
| GET /api/libros/999 | 404 | `{"mensaje":"No existe el libro con id 999"}` |
| POST /api/estudiantes (12345678, Ana) | 201 | `estado: ACTIVO` |
| POST /api/prestamos {estudianteId:1, libroId:1} | 201 | préstamo ACTIVO, libro con 4 ejemplares |
| PUT /api/prestamos/1/devolucion | 200 | DEVUELTO, libro con 5 ejemplares |
| PUT /api/prestamos/1/devolucion (otra vez) | 400 | `{"mensaje":"El préstamo ya fue devuelto"}` |
| POST /api/prestamos `{}` | **500** | `{"mensaje":"Error interno del servidor"}` ← **defecto**, ver docs/hallazgos.md |
| OPTIONS /api/libros con Origin http://localhost:4200 | 200 | `Access-Control-Allow-Origin: http://localhost:4200` |

## Fase 2 · Pruebas del backend (2026-11-29)

### `mvnw test` (Surefire, *Test)

```
Tests run: 3,  Failures: 0, Errors: 0 -- mockito.EstudianteServiceTest
Tests run: 6,  Failures: 0, Errors: 0 -- mockito.LibroServiceTest
Tests run: 8,  Failures: 0, Errors: 0 -- mockito.PrestamoServiceTest
Tests run: 8,  Failures: 0, Errors: 0 -- unitarias.CaminoBasicoPrestamoTest
Tests run: 7,  Failures: 0, Errors: 0 -- unitarias.EstudianteReglasTest
Tests run: 10, Failures: 0, Errors: 0 -- unitarias.LibroReglasTest
Tests run: 42, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

### `mvnw clean verify` (Surefire + Failsafe *IT + JaCoCo) — 45,4 s

```
Tests run: 42, Failures: 0, Errors: 0, Skipped: 0            (unitarias + Mockito)
Tests run: 9,  Failures: 0, Errors: 0 -- integracion.LibroControllerIT
Tests run: 7,  Failures: 0, Errors: 0 -- integracion.PrestamoFlujoIT
Tests run: 16, Failures: 0, Errors: 0, Skipped: 0            (integración)
jacoco:check  All coverage checks have been met.
BUILD SUCCESS
```

**Total backend: 58 pruebas en verde.**

### Cobertura JaCoCo (unitarias + integración unidas, excluye `BibliotechApplication` y `config/**`)

Fuente: `backend/target/site/jacoco/jacoco.csv` (reporte HTML en `target/site/jacoco/index.html`).

| Métrica | Cubiertas / total | % |
|---|---|---|
| Líneas | 153 / 162 | **94,4 %** |
| Ramas | 41 / 44 | **93,2 %** |

Clases con menor cobertura y qué falta:

| Clase | Líneas | Ramas | Qué falta y por qué |
|---|---|---|---|
| `model.Prestamo` | 14/18 (77,8 %) | – | Setters `setId`, `setFechaPrestamo`, `setEstudiante`, `setLibro` y el constructor vacío no los llama el código propio: los usa Hibernate por reflexión en otro camino o no se usan. No aportan lógica; no se prueban a propósito. |
| `model.Libro` | 18/21 (85,7 %) | 3/4 | Falta la rama `ejemplaresDisponibles == null` de `getEstado()` (la BD no admite nulos, el servicio tampoco) y getters/setters no usados. |
| `model.Estudiante` | 13/15 (86,7 %) | – | Constructor vacío y `setId` (solo los usa JPA). |
| `service.EstudianteService` | 16/16 (100 %) | 10/12 | No se probó `dni == null` ni `nombre == null` (sí se probaron vacíos/en blanco). Es la mitad nula de un `||`; se podría agregar un caso. |

## Fase 3 · Frontend Angular (2026-11-29)

Angular CLI 20.3.43 / Angular 20.3.35 (se fijó la versión 20 porque Angular 21+ crea los proyectos con Vitest;
la 20 todavía usa Karma + Jasmine con el builder `@angular/build:karma`).

### `npx ng test --watch=false --code-coverage --browsers=ChromeHeadlessCI`

```
Chrome Headless 158.0.0.0 (Windows 10): Executed 29 of 29 SUCCESS (0.387 secs / 0.349 secs)
TOTAL: 29 SUCCESS
Statements   : 100% ( 97/97 )
Branches     : 100% ( 10/10 )
Functions    : 93.54% ( 29/31 )
Lines        : 100% ( 89/89 )
```

| Archivo spec | Pruebas |
|---|---|
| app.spec.ts | 1 |
| libros/libro.service.spec.ts (GET, GET por id, POST) | 3 |
| libros/libros.component.spec.ts | 9 |
| prestamos/estudiante.service.spec.ts (GET, POST) | 2 |
| prestamos/prestamo.service.spec.ts (POST, PUT) | 2 |
| prestamos/prestamos.component.spec.ts | 12 |
| **Total** | **29** |

Funciones al 86,66 % en `prestamos.component.ts`: las dos funciones vacías `error: () => {}` de la carga de
listas no se ejecutan (solo corren si falla el GET de estudiantes/libros).

### `npx ng build` — 8 s

```
main-FIIU57AM.js      | main          | 289.33 kB | 75.81 kB
polyfills-5CFQRCPP.js | polyfills     |  34.59 kB | 11.33 kB
styles-APY3NNEP.css   | styles        | 957 bytes | 957 bytes
                      | Initial total | 324.87 kB | 88.10 kB
Application bundle generation complete. [5.549 seconds]
```

## Fase 4 · E2E (Cypress) y API (Newman) (2026-11-29)

Servidores levantados en segundo plano: `java -jar backend/target/bibliotech-backend-1.0.0.jar` (8080, perfil dev)
y `ng serve` (4200, con proxy `/api` → 8080). Se verificó con `Get-NetTCPConnection` que los puertos eran de esos
procesos y al terminar se detuvieron (0 puertos ocupados).

### `cd e2e; npx cypress run` (Cypress 16.4.0, Electron 43 headless)

```
√ Flujo 1: registra un libro y lo ve en la lista como DISPONIBLE (2019ms)
√ Flujo 1b: con ISBN vacío no se registra y muestra la validación (578ms)
√ Flujo 2: registra un estudiante y nace ACTIVO (672ms)
√ Flujo 3: presta un libro, bajan sus ejemplares y un segundo préstamo sin stock se rechaza (2348ms)
√ Flujo 4: devuelve el préstamo y el libro recupera su ejemplar (544ms)
5 passing (6s)
√  All specs passed!   00:06   Tests 5  Passing 5  Failing 0
```

### `newman run postman/coleccion.json -e postman/entorno.json` (Newman 6.2.3)

```
│ iterations          │  1 │ 0 │
│ requests            │ 20 │ 0 │
│ test-scripts        │ 20 │ 0 │
│ prerequest-scripts  │  2 │ 0 │
│ assertions          │ 41 │ 0 │
total run duration: 1783ms
average response time: 9ms [min: 6ms, max: 27ms, s.d.: 4ms]
```

Segunda ejecución seguida: 20 requests / 41 aserciones / 0 fallos (los ISBN y DNI se generan en cada corrida).

## Fase 5 · Hallazgos y camino básico (2026-11-29)

### Hallazgos (detalle en docs/hallazgos.md)

Antes de corregir — `mvnw verify -Dit.test=HallazgosIT ...`: `Tests run: 5, Failures: 5` (H1: 500 en vez de 400; H2: 201 en vez de 409).

Después de corregir — `.\mvnw.cmd clean verify` (22,6 s):

```
Tests run: 44, Failures: 0, Errors: 0, Skipped: 0     (unitarias + camino básico + Mockito; +2 casos de nulos)
Tests run: 5,  Failures: 0 -- integracion.HallazgosIT
Tests run: 9,  Failures: 0 -- integracion.LibroControllerIT
Tests run: 7,  Failures: 0 -- integracion.PrestamoFlujoIT
Tests run: 21, Failures: 0, Errors: 0, Skipped: 0     (integración)
All coverage checks have been met.   BUILD SUCCESS
```

Cobertura JaCoCo final: **líneas 165/174 = 94,8 %**, **ramas 49/50 = 98,0 %**.

Repetición de E2E y API con el backend corregido:
- `newman run ...`: requests **22** / failed 0 · assertions **45** / failed 0 (incluye regresiones 21 y 22)
- `npx cypress run`: **5 passing**, All specs passed (00:06)

### Verificación de V(G)

Conteo automático de nodos/aristas desde los `.mmd`:

```
grafo_registrarPrestamo: N=15 A=18 P=4 -> A-N+2=5  P+1=5
grafo_devolverLibro:     N=9  A=10 P=2 -> A-N+2=3  P+1=3
```

`CaminoBasicoPrestamoTest` tiene 5 + 3 = 8 métodos (`c1_libroNoExiste` … `c3_devolucionExitosa`), todos en verde.

## Fase 6 · CI/CD, contenedores, rendimiento y seguridad (2026-11-29)

| Elemento | Estado | Evidencia |
|---|---|---|
| Dockerfiles, Compose, `.dockerignore`, `.env.example` | Escritos y revisados | **No construidos aquí: no hay Docker.** El job `docker-build` del CI los construye y hace una prueba de humo con Compose |
| `ci.yml` / `cd.yml` | Escritos (acciones en sus últimas versiones mayores consultadas en la API de GitHub) | **No ejecutados**: el repositorio aún no está en GitHub (no se hizo push) |
| `performance/bibliotech.jmx` | Escrito; XML validado (`[xml]` de PowerShell): setUp 1 hilo, grupos de 20 y 100 hilos, 9 samplers | **No ejecutado: JMeter no está instalado.** Sin promedio/p95/throughput/% error todavía |
| Escaneo backend (OSV) | Antes: 73 dependencias, 6 con avisos → después: 74, **1 con avisos** (`spring-webmvc`, sin arreglo en Boot 3) | `node osv-maven.js deps.txt` |
| `npm audit` frontend | 16 moderadas (todas en `@angular/cli`); `--omit=dev`: **0** | `npm audit` |
| `npm audit` e2e | 19 (1 crítica) por newman → se quitó newman → **0** | `npm audit` |
| Regresión tras actualizar dependencias | `mvnw clean verify` (24,9 s): 44 + 21 pruebas, 0 fallos, cobertura OK | log de Maven |

## Rediseño de la interfaz (rama feature/ui, 2026-11-29)

Cambios: tarjetas con indicadores, buscador de libros, etiquetas de estado de color, préstamo eligiendo
estudiante y libro en listas desplegables, tabla de préstamos con filtro Activos/Todos y botón «Devolver» por fila,
nuevo endpoint `GET /api/prestamos` y datos de ejemplo solo en el perfil `dev` (`config/DatosDemo`).

| Comando | Resultado |
|---|---|
| `.\mvnw.cmd clean verify` | Unitarias + Mockito **45** (Tests run: 45, Failures: 0) · Integración **21** (Failures: 0) · `All coverage checks have been met` · BUILD SUCCESS |
| `npx ng test --watch=false --code-coverage --browsers=ChromeHeadlessCI` | **TOTAL: 35 SUCCESS** · Statements 100 % (123/123) · Branches 92,85 % (13/14) · Functions 94 % (47/50) · Lines 100 % (104/104) |
| `npx cypress run` | **5 passing**, All specs passed (00:05) |
| `npx newman@6 run postman/coleccion.json -e postman/entorno.json` | requests **23** / failed 0 · assertions **47** / failed 0 |

## Hallazgo H3 de concurrencia y CI de E2E/API (rama feature/concurrencia, 2026-11-29)

| Comando | Resultado |
|---|---|
| `mvnw verify -Dit.test=ConcurrenciaPrestamoIT ...` antes de corregir (×3) | 3/3 **en rojo**: `préstamos aprobados ==> expected: <1> but was: <10>` |
| Lo mismo después de `@Version` en `Libro` (×3) | 3/3 **en verde** |
| 10 × `POST /api/prestamos` en paralelo (`curl --parallel`) | `201 x1, 409 x9`; ejemplares finales 0; 1 préstamo guardado |
| `.\mvnw.cmd clean verify` (23,2 s) | Unitarias + Mockito **45** · Integración **23** (ConcurrenciaPrestamoIT 1, HallazgosIT 5, LibroControllerIT 10, PrestamoFlujoIT 7) · `All coverage checks have been met` |
| JaCoCo | Líneas **168/177 = 94,9 %** · Ramas **49/50 = 98,0 %** |
| `npx cypress run` | **5 passing** |
| `npx newman@6 run ...` | requests **23** / assertions **47** / 0 fallos |

`ci.yml` tiene ahora un job **E2E y API (Cypress + Newman)** que levanta backend y frontend en el runner y corre ambas
herramientas, y el escaneo Trivy usa `.trivyignore` para los 2 riesgos aceptados de `spring-webmvc`.
Estos cambios del CI **no se han ejecutado en GitHub** (aún no hay push).

## Rendimiento con JMeter 5.6.3 (rama feature/rendimiento, 2026-11-29)

JMeter descargado de dlcdn.apache.org (apache-jmeter-5.6.3.zip, 86,4 MB, SHA-512 verificado). Detalle en
[performance/README.md](../performance/README.md).

| Escenario | Comando | Resultado |
|---|---|---|
| Realista (libro propio por usuario) | `jmeter -n -t performance/bibliotech.jmx -l ... -e -o performance/reporte-realista` | 7441 peticiones, **0 % error**, prom. 34,2 ms, p95 153 ms, 1059 req/s; usuarios activos máx. 20 y 93 |
| Peor caso (mismo libro) | `... -JlibroCompartido=true` | 51,32 % de error: 409 por bloqueo optimista (ningún 500); GET 0 % error |

Primer intento descartado (rampa de 10 s/20 s): no hubo concurrencia real ("Active: 1"); ver R-03.

Nota: `Invoke-RestMethod` de PowerShell 5.1 no envía el cuerpo en UTF-8 (las tildes producen 400 "JSON no válido"); por eso se usó `curl.exe --data-binary @archivo.json`.
