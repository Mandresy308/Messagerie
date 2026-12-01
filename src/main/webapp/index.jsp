<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%
    // Page d'accueil : on envoie directement vers la messagerie
    // (le filtre/la page redirige vers la connexion si besoin).
    if (session.getAttribute("utilisateurId") != null) {
        response.sendRedirect(request.getContextPath() + "/messagerie.jsp");
    } else {
        response.sendRedirect(request.getContextPath() + "/login.jsp");
    }
%>
