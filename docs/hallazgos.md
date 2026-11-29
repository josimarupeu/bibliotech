# Hallazgos (defectos reales encontrados con pruebas)

Proceso seguido: 1) escribir la prueba que describe el comportamiento correcto, 2) ejecutarla y verla
**fallar** contra el código existente, 3) corregir, 4) dejar la prueba como **regresión en verde**.
Pruebas: `backend/src/test/java/pe/edu/upeu/bibliotech/integracion/HallazgosIT.java` y los requests 21–22 de
`postman/coleccion.json`.

---

## H1 · Préstamo con ids nulos devuelve 500 (Error interno) en vez de 400

| Campo | Detalle |
|---|---|
| Severidad | Media (un error del cliente se reporta como fallo del servidor; ensucia logs y monitoreo) |
| Cómo se detectó | En la prueba de humo de la Fase 1 (`curl -d '{}' POST /api/prestamos` → **500**). Se formalizó en `HallazgosIT.h1_prestamoSinIds_debeResponder400` |
| Pasos | `POST /api/prestamos` con cuerpo `{}` o `{"estudianteId":1}` |
| Esperado | 400 `{"mensaje":"El id del ... es obligatorio"}` |
| Obtenido (antes) | 500 `{"mensaje":"Error interno del servidor"}` |
| Causa | `PrestamoRequest` no validaba nada; `libroId == null` llegaba a `libroRepository.findById(null)`, que lanza `InvalidDataAccessApiUsageException` ("The given id must not be null"). Esa excepción no es de negocio y la capturaba el manejador genérico como 500. |
| Corrección | `@NotNull` en los campos de `PrestamoRequest` + `@Valid` en `PrestamoController` + handler de `MethodArgumentNotValidException` en `ManejadorErrores` (devuelve el primer error por nombre de campo, orden determinista). La validación ocurre **antes** del servicio, así que `registrarPrestamo()` y su grafo (V(G)=5) no cambian. |

## H2 · ISBN con espacios se acepta como un libro distinto (y se guarda con espacios)

| Campo | Detalle |
|---|---|
| Severidad | Media (rompe RN-01 "ISBN único": se puede duplicar un libro) |
| Cómo se detectó | Prueba de partición/valor límite sobre el ISBN: `HallazgosIT.h2_isbnConEspacios_esDuplicado` |
| Pasos | Registrar `978001` y luego `" 978001 "` |
| Esperado | 409 en el segundo registro |
| Obtenido (antes) | **201**: se creó un segundo libro con ISBN `" 978001 "` |
| Causa | `LibroService` comprobaba `isBlank()` pero usaba el texto sin normalizar en `existsByIsbn` y al guardar. |
| Corrección | Se aplica `strip()` a ISBN, título y autor antes de validar, consultar duplicados y guardar. Lo mismo para DNI y nombre en `EstudianteService` (H2c: antes `" 70123456 "` devolvía 400 por formato; ahora es el mismo DNI y da 409). |

---

## Salida en rojo (antes de corregir) — 2026-11-29

Comando: `.\mvnw.cmd verify -Dit.test=HallazgosIT -Dtest=NoExiste -Dsurefire.failIfNoSpecifiedTests=false -Djacoco.skip=true`

```
[ERROR] Tests run: 5, Failures: 5, Errors: 0, Skipped: 0 <<< FAILURE! -- in pe.edu.upeu.bibliotech.integracion.HallazgosIT
[ERROR] HallazgosIT.h2b_camposSeGuardanNormalizados   JSON path "$.isbn" expected:<978777> but was:< 978777 >
[ERROR] HallazgosIT.h2_isbnConEspacios_esDuplicado    Status expected:<409> but was:<201>
[ERROR] HallazgosIT.h1b_prestamoSinEstudiante_...     Status expected:<400> but was:<404>
[ERROR] HallazgosIT.h1_prestamoSinIds_debeResponder400 Status expected:<400> but was:<500>
[ERROR] HallazgosIT.h2c_dniConEspacios_esDuplicado    Status expected:<409> but was:<400>
```

Nota honesta: en la primera versión `h1b` enviaba `{"libroId":1}` y obtuvo 404 (el libro 1 no existía y esa
decisión se evalúa antes), no un 500. Se reescribió como `{"estudianteId":1}` (sin libro), que es el caso que sí
llega a `findById(null)` (la misma causa que `h1` con `{}`). Esa variante reescrita solo se ejecutó ya con la
corrección aplicada; el 500 de la causa raíz quedó demostrado por `h1` y por la prueba de humo con curl.

## Salida en verde (después de corregir)

Comando: `.\mvnw.cmd clean verify`

```
Tests run: 5, Failures: 0, Errors: 0 -- in pe.edu.upeu.bibliotech.integracion.HallazgosIT
Tests run: 21, Failures: 0, Errors: 0, Skipped: 0   (integración)
Tests run: 44, Failures: 0, Errors: 0, Skipped: 0   (unitarias + Mockito)
All coverage checks have been met.  BUILD SUCCESS
```

Newman con los requests de regresión:

```
21 Regresión H1: préstamo con cuerpo vacío (400, antes 500)  POST [400 Bad Request]  √ Código de estado 400
22 Regresión H2: ISBN con espacios es duplicado (409)        POST [409 Conflict]     √ Código de estado 409
requests 22 / failed 0 · assertions 45 / failed 0
```

---

## Riesgo identificado y NO verificado: dos préstamos simultáneos del último ejemplar

`registrarPrestamo` lee `ejemplaresDisponibles`, decide y luego escribe, sin bloqueo ni `@Version`. Dos
peticiones concurrentes podrían leer ambas `1` y dejar el stock en `0` con dos préstamos (o en `-1`). No se
escribió aún la prueba concurrente (hilos + `CountDownLatch` sobre `@SpringBootTest`), así que **no se afirma**
que ocurra. Corrección propuesta: `@Version` en `Libro` (bloqueo optimista → 409) o
`@Lock(PESSIMISTIC_WRITE)` en la consulta del libro.
