<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="com.messagerie.util.Html" %>
<%@ page import="com.messagerie.services.Com" %>
<%
    String ctx = Html.echapper(request.getContextPath());
    String domaineMail = Html.echapper(Com.getDomaineMail());
%>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Inscription - Com</title>
    <link rel="stylesheet" href="<%= ctx %>/css/auth.css">
</head>
<body>

<div class="carte">
    <h1>Créer un compte</h1>
    <p class="sous-titre">Quelques secondes suffisent.</p>

    <% if (request.getAttribute("erreur") != null) { %>
        <p class="message-erreur"><%= Html.echapper(request.getAttribute("erreur")) %></p>
    <% } %>

    <form action="<%= ctx %>/register" method="post">

        <label for="nom">Nom</label>
        <input type="text" id="nom" name="nom" required maxlength="100" autocomplete="name"
               value="<%= Html.echapper(request.getAttribute("nom")) %>">

        <label for="email">Email (@<%= domaineMail %>)</label>
        <input type="email" id="email" name="email" required maxlength="150" autocomplete="email"
               placeholder="nom@<%= domaineMail %>"
               value="<%= Html.echapper(request.getAttribute("email")) %>">

        <label for="motDePasse">Mot de passe (6 caractères minimum)</label>
        <input type="password" id="motDePasse" name="motDePasse" required minlength="6" autocomplete="new-password">

        <label for="confirmation">Confirmer le mot de passe</label>
        <input type="password" id="confirmation" name="confirmation" required minlength="6" autocomplete="new-password">

        <button type="submit" class="principal">S'inscrire</button>
    </form>

    <p class="lien">Déjà un compte ? <a href="<%= ctx %>/login.jsp">Se connecter</a></p>
</div>

</body>
</html>
