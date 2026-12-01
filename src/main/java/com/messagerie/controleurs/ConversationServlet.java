package com.messagerie.controleurs;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.Gson;
import com.messagerie.dao.ConversationDAO;
import com.messagerie.models.Conversation;
import com.messagerie.util.JsonUtil;
import com.messagerie.websocket.ChatEndpoint;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/conversations")
public class ConversationServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final ConversationDAO conversationDAO = new ConversationDAO();
    private final Gson gson = JsonUtil.gson();

    // Lister les conversations
    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        HttpSession session = request.getSession(false);

        if (session == null || session.getAttribute("utilisateurId") == null) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        int utilisateurId = (Integer) session.getAttribute("utilisateurId");

        List<Conversation> conversations =
                conversationDAO.listerConversations(utilisateurId);

        for (Conversation c : conversations) {
            c.setAutreEnLigne(ChatEndpoint.estEnLigne(c.getAutreUtilisateurId()));
        }

        response.getWriter().write(gson.toJson(conversations));
    }

    // Créer ou retrouver une conversation privée
    @Override
    protected void doPost(HttpServletRequest request,
                          HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        HttpSession session = request.getSession(false);

        if (session == null || session.getAttribute("utilisateurId") == null) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        int utilisateurConnecte =
                (Integer) session.getAttribute("utilisateurId");

        String idParametre = request.getParameter("utilisateurId");

        if (idParametre == null) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    "Identifiant du destinataire manquant.");
            return;
        }

        int autreUtilisateur;

        try {
            autreUtilisateur = Integer.parseInt(idParametre);
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    "Identifiant invalide.");
            return;
        }

        if (autreUtilisateur <= 0 || autreUtilisateur == utilisateurConnecte) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    "Destinataire invalide.");
            return;
        }

        int conversationId = conversationDAO.obtenirOuCreerConversation(
                utilisateurConnecte,
                autreUtilisateur
        );

        if (conversationId <= 0) {
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Impossible de créer la conversation.");
            return;
        }

        Map<String, Object> resultat = new HashMap<>();
        resultat.put("succes", true);
        resultat.put("conversationId", conversationId);

        response.getWriter().write(gson.toJson(resultat));
    }
}