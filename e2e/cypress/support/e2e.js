// Comandos reutilizables para las pruebas E2E de BiblioTech

/** ISBN único por ejecución (para poder repetir las pruebas sin choques 409). */
Cypress.Commands.add('isbnUnico', () => cy.wrap(`E2E${Date.now()}${Cypress._.random(10, 99)}`));

/** DNI único de 8 dígitos. */
Cypress.Commands.add('dniUnico', () =>
  cy.wrap(String(Date.now() * 100 + Cypress._.random(0, 99)).slice(-8)),
);

/** Registra un libro desde la pantalla /libros. */
Cypress.Commands.add('registrarLibroUI', (isbn, titulo, autor, ejemplares) => {
  cy.visit('/libros');
  cy.get('[data-cy=input-isbn]').clear().type(isbn);
  cy.get('[data-cy=input-titulo]').clear().type(titulo);
  cy.get('[data-cy=input-autor]').clear().type(autor);
  cy.get('[data-cy=input-ejemplares]').clear().type(String(ejemplares));
  cy.get('[data-cy=btn-registrar-libro]').click();
});

/** Elige en una lista desplegable la opción cuyo atributo data-* coincide (Angular usa valores internos tipo "3: 7"). */
Cypress.Commands.add('elegirOpcion', (selectCy, atributo, valor) => {
  cy.get(`[data-cy=${selectCy}] option[${atributo}="${valor}"]`)
    .invoke('text')
    .then((texto) => cy.get(`[data-cy=${selectCy}]`).select(texto.trim()));
});

/** Registra un estudiante desde la pantalla /prestamos y devuelve su id (leído de la tabla). */
Cypress.Commands.add('registrarEstudianteUI', (dni, nombre) => {
  cy.visit('/prestamos');
  cy.get('[data-cy=input-dni]').clear().type(dni);
  cy.get('[data-cy=input-nombre]').clear().type(nombre);
  cy.get('[data-cy=btn-registrar-estudiante]').click();
  cy.get('[data-cy=mensaje-estudiante]').should('contain', 'ACTIVO');
  return cy
    .get(`[data-cy=fila-estudiante][data-dni="${dni}"] [data-cy=estudiante-id]`)
    .invoke('text')
    .then((t) => Number(t.trim()));
});
