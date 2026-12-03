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

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(DatabaseTestExtension.class)
class EmpruntConsultationTest {
    private final EtudiantDAO etudiantDAO = new EtudiantDAO();
    private final LivreDAO livreDAO = new LivreDAO();
    private final EmpruntDAO empruntDAO = new EmpruntDAO();
    private final EmpruntService service = new EmpruntService(etudiantDAO, livreDAO, empruntDAO);

    @Test
    void consulteToutesLesListesEtRechercheParEtudiantEtLivre() throws Exception {
        Etudiant etudiant1 = creerEtudiant();
        Etudiant etudiant2 = creerEtudiant();
        Livre livre1 = creerLivre();
        Livre livre2 = creerLivre();
        Emprunt emprunt1 = service.enregistrerEmprunt(etudiant1.getId(), livre1.getId());
        Emprunt emprunt2 = service.enregistrerEmprunt(etudiant2.getId(), livre2.getId());
        service.enregistrerRetour(emprunt1.getId());

        assertEquals(2, empruntDAO.listerTous().size());
        assertEquals(1, empruntDAO.listerEnCours().size());
        assertEquals(1, empruntDAO.listerRetournes().size());
        assertEquals(emprunt1.getId(), empruntDAO.rechercherParEtudiant(etudiant1.getId())
            .get(0).getId());
        assertEquals(emprunt2.getId(), empruntDAO.rechercherParLivre(livre2.getId())
            .get(0).getId());
        assertEquals(1, service.listerTousLesEmprunts().size()
            - service.listerEmpruntsEnCours().size());
        assertEquals(1, service.consulterHistorique().size());
    }

    @Test
    void detecteLeRetardEtCalculePrecisementLesJours() throws Exception {
        Etudiant etudiant = creerEtudiant();
        Livre livre = creerLivre();
        Emprunt emprunt = service.enregistrerEmprunt(etudiant.getId(), livre.getId());
        LocalDate datePrevue = LocalDate.now().minusDays(5);
        modifierDates(emprunt.getId(), datePrevue, null);
        Emprunt enRetard = empruntDAO.rechercherParId(emprunt.getId());

        assertTrue(service.estEnRetard(enRetard));
        assertEquals(5L, service.calculerJoursRetard(enRetard));
        assertEquals(1, service.listerEmpruntsEnRetard().size());
    }

    @Test
    void echeanceDuJourNestPasEnRetardEtLesEmpruntsRetournesSontExclus() throws Exception {
        Etudiant etudiant = creerEtudiant();
        Emprunt echeanceAujourdhui = service.enregistrerEmprunt(
            etudiant.getId(), creerLivre().getId());
        Emprunt retourneEnRetard = service.enregistrerEmprunt(
            etudiant.getId(), creerLivre().getId());
        modifierDates(echeanceAujourdhui.getId(), LocalDate.now(), null);
        modifierDates(retourneEnRetard.getId(), LocalDate.now().minusDays(3), null);
        service.enregistrerRetour(retourneEnRetard.getId());

        assertFalse(service.estEnRetard(empruntDAO.rechercherParId(echeanceAujourdhui.getId())));
        assertEquals(0L, service.calculerJoursRetard(
            empruntDAO.rechercherParId(retourneEnRetard.getId())));
        assertTrue(service.listerEmpruntsEnRetard().isEmpty());
    }

    private void modifierDates(int empruntId, LocalDate datePrevue,
                               LocalDate dateRetour) throws SQLException {
        String sql = "UPDATE emprunts SET date_retour_prevue = ?, date_retour_effective = ? WHERE id = ?";
        try (var connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, datePrevue.toString());
            statement.setString(2, dateRetour == null ? null : dateRetour.toString());
            statement.setInt(3, empruntId);
            statement.executeUpdate();
        }
    }

    private Etudiant creerEtudiant() throws SQLException {
        String matricule = "ETU-" + UUID.randomUUID();
        etudiantDAO.ajouter(new Etudiant(0, "Test", "Etudiant", null, matricule));
        return etudiantDAO.rechercherParMatricule(matricule);
    }

    private Livre creerLivre() throws SQLException {
        String isbn = "ISBN-" + UUID.randomUUID();
        livreDAO.ajouter(new Livre(0, "Livre", "Auteur", 2025, isbn));
        return livreDAO.rechercherParIsbn(isbn);
    }
}
