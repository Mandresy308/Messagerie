package com.messagerie.models;

import java.sql.Timestamp;

public class Message {

    private int id;
    private int conversationId;
    private int expediteurId;
    private String contenu;
    private Timestamp dateEnvoi;
    private boolean lu;

    private String expediteurNom;
    private String expediteurPhoto;

    public int getId()
    {
        return id;
    }

    public void setId(int id)
{
        this.id = id;
    }

    public int getConversationId() 
    {
        return conversationId;
    }

    public void setConversationId(int conversationId) 
    {
        this.conversationId = conversationId;
    }

    public int getExpediteurId() {
        return expediteurId;
    }

    public void setExpediteurId(int expediteurId) 
    {
        this.expediteurId = expediteurId;
    }

    public String getContenu() 
    {
        return contenu;
    }

    public void setContenu(String contenu) 
    {
        this.contenu = contenu;
    }

    public Timestamp getDateEnvoi() 
    {
        return dateEnvoi;
    }

    public void setDateEnvoi(Timestamp dateEnvoi)
    {
        this.dateEnvoi = dateEnvoi;
    }

    public boolean isLu() 
    {
        return lu;
    }

    public void setLu(boolean lu) 
    {
        this.lu = lu;
    }

    public String getExpediteurNom() 
    {
        return expediteurNom;
    }

    public void setExpediteurNom(String expediteurNom) 
    {
        this.expediteurNom = expediteurNom;
    }

    public String getExpediteurPhoto() 
    {
        return expediteurPhoto;
    }

    public void setExpediteurPhoto(String expediteurPhoto) 
    {
        this.expediteurPhoto = expediteurPhoto;
    }
}