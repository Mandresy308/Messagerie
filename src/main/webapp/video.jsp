<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="com.messagerie.util.Html" %>
<%
    if (session.getAttribute("utilisateurId") == null) {
        response.sendRedirect(request.getContextPath() + "/login.jsp");
        return;
    }

    response.setHeader("Cache-Control", "no-store");
    String ctx = Html.echapper(request.getContextPath());
%>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Com - Vidéo</title>
    <link rel="stylesheet" href="<%= ctx %>/css/com.css">
</head>
<body>
<header class="com-header">
    <a class="brand" href="<%= ctx %>/messagerie.jsp">Com</a>
    <nav aria-label="Services">
        <a href="<%= ctx %>/mail.jsp">Mail</a>
        <a href="<%= ctx %>/messagerie.jsp">Chat</a>
        <a href="<%= ctx %>/video.jsp" aria-current="page">Vidéo</a>
    </nav>
    <div class="header-links">
        <a href="<%= ctx %>/profil.jsp">Profil</a>
        <a href="<%= ctx %>/logout">Quitter</a>
    </div>
</header>
<main class="video-layout">
    <section class="mail-card">
        <h1>Appels audio et vidéo</h1>
        <p>Les appels ne sont pas encore activés : le contrat de l’API de provisionnement SIP/Asterisk n’a pas été fourni.</p>
        <p>Aucun appel ni compte SIP n’est simulé par cette page. La connexion dépendra de l’API existante, du serveur Asterisk, de SIP over WSS et d’un déploiement HTTPS.</p>
    </section>
</main>
</body>
</html>
