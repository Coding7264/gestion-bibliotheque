
package sn.ucad.bibliotheque.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.*;

import sn.ucad.bibliotheque.model.Etudiant;
import sn.ucad.bibliotheque.model.Livre;
import sn.ucad.bibliotheque.model.Emprunt;
import sn.ucad.bibliotheque.util.DatabaseTestExtension;

@ExtendWith(DatabaseTestExtension.class)
public class EmpruntServiceTest {

    @Test
    public void testEffectuerEmprunt() {

        // Création du service
        EmpruntService service = new EmpruntService();

        // Création d'un étudiant
        Etudiant etudiant = new Etudiant(
            1, "Diallo", "Mamadou",
            "mamadou@email.com", "ETU001"
        );

        // Création d'un livre
        Livre livre = new Livre(
            1, "Java pour debutants",
            "Auteur Test", 2024, "ISBN001"
        );

        // Effectuer l'emprunt
        Emprunt emprunt = service.effectuerEmprunt(
            1, etudiant, livre
        );

        // Vérifications
        assertNotNull(emprunt);
        assertFalse(livre.estDisponible());
        assertEquals(etudiant, emprunt.getEtudiant());
        assertEquals(livre, emprunt.getLivre());
    }

@Test
public void testRefuserLivreIndisponible() {

    EmpruntService service = new EmpruntService();

    Etudiant etudiant = new Etudiant(
        1, "Diallo", "Mamadou",
        "mamadou@email.com", "ETU001"
    );

    Livre livre = new Livre(
        1, "Java pour debutants",
        "Auteur Test", 2024, "ISBN001"
    );

    // Premier emprunt
    service.effectuerEmprunt(1, etudiant, livre);

    // Le deuxième emprunt doit être refusé
    assertThrows(IllegalStateException.class, () -> {
        service.effectuerEmprunt(2, etudiant, livre);
    });
}

@Test
public void testEffectuerRetour() {

    EmpruntService service = new EmpruntService();

    Etudiant etudiant = new Etudiant(
        1, "Diallo", "Mamadou",
        "mamadou@email.com", "ETU001"
    );

    Livre livre = new Livre(
        1, "Java pour debutants",
        "Auteur Test", 2024, "ISBN001"
    );

    Emprunt emprunt = service.effectuerEmprunt(
        1, etudiant, livre
    );

    service.effectuerRetour(emprunt);

    assertTrue(livre.estDisponible());
    assertNotNull(emprunt.getDateRetourEffective());
}
@Test
public void testEtudiantPeutEmprunterPlusieursLivres() {

    EmpruntService service = new EmpruntService();

    Etudiant etudiant = new Etudiant(
        1, "Diallo", "Mamadou",
        "mamadou@email.com", "ETU001"
    );

    Livre livre1 = new Livre(
        1, "Java", "Auteur 1", 2024, "ISBN001"
    );

    Livre livre2 = new Livre(
        2, "PHP", "Auteur 2", 2023, "ISBN002"
    );

    Emprunt emprunt1 = service.effectuerEmprunt(
        1, etudiant, livre1
    );

    Emprunt emprunt2 = service.effectuerEmprunt(
        2, etudiant, livre2
    );

    assertNotNull(emprunt1);
    assertNotNull(emprunt2);

    assertFalse(livre1.estDisponible());
    assertFalse(livre2.estDisponible());

    assertEquals(2, service.getEmprunts().size());
}
}
