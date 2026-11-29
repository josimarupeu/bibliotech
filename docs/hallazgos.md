# Hallazgos (defectos reales encontrados con pruebas)

Proceso seguido: 1) escribir la prueba que describe el comportamiento correcto, 2) ejecutarla y verla
**fallar** contra el código existente, 3) corregir, 4) dejar la prueba como **regresión en verde**.
Pruebas: `integracion/HallazgosIT.java` (H1, H2), `integracion/ConcurrenciaPrestamoIT.java` (H3) y los
requests 21–22 de `postman/coleccion.json`.

| Id | Defecto | Severidad | Estado |
|---|---|---|---|
| H1 | Préstamo con ids nulos → 500 | Media | Corregido, regresión en verde |
| H2 | ISBN/DNI con espacios se aceptan como distintos | Media | Corregido, regresión en verde |
| H3 | Préstamos simultáneos del último ejemplar: se aprueban todos | Alta | Corregido, regresión en verde |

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

## H3 · Préstamos simultáneos del último ejemplar: se aprueban todos

| Campo | Detalle |
|---|---|
| Severidad | **Alta** (rompe RN-03: se prestan más ejemplares de los que existen) |
| Cómo se detectó | Prueba de concurrencia `integracion/ConcurrenciaPrestamoIT`: 10 hilos, cada uno con un estudiante ACTIVO distinto, llaman a `registrarPrestamo()` en el mismo instante (`CyclicBarrier`) sobre un libro con **1** ejemplar |
| Esperado | 1 préstamo aprobado, 9 rechazados, stock final 0 |
| Obtenido (antes) | **10 préstamos aprobados de 10** (en 3 de 3 corridas) |
| Causa | Condición de carrera *leer → decidir → escribir*: las 10 transacciones leen `ejemplaresDisponibles = 1` antes de que ninguna guarde, todas pasan la decisión D2 y todas escriben `0` (actualización perdida). |
| Corrección | **Bloqueo optimista**: campo `@Version long version` en `Libro` (con `@ColumnDefault("0")` para poder agregarlo a una tabla PostgreSQL con datos). Hibernate actualiza con `... where id = ? and version = ?`; la primera transacción gana y las demás reciben `ObjectOptimisticLockingFailureException`, que `ManejadorErrores` devuelve como **409** "El libro fue modificado por otra operación al mismo tiempo; intente de nuevo". |
| Por qué optimista y no `SELECT … FOR UPDATE` | No cambia el código de `registrarPrestamo()` (su grafo y V(G) = 5 siguen iguales), no bloquea filas mientras dura la transacción y en una biblioteca los choques por el mismo libro son raros. El costo: el perdedor debe reintentar. |

### Salida en rojo (antes de corregir)

Comando (3 veces): `.\mvnw.cmd verify -Dit.test=ConcurrenciaPrestamoIT -Dtest=NoExiste -Dsurefire.failIfNoSpecifiedTests=false -Djacoco.skip=true`

```
corrida 1: Tests run: 1, Failures: 1  AssertionFailedError: préstamos aprobados ==> expected: <1> but was: <10>
corrida 2: Tests run: 1, Failures: 1  AssertionFailedError: préstamos aprobados ==> expected: <1> but was: <10>
corrida 3: Tests run: 1, Failures: 1  AssertionFailedError: préstamos aprobados ==> expected: <1> but was: <10>
```

### Salida en verde (después de corregir)

```
corridas 1, 2 y 3: Tests run: 1, Failures: 0, Errors: 0 -- in ConcurrenciaPrestamoIT   BUILD SUCCESS
```

### Comprobación por HTTP real (backend levantado, perfil dev)

10 peticiones `POST /api/prestamos` en paralelo con `curl.exe --parallel --parallel-immediate` sobre un libro
nuevo con 1 ejemplar:

```
Códigos HTTP: 201 x1, 409 x9   (409 = "El libro fue modificado por otra operación al mismo tiempo; intente de nuevo")
Ejemplares finales del libro: 0
Préstamos guardados de ese libro: 1
```

Prueba adicional en `LibroControllerIT.conflictoConcurrencia_409`: la excepción de bloqueo optimista se
traduce a 409 con el mensaje esperado.

**Límite conocido:** la misma carrera podría permitir que un estudiante supere los 3 préstamos activos si
envía varias solicitudes simultáneas por libros *distintos* (la decisión D4 cuenta préstamos, no bloquea al
estudiante). No se probó; se registra como mejora futura (por ejemplo `@Version` también en `Estudiante`).
