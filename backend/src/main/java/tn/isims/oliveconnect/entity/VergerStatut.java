package tn.isims.oliveconnect.entity;

import java.time.Instant;

public class VergerStatut {

    private String valeur;
    private String source;
    private String campagne;
    private Instant date;

    public VergerStatut() {
    }

    public VergerStatut(String valeur, String source, String campagne, Instant date) {
        this.valeur = valeur;
        this.source = source;
        this.campagne = campagne;
        this.date = date;
    }

    public String getValeur() {
        return valeur;
    }

    public void setValeur(String valeur) {
        this.valeur = valeur;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public String getCampagne() {
        return campagne;
    }

    public void setCampagne(String campagne) {
        this.campagne = campagne;
    }

    public Instant getDate() {
        return date;
    }

    public void setDate(Instant date) {
        this.date = date;
    }
}
