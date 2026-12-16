
package sn.ucad.bibliotheque.service;

import sn.ucad.bibliotheque.model.Emprunt;
import sn.ucad.bibliotheque.model.Etudiant;
import sn.ucad.bibliotheque.model.Livre;
import sn.ucad.bibliotheque.dao.EmpruntDAO;
import sn.ucad.bibliotheque.dao.EtudiantDAO;
import sn.ucad.bibliotheque.dao.LivreDAO;
import sn.ucad.bibliotheque.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

public class EmpruntService {

    private List<Emprunt> emprunts = new ArrayList<>();
    private final EtudiantDAO etudiantDAO;
    private final LivreDAO livreDAO;
    private final EmpruntDAO empruntDAO;

    public EmpruntService() {
        this(new EtudiantDAO(), new LivreDAO(), new EmpruntDAO());
    }

    public EmpruntService(EtudiantDAO etudiantDAO, LivreDAO livreDAO,
                          EmpruntDAO empruntDAO) {
        this.etudiantDAO = etudiantDAO;
        this.livreDAO = livreDAO;
        this.empruntDAO = empruntDAO;
    }

    /**
     * Enregistre un emprunt en base. Les contrôles métier et les changements
     * de stock sont validés ensemble dans une transaction SQLite.
     */
    public Emprunt enregistrerEmprunt(int etudiantId, int livreId)
            throws SQLException {
        SessionContext.requireAuthenticated();
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                Etudiant etudiant = etudiantDAO.rechercherParId(connection, etudiantId);
                if (etudiant == null) {
                    throw new IllegalStateException("L'étudiant demandé n'existe pas.");
                }

                Livre livre = livreDAO.rechercherParId(connection, livreId);
                if (livre == null) {
                    throw new IllegalStateException("Le livre demandé n'existe pas.");
                }
                if (empruntDAO.existeEmpruntActif(connection, etudiantId, livreId)) {
                    throw new IllegalStateException("Cet étudiant a déjà emprunté ce livre.");
                }
                if (livre.getQuantiteDisponible() <= 0) {
                    throw new IllegalStateException("Aucun exemplaire de ce livre n'est disponible.");
                }
                if (!livreDAO.decrementerStock(connection, livreId)) {
                    throw new IllegalStateException("Le stock de ce livre vient d'être épuisé.");
                }
                livre.emprunter();

                LocalDate aujourdHui = LocalDate.now();
                Emprunt emprunt = new Emprunt(0, etudiant, livre, aujourdHui,
                    aujourdHui.plusDays(14));
                int empruntId = empruntDAO.ajouter(connection, emprunt);
                Emprunt saved = new Emprunt(empruntId, etudiant, livre,
                    aujourdHui, aujourdHui.plusDays(14));
                connection.commit();
                return saved;
            } catch (SQLException | RuntimeException e) {
                rollback(connection, e);
                throw e;
            }
        }
    }

    /** Enregistre un retour et rend le livre disponible dans la même transaction. */
    public void enregistrerRetour(int empruntId) throws SQLException {
        enregistrerRetour(empruntId, LocalDate.now());
    }

    public void enregistrerRetour(int empruntId, LocalDate dateRetour)
            throws SQLException {
        SessionContext.requireAuthenticated();
        if (dateRetour == null) {
            throw new IllegalArgumentException("La date de retour est obligatoire.");
        }
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                Emprunt emprunt = empruntDAO.rechercherParId(connection, empruntId);
                if (emprunt == null) {
                    throw new IllegalStateException("L'emprunt demandé n'existe pas.");
                }
                if (emprunt.getDateRetourEffective() != null) {
                    throw new IllegalStateException("Cet emprunt a déjà été retourné.");
                }
                if (!empruntDAO.enregistrerRetour(connection, empruntId, dateRetour)) {
                    throw new IllegalStateException("Cet emprunt a déjà été retourné.");
                }
                if (!livreDAO.incrementerStock(connection, emprunt.getLivre().getId())) {
                    throw new SQLException("Le stock du livre ne peut pas être augmenté.");
                }
                emprunt.getLivre().retourner();
                connection.commit();
            } catch (SQLException | RuntimeException e) {
                rollback(connection, e);
                throw e;
            }
        }
    }

    private static void rollback(Connection connection, Exception cause) {
        try {
            connection.rollback();
        } catch (SQLException rollbackError) {
            cause.addSuppressed(rollbackError);
        }
    }

    /** Un emprunt est en retard uniquement s'il est actif et a dépassé l'échéance. */
    public boolean estEnRetard(Emprunt emprunt) {
        return emprunt != null
            && emprunt.getDateRetourEffective() == null
            && LocalDate.now().isAfter(emprunt.getDateRetourPrevue());
    }

    /** Retourne zéro pour un emprunt non en retard ou déjà retourné. */
    public long calculerJoursRetard(Emprunt emprunt) {
        if (!estEnRetard(emprunt)) return 0;
        return ChronoUnit.DAYS.between(emprunt.getDateRetourPrevue(), LocalDate.now());
    }

    public List<Emprunt> listerEmpruntsEnRetard() throws SQLException {
        SessionContext.requireAuthenticated();
        List<Emprunt> enRetard = new ArrayList<>();
        for (Emprunt emprunt : empruntDAO.listerEnCours()) {
            if (estEnRetard(emprunt)) enRetard.add(emprunt);
        }
        return enRetard;
    }

    public List<Emprunt> consulterHistorique() throws SQLException {
        SessionContext.requireAuthenticated();
        return empruntDAO.listerRetournes();
    }

    public List<Emprunt> listerTousLesEmprunts() throws SQLException {
        SessionContext.requireAuthenticated();
        return empruntDAO.listerTous();
    }

    public List<Emprunt> listerEmpruntsEnCours() throws SQLException {
        SessionContext.requireAuthenticated();
        return empruntDAO.listerEnCours();
    }

    public Emprunt rechercherEmprunt(int empruntId) throws SQLException {
        SessionContext.requireAuthenticated();
        return empruntDAO.rechercherParId(empruntId);
    }

    public Emprunt effectuerEmprunt(int id, Etudiant etudiant, Livre livre) {
    SessionContext.requireAuthenticated();
    for (Emprunt e : emprunts) {

    if (e.getEtudiant().getId() == etudiant.getId()
            && e.getLivre().getId() == livre.getId()
            && e.getDateRetourEffective() == null) {

        throw new IllegalStateException(
            "Cet étudiant a déjà emprunté ce livre."
        );
    }
}
        if (!livre.estDisponible()) {
            throw new IllegalStateException("Ce livre n'est pas disponible.");
        }

        livre.emprunter();

        LocalDate aujourdHui = LocalDate.now();
        LocalDate dateRetour = aujourdHui.plusDays(14);

        Emprunt emprunt = new Emprunt(
            id,
            etudiant,
            livre,
            aujourdHui,
            dateRetour
        );

        emprunts.add(emprunt);

        return emprunt;
    }

    public void effectuerRetour(Emprunt emprunt) {
        SessionContext.requireAuthenticated();

        if (emprunt.getDateRetourEffective() != null) {
            throw new IllegalStateException("Ce livre a déjà été retourné.");
        }

        emprunt.enregistrerRetour(LocalDate.now());
        emprunt.getLivre().retourner();
    }

    public List<Emprunt> getEmprunts() {
        SessionContext.requireAuthenticated();
        return emprunts;
    }
}
