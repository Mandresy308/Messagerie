package com.messagerie.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

/**
 * Gson partagé par toute l'application.
 *
 * Par défaut Gson écrit les dates dans un format dépendant de la langue du
 * serveur ("Dec 1, 2026, 10:41:00 AM"), impossible à lire de façon fiable en
 * JavaScript. On impose ici du ISO-8601 avec fuseau horaire.
 */
public final class JsonUtil {

    private static final Gson GSON = new GsonBuilder()
            .setDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX")
            .create();

    private JsonUtil() {
    }

    public static Gson gson() {
        return GSON;
    }
}
