<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="com.messagerie.util.Html" %>
<%
    Integer utilisateurId = (Integer) session.getAttribute("utilisateurId");
    String utilisateurNom = (String) session.getAttribute("utilisateurNom");

    if (utilisateurId == null) {
        response.sendRedirect(request.getContextPath() + "/login.jsp");
        return;
    }

    // Empêche le navigateur de réafficher la page après déconnexion (bouton "retour")
    response.setHeader("Cache-Control", "no-store");
%>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Com - Chat</title>
    <link rel="stylesheet" href="<%= Html.echapper(request.getContextPath()) %>/css/messagerie.css">
</head>

<%-- Les données serveur passent par des attributs data-* (échappés),
     plutôt que par du JavaScript écrit en ligne : pas de risque d'injection. --%>
<body data-context="<%= Html.echapper(request.getContextPath()) %>"
      data-user-id="<%= utilisateurId %>"
      data-user-nom="<%= Html.echapper(utilisateurNom) %>">

<div class="application" id="application">

    <!-- BARRE LATÉRALE -->
    <aside class="sidebar">

        <header class="sidebar-header">
            <div class="me">
                <div class="avatar" id="monAvatar" aria-hidden="true"></div>
                <div class="me-info">
                    <strong id="monNom"></strong>
                    <span id="etatConnexion" class="etat etat-hors-ligne">Connexion…</span>
                </div>
            </div>
            <div class="header-actions">
                <a href="<%= Html.echapper(request.getContextPath()) %>/mail.jsp" title="Mail">Mail</a>
                <a href="<%= Html.echapper(request.getContextPath()) %>/messagerie.jsp" title="Chat">Chat</a>
                <a href="<%= Html.echapper(request.getContextPath()) %>/video.jsp" title="Appels vidéo">Vidéo</a>
                <a href="<%= Html.echapper(request.getContextPath()) %>/profil.jsp" title="Mon profil">Profil</a>
                <a href="<%= Html.echapper(request.getContextPath()) %>/logout" title="Se déconnecter">Quitter</a>
            </div>
        </header>

        <div class="search-container">
            <input type="search"
                   id="rechercheUtilisateur"
                   placeholder="Rechercher une personne…"
                   autocomplete="off"
                   aria-label="Rechercher une personne">
        </div>

        <div class="sidebar-body">

            <section>
                <h3 class="section-title">Discussions</h3>
                <div id="listeConversations" class="list-container" aria-live="polite">
                    <p class="loading">Chargement…</p>
                </div>
            </section>

            <section>
                <h3 class="section-title">Démarrer une discussion</h3>
                <div id="listeUtilisateurs" class="list-container" aria-live="polite">
                    <p class="loading">Chargement…</p>
                </div>
            </section>

        </div>

    </aside>

    <!-- ZONE DE DISCUSSION -->
    <main class="chat-area">

        <header class="chat-header">
            <button type="button" id="boutonRetour" class="btn-retour" aria-label="Retour à la liste">&larr;</button>
            <div class="avatar" id="avatarConversation" hidden></div>
            <div class="chat-titles">
                <h2 id="nomConversation">Bienvenue !</h2>
                <span id="statutConversation">Sélectionnez une personne pour discuter</span>
            </div>
        </header>

        <section id="zoneMessages" class="messages-container" aria-live="polite">
            <div class="welcome-message">
                <h2>Bienvenue dans votre messagerie</h2>
                <p>Choisissez une discussion ou une personne dans la liste pour commencer.</p>
            </div>
        </section>

        <div id="notification" class="toast" role="status" hidden></div>

        <form id="formulaireMessage" class="message-form" autocomplete="off">
            <input type="text"
                   id="contenuMessage"
                   placeholder="Écrivez votre message…"
                   maxlength="4000"
                   autocomplete="off"
                   aria-label="Votre message"
                   disabled>
            <button type="submit" id="boutonEnvoyer" disabled>Envoyer</button>
        </form>

    </main>

</div>

<script src="<%= Html.echapper(request.getContextPath()) %>/js/messagerie.js"></script>

</body>
</html>
