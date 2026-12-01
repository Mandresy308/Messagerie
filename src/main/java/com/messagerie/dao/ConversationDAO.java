package com.messagerie.dao;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

import com.messagerie.database.Connexion;
import com.messagerie.models.Conversation;

public class ConversationDAO {

    public int obtenirOuCreerConversation( int utilisateurA, int utilisateurB) 
    {

        if (utilisateurA == utilisateurB) 
        {
            throw new IllegalArgumentException(
                "Une conversation nécessite deux utilisateurs différents."
            );
        }

        int user1 = Math.min(utilisateurA, utilisateurB);
        int user2 = Math.max(utilisateurA, utilisateurB);

        String recherche = """
            SELECT id FROM conversations
            WHERE utilisateur1_id = ?
            AND utilisateur2_id = ?
            AND type = 'PRIVEE'
            """;

        String insertion = """
            INSERT INTO conversations
            (type, utilisateur1_id, utilisateur2_id)
            VALUES ('PRIVEE', ?, ?)
            """;

        try (Connection con = Connexion.getConnection()) 
        {

            con.setAutoCommit(false);

            try {
                int conversationId = -1;

                try (PreparedStatement ps =
                        con.prepareStatement(recherche)) 
                {

                    ps.setInt(1, user1);
                    ps.setInt(2, user2);

                    try (ResultSet rs = ps.executeQuery()) 
                    {
                        if (rs.next()) {
                            conversationId = rs.getInt("id");
                        }
                    }
                }

                if (conversationId == -1) 
                {
                    try (PreparedStatement ps =
                            con.prepareStatement(
                                insertion,
                                Statement.RETURN_GENERATED_KEYS
                            )) 
                    {

                        ps.setInt(1, user1);
                        ps.setInt(2, user2);

                        ps.executeUpdate();

                        try (ResultSet rs = ps.getGeneratedKeys())
                        {

                            if (rs.next()) 
                            {
                                conversationId = rs.getInt(1);
                            }
                        }
                    }
                }

                if (conversationId == -1)
                {
                    throw new SQLException( "Impossible de créer la conversation." );
                }

                String participantSQL = """
                    INSERT IGNORE INTO participants
                    (conversation_id, utilisateur_id)
                    VALUES (?, ?)
                    """;

                try (PreparedStatement ps = con.prepareStatement(participantSQL)) 
                {

                    ps.setInt(1, conversationId);
                    ps.setInt(2, user1);
                    ps.addBatch();

                    ps.setInt(1, conversationId);
                    ps.setInt(2, user2);
                    ps.addBatch();

                    ps.executeBatch();
                }

                con.commit();

                return conversationId;

            }
            catch (SQLException e) 
            {

                con.rollback();
                throw e;

            } 
            finally 
            {
                con.setAutoCommit(true);
            }

        }
        catch (SQLException e)
        {
            e.printStackTrace();
            return -1;
        }
    }

    public boolean estParticipant(int conversationId, int utilisateurId) 
    {

        String sql = """
            SELECT id FROM participants
            WHERE conversation_id = ?
            AND utilisateur_id = ?
            """;

        try (Connection con = Connexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) 
        {

            ps.setInt(1, conversationId);
            ps.setInt(2, utilisateurId);

            try (ResultSet rs = ps.executeQuery()) 
            {
                return rs.next();
            }

        } catch (SQLException e)
        {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Liste les conversations de l'utilisateur AVEC les informations utiles à
     * l'affichage : nom/photo de l'interlocuteur, dernier message et nombre
     * de messages non lus. Avant, seule la structure brute (ids) était
     * renvoyée, donc le navigateur ne savait pas quel nom afficher.
     */
    public List<Conversation> listerConversations(int utilisateurId)
    {

        List<Conversation> liste = new ArrayList<>();

        String sql = """
            SELECT c.id, c.type, c.utilisateur1_id, c.utilisateur2_id,
                   c.date_creation, c.derniere_activite,
                   u.id AS autre_id,
                   u.nom AS autre_nom,
                   u.photo AS autre_photo,
                   u.derniere_activite AS autre_activite,
                   (SELECT m.contenu
                      FROM messages m
                     WHERE m.conversation_id = c.id
                     ORDER BY m.date_envoi DESC, m.id DESC
                     LIMIT 1) AS dernier_message,
                   (SELECT COUNT(*)
                      FROM messages m
                     WHERE m.conversation_id = c.id
                       AND m.expediteur_id <> ?
                       AND NOT EXISTS (
                            SELECT 1 FROM lectures_messages l
                             WHERE l.message_id = m.id
                               AND l.utilisateur_id = ?)) AS non_lus
            FROM conversations c
            INNER JOIN participants p
                    ON p.conversation_id = c.id
                   AND p.utilisateur_id = ?
            INNER JOIN utilisateurs u
                    ON u.id = CASE WHEN c.utilisateur1_id = ?
                                   THEN c.utilisateur2_id
                                   ELSE c.utilisateur1_id END
            WHERE c.type = 'PRIVEE'
            ORDER BY c.derniere_activite DESC
            """;

        try (Connection con = Connexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, utilisateurId);
            ps.setInt(2, utilisateurId);
            ps.setInt(3, utilisateurId);
            ps.setInt(4, utilisateurId);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    Conversation c = new Conversation();

                    c.setId(rs.getInt("id"));
                    c.setType(rs.getString("type"));
                    c.setUtilisateur1Id(rs.getInt("utilisateur1_id"));
                    c.setUtilisateur2Id(rs.getInt("utilisateur2_id"));
                    c.setDateCreation(rs.getTimestamp("date_creation"));
                    c.setDerniereActivite(rs.getTimestamp("derniere_activite"));

                    c.setAutreUtilisateurId(rs.getInt("autre_id"));
                    c.setAutreNom(rs.getString("autre_nom"));
                    c.setAutrePhoto(rs.getString("autre_photo"));
                    c.setAutreDerniereActivite(rs.getTimestamp("autre_activite"));

                    c.setDernierMessage(rs.getString("dernier_message"));
                    c.setNonLus(rs.getInt("non_lus"));

                    liste.add(c);
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return liste;
    }

    /** Identifiants de tous les participants d'une conversation. */
    public List<Integer> listerParticipants(int conversationId)
    {

        List<Integer> ids = new ArrayList<>();

        String sql = "SELECT utilisateur_id FROM participants WHERE conversation_id = ?";

        try (Connection con = Connexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, conversationId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getInt("utilisateur_id"));
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return ids;
    }
}
