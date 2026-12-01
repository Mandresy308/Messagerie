package com.messagerie.controleurs;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import com.google.gson.Gson;
import com.messagerie.util.JsonUtil;
import com.messagerie.dao.UtilisateurDAO;
import com.messagerie.models.Utilisateur;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/profil")
public class ProfilServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final UtilisateurDAO utilisateurDAO = new UtilisateurDAO();
    private final Gson gson = JsonUtil.gson();

    // Consulter le profil
    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response)
            throws ServletException, IOException
    {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        HttpSession session = request.getSession(false);

        if (session == null || session.getAttribute("utilisateurId") == null)
        {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        int id = (Integer) session.getAttribute("utilisateurId");

        Utilisateur utilisateur = utilisateurDAO.rechercherParId(id);

        if (utilisateur == null)
        {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        // Ne jamais envoyer le mot de passe au navigateur
        Map<String, Object> profil = new HashMap<>();
        profil.put("id", utilisateur.getId());
        profil.put("nom", utilisateur.getNom());
        profil.put("email", utilisateur.getEmail());
        profil.put("photo", utilisateur.getPhoto());
        profil.put("dateInscription", utilisateur.getDateInscription());
        profil.put("derniereActivite", utilisateur.getDerniereActivite());

        response.getWriter().write(gson.toJson(profil));
    }

    // Modifier le profil
    @Override
    protected void doPost(HttpServletRequest request,
                          HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        HttpSession session = request.getSession(false);

        if (session == null || session.getAttribute("utilisateurId") == null) 
        {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        int id = (Integer) session.getAttribute("utilisateurId");

        request.setCharacterEncoding("UTF-8");   // sinon les accents du nom sont corrompus

        String nom = request.getParameter("nom");
        String photo = request.getParameter("photo");

        // La photo est une URL affichée dans une balise <img> : on n'accepte
        // que http(s) (pas de "javascript:" ni de données arbitraires).
        if (photo != null) {
            photo = photo.trim();
        }

        if (photo != null && photo.isEmpty()) {
            photo = null;
        }

        if (photo != null && (photo.length() > 500
                || !(photo.startsWith("https://") || photo.startsWith("http://")))) {

            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().write("{\"erreur\":\"La photo doit être une adresse http(s) valide.\"}");
            return;
        }

        if (nom == null || nom.trim().isEmpty())
        {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().write("{\"erreur\":\"Le nom est obligatoire.\"}");
            return;
        }

        if (nom.trim().length() > 100) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().write("{\"erreur\":\"Le nom est trop long (100 caractères maximum).\"}");
            return;
        }

        boolean resultat = utilisateurDAO.modifierProfil(
            id,
            nom.trim(),
            photo
        );

        if (resultat) 
        {
            session.setAttribute("utilisateurNom", nom.trim());
            response.getWriter().write("{\"succes\":true}");
        }
        else 
        {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write("{\"succes\":false}");
        }
    }
}