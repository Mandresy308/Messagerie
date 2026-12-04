package com.messagerie.dao;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

import com.messagerie.database.Connexion;
import com.messagerie.models.Message;

public class MessageDAO {

    /**
     * Enregistre un message et le renvoie complet (id, date, nom de
     * l'expéditeur) pour pouvoir le diffuser tel quel aux participants.
     * Renvoie null si l'utilisateur ne participe pas à la conversation
     * ou en cas d'erreur SQL.
     */
    public Message envoyerMessage(
            int conversationId,
            int expediteurId,
            String contenu) {

        String verification = """
            SELECT id FROM participants
            WHERE conversation_id = ?
            AND utilisateur_id = ?
            """;

        String insertion = """
            INSERT INTO messages
            (conversation_id, expediteur_id, contenu)
            VALUES (?, ?, ?)
            """;

        String actualisation = """
            UPDATE conversations
            SET derniere_activite = NOW()
            WHERE id = ?
            """;

        String relecture = """
            SELECT m.date_envoi, u.nom, u.photo
            FROM messages m
            INNER JOIN utilisateurs u ON u.id = m.expediteur_id
            WHERE m.id = ?
            """;

        try (Connection con = Connexion.getConnection()) {

            con.setAutoCommit(false);

            try {

                try (PreparedStatement ps =
                        con.prepareStatement(verification)) {

                    ps.setInt(1, conversationId);
                    ps.setInt(2, expediteurId);

                    try (ResultSet rs = ps.executeQuery()) {

                        if (!rs.next()) {
                            con.rollback();
                            return null;
                        }
                    }
                }

                int messageId;

                try (PreparedStatement ps = con.prepareStatement(
                        insertion, Statement.RETURN_GENERATED_KEYS)) {

                    ps.setInt(1, conversationId);
                    ps.setInt(2, expediteurId);
                    ps.setString(3, contenu);

                    ps.executeUpdate();

                    try (ResultSet cles = ps.getGeneratedKeys()) {

                        if (!cles.next()) {
                            throw new SQLException("Identifiant du message non généré.");
                        }

                        messageId = cles.getInt(1);
                    }
                }

                try (PreparedStatement ps =
                        con.prepareStatement(actualisation)) {

                    ps.setInt(1, conversationId);
                    ps.executeUpdate();
                }

                Message message = new Message();
                message.setId(messageId);
                message.setConversationId(conversationId);
                message.setExpediteurId(expediteurId);
                message.setContenu(contenu);
                message.setLu(false);

                try (PreparedStatement ps =
                        con.prepareStatement(relecture)) {

                    ps.setInt(1, messageId);

                    try (ResultSet rs = ps.executeQuery()) {

                        if (rs.next()) {
                            message.setDateEnvoi(rs.getTimestamp("date_envoi"));
                            message.setExpediteurNom(rs.getString("nom"));
                            message.setExpediteurPhoto(rs.getString("photo"));
                        }
                    }
                }

                con.commit();
                return message;

            } catch (SQLException e) {

                con.rollback();
                throw e;

            } finally {
                con.setAutoCommit(true);
            }

        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Marque comme lus tous les messages reçus d'une conversation.
     * @return le nombre de messages nouvellement marqués, ou -1 en cas d'erreur
     */
    public int marquerConversationLue(int conversationId, int utilisateurId) {

        String sql = """
            INSERT IGNORE INTO lectures_messages (message_id, utilisateur_id)
            SELECT m.id, ?
            FROM messages m
            INNER JOIN participants p
                    ON p.conversation_id = m.conversation_id
                   AND p.utilisateur_id = ?
            WHERE m.conversation_id = ?
              AND m.expediteur_id <> ?
            """;

        try (Connection con = Connexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, utilisateurId);
            ps.setInt(2, utilisateurId);
            ps.setInt(3, conversationId);
            ps.setInt(4, utilisateurId);

            return ps.executeUpdate();

        } catch (SQLException e) {
            e.printStackTrace();
            return -1;
        }
    }

    public List<Message> historiqueMessages(
            int conversationId, int utilisateurId) {

        List<Message> liste = new ArrayList<>();

        String sql = """
            SELECT m.id, m.conversation_id, m.expediteur_id,
                   m.contenu, m.date_envoi,
                   u.nom AS expediteur_nom,
                   u.photo AS expediteur_photo,
                   EXISTS (
                       SELECT 1 FROM lectures_messages lm
                        WHERE lm.message_id = m.id
                          AND lm.utilisateur_id = ?
                   ) AS lu
            FROM messages m
            INNER JOIN utilisateurs u
            ON m.expediteur_id = u.id
            INNER JOIN participants p
            ON p.conversation_id = m.conversation_id
            WHERE m.conversation_id = ?
            AND p.utilisateur_id = ?
            ORDER BY m.date_envoi ASC, m.id ASC
            """;

        try (Connection con = Connexion.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, utilisateurId);
            ps.setInt(2, conversationId);
            ps.setInt(3, utilisateurId);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    Message m = new Message();

                    m.setId(rs.getInt("id"));
                    m.setConversationId(
                        rs.getInt("conversation_id")
                    );
                    m.setExpediteurId(
                        rs.getInt("expediteur_id")
                    );
                    m.setContenu(rs.getString("contenu"));
                    m.setDateEnvoi(
                        rs.getTimestamp("date_envoi")
                    );
                    m.setLu(rs.getBoolean("lu"));
                    m.setExpediteurNom(
                        rs.getString("expediteur_nom")
                    );
                    m.setExpediteurPhoto(
                        rs.getString("expediteur_photo")
                    );

                    liste.add(m);
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return liste;
    }

    public boolean marquerCommeLu(
            int messageId, int utilisateurId) {

        String verification = """
            SELECT m.id
            FROM messages m
            INNER JOIN participants p
            ON p.conversation_id = m.conversation_id
            WHERE m.id = ?
            AND p.utilisateur_id = ?
            AND m.expediteur_id <> ?
            """;

        String insertion = """
            INSERT IGNORE INTO lectures_messages
            (message_id, utilisateur_id)
            VALUES (?, ?)
            """;

        try (Connection con = Connexion.getConnection()) {

            try (PreparedStatement ps =
                    con.prepareStatement(verification)) {

                ps.setInt(1, messageId);
                ps.setInt(2, utilisateurId);
                ps.setInt(3, utilisateurId);

                try (ResultSet rs = ps.executeQuery()) {

                    if (!rs.next()) {
                        return false;
                    }
                }
            }

            try (PreparedStatement ps =
                    con.prepareStatement(insertion)) {

                ps.setInt(1, messageId);
                ps.setInt(2, utilisateurId);

                return ps.executeUpdate() > 0;
            }

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}