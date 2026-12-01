package com.messagerie.controleurs;
import java.sql.SQLException;

import java.io.IOException;

import org.mindrot.jbcrypt.BCrypt;

import com.messagerie.dao.UtilisateurDAO;
import com.messagerie.models.Utilisateur;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
//import jakarta.servlet.http.HttpSession;


@WebServlet("/register")
public class EnregistrerServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private UtilisateurDAO utilisateurDAO;

    @Override
    public void init() throws ServletException {
        utilisateurDAO = new UtilisateurDAO();
    }

    @Override
    protected void doPost(HttpServletRequest request,
                          HttpServletResponse response)
                          throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");

        String nom = request.getParameter("nom");
        String email = request.getParameter("email");

        if (nom != null) {
            nom = nom.trim();
        }

        if (email != null) {
            email = email.trim().toLowerCase();
        }

        // Pour réafficher ce qui a déjà été saisi en cas d'erreur
        request.setAttribute("nom", nom);
        request.setAttribute("email", email);

        String motDePasse = request.getParameter("motDePasse");
        String confirmation = request.getParameter("confirmation");

        // Vérification des champs
        if (nom == null || email == null || motDePasse == null || confirmation == null || nom.isBlank() || email.isBlank() ||  motDePasse.isBlank() || confirmation.isBlank())
        {

            request.setAttribute("erreur", "Tous les champs sont obligatoires.");
            request.getRequestDispatcher("/Inscription.jsp").forward(request, response);
            return;
        }

        if (nom.length() > 100 || email.length() > 150) {

            request.setAttribute("erreur", "Nom ou email trop long.");
            request.getRequestDispatcher("/Inscription.jsp").forward(request, response);
            return;
        }

        if (motDePasse.length() < 6) {

            request.setAttribute("erreur", "Le mot de passe doit contenir au moins 6 caractères.");
            request.getRequestDispatcher("/Inscription.jsp").forward(request, response);
            return;
        }

        // Vérification des mots de passe
        if (!motDePasse.equals(confirmation)) 
        {

            request.setAttribute("erreur", "Les mots de passe ne correspondent pas.");
            request.getRequestDispatcher("/Inscription.jsp").forward(request, response);
            return;
        }

        // Vérification de l'email
        try {
            if (utilisateurDAO.emailExiste(email)) {

                request.setAttribute("erreur", "Cette adresse email existe déjà.");
                request.getRequestDispatcher("/Inscription.jsp").forward(request, response);

                return;
            }

        } catch (SQLException e) {

            e.printStackTrace();

            request.setAttribute("erreur", "Erreur lors de la vérification de l'adresse email.");
            request.getRequestDispatcher("/Inscription.jsp").forward(request, response);

            return;
        }

        // Hachage du mot de passe
        String motDePasseHache = BCrypt.hashpw(
            motDePasse,
            BCrypt.gensalt(12)
        );

        // Création de l'utilisateur
        Utilisateur user = new Utilisateur(
            nom,
            email,
            motDePasseHache
        );

        // Enregistrement
        boolean resultat = utilisateurDAO.ajouterUtilisateur(user);

        if (resultat) {

            response.sendRedirect(
                request.getContextPath() + "/login.jsp?success=1"
            );

        } else 
        {

            request.setAttribute("erreur", "Erreur lors de l'inscription.");
            request.getRequestDispatcher("/Inscription.jsp")
                   .forward(request, response);
        }
    }
}
