package com.messagerie.dao;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

import com.messagerie.database.Connexion;
import com.messagerie.models.Utilisateur;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;

public class UtilisateurDAO {

    public boolean emailExiste(String email) throws SQLException {

        String sql = """
            SELECT id FROM utilisateurs
            WHERE LOWER(TRIM(email)) = LOWER(TRIM(?))
            """;

        try (Connection con = Connexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, email);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean ajouterUtilisateur(Utilisateur user) throws SQLException {

        String sql = """
            INSERT INTO utilisateurs(nom, email, mot_de_passe)
            VALUES (?, ?, ?)
            """;

        try (Connection con = Connexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, user.getNom());
            ps.setString(2, user.getEmail());
            ps.setString(3, user.getMotDePasse());

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                return false;
            }
            throw e;
        }
    }

    public Utilisateur rechercherParEmail(String email) {

        String sql = """
            SELECT id, nom, email, mot_de_passe, photo,
                   date_inscription, derniere_activite
            FROM utilisateurs
            WHERE email = ?
            """;

        try (Connection con = Connexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, email);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return remplirUtilisateur(rs);
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return null;
    }

    public Utilisateur rechercherParId(int id) {

        String sql = """
            SELECT id, nom, email, photo,
                   date_inscription, derniere_activite
            FROM utilisateurs
            WHERE id = ?
            """;

        try (Connection con = Connexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, id);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return remplirUtilisateur(rs);
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return null;
    }

    public List<Utilisateur> listerUtilisateurs(int utilisateurConnecte) {

        List<Utilisateur> liste = new ArrayList<>();

        String sql = """
            SELECT id, nom, email, photo, date_inscription,
                   derniere_activite
            FROM utilisateurs
            WHERE id <> ?
            ORDER BY nom ASC
            """;

        try (Connection con = Connexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, utilisateurConnecte);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    Utilisateur u = remplirUtilisateur(rs);
                    liste.add(u);
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return liste;
    }

    public List<Utilisateur> rechercherUtilisateurs(
            String recherche, int utilisateurConnecte) {

        List<Utilisateur> liste = new ArrayList<>();

        String sql = """
            SELECT id, nom, email, photo, date_inscription,
                   derniere_activite
            FROM utilisateurs
            WHERE id <> ?
            AND nom LIKE ?
            ORDER BY nom ASC
            """;

        // Échappe % et _ pour qu'une recherche "50%" ne retourne pas tout le monde
        String motif = recherche
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");

        try (Connection con = Connexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, utilisateurConnecte);
            ps.setString(2, "%" + motif + "%");

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    liste.add(remplirUtilisateur(rs));
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return liste;
    }

    public boolean modifierProfil(
            int id, String nom, String photo) {

        String sql = """
            UPDATE utilisateurs
            SET nom = ?, photo = ?
            WHERE id = ?
            """;

        try (Connection con = Connexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, nom);
            ps.setString(2, photo);
            ps.setInt(3, id);

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public void actualiserActivite(int utilisateurId) {

        String sql = """
            UPDATE utilisateurs
            SET derniere_activite = NOW()
            WHERE id = ?
            """;

        try (Connection con = Connexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, utilisateurId);
            ps.executeUpdate();

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

   
    private Utilisateur remplirUtilisateur(ResultSet rs)
            throws SQLException {

        Utilisateur u = new Utilisateur();

        u.setId(rs.getInt("id"));
        u.setNom(rs.getString("nom"));
        u.setEmail(rs.getString("email"));

        // Vérifier si la colonne existe dans le résultat SQL
        ResultSetMetaData metadata = rs.getMetaData();

        for (int i = 1; i <= metadata.getColumnCount(); i++) {

            if ("mot_de_passe".equalsIgnoreCase(
                    metadata.getColumnLabel(i))) {

                u.setMotDePasse(rs.getString("mot_de_passe"));
                break;
            }
        }

        u.setPhoto(rs.getString("photo"));
        u.setDateInscription(rs.getTimestamp("date_inscription"));
        u.setDerniereActivite(
            rs.getTimestamp("derniere_activite")
        );

        return u;
    }
    
    
}