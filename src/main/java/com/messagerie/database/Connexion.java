package com.messagerie.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Fabrique de connexions MySQL.
 *
 * Les paramètres peuvent être surchargés par des variables d'environnement
 * (MESSAGERIE_DB_URL, MESSAGERIE_DB_USER, MESSAGERIE_DB_PASSWORD) afin de ne
 * plus garder les identifiants uniquement dans le code source.
 */
public class Connexion {

    private static final String URL = lire(
            "MESSAGERIE_DB_URL",
            "jdbc:mysql://localhost:3306/messagerie_db");

    private static final String USER = lire(
            "MESSAGERIE_DB_USER",
            "java_user");

    private static final String PASSWORD = lire(
            "MESSAGERIE_DB_PASSWORD",
            "JavaPass2026!");

    private static String lire(String nom, String defaut) {
        String valeur = System.getenv(nom);
        return (valeur == null || valeur.isBlank()) ? defaut : valeur;
    }

    /**
     * Ouvre une connexion. Lève une SQLException en cas d'échec : avant,
     * la méthode renvoyait null et provoquait ensuite des NullPointerException
     * difficiles à comprendre dans les DAO.
     */
    public static Connection getConnection() throws SQLException {

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("Pilote MySQL introuvable dans WEB-INF/lib.", e);
        }

        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
