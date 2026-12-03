package sn.ucad.bibliotheque.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import sn.ucad.bibliotheque.dao.EmpruntDAO;
import sn.ucad.bibliotheque.dao.EtudiantDAO;
import sn.ucad.bibliotheque.dao.LivreDAO;
import sn.ucad.bibliotheque.model.Emprunt;
import sn.ucad.bibliotheque.model.Etudiant;
import sn.ucad.bibliotheque.model.Livre;
import sn.ucad.bibliotheque.util.DatabaseConnection;
import sn.ucad.bibliotheque.util.DatabaseTestExtension;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(DatabaseTestExtension.class)
class EmpruntServiceDatabaseTest {
    private final EtudiantDAO etudiantDAO = new EtudiantDAO();
    private final LivreDAO livreDAO = new LivreDAO();
    private final EmpruntDAO empruntDAO = new EmpruntDAO();
    private final EmpruntService service = new EmpruntService(etudiantDAO, livreDAO, empruntDAO);

    @Test
    void empruntValideEnregistreEtReserveLeLivre() throws Exception {
        Etudiant etudiant = creerEtudiant();
        Livre livre = creerLivre();

        Emprunt emprunt = service.enregistrerEmprunt(etudiant.getId(), livre.getId());

        assertTrue(emprunt.getId() > 0);
        assertEquals(LocalDate.now(), emprunt.getDateEmprunt());
        assertEquals(LocalDate.now().plusDays(14), emprunt.getDateRetourPrevue());
        assertFalse(livreDAO.rechercherParId(livre.getId()).estDisponible());
        assertNotNull(empruntDAO.rechercherParId(emprunt.getId()));
    }

    @Test
    void refuseEtudiantOuLivreInexistantSansModifierLaBase() throws Exception {
        Etudiant etudiant = creerEtudiant();
        Livre livre = creerLivre();
        assertThrows(IllegalStateException.class,
            () -> service.enregistrerEmprunt(-1, livre.getId()));
        assertThrows(IllegalStateException.class,
            () -> service.enregistrerEmprunt(etudiant.getId(), -1));
        assertTrue(livreDAO.rechercherParId(livre.getId()).estDisponible());
    }

    @Test
    void refuseLivreIndisponibleEtEmpruntSimultane() throws Exception {
        Etudiant premier = creerEtudiant();
        Etudiant second = creerEtudiant();
        Livre livre = creerLivre();
        service.enregistrerEmprunt(premier.getId(), livre.getId());

        assertThrows(IllegalStateException.class,
            () -> service.enregistrerEmprunt(second.getId(), livre.getId()));
        assertFalse(livreDAO.rechercherParId(livre.getId()).estDisponible());
    }

    @Test
    void unEtudiantPeutEmprunterDesLivresDifferents() throws Exception {
        Etudiant etudiant = creerEtudiant();
        Emprunt un = service.enregistrerEmprunt(etudiant.getId(), creerLivre().getId());
        Emprunt deux = service.enregistrerEmprunt(etudiant.getId(), creerLivre().getId());
        assertNotEquals(un.getLivre().getId(), deux.getLivre().getId());
    }

    @Test
    void retourRendLeLivreDisponibleEtNePeutPasEtreRepete() throws Exception {
        Etudiant etudiant = creerEtudiant();
        Livre livre = creerLivre();
        Emprunt emprunt = service.enregistrerEmprunt(etudiant.getId(), livre.getId());
        LocalDate dateRetour = LocalDate.now();

        service.enregistrerRetour(emprunt.getId(), dateRetour);

        assertEquals(dateRetour, empruntDAO.rechercherParId(emprunt.getId()).getDateRetourEffective());
        assertTrue(livreDAO.rechercherParId(livre.getId()).estDisponible());
        assertThrows(IllegalStateException.class,
            () -> service.enregistrerRetour(emprunt.getId()));
    }

    @Test
    void rollbackDeLEmpruntRendLeLivreDisponibleSiInsertionEchoue() throws Exception {
        Etudiant etudiant = creerEtudiant();
        Livre livre = creerLivre();
        try (var connection = DatabaseConnection.getConnection();
             var statement = connection.createStatement()) {
            statement.execute("CREATE TRIGGER echec_emprunt BEFORE INSERT ON emprunts "
                + "BEGIN SELECT RAISE(ABORT, 'echec simule'); END");
        }

        assertThrows(SQLException.class,
            () -> service.enregistrerEmprunt(etudiant.getId(), livre.getId()));
        assertTrue(livreDAO.rechercherParId(livre.getId()).estDisponible());
    }

    @Test
    void rollbackDuRetourRestaureLaDateSiDisponibiliteEchoue() throws Exception {
        Etudiant etudiant = creerEtudiant();
        Livre livre = creerLivre();
        Emprunt emprunt = service.enregistrerEmprunt(etudiant.getId(), livre.getId());
        try (var connection = DatabaseConnection.getConnection();
             var statement = connection.createStatement()) {
            statement.execute("CREATE TRIGGER echec_retour BEFORE UPDATE OF disponible ON livres "
                + "WHEN NEW.disponible = 1 BEGIN SELECT RAISE(ABORT, 'echec simule'); END");
        }

        assertThrows(SQLException.class, () -> service.enregistrerRetour(emprunt.getId()));
        assertNull(empruntDAO.rechercherParId(emprunt.getId()).getDateRetourEffective());
        assertFalse(livreDAO.rechercherParId(livre.getId()).estDisponible());
    }

    private Etudiant creerEtudiant() throws SQLException {
        String unique = UUID.randomUUID().toString();
        etudiantDAO.ajouter(new Etudiant(0, "Test", "Etudiant", null, "ETU-" + unique));
        return etudiantDAO.rechercherParMatricule("ETU-" + unique);
    }

    private Livre creerLivre() throws SQLException {
        String isbn = "ISBN-" + UUID.randomUUID();
        livreDAO.ajouter(new Livre(0, "Livre test", "Auteur", 2025, isbn));
        return livreDAO.rechercherParIsbn(isbn);
    }
}
