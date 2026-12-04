(function () {
    "use strict";

    var context = document.body.dataset.context || "";
    var csrf = document.body.dataset.csrf || "";
    var dossierActif = "INBOX";
    var uidActif = null;
    var mailActif = null;
    var dossiers = {
        INBOX: "Réception",
        Sent: "Envoyés",
        Trash: "Corbeille"
    };
    var el = {
        statut: document.getElementById("statutMail"),
        connexion: document.getElementById("connexionMail"),
        liste: document.getElementById("listeMail"),
        messages: document.getElementById("listeMessages"),
        lecture: document.getElementById("lectureMail"),
        redaction: document.getElementById("redactionMail")
    };

    function requete(url, options) {
        options = options || {};
        options.credentials = "same-origin";
        options.headers = options.headers || {};
        options.headers.Accept = "application/json";

        if (options.method === "POST") {
            options.headers["X-CSRF-Token"] = csrf;
        }

        return fetch(context + url, options).then(function (response) {
            if (response.status === 401) {
                window.location.href = context + "/login.jsp";
                throw new Error("Session expirée.");
            }

            if (!response.ok) {
                return response.text().then(function (text) {
                    throw new Error(text || "Erreur serveur (" + response.status + ").");
                });
            }

            return response.json();
        });
    }

    function poster(url, valeurs) {
        return requete(url, {
            method: "POST",
            headers: { "Content-Type": "application/x-www-form-urlencoded;charset=UTF-8" },
            body: new URLSearchParams(valeurs).toString()
        });
    }

    function afficherErreur(erreur) {
        el.statut.textContent = erreur.message || "Une erreur est survenue.";
    }

    function afficherVue(vue) {
        el.connexion.hidden = vue !== "connexion";
        el.liste.hidden = vue !== "liste";
        el.lecture.hidden = vue !== "lecture";
        el.redaction.hidden = vue !== "redaction";
    }

    function chargerListe() {
        el.statut.textContent = "Chargement…";
        document.getElementById("titreDossier").textContent = dossiers[dossierActif];

        return requete("/mail/liste?folder=" + encodeURIComponent(dossierActif))
            .then(function (mails) {
                el.messages.replaceChildren();

                if (!mails.length) {
                    el.messages.textContent = "Aucun mail dans ce dossier.";
                }

                mails.forEach(function (mail) {
                    var bouton = document.createElement("button");
                    bouton.type = "button";
                    bouton.className = "mail-row" + (mail.lu ? "" : " unread");

                    var sujet = document.createElement("strong");
                    sujet.textContent = mail.sujet || "(sans sujet)";
                    var expediteur = document.createElement("span");
                    expediteur.textContent = mail.expediteur || "";
                    var date = document.createElement("time");
                    date.textContent = mail.dateEnvoi
                        ? new Date(mail.dateEnvoi).toLocaleString("fr-FR")
                        : "";

                    bouton.append(sujet, expediteur, date);
                    bouton.addEventListener("click", function () {
                        lireMail(mail.uid);
                    });
                    el.messages.appendChild(bouton);
                });

                el.statut.textContent = "Boîte connectée.";
                afficherVue("liste");
            })
            .catch(afficherErreur);
    }

    function lireMail(uid) {
        uidActif = uid;
        requete("/mail/lire?folder=" + encodeURIComponent(dossierActif)
                + "&uid=" + encodeURIComponent(uid))
            .then(function (mail) {
                mailActif = mail;
                document.getElementById("sujetMail").textContent = mail.sujet || "(sans sujet)";
                document.getElementById("enteteMail").textContent =
                    "De : " + (mail.expediteur || "") + "   À : " + (mail.destinataire || "");
                document.getElementById("contenuMail").textContent = mail.contenu || "";
                document.getElementById("supprimerMail").hidden = dossierActif === "Trash";
                afficherVue("lecture");
            })
            .catch(afficherErreur);
    }

    function connecter() {
        var motDePasse = document.getElementById("motDePasseMail").value;

        poster("/mail/connexion", { motDePasse: motDePasse })
            .then(function () {
                document.getElementById("motDePasseMail").value = "";
                document.getElementById("deconnexionMail").hidden = false;
                return chargerListe();
            })
            .catch(afficherErreur);
    }

    document.getElementById("formConnexionMail").addEventListener("submit", function (event) {
        event.preventDefault();
        connecter();
    });

    document.querySelectorAll("[data-folder]").forEach(function (bouton) {
        bouton.addEventListener("click", function () {
            dossierActif = bouton.dataset.folder;
            document.querySelectorAll("[data-folder]").forEach(function (element) {
                element.classList.toggle("active", element === bouton);
            });
            chargerListe();
        });
    });

    document.getElementById("nouveauMail").addEventListener("click", function () {
        afficherVue("redaction");
    });

    document.getElementById("actualiserMail").addEventListener("click", chargerListe);
    document.getElementById("retourListe").addEventListener("click", function () {
        afficherVue("liste");
    });
    document.getElementById("repondreMail").addEventListener("click", function () {
        if (!mailActif) {
            return;
        }

        var correspondance = mailActif.expediteur.match(/<([^>]+)>/);
        var adresse = correspondance ? correspondance[1] : mailActif.expediteur;
        var sujet = mailActif.sujet || "";
        document.getElementById("destinataireMail").value = adresse;
        document.getElementById("sujetMailInput").value =
            /^re:/i.test(sujet) ? sujet : "Re: " + sujet;
        afficherVue("redaction");
    });
    document.getElementById("annulerRedaction").addEventListener("click", function () {
        afficherVue("liste");
    });

    document.getElementById("formEnvoiMail").addEventListener("submit", function (event) {
        event.preventDefault();
        poster("/mail/envoyer", {
            destinataire: document.getElementById("destinataireMail").value,
            sujet: document.getElementById("sujetMailInput").value,
            contenu: document.getElementById("contenuMailInput").value
        }).then(function () {
            el.statut.textContent = "Mail envoyé.";
            document.getElementById("formEnvoiMail").reset();
            afficherVue("liste");
        }).catch(afficherErreur);
    });

    document.getElementById("supprimerMail").addEventListener("click", function () {
        if (uidActif === null) {
            return;
        }

        poster("/mail/supprimer", { folder: dossierActif, uid: uidActif })
            .then(chargerListe)
            .catch(afficherErreur);
    });

    requete("/mail/etat").then(function (etat) {
        if (etat.connecte) {
            document.getElementById("deconnexionMail").hidden = false;
            chargerListe();
        }
    }).catch(afficherErreur);

    document.getElementById("deconnexionMail").addEventListener("click", function () {
        poster("/mail/deconnexion", {}).then(function () {
            document.getElementById("deconnexionMail").hidden = true;
            afficherVue("connexion");
            el.statut.textContent = "Connexion à la boîte requise.";
        }).catch(afficherErreur);
    });
})();
