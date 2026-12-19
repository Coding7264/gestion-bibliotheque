package sn.ucad.bibliotheque.model;

/**
 * Compte de connexion. {@code email} est vide pour un ancien compte qui n'en a pas encore,
 * {@code demandeReinitialisation} est vrai quand la personne a cliqué sur « Mot de passe oublié ».
 */
public record Utilisateur(int id, String identifiant, String role, boolean actif,
                          boolean aVerifier, String email, boolean demandeReinitialisation) {
}
