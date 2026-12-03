
package sn.ucad.bibliotheque.dao;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import sn.ucad.bibliotheque.model.Etudiant;
import sn.ucad.bibliotheque.util.DatabaseInitializer;
import sn.ucad.bibliotheque.util.DatabaseConnection;
import sn.ucad.bibliotheque.util.DatabaseTestExtension;
import java.util.UUID;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(DatabaseTestExtension.class)
public class EtudiantDAOTest {

    @Test
    public void testAjouterEtudiant() throws Exception {

        DatabaseInitializer.initialize();

        EtudiantDAO dao = new EtudiantDAO();

        Etudiant etudiant = new Etudiant(
            1,
            "Diallo",
            "Mamadou",
            "mamadou.test@example.com",
            "TEST-" + UUID.randomUUID()
        );

        dao.ajouter(etudiant);

        try (Connection connection = DatabaseConnection.getConnection();
             var statement = connection.prepareStatement(
                "SELECT * FROM etudiants WHERE matricule = ?")) {

            statement.setString(1, etudiant.getMatricule());
            ResultSet result = statement.executeQuery();

            assertTrue(result.next());
            assertEquals("Diallo", result.getString("nom"));
            assertEquals("Mamadou", result.getString("prenom"));
        }
    }

    @Test
    public void testRechercherEtLister() throws Exception {
        EtudiantDAO dao = new EtudiantDAO();
        String matricule = "TEST-" + UUID.randomUUID();
        dao.ajouter(new Etudiant(0, "Diallo", "Mamadou", null, matricule));

        Etudiant resultat = dao.rechercherParMatricule(matricule);
        assertNotNull(resultat);
        assertEquals("Diallo", resultat.getNom());
        assertEquals(1, dao.listerTous().size());
        assertEquals(resultat.getId(), dao.rechercherParId(resultat.getId()).getId());
    }

    @Test
    public void testMatriculeUnique() throws Exception {
        EtudiantDAO dao = new EtudiantDAO();
        String matricule = "TEST-" + UUID.randomUUID();
        dao.ajouter(new Etudiant(0, "Fall", "Awa", null, matricule));
        assertThrows(java.sql.SQLException.class,
            () -> dao.ajouter(new Etudiant(0, "Ba", "Ali", null, matricule)));
    }

}
