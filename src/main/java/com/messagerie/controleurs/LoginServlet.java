package com.messagerie.controleurs;

import java.io.IOException;

import org.mindrot.jbcrypt.BCrypt;

import com.messagerie.dao.UtilisateurDAO;
import com.messagerie.models.Utilisateur;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/login")
public class LoginServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private UtilisateurDAO utilisateurDAO;

    @Override
    public void init() throws ServletException {
        utilisateurDAO = new UtilisateurDAO();
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");

        String email = request.getParameter("email");

        if (email != null) {
            email = email.trim().toLowerCase();
        }
        String motDePasse = request.getParameter("motDePasse");

        // Vérification des champs
        if (email == null || motDePasse == null ||
            email.isBlank() || motDePasse.isBlank()) {

            request.setAttribute("erreur", "Veuillez remplir tous les champs.");
            request.getRequestDispatcher("/login.jsp").forward(request, response);
            return;
        }

        // Recherche de l'utilisateur dans la base de données
        Utilisateur utilisateur = utilisateurDAO.rechercherParEmail(email);

        // Vérification du mot de passe avec BCrypt
        if (utilisateur != null &&
            BCrypt.checkpw(motDePasse, utilisateur.getMotDePasse())) {

            // Création de la session (on change l'identifiant de session
            // si elle existait déjà : protection contre la fixation de session)
            HttpSession session = request.getSession();

            if (!session.isNew()) {
                request.changeSessionId();
            }

            session.setAttribute("utilisateurId", utilisateur.getId());
            session.setAttribute("utilisateurNom", utilisateur.getNom());
            session.setAttribute("utilisateurEmail", utilisateur.getEmail());

            utilisateurDAO.actualiserActivite(utilisateur.getId());

            // Redirection après connexion
            response.sendRedirect(request.getContextPath() + "/messagerie.jsp");

        } else {

            request.setAttribute("erreur", "Email ou mot de passe incorrect.");
            request.getRequestDispatcher("/login.jsp").forward(request, response);
        }
    }
}