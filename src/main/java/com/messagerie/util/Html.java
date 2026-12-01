package com.messagerie.util;

/** Échappement HTML pour les JSP (évite les failles XSS). */
public final class Html {

    private Html() {
    }

    public static String echapper(Object valeur) {

        if (valeur == null) {
            return "";
        }

        String s = valeur.toString();
        StringBuilder sb = new StringBuilder(s.length() + 16);

        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '&':  sb.append("&amp;");  break;
                case '<':  sb.append("&lt;");   break;
                case '>':  sb.append("&gt;");   break;
                case '"':  sb.append("&quot;"); break;
                case '\'': sb.append("&#39;");  break;
                default:   sb.append(c);
            }
        }

        return sb.toString();
    }
}
