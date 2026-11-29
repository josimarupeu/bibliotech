# Estrategia de entrega (despliegue) para BiblioTech

## Comparación

| Criterio | Rolling | Blue-Green | Canary |
|---|---|---|---|
| Idea | Se reemplazan las instancias de a poco (v1 → v2) | Dos entornos idénticos; el tráfico pasa de golpe de "azul" (v1) a "verde" (v2) | Una fracción pequeña del tráfico (p. ej. 5 %) va a v2; si las métricas son buenas se aumenta |
| Instancias necesarias | ≥ 2 para no cortar el servicio | El doble durante el cambio | ≥ 2 y un balanceador con pesos |
| Tiempo sin servicio | Ninguno si hay ≥ 2 instancias | Ninguno | Ninguno |
| Convivencia v1/v2 | Sí, durante el despliegue | Muy breve (solo el instante del cambio) | Sí, a propósito y durante más tiempo |
| Rollback | Lento: hay que volver a "rodar" v1 | **Inmediato**: devolver el tráfico al entorno anterior | Rápido: llevar el peso de v2 a 0 % |
| Riesgo expuesto | Medio (todas las instancias acaban en v2) | Todo el tráfico de golpe, pero reversible al instante | El menor: solo afecta a una parte de usuarios |
| Complejidad / costo | Baja | Media (doble infraestructura un momento) | Alta (enrutamiento por pesos, métricas, automatización) |
| Ideal para | Servicios con muchas réplicas | Apps pequeñas/medianas que necesitan rollback seguro | Sistemas con mucho tráfico y buena observabilidad |

## Elección: **Blue-Green**

Justificación para BiblioTech:

1. **Una sola instancia por servicio** (plan gratuito de Render). Rolling no aporta nada con una réplica y Canary
   necesita al menos dos y un balanceador con pesos, que el plan gratuito no ofrece.
2. **Poco tráfico** (una biblioteca universitaria): con Canary, el 5 % de casi nada no da métricas estadísticamente útiles.
3. Render ya hace un **despliegue sin corte de tipo blue-green**: levanta la nueva imagen (verde), espera a que el
   *health check* (`/actuator/health`) responda y recién entonces cambia el tráfico y apaga la anterior (azul).
   Si el verde no arranca, el azul sigue atendiendo.
4. Las imágenes están **versionadas e inmutables** en GHCR (`bibliotech-backend:1.2.0`), así que el entorno
   anterior se puede recrear exactamente.

## Rollback

| Situación | Acción | Tiempo aproximado |
|---|---|---|
| La versión nueva no pasa el health check | Automático: Render no cambia el tráfico; v anterior sigue activa | 0 (no hay corte) |
| Falla después del cambio (bug funcional) | Render → servicio → *Events* → **Rollback** al deploy anterior; o disparar el deploy hook con la etiqueta anterior: `curl -X POST "$HOOK&imgURL=ghcr.io/<usuario>/bibliotech-backend:1.1.0"` | 1–2 min |
| Se quiere dejar constancia en Git | `git revert` del merge en `main` + etiqueta `v1.2.1` → el CD publica y despliega | 5–10 min |

**Cuidado con la base de datos:** el esquema evoluciona con `ddl-auto: update`, que solo **agrega** columnas y
tablas. Mientras los cambios sean aditivos (expand → migrate → contract) la versión anterior sigue funcionando
con el esquema nuevo, por lo que el rollback de la aplicación es seguro. Un cambio destructivo (renombrar o borrar
columnas) se haría en dos versiones y con una herramienta de migraciones (Flyway), con respaldo previo de la base.

## Flujo completo

```
PR feature/* → develop  ─ CI (pruebas, Sonar, docker build)
PR develop → main       ─ CI + aprobación
merge / tag v1.2.0      ─ CD: build + push GHCR (1.2.0 y latest) → deploy hook Render (imgURL=…:1.2.0)
Render                  ─ arranca "verde", health check OK → cambia tráfico → apaga "azul"
```
