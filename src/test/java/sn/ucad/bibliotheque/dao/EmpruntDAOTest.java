
package sn.ucad.bibliotheque.dao;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.*;

import sn.ucad.bibliotheque.model.*;
import sn.ucad.bibliotheque.util.DatabaseInitializer;
import sn.ucad.bibliotheque.util.DatabaseTestExtension;

import java.time.LocalDate;
import java.util.UUID;

@ExtendWith(DatabaseTestExtension.class)
public class EmpruntDAOTest {

    @Test
    public void testAjouterEtRechercherEmprunt() throws Exception {

        DatabaseInitializer.initialize();

        // Création d'un étudiant
        String matricule = "TEST-" + UUID.randomUUID();

        Etudiant etudiant = new Etudiant(
            1,
            "Diallo",
            "Mamadou",
            "test@gmail.com",
            matricule
        );

        // Création d'un livre
        String isbn = "ISBN-" + UUID.randomUUID();

        Livre livre = new Livre(
            1,
            "Java pour débutants",
            "Auteur Test",
            2024,
            isbn
        );

        // Enregistrement de l'étudiant et du livre
        EtudiantDAO etudiantDAO = new EtudiantDAO();
        LivreDAO livreDAO = new LivreDAO();

        etudiantDAO.ajouter(etudiant);
        livreDAO.ajouter(livre);

        // Récupération des véritables identifiants SQLite
        etudiant = etudiantDAO.rechercherParMatricule(matricule);
        livre = livreDAO.rechercherParIsbn(isbn);

        assertNotNull(etudiant);
        assertNotNull(livre);

        // Création de l'emprunt
        Emprunt emprunt = new Emprunt(
            1,
            etudiant,
            livre,
            LocalDate.now(),
            LocalDate.now().plusDays(14)
        );

        EmpruntDAO empruntDAO = new EmpruntDAO();

        // Ajout de l'emprunt
        int idEmprunt = empruntDAO.ajouter(emprunt);

        assertTrue(idEmprunt > 0);

        // Recherche de l'emprunt
        Emprunt resultat = empruntDAO.rechercherParId(idEmprunt);

        assertNotNull(resultat);
        assertEquals("Java pour débutants",
                     resultat.getLivre().getTitre());

        assertEquals("Mamadou",
                     resultat.getEtudiant().getPrenom());

        assertEquals(LocalDate.now(),
                     resultat.getDateEmprunt());
    }

    @Test
    public void testEnregistrerRetour() throws Exception {

        DatabaseInitializer.initialize();

        // Création des données de test
        String matricule = "TEST-" + UUID.randomUUID();
        String isbn = "ISBN-" + UUID.randomUUID();

        Etudiant etudiant = new Etudiant(
            1, "Fall", "Aminata",
            "aminata@gmail.com", matricule
        );

        Livre livre = new Livre(
            1, "Apprendre SQL",
            "Auteur Test", 2025, isbn
        );

        EtudiantDAO etudiantDAO = new EtudiantDAO();
        LivreDAO livreDAO = new LivreDAO();

        etudiantDAO.ajouter(etudiant);
        livreDAO.ajouter(livre);

        etudiant = etudiantDAO.rechercherParMatricule(matricule);
        livre = livreDAO.rechercherParIsbn(isbn);

        // Création et enregistrement de l'emprunt
        Emprunt emprunt = new Emprunt(
            1,
            etudiant,
            livre,
            LocalDate.now(),
            LocalDate.now().plusDays(14)
        );

        EmpruntDAO empruntDAO = new EmpruntDAO();

        int idEmprunt = empruntDAO.ajouter(emprunt);

        // Enregistrement du retour
        LocalDate dateRetour = LocalDate.now();

        empruntDAO.enregistrerRetour(idEmprunt, dateRetour);

        // Vérification dans SQLite
        Emprunt resultat = empruntDAO.rechercherParId(idEmprunt);

        assertNotNull(resultat);
        assertEquals(dateRetour,
                     resultat.getDateRetourEffective());
    }

    @Test
    public void testClesEtrangeresEtEmpruntsMultiplesDansLaLimiteDuStock() throws Exception {
        EtudiantDAO etudiantDAO = new EtudiantDAO();
        LivreDAO livreDAO = new LivreDAO();
        EmpruntDAO empruntDAO = new EmpruntDAO();
        String matricule = "ETU-" + UUID.randomUUID();
        String isbn = "ISBN-" + UUID.randomUUID();
        etudiantDAO.ajouter(new Etudiant(0, "Ndiaye", "Fatou", null, matricule));
        String secondMatricule = "ETU-" + UUID.randomUUID();
        etudiantDAO.ajouter(new Etudiant(0, "Fall", "Awa", null, secondMatricule));
        String thirdMatricule = "ETU-" + UUID.randomUUID();
        etudiantDAO.ajouter(new Etudiant(0, "Sow", "Moussa", null, thirdMatricule));
        livreDAO.ajouter(new Livre(0, "SQL", "Auteur", 2024, isbn,
            "Informatique", null, 2, 2));
        Etudiant etudiant = etudiantDAO.rechercherParMatricule(matricule);
        Etudiant secondEtudiant = etudiantDAO.rechercherParMatricule(secondMatricule);
        Etudiant thirdEtudiant = etudiantDAO.rechercherParMatricule(thirdMatricule);
        Livre livre = livreDAO.rechercherParIsbn(isbn);

        Emprunt premier = new Emprunt(0, etudiant, livre, LocalDate.now(),
            LocalDate.now().plusDays(14));
        int premierId = empruntDAO.ajouter(premier);
        int secondId = empruntDAO.ajouter(
            new Emprunt(0, secondEtudiant, livre, LocalDate.now(), LocalDate.now().plusDays(14)));
        assertNotEquals(premierId, secondId);
        assertEquals(0, livreDAO.rechercherParId(livre.getId()).getQuantiteDisponible());
        assertThrows(java.sql.SQLException.class, () -> empruntDAO.ajouter(
            new Emprunt(0, thirdEtudiant, livre, LocalDate.now(), LocalDate.now().plusDays(14))));

        try (var connection = sn.ucad.bibliotheque.util.DatabaseConnection.getConnection();
             var statement = connection.createStatement();
             var result = statement.executeQuery("PRAGMA foreign_keys")) {
            assertTrue(result.next());
            assertEquals(1, result.getInt(1));
        }
        assertThrows(java.sql.SQLException.class, () -> empruntDAO.ajouter(
            new Emprunt(0, new Etudiant(999999, "X", "Y", null, "X"), livre,
                LocalDate.now(), LocalDate.now().plusDays(14))));
    }
}
