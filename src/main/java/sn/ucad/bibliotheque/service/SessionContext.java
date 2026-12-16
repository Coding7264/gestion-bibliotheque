package sn.ucad.bibliotheque.service;

public final class SessionContext {
    public static final String ADMIN = "ADMIN";
    public static final String BIBLIOTHECAIRE = "BIBLIOTHECAIRE";

    private static volatile String role;
    private static volatile int userId = -1;

    private SessionContext() {
    }

    public static String role() {
        return role;
    }

    public static void requireAuthenticated() {
        if (!ADMIN.equals(role) && !BIBLIOTHECAIRE.equals(role)) {
            throw new SecurityException("Une connexion est nécessaire.");
        }
    }

    public static void requireAdmin() {
        requireAuthenticated();
        if (!ADMIN.equals(role)) {
            throw new SecurityException("Cette opération est réservée à l'administrateur.");
        }
    }

    public static int userId() {
        requireAuthenticated();
        return userId;
    }

    static void authenticate(int authenticatedUserId, String authenticatedRole) {
        if (authenticatedUserId == 0
                || (!ADMIN.equals(authenticatedRole) && !BIBLIOTHECAIRE.equals(authenticatedRole))) {
            throw new IllegalArgumentException("Rôle utilisateur invalide.");
        }
        userId = authenticatedUserId;
        role = authenticatedRole;
    }

    static void clear() {
        role = null;
        userId = -1;
    }
}
