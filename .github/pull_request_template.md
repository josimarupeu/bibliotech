## Qué cambia

## Por qué

## Cómo se probó
- [ ] `cd backend; ./mvnw verify` → N pruebas, X % de líneas
- [ ] `cd frontend; npx ng test --watch=false --code-coverage` → N pruebas
- [ ] Newman / Cypress (si cambia la API o la interfaz)

## Checklist (docs/politica-ramas.md)
- [ ] CI en verde (backend, frontend, SonarCloud, docker build)
- [ ] Pruebas nuevas para la regla de negocio tocada
- [ ] Postman y README actualizados si cambia la API
