describe('BiblioTech · flujos E2E', () => {
  it('Flujo 1: registra un libro y lo ve en la lista como DISPONIBLE', () => {
    cy.isbnUnico().then((isbn) => {
      cy.registrarLibroUI(isbn, 'Programación Java', 'Juan Pérez', 5);

      cy.get('[data-cy=mensaje-exito]').should('contain', 'registrado').and('contain', 'DISPONIBLE');
      cy.get(`[data-cy=fila-libro][data-isbn="${isbn}"]`).within(() => {
        cy.get('[data-cy=libro-titulo]').should('have.text', 'Programación Java');
        cy.get('[data-cy=libro-autor]').should('have.text', 'Juan Pérez');
        cy.get('[data-cy=libro-ejemplares]').should('have.text', '5');
        cy.get('[data-cy=libro-estado]').should('contain', 'DISPONIBLE');
      });
    });
  });

  it('Flujo 1b: con ISBN vacío no se registra y muestra la validación', () => {
    cy.visit('/libros');
    cy.get('[data-cy=input-titulo]').type('Sin ISBN');
    cy.get('[data-cy=input-autor]').type('Alguien');
    cy.intercept('POST', '/api/libros').as('post');
    cy.get('[data-cy=btn-registrar-libro]').click();
    cy.get('[data-cy=error-isbn]').should('be.visible');
    cy.get('@post.all').should('have.length', 0);
  });

  it('Flujo 2: registra un estudiante y nace ACTIVO', () => {
    cy.dniUnico().then((dni) => {
      cy.registrarEstudianteUI(dni, 'María Quispe').then((id) => {
        expect(id).to.be.greaterThan(0);
      });
      cy.get(`[data-cy=fila-estudiante][data-dni="${dni}"]`).should('contain', 'ACTIVO');
    });
  });

  it('Flujo 3: presta un libro, bajan sus ejemplares y un segundo préstamo sin stock se rechaza', () => {
    cy.isbnUnico().then((isbn) => {
      // libro con un solo ejemplar
      cy.registrarLibroUI(isbn, 'Pruebas de Software', 'Ana Ruiz', 1);
      cy.get(`[data-cy=fila-libro][data-isbn="${isbn}"] [data-cy=libro-id]`)
        .invoke('text')
        .then((t) => Number(t.trim()))
        .as('libroId');
      cy.wrap(isbn).as('isbn');
    });
    cy.dniUnico().then((dni) => {
      cy.registrarEstudianteUI(dni, 'Luis Mamani');
      cy.wrap(dni).as('dni');
    });

    cy.get('@isbn').then((isbn) => {
      cy.get('@dni').then((dni) => {
        // primer préstamo: se eligen estudiante y libro en las listas desplegables
        cy.elegirOpcion('select-estudiante', 'data-dni', dni);
        cy.elegirOpcion('select-libro', 'data-isbn', isbn);
        cy.get('[data-cy=btn-prestar]').click();
        cy.get('[data-cy=mensaje-prestamo]')
          .should('have.class', 'ok')
          .and('contain', 'registrado')
          .and('contain', ': 0');
        cy.get('[data-cy=fila-prestamo]').first().should('contain', 'Luis Mamani').and('contain', 'ACTIVO');

        // segundo préstamo del mismo libro: sin stock
        cy.get('[data-cy=btn-prestar]').click();
        cy.get('[data-cy=mensaje-prestamo]')
          .should('have.class', 'error')
          .and('contain', 'El libro no tiene ejemplares disponibles');
      });
    });

    // en la lista de libros quedó en 0 y NO_DISPONIBLE
    cy.get('[data-cy=nav-libros]').click();
    cy.get('@libroId').then((libroId) => {
      cy.contains('[data-cy=fila-libro] [data-cy=libro-id]', new RegExp(`^${libroId}$`))
        .parent()
        .within(() => {
          cy.get('[data-cy=libro-ejemplares]').should('have.text', '0');
          cy.get('[data-cy=libro-estado]').should('contain', 'NO_DISPONIBLE');
        });
    });
  });

  it('Flujo 4: devuelve el préstamo y el libro recupera su ejemplar', () => {
    cy.isbnUnico().then((isbn) => {
      cy.request('POST', '/api/libros', { isbn, titulo: 'Devolución', autor: 'Autor', ejemplaresDisponibles: 1 })
        .its('body.id')
        .as('libroId');
    });
    cy.dniUnico().then((dni) => {
      cy.request('POST', '/api/estudiantes', { dni, nombre: 'Rosa Apaza' }).its('body.id').as('estudianteId');
    });
    cy.get('@libroId').then((libroId) => {
      cy.get('@estudianteId').then((estudianteId) => {
        cy.request('POST', '/api/prestamos', { estudianteId, libroId }).its('body.id').as('prestamoId');
      });
    });
    cy.visit('/prestamos');
    cy.get('@prestamoId').then((prestamoId) => {
      // botón Devolver de la fila del préstamo
      cy.get(`[data-cy=fila-prestamo][data-id="${prestamoId}"] [data-cy=btn-devolver]`).click();
      cy.get('[data-cy=mensaje-devolucion]').should('contain', `Préstamo #${prestamoId} devuelto`).and('contain', '1');
      // ya no aparece entre los activos; en "Todos" figura como DEVUELTO y sin botón
      cy.get(`[data-cy=fila-prestamo][data-id="${prestamoId}"]`).should('not.exist');
      cy.get('[data-cy=filtro-todos]').click();
      cy.get(`[data-cy=fila-prestamo][data-id="${prestamoId}"]`).within(() => {
        cy.get('[data-cy=estado-prestamo]').should('have.text', 'DEVUELTO');
        cy.get('[data-cy=btn-devolver]').should('not.exist');
      });
    });
  });
});
