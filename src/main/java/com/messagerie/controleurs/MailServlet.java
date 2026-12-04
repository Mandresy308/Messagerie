package com.messagerie.controleurs;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import com.google.gson.Gson;
import com.messagerie.dao.MailDAO;
import com.messagerie.models.Mail;
import com.messagerie.services.Com;
import com.messagerie.util.JsonUtil;

import jakarta.mail.MessagingException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/mail/*")
public class MailServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final String SESSION_MOT_DE_PASSE = "mailMotDePasse";
    private static final String SESSION_CSRF = "csrfMail";

    private final MailDAO mailDAO = new MailDAO();
    private final Gson gson = JsonUtil.gson();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession(false);

        if (session == null || session.getAttribute("utilisateurId") == null) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        String chemin = request.getPathInfo();

        if ("/etat".equals(chemin)) {
            repondreJson(response, Map.of(
                    "connecte", session.getAttribute(SESSION_MOT_DE_PASSE) != null,
                    "domaine", Com.getDomaineMail()));
            return;
        }

        String motDePasse = (String) session.getAttribute(SESSION_MOT_DE_PASSE);

        if (motDePasse == null) {
            response.sendError(HttpServletResponse.SC_CONFLICT, "Connectez-vous à votre boîte mail.");
            return;
        }

        String adresse = (String) session.getAttribute("utilisateurEmail");
        String dossier = request.getParameter("folder");

        if (dossier == null || dossier.isBlank()) {
            dossier = "INBOX";
        }

        if (!dossierValide(dossier)) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Dossier mail invalide.");
            return;
        }

        try {
            if ("/liste".equals(chemin)) {
                List<Mail> mails = mailDAO.lister(dossier, adresse, motDePasse);
                repondreJson(response, mails);
                return;
            }

            if ("/lire".equals(chemin)) {
                long uid = lireUid(request.getParameter("uid"));
                Mail mail = mailDAO.lire(dossier, uid, adresse, motDePasse);
                repondreJson(response, mail);
                return;
            }

            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        } catch (IllegalArgumentException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Identifiant de mail invalide.");
        } catch (MessagingException e) {
            getServletContext().log("Échec d'accès à la boîte mail", e);
            response.sendError(HttpServletResponse.SC_BAD_GATEWAY, "Le serveur mail a refusé la demande.");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        request.setCharacterEncoding("UTF-8");
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession(false);

        if (session == null || session.getAttribute("utilisateurId") == null) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        if (!verifierCsrf(request, session)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Jeton de sécurité invalide.");
            return;
        }

        String chemin = request.getPathInfo();
        String adresse = (String) session.getAttribute("utilisateurEmail");

        try {
            if ("/connexion".equals(chemin)) {
                connecter(request, response, session, adresse);
                return;
            }

            if ("/deconnexion".equals(chemin)) {
                session.removeAttribute(SESSION_MOT_DE_PASSE);
                repondreJson(response, Map.of("succes", true));
                return;
            }

            String motDePasse = (String) session.getAttribute(SESSION_MOT_DE_PASSE);

            if (motDePasse == null) {
                response.sendError(HttpServletResponse.SC_CONFLICT, "Connectez-vous à votre boîte mail.");
                return;
            }

            if ("/envoyer".equals(chemin)) {
                envoyer(request, response, adresse, motDePasse);
                return;
            }

            if ("/supprimer".equals(chemin)) {
                String dossier = request.getParameter("folder");
                if (!dossierValide(dossier)) {
                    throw new IllegalArgumentException("Dossier mail invalide.");
                }

                long uid = lireUid(request.getParameter("uid"));
                mailDAO.supprimer(dossier, uid, adresse, motDePasse);
                repondreJson(response, Map.of("succes", true));
                return;
            }

            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        } catch (IllegalArgumentException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        } catch (MessagingException e) {
            getServletContext().log("Échec d'opération sur la boîte mail", e);
            response.sendError(HttpServletResponse.SC_BAD_GATEWAY, "Le serveur mail a refusé la demande.");
        }
    }

    private void connecter(
            HttpServletRequest request,
            HttpServletResponse response,
            HttpSession session,
            String adresse) throws IOException, MessagingException {
        String motDePasse = request.getParameter("motDePasse");

        if (!adresseValide(adresse) || motDePasse == null || motDePasse.isBlank()) {
            throw new IllegalArgumentException("Adresse ou mot de passe de boîte invalide.");
        }

        mailDAO.verifierConnexion(adresse, motDePasse);
        session.setAttribute(SESSION_MOT_DE_PASSE, motDePasse);
        repondreJson(response, Map.of("succes", true));
    }

    private void envoyer(
            HttpServletRequest request,
            HttpServletResponse response,
            String adresse,
            String motDePasse) throws IOException, MessagingException {
        String destinataire = valeur(request.getParameter("destinataire"), "Destinataire manquant.");
        String sujet = valeur(request.getParameter("sujet"), "Sujet manquant.");
        String contenu = valeur(request.getParameter("contenu"), "Contenu du mail manquant.");

        if (destinataire.length() > 320 || sujet.length() > 998 || contenu.length() > 100000) {
            throw new IllegalArgumentException("Le mail dépasse la taille maximale autorisée.");
        }

        Mail mail = new Mail();
        mail.setExpediteur(adresse);
        mail.setDestinataire(destinataire);
        mail.setSujet(sujet);
        mail.setContenu(contenu);
        Com.envoyerMail(mail, adresse, motDePasse);
        repondreJson(response, Map.of("succes", true));
    }

    private String valeur(String valeur, String erreur) {
        if (valeur == null || valeur.isBlank()) {
            throw new IllegalArgumentException(erreur);
        }

        return valeur.trim();
    }

    private long lireUid(String valeur) {
        long uid = Long.parseLong(valeur);

        if (uid <= 0) {
            throw new IllegalArgumentException("Identifiant de mail invalide.");
        }

        return uid;
    }

    private boolean adresseValide(String adresse) {
        return adresse != null
                && adresse.toLowerCase().endsWith("@" + Com.getDomaineMail().toLowerCase());
    }

    private boolean dossierValide(String dossier) {
        return "INBOX".equals(dossier)
                || Com.getDossierEnvoyes().equals(dossier)
                || Com.getDossierCorbeille().equals(dossier);
    }

    private boolean verifierCsrf(HttpServletRequest request, HttpSession session) {
        String attendu = (String) session.getAttribute(SESSION_CSRF);
        String recu = request.getHeader("X-CSRF-Token");
        return attendu != null && attendu.equals(recu);
    }

    private void repondreJson(HttpServletResponse response, Object donnees)
            throws IOException {
        response.getWriter().write(gson.toJson(donnees));
    }
}
