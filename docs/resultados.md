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

Nota: `Invoke-RestMethod` de PowerShell 5.1 no envía el cuerpo en UTF-8 (las tildes producen 400 "JSON no válido"); por eso se usó `curl.exe --data-binary @archivo.json`.
