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
    <title>Mon profil - Messagerie</title>
    <link rel="stylesheet" href="<%= ctx %>/css/auth.css">
</head>
<body data-context="<%= ctx %>">

<div class="carte">
    <h1>Mon profil</h1>
    <p class="sous-titre">Modifiez votre nom et votre photo.</p>

    <p id="retour" class="message-ok" hidden></p>
    <p id="erreur" class="message-erreur" hidden></p>

    <form id="formProfil">

        <div class="apercu-photo">
            <div class="avatar-grand" id="apercu">?</div>
            <span id="emailAffiche" class="sous-titre" style="margin:0"></span>
        </div>

        <label for="nom">Nom</label>
        <input type="text" id="nom" name="nom" required maxlength="100">

        <label for="photo">Photo (adresse https://… d'une image, facultatif)</label>
        <input type="url" id="photo" name="photo" maxlength="500" placeholder="https://exemple.com/moi.jpg">

        <button type="submit" class="principal" id="enregistrer">Enregistrer</button>
    </form>

    <p class="lien"><a href="<%= ctx %>/messagerie.jsp">&larr; Retour à la messagerie</a></p>
</div>

<script>
(function () {
    "use strict";

    var ctx = document.body.dataset.context;
    var champNom = document.getElementById("nom");
    var champPhoto = document.getElementById("photo");
    var apercu = document.getElementById("apercu");
    var ok = document.getElementById("retour");
    var ko = document.getElementById("erreur");
    var bouton = document.getElementById("enregistrer");

    function afficherApercu() {
        apercu.replaceChildren();
        var url = champPhoto.value.trim();

        if (/^https?:\/\//i.test(url)) {
            var img = document.createElement("img");
            img.alt = "";
            img.src = url;
            img.addEventListener("error", function () {
                apercu.textContent = (champNom.value.trim().charAt(0) || "?").toUpperCase();
            });
            apercu.appendChild(img);
        } else {
            apercu.textContent = (champNom.value.trim().charAt(0) || "?").toUpperCase();
        }
    }

    function message(zone, texte) {
        ok.hidden = true;
        ko.hidden = true;
        zone.textContent = texte;
        zone.hidden = false;
    }

    fetch(ctx + "/profil", { credentials: "same-origin" })
        .then(function (r) {
            if (r.status === 401) { window.location.href = ctx + "/login.jsp"; }
            return r.json();
        })
        .then(function (p) {
            champNom.value = p.nom || "";
            champPhoto.value = p.photo || "";
            document.getElementById("emailAffiche").textContent = p.email || "";
            afficherApercu();
        })
        .catch(function () { message(ko, "Impossible de charger votre profil."); });

    champNom.addEventListener("input", afficherApercu);
    champPhoto.addEventListener("change", afficherApercu);

    document.getElementById("formProfil").addEventListener("submit", function (e) {
        e.preventDefault();
        bouton.disabled = true;

        fetch(ctx + "/profil", {
            method: "POST",
            credentials: "same-origin",
            headers: { "Content-Type": "application/x-www-form-urlencoded;charset=UTF-8" },
            body: new URLSearchParams({ nom: champNom.value, photo: champPhoto.value }).toString()
        })
        .then(function (r) {
            return r.json().then(function (data) { return { ok: r.ok, data: data }; });
        })
        .then(function (res) {
            if (res.ok && res.data.succes) {
                message(ok, "Profil enregistré.");
            } else {
                message(ko, res.data.erreur || "L'enregistrement a échoué.");
            }
        })
        .catch(function () { message(ko, "Erreur réseau."); })
        .then(function () { bouton.disabled = false; });
    });
})();
</script>

</body>
</html>
