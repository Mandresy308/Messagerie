package com.messagerie.services;

import java.util.Properties;

import com.messagerie.dao.MailDAO;
import com.messagerie.models.Mail;

import jakarta.mail.MessagingException;

public final class Com {

    private static final String DOMAINE_MAIL = lire("COM_MAIL_DOMAIN", "kinkina.pb");
    private static final String HOTE_IMAP = lire("COM_MAIL_IMAP_HOST", "");
    private static final String PORT_IMAP = lire("COM_MAIL_IMAP_PORT", "993");
    private static final String HOTE_SMTP = lire("COM_MAIL_SMTP_HOST", "");
    private static final String PORT_SMTP = lire("COM_MAIL_SMTP_PORT", "587");
    private static final String DOSSIER_ENVOYES = lire("COM_MAIL_SENT_FOLDER", "Sent");
    private static final String DOSSIER_CORBEILLE = lire("COM_MAIL_TRASH_FOLDER", "Trash");
    private static final int DELAI_RESEAU_MS = 10000;

    private Com() {
    }

    private static String lire(String nom, String valeurParDefaut) {
        String valeur = System.getenv(nom);

        if (valeur == null || valeur.isBlank()) {
            return valeurParDefaut;
        }

        return valeur.trim();
    }

    public static String getDomaineMail() {
        return DOMAINE_MAIL;
    }

    public static String getHoteImap() {
        return HOTE_IMAP;
    }

    public static String getPortImap() {
        return PORT_IMAP;
    }

    public static String getHoteSmtp() {
        return HOTE_SMTP;
    }

    public static String getPortSmtp() {
        return PORT_SMTP;
    }

    public static String getDossierEnvoyes() {
        return DOSSIER_ENVOYES;
    }

    public static String getDossierCorbeille() {
        return DOSSIER_CORBEILLE;
    }

    public static int getDelaiReseauMs() {
        return DELAI_RESEAU_MS;
    }

    public static Properties proprietesImap() {
        Properties proprietes = new Properties();
        proprietes.setProperty("mail.store.protocol", "imaps");
        proprietes.setProperty("mail.imaps.host", HOTE_IMAP);
        proprietes.setProperty("mail.imaps.port", PORT_IMAP);
        proprietes.setProperty("mail.imaps.ssl.enable", "true");
        proprietes.setProperty("mail.imaps.connectiontimeout", String.valueOf(DELAI_RESEAU_MS));
        proprietes.setProperty("mail.imaps.timeout", String.valueOf(DELAI_RESEAU_MS));
        proprietes.setProperty("mail.imaps.writetimeout", String.valueOf(DELAI_RESEAU_MS));
        return proprietes;
    }

    public static Properties proprietesSmtp() {
        Properties proprietes = new Properties();
        proprietes.setProperty("mail.smtp.host", HOTE_SMTP);
        proprietes.setProperty("mail.smtp.port", PORT_SMTP);
        proprietes.setProperty("mail.smtp.auth", "true");
        proprietes.setProperty("mail.smtp.starttls.enable", "true");
        proprietes.setProperty("mail.smtp.starttls.required", "true");
        proprietes.setProperty("mail.smtp.connectiontimeout", String.valueOf(DELAI_RESEAU_MS));
        proprietes.setProperty("mail.smtp.timeout", String.valueOf(DELAI_RESEAU_MS));
        proprietes.setProperty("mail.smtp.writetimeout", String.valueOf(DELAI_RESEAU_MS));
        return proprietes;
    }

    public static void envoyerMail(Mail mail, String adresse, String motDePasse)
            throws MessagingException {
        new MailDAO().envoyer(mail, adresse, motDePasse);
    }
}
