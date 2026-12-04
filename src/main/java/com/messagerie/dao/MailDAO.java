package com.messagerie.dao;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Properties;

import com.messagerie.models.Mail;
import com.messagerie.services.Com;

import jakarta.mail.Address;
import jakarta.mail.Flags;
import jakarta.mail.Folder;
import jakarta.mail.Message.RecipientType;
import jakarta.mail.MessagingException;
import jakarta.mail.Multipart;
import jakarta.mail.Session;
import jakarta.mail.Store;
import jakarta.mail.Transport;
import jakarta.mail.UIDFolder;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

public class MailDAO {

    private static final int NOMBRE_MAXIMUM_MAILS = 50;

    public void verifierConnexion(String adresse, String motDePasse)
            throws MessagingException {
        Store store = ouvrirStore(adresse, motDePasse);
        store.close();
    }

    public List<Mail> lister(String dossier, String adresse, String motDePasse)
            throws MessagingException {
        List<Mail> mails = new ArrayList<>();
        Store store = ouvrirStore(adresse, motDePasse);

        try {
            Folder folder = store.getFolder(dossier);

            if (!folder.exists()) {
                return mails;
            }

            folder.open(Folder.READ_ONLY);
            int nombre = folder.getMessageCount();
            if (nombre == 0) {
                folder.close(false);
                return mails;
            }

            int debut = Math.max(1, nombre - NOMBRE_MAXIMUM_MAILS + 1);
            jakarta.mail.Message[] messages = folder.getMessages(debut, nombre);
            UIDFolder uidFolder = (UIDFolder) folder;

            for (int index = messages.length - 1; index >= 0; index--) {
                mails.add(convertir(messages[index], uidFolder.getUID(messages[index]), false));
            }

            folder.close(false);
            return mails;
        } finally {
            store.close();
        }
    }

    public Mail lire(String dossier, long uid, String adresse, String motDePasse)
            throws MessagingException {
        Store store = ouvrirStore(adresse, motDePasse);

        try {
            Folder folder = store.getFolder(dossier);
            folder.open(Folder.READ_WRITE);
            UIDFolder uidFolder = (UIDFolder) folder;
            jakarta.mail.Message message = uidFolder.getMessageByUID(uid);

            if (message == null) {
                throw new MessagingException("Mail introuvable.");
            }

            message.setFlag(Flags.Flag.SEEN, true);
            Mail mail = convertir(message, uid, true);
            folder.close(false);
            return mail;
        } finally {
            store.close();
        }
    }

    public void envoyer(Mail mail, String adresse, String motDePasse)
            throws MessagingException {
        if (Com.getHoteSmtp().isBlank()) {
            throw new MessagingException("Le serveur SMTP n'est pas configuré.");
        }

        Properties proprietes = Com.proprietesSmtp();
        Session session = Session.getInstance(proprietes);
        MimeMessage message = new MimeMessage(session);
        message.setFrom(new InternetAddress(adresse));
        message.setRecipients(RecipientType.TO, InternetAddress.parse(mail.getDestinataire(), true));
        message.setSubject(mail.getSujet(), "UTF-8");
        message.setText(mail.getContenu(), "UTF-8");
        message.setSentDate(new Date());
        Transport.send(message, adresse, motDePasse);

        try {
            Store store = ouvrirStore(adresse, motDePasse);

            try {
                Folder envoyes = store.getFolder(Com.getDossierEnvoyes());
                envoyes.open(Folder.READ_WRITE);
                message.setFlag(Flags.Flag.SEEN, true);
                envoyes.appendMessages(new jakarta.mail.Message[] { message });
                envoyes.close(false);
            } finally {
                store.close();
            }
        } catch (MessagingException e) {
            throw new MessagingException(
                    "Mail envoyé, mais copie non enregistrée dans Envoyés. Vérifiez le dossier avant un nouvel envoi.",
                    e);
        }
    }

    public void supprimer(String dossier, long uid, String adresse, String motDePasse)
            throws MessagingException {
        Store store = ouvrirStore(adresse, motDePasse);

        try {
            Folder source = store.getFolder(dossier);
            Folder corbeille = store.getFolder(Com.getDossierCorbeille());

            if (!source.exists() || !corbeille.exists()) {
                throw new MessagingException("Le dossier source ou la corbeille n'existe pas.");
            }

            source.open(Folder.READ_WRITE);
            corbeille.open(Folder.READ_WRITE);
            jakarta.mail.Message message = ((UIDFolder) source).getMessageByUID(uid);

            if (message == null) {
                throw new MessagingException("Mail introuvable.");
            }

            source.copyMessages(new jakarta.mail.Message[] { message }, corbeille);
            message.setFlag(Flags.Flag.DELETED, true);
            source.close(true);
            corbeille.close(false);
        } finally {
            store.close();
        }
    }

    private Store ouvrirStore(String adresse, String motDePasse)
            throws MessagingException {
        if (Com.getHoteImap().isBlank()) {
            throw new MessagingException("Le serveur IMAP n'est pas configuré.");
        }

        Properties proprietes = Com.proprietesImap();
        Session session = Session.getInstance(proprietes);
        Store store = session.getStore("imaps");
        store.connect(Com.getHoteImap(), Integer.parseInt(Com.getPortImap()), adresse, motDePasse);
        return store;
    }

    private Mail convertir(jakarta.mail.Message message, long uid, boolean contenu)
            throws MessagingException {
        Mail mail = new Mail();
        Address[] expediteurs = message.getFrom();
        Address[] destinataires = message.getRecipients(RecipientType.TO);
        mail.setUid(uid);
        mail.setExpediteur(expediteurs == null || expediteurs.length == 0 ? "" : expediteurs[0].toString());
        mail.setDestinataire(destinataires == null || destinataires.length == 0 ? "" : destinataires[0].toString());
        mail.setSujet(message.getSubject() == null ? "" : message.getSubject());
        mail.setDateEnvoi(message.getSentDate());
        mail.setLu(message.isSet(Flags.Flag.SEEN));

        if (contenu) {
            try {
                mail.setContenu(lireContenu(message));
            } catch (IOException e) {
                throw new MessagingException("Impossible de lire le contenu du mail.", e);
            }
        }

        return mail;
    }

    private String lireContenu(Object contenu) throws MessagingException, IOException {
        if (contenu instanceof String texte) {
            return texte;
        }

        if (contenu instanceof Multipart multipart) {
            for (int index = 0; index < multipart.getCount(); index++) {
                jakarta.mail.BodyPart partie = multipart.getBodyPart(index);

                if (partie.isMimeType("text/plain")) {
                    return String.valueOf(partie.getContent());
                }

                if (partie.isMimeType("multipart/*")) {
                    String texte = lireContenu(partie.getContent());

                    if (!texte.isBlank()) {
                        return texte;
                    }
                }
            }
        }

        return "";
    }
}
