# Capturas para el informe (2026-11-29)

Todas salen de ejecuciones reales. Las páginas se capturaron con Chrome en modo *headless*
(`chrome --headless=new --screenshot=...`). Las de consola (08–15) muestran el **log real** guardado en
`docs/evidencias/*.txt`, filtrado a las líneas de resumen; el encabezado de cada una indica el comando y la fecha.

| Archivo | Qué muestra | Origen |
|---|---|---|
| 01_app_catalogo_libros.png | Pantalla 1 `/libros`: indicadores, formulario y tabla con estados | `http://localhost:4200/libros` |
| 02_app_prestamos.png | Pantalla 2 `/prestamos`: listas desplegables, préstamos con botón Devolver, disponibilidad | `http://localhost:4200/prestamos` |
| 03_jacoco_resumen.png | JaCoCo total: 95 % instrucciones, 98 % ramas (1 de 50 sin cubrir), 168/177 líneas | `backend/target/site/jacoco/index.html` |
| 04_jacoco_service.png | Paquete `service` al 100 % (PrestamoService, LibroService, EstudianteService) | JaCoCo |
| 05_cobertura_angular.png | Cobertura Angular: 100 % statements y líneas, 92,85 % ramas | `frontend/coverage/frontend/index.html` |
| 06_github_actions_ci.png | CI en GitHub Actions: 6 jobs en verde (backend, frontend, E2E/API, SonarCloud, Docker, seguridad) | run 46323397999 |
| 07_github_actions_cd.png | CD: imágenes publicadas en GHCR | run 46323398028 |
| 08_consola_mvn_test.png | `mvnw test`: 45 pruebas, BUILD SUCCESS | evidencias/mvn_test.txt |
| 09_consola_mvn_verify.png | `mvnw clean verify`: 45 + 23 pruebas, `All coverage checks have been met` | evidencias/mvn_verify.txt |
| 10_consola_ng_test.png | `ng test`: TOTAL 35 SUCCESS y resumen de cobertura | evidencias/ng_test.txt |
| 11_consola_cypress.png | `cypress run`: 5 flujos en verde | evidencias/cypress_run.txt |
| 12_consola_newman.png | `newman run`: 23 requests, 47 aserciones, 0 fallos | evidencias/newman_run.txt |
| 13_hallazgos_H1_H2_rojo.png | H1 (500 en vez de 400) y H2 (201 en vez de 409) antes de corregir | evidencias/H1_H2_antes_correccion.txt |
| 14_hallazgo_H3_rojo.png | H3: 10 préstamos aprobados con 1 ejemplar, antes de corregir | evidencias/H3_antes_correccion.txt |
| 15_hallazgo_H3_verde.png | H3 en verde tras el bloqueo optimista | evidencias/H3_despues_correccion.txt |

También sirven: `docs/grafo_registrarPrestamo.png` y `docs/grafo_devolverLibro.png` (camino básico).

Pendientes (dependen de configuración en tus cuentas o de JMeter): quality gate de SonarCloud, app en Render con
HTTPS, protección de `main`, PR aprobados y reporte de JMeter.
