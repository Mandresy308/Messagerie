package com.messagerie.models;

import java.sql.Timestamp;

public class Conversation {

    private int id;
    private String type;
    private int utilisateur1Id;
    private int utilisateur2Id;
    private Timestamp dateCreation;
    private Timestamp derniereActivite;

    // Informations sur l'interlocuteur (calculées pour l'utilisateur connecté)
    private int autreUtilisateurId;
    private String autreNom;
    private String autrePhoto;
    private Timestamp autreDerniereActivite;
    private boolean autreEnLigne;

    // Aperçu de la liste de conversations
    private String dernierMessage;
    private int nonLus;

    public int getId() 
    {
        return id;
    }

    public void setId(int id) 
    {
        this.id = id;
    }

    public String getType() 
    {
        return type;
    }

    public void setType(String type) 
    {
        this.type = type;
    }

    public int getUtilisateur1Id() 
    {
        return utilisateur1Id;
    }

    public void setUtilisateur1Id(int utilisateur1Id) 
    {
        this.utilisateur1Id = utilisateur1Id;
    }

    public int getUtilisateur2Id() 
    {
        return utilisateur2Id;
    }

    public void setUtilisateur2Id(int utilisateur2Id) 
    {
        this.utilisateur2Id = utilisateur2Id;
    }

    public Timestamp getDateCreation() 
    {
        return dateCreation;
    }

    public void setDateCreation(Timestamp dateCreation) 
    {
        this.dateCreation = dateCreation;
    }

    public Timestamp getDerniereActivite() 
    {
        return derniereActivite;
    }

    public void setDerniereActivite(Timestamp derniereActivite) 
    {
        this.derniereActivite = derniereActivite;
    }

    public int getAutreUtilisateurId() { return autreUtilisateurId; }
    public void setAutreUtilisateurId(int v) { this.autreUtilisateurId = v; }

    public String getAutreNom() { return autreNom; }
    public void setAutreNom(String v) { this.autreNom = v; }

    public String getAutrePhoto() { return autrePhoto; }
    public void setAutrePhoto(String v) { this.autrePhoto = v; }

    public Timestamp getAutreDerniereActivite() { return autreDerniereActivite; }
    public void setAutreDerniereActivite(Timestamp v) { this.autreDerniereActivite = v; }

    public boolean isAutreEnLigne() { return autreEnLigne; }
    public void setAutreEnLigne(boolean v) { this.autreEnLigne = v; }

    public String getDernierMessage() { return dernierMessage; }
    public void setDernierMessage(String v) { this.dernierMessage = v; }

    public int getNonLus() { return nonLus; }
    public void setNonLus(int v) { this.nonLus = v; }
}
