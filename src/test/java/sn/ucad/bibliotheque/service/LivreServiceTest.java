package sn.ucad.bibliotheque.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import sn.ucad.bibliotheque.model.Livre;
import sn.ucad.bibliotheque.util.DatabaseInitializer;
import sn.ucad.bibliotheque.util.DatabaseTestExtension;

import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@ExtendWith(DatabaseTestExtension.class)
class LivreServiceTest {
    private final LivreService service = new LivreService();

    @Test
    void ajouteEtRelitToutesLesDonneesDuLivreApresReinitialisation() throws Exception {
        String isbn = "ISBN-" + UUID.randomUUID();
        service.ajouter(livre(isbn, 5, 3));

        DatabaseInitializer.initialize();
        Livre saved = service.rechercherParIsbn(isbn);

        assertNotNull(saved);
        assertEquals("Informatique", saved.getCategorie());
        assertEquals("Presses UCAD", saved.getMaisonEdition());
        assertEquals(5, saved.getQuantiteTotale());
        assertEquals(3, saved.getQuantiteDisponible());
    }

    @Test
    void refuseLesDoublonsEtLesValeursInvalides() throws Exception {
        String isbn = "ISBN-" + UUID.randomUUID();
        service.ajouter(livre(isbn, 5, 3));

        assertThrows(IllegalArgumentException.class, () -> service.ajouter(livre(isbn, 2, 1)));
        assertThrows(IllegalArgumentException.class, () -> service.ajouter(
            new Livre(0, "", "Auteur", 2024, "ISBN-" + UUID.randomUUID(),
                "Informatique", null, 1, 1)));
        assertThrows(IllegalArgumentException.class, () -> service.ajouter(
            new Livre(0, "Livre futur", "Auteur", LocalDate.now().getYear() + 1,
                "ISBN-" + UUID.randomUUID(), "Informatique", null, 1, 1)));
        assertThrows(IllegalArgumentException.class, () -> service.ajouter(
            new Livre(0, "Stock invalide", "Auteur", 2024, "ISBN-" + UUID.randomUUID(),
                "Informatique", null, 2, 3)));
        assertThrows(IllegalArgumentException.class, () -> service.ajouter(
            new Livre(0, "Stock total nul", "Auteur", 2024, "ISBN-" + UUID.randomUUID(),
                "Informatique", null, 0, 0)));
    }

    @Test
    void accepteUnLivreDontToutLeStockEstEmprunte() throws Exception {
        String isbn = "ISBN-" + UUID.randomUUID();
        service.ajouter(livre(isbn, 2, 0));

        Livre saved = service.rechercherParIsbn(isbn);
        assertEquals(2, saved.getQuantiteTotale());
        assertEquals(0, saved.getQuantiteDisponible());
    }

    @Test
    void permetDeModifierUnLivreSansChangerSonIsbn() throws Exception {
        String isbn = "ISBN-" + UUID.randomUUID();
        service.ajouter(livre(isbn, 5, 3));
        Livre saved = service.rechercherParIsbn(isbn);

        service.modifier(new Livre(saved.getId(), "Titre modifié", "Auteur", 2024, isbn,
            "Littérature", "Éditions UCAD", 4, 2));

        Livre updated = service.rechercherParId(saved.getId());
        assertEquals("Titre modifié", updated.getTitre());
        assertEquals("Littérature", updated.getCategorie());
        assertEquals(4, updated.getQuantiteTotale());
        assertEquals(2, updated.getQuantiteDisponible());
    }

    private Livre livre(String isbn, int total, int available) {
        return new Livre(0, "Algorithmique", "Auteur test", 2024, isbn,
            "Informatique", "Presses UCAD", total, available);
    }
}
