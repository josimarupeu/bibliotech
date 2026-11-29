# Política de ramas (Git Flow simplificado)

## Ramas

| Rama | Propósito | Quién escribe | Se despliega |
|---|---|---|---|
| `main` | Código en producción. Cada merge o etiqueta `vX.Y.Z` dispara el CD | Solo por PR desde `develop` (o `hotfix/*`) | Sí (GHCR + Render) |
| `develop` | Integración de funcionalidades terminadas | Solo por PR desde `feature/*` | No |
| `feature/<tema>` | Una funcionalidad o fase (`feature/backend`, `feature/frontend`, …) | El desarrollador | No |
| `hotfix/<tema>` | Corrección urgente sobre `main`; se fusiona a `main` y a `develop` | El desarrollador | Sí, tras el PR |

Nombres en minúsculas y con guiones: `feature/devolucion-doble`, `hotfix/cors-render`.

## Reglas

1. Nadie hace `push` directo a `main` ni a `develop`: todo entra por Pull Request.
2. Una rama `feature/*` sale de `develop` y vuelve a `develop`. Se borra después del merge.
3. Merge con `--no-ff` (o "Create a merge commit" en GitHub) para que quede visible qué entró en cada PR.
4. Mensajes de commit en español, en imperativo o descriptivos: `Fase 2: pruebas Mockito de PrestamoService`.
5. Versión semántica en las etiquetas de `main`: `v1.0.0` (cambio incompatible ↑MAJOR, funcionalidad ↑MINOR, corrección ↑PATCH).
6. Prohibido subir secretos: `.env` está en `.gitignore`; solo se versiona `.env.example`.

## Criterios para aprobar un PR (Definition of Done)

- [ ] El CI está en verde: `Backend (mvn verify)`, `Frontend (ng test + ng build)`, `SonarCloud (quality gate)` y `Docker build`.
- [ ] La cobertura de líneas del backend no baja del 80 % (regla `jacoco:check`) y el quality gate de SonarCloud pasa (sin bugs ni vulnerabilidades nuevas, cobertura de código nuevo ≥ 80 %, duplicación < 3 %).
- [ ] Toda regla de negocio nueva o modificada tiene su prueba (unitaria y, si toca la API, de integración/Postman).
- [ ] Al menos **1 aprobación** de un compañero distinto del autor. Los comentarios quedan resueltos.
- [ ] La descripción del PR explica qué cambia, por qué y cómo se probó (comandos y resultado).
- [ ] La rama está actualizada con la rama destino y no tiene conflictos.
- [ ] Si cambia la API: se actualizó `postman/coleccion.json` y el README.

## Plantilla de descripción de PR

```markdown
## Qué cambia
## Por qué
## Cómo se probó
- [ ] mvnw verify  → N pruebas, X % cobertura
- [ ] ng test      → N pruebas
- [ ] newman / cypress (si aplica)
## Capturas (si cambia la interfaz)
```

La guía paso a paso para proteger `main` en GitHub y hacer los 3 PR está en [despliegue.md](despliegue.md#1-github-repositorio-protección-de-main-y-3-pull-requests).
