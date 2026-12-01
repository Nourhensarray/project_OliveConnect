package tn.isims.oliveconnect.entity;

import java.util.ArrayList;
import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "roles")
public class RoleConfig {

    @Id
    private String nom;

    private String libelle;

    private List<String> droits = new ArrayList<>();

    public RoleConfig() {
    }

    public RoleConfig(String nom, String libelle, List<String> droits) {
        this.nom = nom;
        this.libelle = libelle;
        this.droits = droits != null ? new ArrayList<>(droits) : new ArrayList<>();
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getLibelle() {
        return libelle;
    }

    public void setLibelle(String libelle) {
        this.libelle = libelle;
    }

    public List<String> getDroits() {
        return droits;
    }

    public void setDroits(List<String> droits) {
        this.droits = droits != null ? new ArrayList<>(droits) : new ArrayList<>();
    }
}
