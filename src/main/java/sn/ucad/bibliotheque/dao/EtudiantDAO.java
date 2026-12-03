
package sn.ucad.bibliotheque.dao;
import java.util.ArrayList;
import java.util.List;
import sn.ucad.bibliotheque.model.Etudiant;
import sn.ucad.bibliotheque.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class EtudiantDAO {

    /** Recherche un étudiant avec une connexion appartenant à une transaction appelante. */
    public Etudiant rechercherParId(Connection connection, int id) throws SQLException {
        String sql = "SELECT * FROM etudiants WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return new Etudiant(result.getInt("id"), result.getString("nom"),
                        result.getString("prenom"), result.getString("email"),
                        result.getString("matricule"));
                }
            }
        }
        return null;
    }

    public void ajouter(Etudiant etudiant) throws SQLException {

        String sql = """
            INSERT INTO etudiants (nom, prenom, email, matricule)
            VALUES (?, ?, ?, ?)
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, etudiant.getNom());
            statement.setString(2, etudiant.getPrenom());
            statement.setString(3, etudiant.getEmail());
            statement.setString(4, etudiant.getMatricule());

            statement.executeUpdate();
        }
    }

    public void modifier(Etudiant etudiant) throws SQLException {
        String sql = "UPDATE etudiants SET nom = ?, prenom = ?, email = ?, matricule = ? WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, etudiant.getNom());
            statement.setString(2, etudiant.getPrenom());
            statement.setString(3, etudiant.getEmail());
            statement.setString(4, etudiant.getMatricule());
            statement.setInt(5, etudiant.getId());
            statement.executeUpdate();
        }
    }
    public Etudiant rechercherParMatricule(String matricule)
        throws SQLException {

    String sql = "SELECT * FROM etudiants WHERE matricule = ?";

    try (Connection connection = DatabaseConnection.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {

        statement.setString(1, matricule);

        try (ResultSet result = statement.executeQuery()) {

            if (result.next()) {
                return new Etudiant(
                    result.getInt("id"),
                    result.getString("nom"),
                    result.getString("prenom"),
                    result.getString("email"),
                    result.getString("matricule")
                );
            }
        }
    }

    return null;
}
public List<Etudiant> listerTous() throws SQLException {

    List<Etudiant> etudiants = new ArrayList<>();

    String sql = "SELECT * FROM etudiants";

    try (Connection connection = DatabaseConnection.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql);
         ResultSet result = statement.executeQuery()) {

        while (result.next()) {

            Etudiant etudiant = new Etudiant(
                result.getInt("id"),
                result.getString("nom"),
                result.getString("prenom"),
                result.getString("email"),
                result.getString("matricule")
            );

            etudiants.add(etudiant);
        }
    }

    return etudiants;
}
public void supprimer(int id) throws SQLException {

    String sql = "DELETE FROM etudiants WHERE id = ?";

    try (Connection connection = DatabaseConnection.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {

        statement.setInt(1, id);
        statement.executeUpdate();
    }
}
public Etudiant rechercherParId(int id) throws SQLException {

    String sql = "SELECT * FROM etudiants WHERE id = ?";

    try (Connection connection = DatabaseConnection.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {

        statement.setInt(1, id);

        try (ResultSet result = statement.executeQuery()) {

            if (result.next()) {
                return new Etudiant(
                    result.getInt("id"),
                    result.getString("nom"),
                    result.getString("prenom"),
                    result.getString("email"),
                    result.getString("matricule")
                );
            }
        }
    }

    return null;
}
}
