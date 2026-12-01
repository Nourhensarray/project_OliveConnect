package tn.isims.oliveconnect.entity;

import java.time.Instant;

public class Adhesion {

    private String numeroAdherent;
    private String adresse;
    private Instant dateAdhesion;

    public Adhesion() {
    }

    public Adhesion(String numeroAdherent, String adresse, Instant dateAdhesion) {
        this.numeroAdherent = numeroAdherent;
        this.adresse = adresse;
        this.dateAdhesion = dateAdhesion;
    }

    public String getNumeroAdherent() {
        return numeroAdherent;
    }

    public void setNumeroAdherent(String numeroAdherent) {
        this.numeroAdherent = numeroAdherent;
    }

    public String getAdresse() {
        return adresse;
    }

    public void setAdresse(String adresse) {
        this.adresse = adresse;
    }

    public Instant getDateAdhesion() {
        return dateAdhesion;
    }

    public void setDateAdhesion(Instant dateAdhesion) {
        this.dateAdhesion = dateAdhesion;
    }
}
