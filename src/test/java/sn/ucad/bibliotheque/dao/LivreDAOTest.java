
package sn.ucad.bibliotheque.dao;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.junit.jupiter.api.Assertions.*;

import sn.ucad.bibliotheque.model.Livre;
import sn.ucad.bibliotheque.util.DatabaseInitializer;
import sn.ucad.bibliotheque.util.DatabaseTestExtension;
import java.util.UUID;

@ExtendWith(DatabaseTestExtension.class)
public class LivreDAOTest {

    @Test
    public void testAjouterLivre() throws Exception {

        DatabaseInitializer.initialize();

        LivreDAO dao = new LivreDAO();

        Livre livre = new Livre(
            1,
            "Apprendre Java",
            "Auteur Test",
            2024,
            "ISBN-" + UUID.randomUUID()
        );

        dao.ajouter(livre);

        Livre resultat = dao.rechercherParIsbn(livre.getIsbn());

        assertNotNull(resultat);
        assertEquals("Apprendre Java", resultat.getTitre());
        assertEquals("Auteur Test", resultat.getAuteur());
        assertTrue(resultat.estDisponible());
    }

    @Test
    public void testIsbnUniqueEtRechercheParId() throws Exception {
        LivreDAO dao = new LivreDAO();
        String isbn = "ISBN-" + UUID.randomUUID();
        dao.ajouter(new Livre(0, "Java", "Auteur", 2024, isbn));
        Livre livre = dao.rechercherParIsbn(isbn);

        assertNotNull(livre);
        assertEquals(livre.getId(), dao.rechercherParId(livre.getId()).getId());
        assertThrows(java.sql.SQLException.class,
            () -> dao.ajouter(new Livre(0, "Autre", "Auteur", 2023, isbn)));
    }
}
