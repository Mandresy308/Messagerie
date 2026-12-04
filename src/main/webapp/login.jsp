<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="com.messagerie.util.Html" %>
<%
    // Déjà connecté : inutile de repasser par la page de connexion
    if (session.getAttribute("utilisateurId") != null) {
        response.sendRedirect(request.getContextPath() + "/messagerie.jsp");
        return;
    }
    String ctx = Html.echapper(request.getContextPath());
%>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Connexion - Com</title>
    <link rel="stylesheet" href="<%= ctx %>/css/auth.css">
</head>
<body>

<div class="carte">
    <h1>Com</h1>
    <p class="sous-titre">Mail, chat et appels vidéo dans un même espace.</p>

    <% if (request.getParameter("success") != null) { %>
        <p class="message-ok">Inscription réussie ! Vous pouvez maintenant vous connecter.</p>
    <% } %>

    <% if (request.getAttribute("erreur") != null) { %>
        <p class="message-erreur"><%= Html.echapper(request.getAttribute("erreur")) %></p>
    <% } %>

    <form action="<%= ctx %>/login" method="post">

        <label for="email">Email</label>
        <input type="email" id="email" name="email" required autofocus autocomplete="username">

        <label for="motDePasse">Mot de passe</label>
        <input type="password" id="motDePasse" name="motDePasse" required autocomplete="current-password">

        <button type="submit" class="principal">Se connecter</button>
    </form>

    <p class="lien">Pas encore de compte ? <a href="<%= ctx %>/Inscription.jsp">Créer un compte</a></p>
</div>

</body>
</html>
