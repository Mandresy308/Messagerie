package com.messagerie.models;

import java.sql.Timestamp;

public class Utilisateur {

    private int id;
    private String nom;
    private String email;
    // transient : Gson ne sérialise jamais ce champ (le hash ne doit jamais partir au navigateur)
    private transient String motDePasse;
    private String photo;
    private Timestamp dateInscription;
    private Timestamp derniereActivite;
    private boolean enLigne;

    public Utilisateur() 
    {
    }

    public Utilisateur(String nom, String email, String motDePasse)
    {
        this.nom = nom;
        this.email = email;
        this.motDePasse = motDePasse;
    }

    public int getId() 
    {
        return id;
    }

    public void setId(int id) 
    {
        this.id = id;
    }

    public String getNom() 
    {
    	
        return nom;
    }

    public void setNom(String nom) 
    {
        this.nom = nom;
    }

    public String getEmail() 
    {
        return email;
    }

    public void setEmail(String email) 
    {
        this.email = email;
    }

    public String getMotDePasse() 
    {
        return motDePasse;
    }

    public void setMotDePasse(String motDePasse)
    {
        this.motDePasse = motDePasse;
    }

    public String getPhoto() 
    {
        return photo;
    }

    public void setPhoto(String photo) 
    {
        this.photo = photo;
    }

    public Timestamp getDateInscription() 
    {
        return dateInscription;
    }

    public void setDateInscription(Timestamp dateInscription) 
    {
        this.dateInscription = dateInscription;
    }

    public Timestamp getDerniereActivite()
    {
        return derniereActivite;
    }

    public void setDerniereActivite(Timestamp derniereActivite) 
    {
        this.derniereActivite = derniereActivite;
    }
    

    public boolean isEnLigne()
    {
        return enLigne;
    }

    public void setEnLigne(boolean enLigne)
    {
        this.enLigne = enLigne;
    }
}
