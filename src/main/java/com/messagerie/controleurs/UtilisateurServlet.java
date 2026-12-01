package com.messagerie.controleurs;

import java.io.IOException;
import java.util.List;

import com.messagerie.dao.UtilisateurDAO;
import com.messagerie.models.Utilisateur;
import com.messagerie.util.JsonUtil;
import com.messagerie.websocket.ChatEndpoint;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Liste des personnes à qui on peut écrire (optionnellement filtrée par ?q=).
 */
@WebServlet("/utilisateurs")
public class UtilisateurServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final UtilisateurDAO utilisateurDAO = new UtilisateurDAO();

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

        String recherche = request.getParameter("q");

        List<Utilisateur> utilisateurs;

        if (recherche != null && !recherche.isBlank()) {
            utilisateurs = utilisateurDAO.rechercherUtilisateurs(
                recherche.trim(), utilisateurId);
        } else {
            utilisateurs = utilisateurDAO.listerUtilisateurs(utilisateurId);
        }

        // Statut "en ligne" = au moins un WebSocket ouvert
        for (Utilisateur u : utilisateurs) {
            u.setEnLigne(ChatEndpoint.estEnLigne(u.getId()));
        }

        response.getWriter().write(JsonUtil.gson().toJson(utilisateurs));
    }
}
