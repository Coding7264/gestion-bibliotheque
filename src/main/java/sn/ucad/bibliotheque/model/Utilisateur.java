package sn.ucad.bibliotheque.model;

public record Utilisateur(int id, String identifiant, String role, boolean actif,
                          boolean aVerifier) {
}
