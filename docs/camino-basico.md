# Método del camino básico — `PrestamoService`

Fuente: `backend/src/main/java/pe/edu/upeu/bibliotech/service/PrestamoService.java`.
Cada `if` tiene **una sola condición simple** (sin `&&` ni `||`), por eso cada decisión es un nodo
predicado con exactamente dos salidas. La condición "¿el estudiante existe y está ACTIVO?" se resolvió
con una sola consulta `findByIdAndEstado(id, ACTIVO)` para que siga siendo una condición simple.

Los grafos se dibujaron en Mermaid (`.mmd`) y se exportaron a PNG con
`npx @mermaid-js/mermaid-cli -i grafo_X.mmd -o grafo_X.png -p puppeteer-config.json -b white -s 2`.
Los valores N, A y P de esta página se contaron automáticamente desde los `.mmd` (ver docs/resultados.md).

---

## 1. `registrarPrestamo(estudianteId, libroId)` — RN-03

### Código numerado

```java
Optional<Libro> libroOpt = libroRepository.findById(libroId);                          // 1
if (libroOpt.isEmpty()) {                                                               // 2  (D1)
    throw new RecursoNoEncontradoException("El libro no existe");                       // 3
}
Libro libro = libroOpt.get();                                                           // 4
if (libro.getEjemplaresDisponibles() <= 0) {                                            // 5  (D2)
    throw new ReglaNegocioException("El libro no tiene ejemplares disponibles");        // 6
}
Optional<Estudiante> estudianteOpt =
        estudianteRepository.findByIdAndEstado(estudianteId, EstadoEstudiante.ACTIVO);  // 7
if (estudianteOpt.isEmpty()) {                                                          // 8  (D3)
    throw new ReglaNegocioException("El estudiante no existe o no está ACTIVO");        // 9
}
long activos = prestamoRepository.countByEstudianteIdAndEstado(estudianteId, ACTIVO);   // 10
if (activos >= MAXIMO_PRESTAMOS_ACTIVOS) {                                              // 11 (D4)
    throw new ReglaNegocioException("El estudiante ya tiene 3 préstamos activos");      // 12
}
libro.setEjemplaresDisponibles(libro.getEjemplaresDisponibles() - 1);                   // 13
libroRepository.save(libro);                                                            // 13
Prestamo prestamo = new Prestamo(estudianteOpt.get(), libro, LocalDate.now(), ACTIVO);  // 14
return prestamoRepository.save(prestamo);                                               // 14 -> 15 (fin)
```

### Grafo de flujo

![Grafo registrarPrestamo](grafo_registrarPrestamo.png)

Fuente: [grafo_registrarPrestamo.mmd](grafo_registrarPrestamo.mmd)

**Nodos (N = 15):** 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15 (15 = nodo de salida único).

**Aristas (A = 18):**
1→2, 2→3, 2→4, 3→15, 4→5, 5→6, 5→7, 6→15, 7→8, 8→9, 8→10, 9→15, 10→11, 11→12, 11→13, 12→15, 13→14, 14→15

**Nodos predicado (P = 4):** 2 (D1), 5 (D2), 8 (D3), 11 (D4).

### Complejidad ciclomática

| Fórmula | Cálculo | V(G) |
|---|---|---|
| A − N + 2 | 18 − 15 + 2 | **5** |
| P + 1 | 4 + 1 | **5** |
| Regiones | 4 regiones cerradas (una por cada decisión, entre la rama "sí" que va a 15 y la rama "no") + 1 región exterior | **5** |

### Caminos independientes y casos de prueba

| Camino | Recorrido | Datos de prueba | Resultado esperado | Prueba (CaminoBasicoPrestamoTest) |
|---|---|---|---|---|
| C1 | 1-2-3-15 | libroId inexistente | 404 "El libro no existe" | `c1_libroNoExiste` |
| C2 | 1-2-4-5-6-15 | libro con 0 ejemplares | 400 "sin ejemplares" | `c2_sinEjemplares` |
| C3 | 1-2-4-5-7-8-9-15 | libro con 5 ejemplares; estudiante inexistente o INACTIVO | 400 "no está ACTIVO" | `c3_estudianteNoActivo` |
| C4 | 1-2-4-5-7-8-10-11-12-15 | estudiante ACTIVO con 3 préstamos activos | 400 "3 préstamos activos" | `c4_limiteDePrestamos` |
| C5 | 1-2-4-5-7-8-10-11-13-14-15 | estudiante ACTIVO con 2 activos; libro con 5 | préstamo ACTIVO, libro queda con 4 | `c5_prestamoExitoso` |

---

## 2. `devolverLibro(prestamoId)` — RN-04

### Código numerado

```java
Optional<Prestamo> prestamoOpt = prestamoRepository.findById(prestamoId);               // 1
if (prestamoOpt.isEmpty()) {                                                            // 2 (D1)
    throw new RecursoNoEncontradoException("El préstamo no existe");                    // 3
}
Prestamo prestamo = prestamoOpt.get();                                                  // 4
if (prestamo.getEstado() != EstadoPrestamo.ACTIVO) {                                    // 5 (D2)
    throw new ReglaNegocioException("El préstamo ya fue devuelto");                     // 6
}
Libro libro = prestamo.getLibro();                                                      // 7
libro.setEjemplaresDisponibles(libro.getEjemplaresDisponibles() + 1);                   // 7
libroRepository.save(libro);                                                            // 7
prestamo.setEstado(EstadoPrestamo.DEVUELTO);                                            // 8
return prestamoRepository.save(prestamo);                                               // 8 -> 9 (fin)
```

### Grafo de flujo

![Grafo devolverLibro](grafo_devolverLibro.png)

Fuente: [grafo_devolverLibro.mmd](grafo_devolverLibro.mmd)

**Nodos (N = 9):** 1 … 9. **Aristas (A = 10):** 1→2, 2→3, 2→4, 3→9, 4→5, 5→6, 5→7, 6→9, 7→8, 8→9.
**Nodos predicado (P = 2):** 2 y 5.

| Fórmula | Cálculo | V(G) |
|---|---|---|
| A − N + 2 | 10 − 9 + 2 | **3** |
| P + 1 | 2 + 1 | **3** |
| Regiones | 2 cerradas + 1 exterior | **3** |

| Camino | Recorrido | Datos | Resultado esperado | Prueba |
|---|---|---|---|---|
| C1 | 1-2-3-9 | préstamo inexistente (99) | 404 "El préstamo no existe" | `c1_devolucionPrestamoNoExiste` |
| C2 | 1-2-4-5-6-9 | préstamo en estado DEVUELTO | 400 "ya fue devuelto" | `c2_devolucionPrestamoYaDevuelto` |
| C3 | 1-2-4-5-7-8-9 | préstamo ACTIVO, libro con 4 | DEVUELTO, libro con 5 | `c3_devolucionExitosa` |

---

## 3. Verificación

| Método | V(G) por A−N+2 | por P+1 | por regiones | Pruebas en CaminoBasicoPrestamoTest |
|---|---|---|---|---|
| registrarPrestamo | 5 | 5 | 5 | 5 (c1…c5) ✔ |
| devolverLibro | 3 | 3 | 3 | 3 (c1…c3 de devolución) ✔ |

Las 8 pruebas pasan (`Tests run: 8, Failures: 0` en `mvnw test`) y JaCoCo reporta **12/12 ramas** cubiertas en
`PrestamoService` (100 %), lo que confirma que los caminos recorren todas las aristas de decisión.
