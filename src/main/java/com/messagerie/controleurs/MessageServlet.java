package com.messagerie.controleurs;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.Gson;
import com.messagerie.dao.MessageDAO;
import com.messagerie.models.Message;
import com.messagerie.util.JsonUtil;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/messages")
public class MessageServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final MessageDAO messageDAO = new MessageDAO();
    private final Gson gson = JsonUtil.gson();

    // Récupérer l'historique des messages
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

        String idParametre = request.getParameter("conversationId");

        if (idParametre == null) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    "Identifiant de conversation manquant.");
            return;
        }

        int conversationId;

        try {
            conversationId = Integer.parseInt(idParametre);
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    "Identifiant invalide.");
            return;
        }

        int utilisateurId = (Integer) session.getAttribute("utilisateurId");

        List<Message> messages = messageDAO.historiqueMessages(
                conversationId,
                utilisateurId
        );

        response.getWriter().write(gson.toJson(messages));
    }

    // Marquer un message comme lu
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

        int utilisateurId = (Integer) session.getAttribute("utilisateurId");

        String action = request.getParameter("action");

        // Marquer toute une conversation comme lue (ouverture de la conversation)
        if ("lireConversation".equals(action)) {

            String convParametre = request.getParameter("conversationId");
            int conversationId;

            try {
                conversationId = Integer.parseInt(convParametre);
            } catch (NumberFormatException e) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                        "Identifiant de conversation invalide.");
                return;
            }

            int nombre = messageDAO.marquerConversationLue(
                    conversationId, utilisateurId);

            Map<String, Object> reponse = new HashMap<>();
            reponse.put("succes", nombre >= 0);
            reponse.put("marques", Math.max(nombre, 0));

            if (nombre < 0) {
                response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            }

            response.getWriter().write(gson.toJson(reponse));
            return;
        }

        String messageIdParametre = request.getParameter("messageId");

        if (!"lire".equals(action) || messageIdParametre == null) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    "Paramètres invalides.");
            return;
        }

        int messageId;

        try {
            messageId = Integer.parseInt(messageIdParametre);
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    "Identifiant de message invalide.");
            return;
        }

        boolean resultat = messageDAO.marquerCommeLu(
                messageId,
                utilisateurId
        );

        Map<String, Object> reponse = new HashMap<>();
        reponse.put("succes", resultat);

        if (!resultat) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        }

        response.getWriter().write(gson.toJson(reponse));
    }
}