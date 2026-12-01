/* ============================================================
   Messagerie - code du navigateur
   ------------------------------------------------------------
   - charge la liste des discussions et des personnes à contacter
   - ouvre une discussion (historique + temps réel via WebSocket)
   - gère présence "en ligne", "écrit...", messages non lus
   Aucune donnée venant du serveur n'est insérée avec innerHTML :
   tout passe par textContent / createElement (pas de faille XSS).
   ============================================================ */
(function () {
    "use strict";

    var body = document.body;
    var CONTEXT = body.dataset.context || "";
    var MOI = {
        id: parseInt(body.dataset.userId, 10),
        nom: body.dataset.userNom || ""
    };

    function $(id) { return document.getElementById(id); }

    var el = {
        application: $("application"),
        monAvatar: $("monAvatar"),
        monNom: $("monNom"),
        etat: $("etatConnexion"),
        recherche: $("rechercheUtilisateur"),
        conversations: $("listeConversations"),
        utilisateurs: $("listeUtilisateurs"),
        retour: $("boutonRetour"),
        avatarConv: $("avatarConversation"),
        nomConv: $("nomConversation"),
        statutConv: $("statutConversation"),
        messages: $("zoneMessages"),
        notification: $("notification"),
        formulaire: $("formulaireMessage"),
        saisie: $("contenuMessage"),
        envoyer: $("boutonEnvoyer")
    };

    var TITRE_PAGE = document.title;

    var etat = {
        conversations: [],
        utilisateurs: [],
        erreurConversations: false,
        erreurUtilisateurs: false,
        recherche: "",
        conversationActive: null,
        idsAffiches: new Set(),
        dernierJour: null,
        tokenHistorique: 0,
        tokenUtilisateurs: 0,
        timerRecherche: null,
        timerNotification: null,
        ecritJusqua: 0,
        dernierEnvoiSaisie: 0,
        ws: null,
        dejaConnecte: false,
        tentatives: 0,
        timerReconnexion: null,
        timerPing: null,
        fermetureVolontaire: false
    };

    /* ---------------------------------------------------------
       Outils
       --------------------------------------------------------- */

    function normaliser(texte) {
        return (texte || "")
            .normalize("NFD")
            .replace(/[\u0300-\u036f]/g, "")
            .toLowerCase();
    }

    function parseDate(valeur) {
        if (!valeur) { return null; }
        var d = new Date(valeur);
        return isNaN(d.getTime()) ? null : d;
    }

    function memeJour(a, b) {
        return a.getFullYear() === b.getFullYear()
            && a.getMonth() === b.getMonth()
            && a.getDate() === b.getDate();
    }

    function hier() {
        var d = new Date();
        d.setDate(d.getDate() - 1);
        return d;
    }

    function formatHeure(d) {
        return d.toLocaleTimeString("fr-FR", { hour: "2-digit", minute: "2-digit" });
    }

    function formatDateCourte(d) {
        return d.toLocaleDateString("fr-FR", { day: "2-digit", month: "2-digit" });
    }

    // Heure affichée à droite d'une conversation
    function heureListe(d) {
        if (!d) { return ""; }
        var now = new Date();
        if (memeJour(d, now)) { return formatHeure(d); }
        if (memeJour(d, hier())) { return "Hier"; }
        return formatDateCourte(d);
    }

    // Séparateur de jour dans la discussion
    function libelleJour(d) {
        var now = new Date();
        if (memeJour(d, now)) { return "Aujourd'hui"; }
        if (memeJour(d, hier())) { return "Hier"; }
        var options = { weekday: "long", day: "numeric", month: "long" };
        if (d.getFullYear() !== now.getFullYear()) { options.year = "numeric"; }
        return d.toLocaleDateString("fr-FR", options);
    }

    function libelleVu(d) {
        if (!d) { return "Hors ligne"; }
        var now = new Date();
        if (memeJour(d, now)) { return "Vu aujourd'hui à " + formatHeure(d); }
        if (memeJour(d, hier())) { return "Vu hier à " + formatHeure(d); }
        return "Vu le " + d.toLocaleDateString("fr-FR");
    }

    function initiale(nom) {
        var n = (nom || "").trim();
        return n ? n.charAt(0).toUpperCase() : "?";
    }

    // Couleur stable pour chaque personne, calculée à partir de son nom
    function couleur(nom) {
        var h = 0;
        var texte = nom || "";
        for (var i = 0; i < texte.length; i++) {
            h = (h * 31 + texte.charCodeAt(i)) % 360;
        }
        return "hsl(" + h + ", 55%, 42%)";
    }

    function photoValide(url) {
        return typeof url === "string" && /^https?:\/\//i.test(url);
    }

    function remplirAvatar(div, nom, photo, enLigne) {
        div.replaceChildren();
        div.style.background = couleur(nom);

        var lettre = document.createTextNode(initiale(nom));

        if (photoValide(photo)) {
            var img = document.createElement("img");
            img.alt = "";
            img.src = photo;
            img.addEventListener("error", function () {
                img.remove();
                div.insertBefore(lettre, div.firstChild);
            });
            div.appendChild(img);
        } else {
            div.appendChild(lettre);
        }

        if (enLigne) {
            var point = document.createElement("span");
            point.className = "point";
            div.appendChild(point);
        }

        return div;
    }

    function creerAvatar(nom, photo, enLigne) {
        var div = document.createElement("div");
        div.className = "avatar";
        return remplirAvatar(div, nom, photo, enLigne);
    }

    function notifier(texte) {
        el.notification.textContent = texte;
        el.notification.hidden = false;
        clearTimeout(etat.timerNotification);
        etat.timerNotification = setTimeout(function () {
            el.notification.hidden = true;
        }, 3800);
    }

    /* ---------------------------------------------------------
       Appels HTTP
       --------------------------------------------------------- */

    function sessionExpiree() {
        window.location.href = CONTEXT + "/login.jsp";
    }

    function requete(chemin, options) {
        return fetch(CONTEXT + chemin, options).then(function (res) {
            if (res.status === 401) {
                sessionExpiree();
                throw new Error("Session expirée");
            }
            if (!res.ok) {
                throw new Error("Erreur serveur (" + res.status + ")");
            }
            return res.json();
        });
    }

    function lire(chemin) {
        return requete(chemin, {
            credentials: "same-origin",
            headers: { "Accept": "application/json" }
        });
    }

    function ecrire(chemin, parametres) {
        return requete(chemin, {
            method: "POST",
            credentials: "same-origin",
            headers: {
                "Accept": "application/json",
                "Content-Type": "application/x-www-form-urlencoded;charset=UTF-8"
            },
            body: new URLSearchParams(parametres).toString()
        });
    }

    /* ---------------------------------------------------------
       Liste de gauche : discussions + personnes
       --------------------------------------------------------- */

    function trouverConversation(id) {
        for (var i = 0; i < etat.conversations.length; i++) {
            if (etat.conversations[i].id === id) { return etat.conversations[i]; }
        }
        return null;
    }

    function message(zone, texte, estErreur, actionTexte, action) {
        var p = document.createElement("p");
        p.className = "vide" + (estErreur ? " erreur" : "");
        p.textContent = texte;

        if (action) {
            var b = document.createElement("button");
            b.type = "button";
            b.textContent = actionTexte;
            b.addEventListener("click", action);
            p.appendChild(b);
        }

        zone.replaceChildren(p);
    }

    function elementConversation(c) {
        var bouton = document.createElement("button");
        bouton.type = "button";
        bouton.className = "contact"
            + (c.id === etat.conversationActive ? " active" : "")
            + (c.nonLus > 0 ? " non-lu" : "");
        bouton.dataset.conversation = c.id;

        bouton.appendChild(creerAvatar(c.autreNom, c.autrePhoto, c.autreEnLigne));

        var info = document.createElement("div");
        info.className = "contact-info";

        var ligne1 = document.createElement("div");
        ligne1.className = "contact-ligne";
        var nom = document.createElement("span");
        nom.className = "contact-nom";
        nom.textContent = c.autreNom || "Utilisateur";
        var heure = document.createElement("span");
        heure.className = "contact-heure";
        heure.textContent = heureListe(parseDate(c.derniereActivite));
        ligne1.appendChild(nom);
        ligne1.appendChild(heure);

        var ligne2 = document.createElement("div");
        ligne2.className = "contact-ligne";
        var apercu = document.createElement("span");
        apercu.className = "contact-apercu";
        apercu.textContent = c.dernierMessage || "Aucun message";
        ligne2.appendChild(apercu);

        if (c.nonLus > 0) {
            var badge = document.createElement("span");
            badge.className = "badge";
            badge.textContent = c.nonLus > 99 ? "99+" : String(c.nonLus);
            ligne2.appendChild(badge);
        }

        info.appendChild(ligne1);
        info.appendChild(ligne2);
        bouton.appendChild(info);

        bouton.addEventListener("click", function () {
            ouvrirConversation(c.id);
        });

        return bouton;
    }

    function elementUtilisateur(u) {
        var bouton = document.createElement("button");
        bouton.type = "button";
        bouton.className = "contact";
        bouton.dataset.utilisateur = u.id;

        bouton.appendChild(creerAvatar(u.nom, u.photo, u.enLigne));

        var info = document.createElement("div");
        info.className = "contact-info";

        var nom = document.createElement("div");
        nom.className = "contact-nom";
        nom.textContent = u.nom;

        var statut = document.createElement("div");
        statut.className = "contact-statut" + (u.enLigne ? " en-ligne" : "");
        statut.textContent = u.enLigne ? "En ligne" : libelleVu(parseDate(u.derniereActivite));

        info.appendChild(nom);
        info.appendChild(statut);
        bouton.appendChild(info);

        bouton.addEventListener("click", function () {
            demarrerAvec(u);
        });

        return bouton;
    }

    function rendreConversations() {
        var zone = el.conversations;
        var q = normaliser(etat.recherche);

        if (etat.erreurConversations) {
            message(zone, "Impossible de charger les discussions.", true,
                "Réessayer", chargerConversations);
            return;
        }

        var liste = etat.conversations.filter(function (c) {
            return !q || normaliser(c.autreNom).indexOf(q) !== -1;
        });

        if (!liste.length) {
            message(zone, q ? "Aucune discussion ne correspond."
                            : "Aucune discussion pour l'instant.");
            return;
        }

        zone.replaceChildren.apply(zone, liste.map(elementConversation));
    }

    function rendreUtilisateurs() {
        var zone = el.utilisateurs;

        if (etat.erreurUtilisateurs) {
            message(zone, "Impossible de charger les utilisateurs.", true,
                "Réessayer", chargerUtilisateurs);
            return;
        }

        // On ne propose ici que les personnes avec qui il n'y a pas
        // encore de discussion (les autres sont déjà dans "Discussions").
        var dejaEnDiscussion = new Set(etat.conversations.map(function (c) {
            return c.autreUtilisateurId;
        }));

        var liste = etat.utilisateurs.filter(function (u) {
            return !dejaEnDiscussion.has(u.id);
        });

        if (!liste.length) {
            if (etat.recherche) {
                message(zone, "Aucune autre personne trouvée.");
            } else if (!etat.utilisateurs.length) {
                message(zone, "Aucun autre utilisateur inscrit pour le moment.");
            } else {
                message(zone, "Vous avez déjà une discussion avec tout le monde.");
            }
            return;
        }

        zone.replaceChildren.apply(zone, liste.map(elementUtilisateur));
    }

    function rendreListes() {
        rendreConversations();
        rendreUtilisateurs();
    }

    function majTitre() {
        var total = etat.conversations.reduce(function (somme, c) {
            return somme + (c.nonLus || 0);
        }, 0);
        document.title = (total > 0 ? "(" + total + ") " : "") + TITRE_PAGE;
    }

    function chargerConversations() {
        return lire("/conversations").then(function (liste) {
            etat.conversations = Array.isArray(liste) ? liste : [];
            etat.erreurConversations = false;
        }).catch(function (e) {
            console.error(e);
            etat.erreurConversations = true;
        }).then(function () {
            rendreListes();
            majTitre();
            majEntete();
        });
    }

    function chargerUtilisateurs() {
        var token = ++etat.tokenUtilisateurs;
        var chemin = "/utilisateurs" + (etat.recherche
            ? "?q=" + encodeURIComponent(etat.recherche) : "");

        return lire(chemin).then(function (liste) {
            if (token !== etat.tokenUtilisateurs) { return; }   // réponse périmée
            etat.utilisateurs = Array.isArray(liste) ? liste : [];
            etat.erreurUtilisateurs = false;
            rendreUtilisateurs();
        }).catch(function (e) {
            if (token !== etat.tokenUtilisateurs) { return; }
            console.error(e);
            etat.erreurUtilisateurs = true;
            rendreUtilisateurs();
        });
    }

    /* ---------------------------------------------------------
       En-tête de la discussion
       --------------------------------------------------------- */

    function majEntete() {
        var conv = trouverConversation(etat.conversationActive);

        if (!conv) {
            el.avatarConv.hidden = true;
            el.nomConv.textContent = "Bienvenue !";
            el.statutConv.textContent = "Sélectionnez une personne pour discuter";
            el.statutConv.className = "";
            return;
        }

        el.avatarConv.hidden = false;
        remplirAvatar(el.avatarConv, conv.autreNom, conv.autrePhoto, conv.autreEnLigne);
        el.nomConv.textContent = conv.autreNom || "Utilisateur";

        if (Date.now() < etat.ecritJusqua) {
            el.statutConv.textContent = "est en train d'écrire…";
            el.statutConv.className = "en-ligne";
        } else if (conv.autreEnLigne) {
            el.statutConv.textContent = "En ligne";
            el.statutConv.className = "en-ligne";
        } else {
            el.statutConv.textContent = libelleVu(parseDate(conv.autreDerniereActivite));
            el.statutConv.className = "";
        }
    }

    function activerSaisie(actif) {
        el.saisie.disabled = !actif;
        el.envoyer.disabled = !actif;
    }

    /* ---------------------------------------------------------
       Messages
       --------------------------------------------------------- */

    function messageVide(texte) {
        var div = document.createElement("div");
        div.className = "welcome-message";
        var p = document.createElement("p");
        p.textContent = texte;
        div.appendChild(p);
        el.messages.replaceChildren(div);
    }

    function proveDuBas() {
        var z = el.messages;
        return z.scrollHeight - z.scrollTop - z.clientHeight < 120;
    }

    function defiler() {
        el.messages.scrollTop = el.messages.scrollHeight;
    }

    function ajouterMessage(m) {
        if (etat.idsAffiches.has(m.id)) { return; }
        etat.idsAffiches.add(m.id);

        var placeholder = el.messages.querySelector(".welcome-message");
        if (placeholder) { placeholder.remove(); }

        var suivre = proveDuBas();
        var date = parseDate(m.dateEnvoi);
        var envoye = m.expediteurId === MOI.id;

        if (date) {
            var cle = date.getFullYear() + "-" + date.getMonth() + "-" + date.getDate();
            if (cle !== etat.dernierJour) {
                etat.dernierJour = cle;
                var sep = document.createElement("div");
                sep.className = "separateur-jour";
                sep.textContent = libelleJour(date);
                el.messages.appendChild(sep);
            }
        }

        var bulle = document.createElement("div");
        bulle.className = "message " + (envoye ? "sent" : "received");

        var texte = document.createTextNode(m.contenu || "");
        bulle.appendChild(texte);

        var heure = document.createElement("span");
        heure.className = "message-time";
        heure.textContent = date ? formatHeure(date) : "";
        bulle.appendChild(heure);

        el.messages.appendChild(bulle);

        if (suivre || envoye) { defiler(); }
    }

    function marquerLu(conversationId) {
        var conv = trouverConversation(conversationId);

        if (conv && conv.nonLus > 0) {
            conv.nonLus = 0;
            rendreConversations();
            majTitre();
        }

        ecrire("/messages", {
            action: "lireConversation",
            conversationId: conversationId
        }).catch(function (e) { console.error(e); });
    }

    function ouvrirConversation(id) {
        var conv = trouverConversation(id);
        if (!conv) { return; }

        etat.conversationActive = id;
        etat.idsAffiches.clear();
        etat.dernierJour = null;
        etat.ecritJusqua = 0;

        var token = ++etat.tokenHistorique;

        el.application.classList.add("chat-open");
        majEntete();
        activerSaisie(true);
        rendreConversations();
        messageVide("Chargement des messages…");

        lire("/messages?conversationId=" + encodeURIComponent(id))
            .then(function (liste) {
                if (token !== etat.tokenHistorique) { return; }  // l'utilisateur a changé de discussion

                el.messages.replaceChildren();

                if (!liste.length) {
                    messageVide("Aucun message pour l'instant. Dites bonjour !");
                } else {
                    liste.forEach(ajouterMessage);
                    defiler();
                }

                marquerLu(id);
            })
            .catch(function (e) {
                if (token !== etat.tokenHistorique) { return; }
                console.error(e);
                messageVide("Impossible de charger les messages.");
            });

        if (!window.matchMedia("(max-width: 768px)").matches) {
            el.saisie.focus();
        }
    }

    function fermerConversation() {
        etat.conversationActive = null;
        etat.tokenHistorique++;
        el.application.classList.remove("chat-open");
        activerSaisie(false);
        el.saisie.value = "";
        messageVide("Choisissez une discussion ou une personne dans la liste pour commencer.");
        majEntete();
        rendreConversations();
    }

    // Après une coupure de connexion : récupère ce qui a pu être manqué
    function synchroniser() {
        chargerConversations();

        var id = etat.conversationActive;
        if (id === null) { return; }

        lire("/messages?conversationId=" + encodeURIComponent(id))
            .then(function (liste) {
                if (id !== etat.conversationActive) { return; }
                liste.forEach(ajouterMessage);
                marquerLu(id);
            })
            .catch(function (e) { console.error(e); });
    }

    function demarrerAvec(utilisateur) {
        ecrire("/conversations", { utilisateurId: utilisateur.id })
            .then(function (reponse) {
                return chargerConversations().then(function () {
                    if (trouverConversation(reponse.conversationId)) {
                        ouvrirConversation(reponse.conversationId);
                    } else {
                        notifier("Discussion créée, mais introuvable dans la liste.");
                    }
                });
            })
            .catch(function (e) {
                console.error(e);
                notifier("Impossible d'ouvrir la discussion.");
            });
    }

    /* ---------------------------------------------------------
       Temps réel (WebSocket)
       --------------------------------------------------------- */

    function majEtatConnexion(connecte) {
        el.etat.textContent = connecte ? "En ligne" : "Reconnexion…";
        el.etat.className = "etat " + (connecte ? "etat-en-ligne" : "etat-hors-ligne");
    }

    function connecter() {
        clearTimeout(etat.timerReconnexion);

        var protocole = window.location.protocol === "https:" ? "wss://" : "ws://";
        var ws = new WebSocket(protocole + window.location.host + CONTEXT + "/chat");
        etat.ws = ws;

        ws.addEventListener("open", function () {
            etat.tentatives = 0;
            majEtatConnexion(true);

            clearInterval(etat.timerPing);
            etat.timerPing = setInterval(function () {
                if (ws.readyState === WebSocket.OPEN) {
                    ws.send(JSON.stringify({ action: "ping" }));
                }
            }, 25000);

            if (etat.dejaConnecte) { synchroniser(); }
            etat.dejaConnecte = true;
        });

        ws.addEventListener("message", function (evt) {
            var data;
            try { data = JSON.parse(evt.data); } catch (e) { return; }
            traiterEvenement(data);
        });

        ws.addEventListener("close", function (evt) {
            clearInterval(etat.timerPing);
            majEtatConnexion(false);

            if (etat.fermetureVolontaire) { return; }

            if (evt.code === 1008) {          // non authentifié
                sessionExpiree();
                return;
            }

            var delai = Math.min(30000, 1000 * Math.pow(2, etat.tentatives));
            etat.tentatives++;
            etat.timerReconnexion = setTimeout(connecter, delai);
        });
    }

    function traiterEvenement(data) {
        switch (data.action) {
            case "nouveauMessage":
                if (data.message) { surNouveauMessage(data.message); }
                break;
            case "presence":
                surPresence(data.utilisateurId, data.enLigne);
                break;
            case "typing":
                surSaisie(data);
                break;
            case "erreur":
                notifier(data.message || "Une erreur est survenue.");
                break;
            default:
                break;   // "pong", etc.
        }
    }

    function surNouveauMessage(m) {
        var deMoi = m.expediteurId === MOI.id;
        var conv = trouverConversation(m.conversationId);
        var pret;

        if (!conv) {
            // Première fois qu'une personne nous écrit : la conversation
            // n'est pas encore dans notre liste, on la récupère.
            // (Le serveur a déjà compté ce message dans l'aperçu/non lus.)
            pret = chargerConversations().then(function () {
                return trouverConversation(m.conversationId);
            });
        } else {
            conv.dernierMessage = m.contenu;
            conv.derniereActivite = m.dateEnvoi;

            if (!deMoi && etat.conversationActive !== conv.id) {
                conv.nonLus = (conv.nonLus || 0) + 1;
            }

            // Remonte la conversation en tête de liste
            etat.conversations = [conv].concat(
                etat.conversations.filter(function (c) { return c !== conv; }));

            pret = Promise.resolve(conv);
        }

        pret.then(function (c) {
            if (!c) { return; }

            if (etat.conversationActive === c.id) {
                ajouterMessage(m);
                if (!deMoi) { marquerLu(c.id); }
            }

            rendreListes();
            majTitre();
        });
    }

    function surPresence(utilisateurId, enLigne) {
        var maintenant = new Date().toISOString();

        etat.conversations.forEach(function (c) {
            if (c.autreUtilisateurId === utilisateurId) {
                c.autreEnLigne = enLigne;
                if (!enLigne) { c.autreDerniereActivite = maintenant; }
            }
        });

        etat.utilisateurs.forEach(function (u) {
            if (u.id === utilisateurId) {
                u.enLigne = enLigne;
                if (!enLigne) { u.derniereActivite = maintenant; }
            }
        });

        rendreListes();
        majEntete();
    }

    function surSaisie(data) {
        var conv = trouverConversation(etat.conversationActive);

        if (!conv || data.conversationId !== conv.id
                || data.utilisateurId !== conv.autreUtilisateurId) {
            return;
        }

        etat.ecritJusqua = Date.now() + 3000;
        majEntete();
        setTimeout(majEntete, 3100);
    }

    function envoyerMessage(evt) {
        evt.preventDefault();

        var texte = el.saisie.value.trim();

        if (!texte || etat.conversationActive === null) { return; }

        if (!etat.ws || etat.ws.readyState !== WebSocket.OPEN) {
            notifier("Connexion perdue, reconnexion en cours…");
            return;
        }

        etat.ws.send(JSON.stringify({
            action: "message",
            conversationId: etat.conversationActive,
            contenu: texte
        }));

        el.saisie.value = "";
    }

    function signalerSaisie() {
        var maintenant = Date.now();

        if (etat.conversationActive === null
                || maintenant - etat.dernierEnvoiSaisie < 2500
                || !etat.ws || etat.ws.readyState !== WebSocket.OPEN) {
            return;
        }

        etat.dernierEnvoiSaisie = maintenant;
        etat.ws.send(JSON.stringify({
            action: "typing",
            conversationId: etat.conversationActive
        }));
    }

    /* ---------------------------------------------------------
       Démarrage
       --------------------------------------------------------- */

    function demarrer() {
        el.monNom.textContent = MOI.nom;
        remplirAvatar(el.monAvatar, MOI.nom, null, false);
        el.monAvatar.style.background = "";   // garde le style translucide de l'en-tête

        // Récupère ma photo de profil (facultatif)
        lire("/profil").then(function (profil) {
            if (profil && photoValide(profil.photo)) {
                remplirAvatar(el.monAvatar, MOI.nom, profil.photo, false);
                el.monAvatar.style.background = "";
            }
        }).catch(function () { /* sans importance */ });

        el.recherche.addEventListener("input", function () {
            etat.recherche = el.recherche.value.trim();
            rendreConversations();
            rendreUtilisateurs();
            clearTimeout(etat.timerRecherche);
            etat.timerRecherche = setTimeout(chargerUtilisateurs, 250);
        });

        el.formulaire.addEventListener("submit", envoyerMessage);
        el.saisie.addEventListener("input", signalerSaisie);
        el.retour.addEventListener("click", fermerConversation);

        window.addEventListener("beforeunload", function () {
            etat.fermetureVolontaire = true;
        });

        // Les deux listes se chargent en parallèle ; l'une peut échouer sans bloquer l'autre
        chargerConversations();
        chargerUtilisateurs();
        connecter();
    }

    demarrer();
})();
