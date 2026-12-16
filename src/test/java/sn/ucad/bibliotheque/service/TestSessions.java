package sn.ucad.bibliotheque.service;

public final class TestSessions {
    private TestSessions() {
    }

    public static void connecterAdministrateur() {
        SessionContext.authenticate(-1, SessionContext.ADMIN);
    }

    public static void connecterBibliothecaire() {
        SessionContext.authenticate(-2, SessionContext.BIBLIOTHECAIRE);
    }
}
