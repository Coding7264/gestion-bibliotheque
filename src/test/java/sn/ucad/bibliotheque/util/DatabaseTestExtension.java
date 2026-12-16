package sn.ucad.bibliotheque.util;

import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import sn.ucad.bibliotheque.service.AuthService;
import sn.ucad.bibliotheque.service.TestSessions;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Gives every database test its own temporary SQLite database. */
public class DatabaseTestExtension
        implements BeforeEachCallback, AfterEachCallback {

    private static final ExtensionContext.Namespace NAMESPACE =
        ExtensionContext.Namespace.create(DatabaseTestExtension.class);
    private static final String DATABASE_KEY = "databaseDirectory";

    @Override
    public void beforeEach(ExtensionContext context) throws Exception {
        Path directory = Files.createTempDirectory("bibliotheque-test-");
        context.getStore(NAMESPACE).put(DATABASE_KEY, directory);
        System.setProperty(
            DatabaseConnection.URL_PROPERTY,
            "jdbc:sqlite:" + directory.resolve("bibliotheque-test.db")
        );
        DatabaseInitializer.initialize();
        new AuthService().deconnecter();
        TestSessions.connecterAdministrateur();
    }

    @Override
    public void afterEach(ExtensionContext context) throws IOException {
        new AuthService().deconnecter();
        System.clearProperty(DatabaseConnection.URL_PROPERTY);
        Path directory = context.getStore(NAMESPACE)
            .remove(DATABASE_KEY, Path.class);
        if (directory != null) {
            try (var paths = Files.walk(directory)) {
                paths.sorted((left, right) -> right.compareTo(left))
                    .forEach(path -> {
                        try {
                            Files.deleteIfExists(path);
                        } catch (IOException e) {
                            throw new RuntimeException(e);
                        }
                    });
            }
        }
    }
}
