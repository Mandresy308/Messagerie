package com.messagerie.database;

import java.sql.Connection;
import java.sql.SQLException;

public class TestConnexion {

    public static void main(String[] args) {

        try (Connection con = Connexion.getConnection()) {

            System.out.println("Base de données accessible !");

        } catch (SQLException e) {

            System.out.println("Échec de connexion : " + e.getMessage());
        }
    }
}
