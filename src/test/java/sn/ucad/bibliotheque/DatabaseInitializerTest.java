
package sn.ucad.bibliotheque;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.junit.jupiter.api.Assertions.*;

import sn.ucad.bibliotheque.util.DatabaseConnection;
import sn.ucad.bibliotheque.util.DatabaseInitializer;
import sn.ucad.bibliotheque.util.DatabaseTestExtension;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

@ExtendWith(DatabaseTestExtension.class)
public class DatabaseInitializerTest {

    @Test
    public void testCreationDesTables() throws Exception {

        DatabaseInitializer.initialize();

        try (Connection connection =
                     DatabaseConnection.getConnection();
             Statement statement =
                     connection.createStatement()) {

            ResultSet result = statement.executeQuery(
                "SELECT name FROM sqlite_master WHERE type='table'"
            );

            boolean etudiants = false;
            boolean livres = false;
            boolean emprunts = false;

            while (result.next()) {
                String nom = result.getString("name");

                if (nom.equals("etudiants")) etudiants = true;
                if (nom.equals("livres")) livres = true;
                if (nom.equals("emprunts")) emprunts = true;
            }

            assertTrue(etudiants);
            assertTrue(livres);
            assertTrue(emprunts);
        }
    }
}
