# Rendimiento · JMeter

Plan: [`bibliotech.jmx`](bibliotech.jmx) (JMeter 5.6.3). Ejecutado el **2026-11-29** contra el backend local
(`java -jar bibliotech-backend-1.0.0.jar --spring.jpa.show-sql=false`, perfil `dev` con H2 en memoria).
JMeter y el backend corrieron **en la misma laptop**, así que los tiempos son orientativos: no equivalen a
producción con PostgreSQL ni a una red real.

## Cómo ejecutarlo

```powershell
# backend levantado en http://localhost:8080
jmeter -n -t performance/bibliotech.jmx -l performance/resultados/resultados.jtl -e -o performance/reporte
# Escenario de contención (todos piden el MISMO libro):
jmeter -n -t performance/bibliotech.jmx -JlibroCompartido=true -l ... -e -o ...
# Otros parámetros: -Jrampa20=1 -Jrampa100=2 -Jiteraciones=20 -Jhost=... -Jport=... -Jprotocol=https
```

## Diseño

| Elemento | Qué hace |
|---|---|
| setUp | Crea un libro compartido con 1 000 000 de ejemplares (para el escenario de contención) |
| Una vez por usuario | Crea **su propio libro** (1000 ejemplares) y **su estudiante** (DNI único de 8 dígitos) |
| Bucle (20 iteraciones) | `GET /api/libros` → `POST /api/prestamos` → `PUT /api/prestamos/{id}/devolucion` (devolver evita chocar con el límite de 3 activos) |
| Grupos | **20 usuarios** (rampa 1 s) y luego **100 usuarios** (rampa 2 s), uno después del otro |
| Aserciones | 200 en GET y PUT, 201 en POST; cualquier otro código cuenta como error |
| Criterio de aceptación | p95 < 500 ms y error < 1 % |

Concurrencia real medida (columna `allThreads` del `.jtl`): hasta **20** usuarios activos en el primer grupo y
**93** en el segundo.

## Resultados · escenario realista (cada usuario presta su propio libro)

`summary = 7441 in 00:00:07 = 1044.6/s Avg: 34 Min: 1 Max: 738 Err: 0 (0.00%)`

| Usuarios | Endpoint | Muestras | Promedio | p90 | p95 | Máx. | Error | Throughput |
|---|---|---|---|---|---|---|---|---|
| 20 | GET /api/libros | 400 | 11,9 ms | 21,0 ms | 33,0 ms | 155 ms | 0 % | 198,9 req/s |
| 20 | POST /api/prestamos | 400 | 25,0 ms | 43,9 ms | 62,0 ms | 388 ms | 0 % | 202,0 req/s |
| 20 | PUT devolución | 400 | 14,7 ms | 26,0 ms | 45,8 ms | 199 ms | 0 % | 212,3 req/s |
| 100 | GET /api/libros | 2000 | 32,1 ms | 87,0 ms | 158,9 ms | 612 ms | 0 % | 477,7 req/s |
| 100 | POST /api/prestamos | 2000 | 41,9 ms | 102,0 ms | 173,9 ms | 724 ms | 0 % | 477,8 req/s |
| 100 | PUT devolución | 2000 | 33,0 ms | 87,9 ms | 152,9 ms | 568 ms | 0 % | 478,6 req/s |
| **Total** | | **7441** | **34,2 ms** | 86,0 ms | **153,0 ms** | 738 ms | **0 %** | **1059,1 req/s** |

**Cumple el criterio** con 20 y con 100 usuarios simultáneos: p95 máximo de 174 ms (< 500 ms) y 0 % de error.
Pasar de 20 a 100 usuarios multiplica por ~2,4 el throughput y por ~2,8 el p95 de los préstamos.

## Resultados · peor caso (`-JlibroCompartido=true`: todos piden el mismo libro)

`summary = 7441 in 00:00:07 = 1094.1/s Avg: 32 Min: 0 Max: 1218 Err: 3819 (51.32%)`

| Usuarios | Endpoint | Muestras | p95 | Error | Códigos de error |
|---|---|---|---|---|---|
| 20 | POST /api/prestamos | 400 | 70,9 ms | 77,75 % | 409 ×286, 400 ×25 |
| 20 | PUT devolución | 400 | 36,8 ms | 83,50 % | 404 ×311, 409 ×23 |
| 100 | POST /api/prestamos | 2000 | 153,0 ms | 76,70 % | 409 ×1493, 400 ×41 |
| 100 | PUT devolución | 2000 | 141,9 ms | 82,00 % | 404 ×1534, 409 ×106 |
| 20 y 100 | GET /api/libros | 2400 | ≤ 128,9 ms | **0 %** | — |

## Hallazgos y acciones

| # | Hallazgo | Acción |
|---|---|---|
| R-01 | Con préstamos repartidos entre libros distintos, el sistema atiende 100 usuarios simultáneos con 0 % de error y p95 < 175 ms. | Ninguna. El plan queda en el repositorio para repetirlo antes de cada versión. |
| R-02 | **Contención por un libro "caliente"**: si muchos piden el mismo libro en el mismo segundo, el bloqueo optimista del hallazgo H3 deja pasar uno por vez y ~77 % recibe **409** "intente de nuevo". Los 404 de la devolución son consecuencia (no se creó el préstamo) y los 400 aparecen porque algunas devoluciones chocaron (409) y esos préstamos siguieron activos hasta llegar al límite de 3. **No hubo ningún 500** ni stock negativo. | Comportamiento correcto (no se presta lo que no hay), pero mala experiencia en el peor caso. Opciones evaluadas: (a) reintento automático en el servidor ante `ObjectOptimisticLockingFailureException`; (b) bloqueo pesimista (`SELECT … FOR UPDATE`), que encola las peticiones en lugar de rechazarlas. Para el uso real de una biblioteca (préstamos repartidos entre muchos libros) se mantiene el bloqueo optimista y se registra la mejora (a) para una versión futura. |
| R-03 | El primer intento del plan (rampa de 10 s y 20 s) **no generaba concurrencia real**: cada usuario terminaba en ~40 ms y el resumen mostraba "Active: 1". | Se redujo la rampa a 1 s / 2 s y se subió a 20 iteraciones; se verificó la concurrencia con la columna `allThreads`. |

Evidencias: `docs/evidencias/jmeter_*_statistics.json`, `docs/evidencias/jmeter_*_consola.txt` y las capturas
`docs/capturas/16_jmeter_realista.png` y `17_jmeter_peor_caso.png`. El reporte HTML completo se regenera en
`performance/reporte*/` (ignorado por Git).
