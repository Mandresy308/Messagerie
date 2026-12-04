<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.UUID" %>
<%@ page import="com.messagerie.util.Html" %>
<%
    if (session.getAttribute("utilisateurId") == null) {
        response.sendRedirect(request.getContextPath() + "/login.jsp");
        return;
    }

    response.setHeader("Cache-Control", "no-store");
    String csrf = (String) session.getAttribute("csrfMail");

    if (csrf == null) {
        csrf = UUID.randomUUID().toString();
        session.setAttribute("csrfMail", csrf);
    }

    String ctx = Html.echapper(request.getContextPath());
%>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Com - Mail</title>
    <link rel="stylesheet" href="<%= ctx %>/css/com.css">
</head>
<body data-context="<%= ctx %>" data-csrf="<%= Html.echapper(csrf) %>">
<header class="com-header">
    <a class="brand" href="<%= ctx %>/messagerie.jsp">Com</a>
    <nav aria-label="Services">
        <a href="<%= ctx %>/mail.jsp" aria-current="page">Mail</a>
        <a href="<%= ctx %>/messagerie.jsp">Chat</a>
        <a href="<%= ctx %>/video.jsp">Vidéo</a>
    </nav>
    <div class="header-links">
        <a href="<%= ctx %>/profil.jsp">Profil</a>
        <a href="<%= ctx %>/logout">Quitter</a>
    </div>
</header>

<main class="mail-layout">
    <aside class="mail-sidebar">
        <button id="nouveauMail" type="button" class="primary">Nouveau mail</button>
        <div class="mail-folders" aria-label="Dossiers">
            <button type="button" data-folder="INBOX" class="active">Réception</button>
            <button type="button" data-folder="Sent">Envoyés</button>
            <button type="button" data-folder="Trash">Corbeille</button>
        </div>
        <button id="deconnexionMail" type="button" class="link-button" hidden>Déconnecter la boîte</button>
        <p id="statutMail" class="status" role="status">Connexion à la boîte requise.</p>
    </aside>

    <section class="mail-content" aria-label="Courrier électronique">
        <section id="connexionMail" class="mail-card">
            <h1>Connexion à votre boîte</h1>
            <p>Votre adresse Com est utilisée. Le mot de passe de la boîte reste uniquement dans la session active.</p>
            <form id="formConnexionMail">
                <label for="motDePasseMail">Mot de passe de la boîte mail</label>
                <input id="motDePasseMail" type="password" autocomplete="current-password" required>
                <button class="primary" type="submit">Se connecter</button>
            </form>
        </section>

        <section id="listeMail" class="mail-card" hidden>
            <div class="mail-list-header">
                <h1 id="titreDossier">Réception</h1>
                <button id="actualiserMail" type="button">Actualiser</button>
            </div>
            <div id="listeMessages" class="mail-list" aria-live="polite"></div>
        </section>

        <section id="lectureMail" class="mail-card" hidden>
            <button id="retourListe" type="button">← Retour</button>
            <h1 id="sujetMail"></h1>
            <p id="enteteMail" class="muted"></p>
            <pre id="contenuMail" class="mail-body"></pre>
            <button id="repondreMail" type="button" class="primary">Répondre</button>
            <button id="supprimerMail" type="button" class="danger">Supprimer</button>
        </section>

        <section id="redactionMail" class="mail-card" hidden>
            <h1>Rédiger un mail</h1>
            <form id="formEnvoiMail">
                <label for="destinataireMail">Destinataire</label>
                <input id="destinataireMail" type="email" required maxlength="320">
                <label for="sujetMailInput">Sujet</label>
                <input id="sujetMailInput" type="text" required maxlength="998">
                <label for="contenuMailInput">Message</label>
                <textarea id="contenuMailInput" required maxlength="100000" rows="10"></textarea>
                <button class="primary" type="submit">Envoyer</button>
                <button id="annulerRedaction" type="button">Annuler</button>
            </form>
        </section>
    </section>
</main>
<script src="<%= ctx %>/js/mail.js"></script>
</body>
</html>
