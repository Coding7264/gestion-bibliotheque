
package sn.ucad.bibliotheque.dao;

import sn.ucad.bibliotheque.model.Emprunt;
import sn.ucad.bibliotheque.model.Etudiant;
import sn.ucad.bibliotheque.model.Livre;
import sn.ucad.bibliotheque.util.DatabaseConnection;
import sn.ucad.bibliotheque.service.EmpruntService;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class EmpruntDAO {

    private EtudiantDAO etudiantDAO = new EtudiantDAO();
    private LivreDAO livreDAO = new LivreDAO();

    // Ajouter un emprunt
    public int ajouter(Emprunt emprunt) throws SQLException {
        try {
            Emprunt saved = new EmpruntService().enregistrerEmprunt(
                emprunt.getEtudiant().getId(), emprunt.getLivre().getId());
            return saved.getId();
        } catch (IllegalStateException e) {
            throw new SQLException(e.getMessage(), e);
        }
    }

    /** Insert called by EmpruntService inside its transaction. */
    public int ajouter(Connection connection, Emprunt emprunt) throws SQLException {

        String sql = """
            INSERT INTO emprunts (
                etudiant_id,
                livre_id,
                date_emprunt,
                date_retour_prevue
            )
            VALUES (?, ?, ?, ?)
            """;

        try (PreparedStatement statement = connection.prepareStatement(
                 sql, Statement.RETURN_GENERATED_KEYS
             )) {

            statement.setInt(1, emprunt.getEtudiant().getId());
            statement.setInt(2, emprunt.getLivre().getId());
            statement.setString(3, emprunt.getDateEmprunt().toString());
            statement.setString(4, emprunt.getDateRetourPrevue().toString());

            statement.executeUpdate();

            try (ResultSet result = statement.getGeneratedKeys()) {
                if (result.next()) {
                    return result.getInt(1);
                }
            }
        }

        throw new SQLException(
            "Impossible de récupérer l'identifiant de l'emprunt."
        );
    }

    public boolean existeEmpruntActif(Connection connection, int etudiantId, int livreId)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                """
                SELECT 1 FROM emprunts
                WHERE etudiant_id = ? AND livre_id = ? AND date_retour_effective IS NULL
                LIMIT 1
                """)) {
            statement.setInt(1, etudiantId);
            statement.setInt(2, livreId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    // Rechercher un emprunt par son identifiant
    public Emprunt rechercherParId(int id) throws SQLException {

        String sql = "SELECT * FROM emprunts WHERE id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, id);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return mapper(result, connection);
                }
            }
        }

        return null;
    }

    /** Recherche toutes les données liées via la même connexion transactionnelle. */
    public Emprunt rechercherParId(Connection connection, int id) throws SQLException {
        String sql = "SELECT * FROM emprunts WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) return null;
                return mapper(result, connection);
            }
        }
    }

    public List<Emprunt> listerTous() throws SQLException {
        return executerListe("SELECT * FROM emprunts ORDER BY date_emprunt DESC, id DESC", null);
    }

    public List<Emprunt> listerEnCours() throws SQLException {
        return executerListe("SELECT * FROM emprunts WHERE date_retour_effective IS NULL "
            + "ORDER BY date_emprunt DESC, id DESC", null);
    }

    public List<Emprunt> listerRetournes() throws SQLException {
        return executerListe("SELECT * FROM emprunts WHERE date_retour_effective IS NOT NULL "
            + "ORDER BY date_retour_effective DESC, id DESC", null);
    }

    public List<Emprunt> rechercherParEtudiant(int etudiantId) throws SQLException {
        return executerListe("SELECT * FROM emprunts WHERE etudiant_id = ? "
            + "ORDER BY date_emprunt DESC, id DESC", etudiantId);
    }

    public List<Emprunt> rechercherParLivre(int livreId) throws SQLException {
        return executerListe("SELECT * FROM emprunts WHERE livre_id = ? "
            + "ORDER BY date_emprunt DESC, id DESC", livreId);
    }

    private List<Emprunt> executerListe(String sql, Integer filtre) throws SQLException {
        List<Emprunt> emprunts = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            if (filtre != null) statement.setInt(1, filtre);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) emprunts.add(mapper(result, connection));
            }
        }
        return emprunts;
    }

    private Emprunt mapper(ResultSet result, Connection connection) throws SQLException {
        Etudiant etudiant = etudiantDAO.rechercherParId(connection, result.getInt("etudiant_id"));
        Livre livre = livreDAO.rechercherParId(connection, result.getInt("livre_id"));
        Emprunt emprunt = new Emprunt(result.getInt("id"), etudiant, livre,
            LocalDate.parse(result.getString("date_emprunt")),
            LocalDate.parse(result.getString("date_retour_prevue")));
        String retour = result.getString("date_retour_effective");
        if (retour != null) emprunt.enregistrerRetour(LocalDate.parse(retour));
        return emprunt;
    }

    // Enregistrer le retour d'un emprunt
    public void enregistrerRetour(
        int empruntId,
        LocalDate dateRetour
    ) throws SQLException {

        try {
            new EmpruntService().enregistrerRetour(empruntId, dateRetour);
        } catch (IllegalStateException e) {
            throw new SQLException(e.getMessage(), e);
        }
    }

    /** Enregistre le retour dans la transaction ouverte par le service. */
    public boolean enregistrerRetour(Connection connection, int empruntId,
                                     LocalDate dateRetour) throws SQLException {

        String sql = """
            UPDATE emprunts
            SET date_retour_effective = ?
            WHERE id = ? AND date_retour_effective IS NULL
            """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, dateRetour.toString());
            statement.setInt(2, empruntId);

            return statement.executeUpdate() == 1;
        }
    }
}
