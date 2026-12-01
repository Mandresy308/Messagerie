package com.messagerie.websocket;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import com.messagerie.dao.ConversationDAO;
import com.messagerie.dao.MessageDAO;
import com.messagerie.dao.UtilisateurDAO;
import com.messagerie.models.Message;
import com.messagerie.util.JsonUtil;

import jakarta.websocket.CloseReason;
import jakarta.websocket.EndpointConfig;
import jakarta.websocket.OnClose;
import jakarta.websocket.OnError;
import jakarta.websocket.OnMessage;
import jakarta.websocket.OnOpen;
import jakarta.websocket.Session;
import jakarta.websocket.server.ServerEndpoint;

/**
 * Point d'entrée WebSocket (/chat).
 *
 * Changement important : un utilisateur reçoit maintenant TOUS les messages
 * qui lui sont destinés, même s'il a une autre conversation ouverte (ou
 * aucune). Avant, il fallait avoir "rejoint" la conversation, donc un
 * destinataire qui regardait ailleurs ne voyait jamais rien arriver.
 *
 * Messages du navigateur vers le serveur :
 *   {"action":"message","conversationId":12,"contenu":"Salut"}
 *   {"action":"typing","conversationId":12}
 *   {"action":"ping"}
 *
 * Messages du serveur vers le navigateur :
 *   {"action":"nouveauMessage","message":{...}}
 *   {"action":"typing","conversationId":12,"utilisateurId":3}
 *   {"action":"presence","utilisateurId":3,"enLigne":true}
 *   {"action":"erreur","message":"..."}
 *   {"action":"pong"}
 */
@ServerEndpoint(
    value = "/chat",
    configurator = HttpSessionConfigurator.class
)
public class ChatEndpoint {

    private static final ConversationDAO conversationDAO = new ConversationDAO();
    private static final MessageDAO messageDAO = new MessageDAO();
    private static final UtilisateurDAO utilisateurDAO = new UtilisateurDAO();

    // utilisateur -> ses connexions ouvertes (plusieurs onglets possibles)
    private static final ConcurrentHashMap<Integer, Set<Session>>
            sessionsParUtilisateur = new ConcurrentHashMap<>();

    /** Vrai si l'utilisateur a au moins un onglet connecté. */
    public static boolean estEnLigne(int utilisateurId) {

        Set<Session> sessions = sessionsParUtilisateur.get(utilisateurId);

        return sessions != null && !sessions.isEmpty();
    }

    // ------------------------------------------------------------------
    // Connexion / déconnexion
    // ------------------------------------------------------------------

    @OnOpen
    public void onOpen(Session session, EndpointConfig config) {

        Object id = config.getUserProperties().get("utilisateurId");

        if (!(id instanceof Integer)) {

            try {
                session.close(new CloseReason(
                    CloseReason.CloseCodes.VIOLATED_POLICY,
                    "Utilisateur non authentifié"
                ));
            } catch (IOException e) {
                e.printStackTrace();
            }

            return;
        }

        int utilisateurId = (Integer) id;

        session.getUserProperties().put("utilisateurId", utilisateurId);

        Set<Session> sessions = sessionsParUtilisateur.computeIfAbsent(
            utilisateurId, k -> new CopyOnWriteArraySet<>());

        boolean premiereConnexion = sessions.isEmpty();

        sessions.add(session);

        if (premiereConnexion) {
            diffuserPresence(utilisateurId, true);
        }
    }

    @OnClose
    public void onClose(Session session, CloseReason reason) {
        retirerSession(session);
    }

    @OnError
    public void onError(Session session, Throwable erreur) {

        System.err.println("Erreur WebSocket : " + erreur.getMessage());

        retirerSession(session);
    }

    /** Idempotent : peut être appelé par onError puis onClose sans effet double. */
    private void retirerSession(Session session) {

        Object id = session.getUserProperties().get("utilisateurId");

        if (!(id instanceof Integer)) {
            return;
        }

        int utilisateurId = (Integer) id;

        Set<Session> sessions = sessionsParUtilisateur.get(utilisateurId);

        if (sessions != null && sessions.remove(session) && sessions.isEmpty()) {

            sessionsParUtilisateur.remove(utilisateurId, sessions);

            // Mémorise l'heure de dernière activité ("vu à ...")
            utilisateurDAO.actualiserActivite(utilisateurId);

            diffuserPresence(utilisateurId, false);
        }
    }

    // ------------------------------------------------------------------
    // Réception
    // ------------------------------------------------------------------

    @OnMessage
    public void onMessage(String message, Session session) {

        try {

            Object id = session.getUserProperties().get("utilisateurId");

            if (!(id instanceof Integer)) {
                session.close();
                return;
            }

            int utilisateurId = (Integer) id;

            JsonObject json = JsonParser.parseString(message).getAsJsonObject();

            String action = json.has("action")
                    ? json.get("action").getAsString()
                    : "";

            switch (action) {
                case "message" -> envoyerMessage(json, session, utilisateurId);
                case "typing"  -> signalerSaisie(json, utilisateurId);
                case "ping"    -> envoyerAction(session, "pong");
                default        -> envoyerErreur(session, "Action inconnue.");
            }

        } catch (Exception e) {

            e.printStackTrace();

            envoyerErreur(session, "Message invalide.");
        }
    }

    private void envoyerMessage(
            JsonObject json,
            Session session,
            int utilisateurId) {

        int conversationId = lireConversationId(json);

        if (conversationId <= 0) {
            envoyerErreur(session, "Conversation invalide.");
            return;
        }

        if (!json.has("contenu") || json.get("contenu").isJsonNull()) {
            envoyerErreur(session, "Contenu du message manquant.");
            return;
        }

        String contenu = json.get("contenu").getAsString().trim();

        if (contenu.isEmpty() || contenu.length() > 4000) {
            envoyerErreur(session, "Le message doit contenir entre 1 et 4000 caractères.");
            return;
        }

        // Enregistrement dans MySQL (vérifie aussi que l'expéditeur participe)
        Message message = messageDAO.envoyerMessage(
            conversationId, utilisateurId, contenu);

        if (message == null) {
            envoyerErreur(session, "Impossible d'envoyer le message.");
            return;
        }

        JsonObject reponse = new JsonObject();
        reponse.addProperty("action", "nouveauMessage");
        reponse.add("message", JsonUtil.gson().toJsonTree(message));

        String texte = reponse.toString();

        // Tous les participants (expéditeur inclus, dans tous ses onglets)
        for (int participantId : conversationDAO.listerParticipants(conversationId)) {
            diffuserA(participantId, texte);
        }
    }

    /** "X est en train d'écrire..." : transmis aux autres participants. */
    private void signalerSaisie(JsonObject json, int utilisateurId) {

        int conversationId = lireConversationId(json);

        if (conversationId <= 0
                || !conversationDAO.estParticipant(conversationId, utilisateurId)) {
            return;
        }

        JsonObject evenement = new JsonObject();
        evenement.addProperty("action", "typing");
        evenement.addProperty("conversationId", conversationId);
        evenement.addProperty("utilisateurId", utilisateurId);

        String texte = evenement.toString();

        for (int participantId : conversationDAO.listerParticipants(conversationId)) {
            if (participantId != utilisateurId) {
                diffuserA(participantId, texte);
            }
        }
    }

    private int lireConversationId(JsonObject json) {

        try {
            return json.has("conversationId")
                    ? json.get("conversationId").getAsInt()
                    : -1;
        } catch (RuntimeException e) {
            return -1;
        }
    }

    // ------------------------------------------------------------------
    // Envoi
    // ------------------------------------------------------------------

    private void diffuserPresence(int utilisateurId, boolean enLigne) {

        JsonObject evenement = new JsonObject();
        evenement.addProperty("action", "presence");
        evenement.addProperty("utilisateurId", utilisateurId);
        evenement.addProperty("enLigne", enLigne);

        String texte = evenement.toString();

        for (Integer destinataire : sessionsParUtilisateur.keySet()) {
            if (destinataire != utilisateurId) {
                diffuserA(destinataire, texte);
            }
        }
    }

    private void diffuserA(int utilisateurId, String texte) {

        Set<Session> sessions = sessionsParUtilisateur.get(utilisateurId);

        if (sessions == null) {
            return;
        }

        for (Session s : sessions) {
            envoyer(s, texte);
        }
    }

    // Une même Session ne supporte pas deux envois simultanés : on verrouille
    private void envoyer(Session session, String message) {

        if (session == null || !session.isOpen()) {
            return;
        }

        synchronized (session) {

            try {
                session.getBasicRemote().sendText(message);

            } catch (IOException | IllegalStateException e) {
                System.err.println("Envoi WebSocket impossible : " + e.getMessage());
            }
        }
    }

    private void envoyerAction(Session session, String action) {

        JsonObject json = new JsonObject();
        json.addProperty("action", action);

        envoyer(session, json.toString());
    }

    private void envoyerErreur(Session session, String message) {

        JsonObject erreur = new JsonObject();

        erreur.addProperty("action", "erreur");
        erreur.addProperty("message", message);

        envoyer(session, erreur.toString());
    }
}
