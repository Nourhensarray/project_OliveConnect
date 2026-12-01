package tn.isims.oliveconnect.entity;

import java.time.Instant;
import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

@Document(collection = "collectes")
public class Collecte {

    @Id
    private String id;

    private Instant datePrevue;
    private Instant dateReelle;
    private Integer ordrePassage;
    private boolean urgente;
    private double quantiteEstimee;
    private double quantiteRecoltee;
    private String statut;

    @Field(targetType = FieldType.OBJECT_ID)
    private String agriculteurId;

    private RefVerger verger;

    @Field(targetType = FieldType.OBJECT_ID)
    private String demandeId;

    @Field(targetType = FieldType.OBJECT_ID)
    private String alerteId;

    @Field(targetType = FieldType.OBJECT_ID)
    private String tourneeId;

    private List<Object> saisies;

    public Collecte() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public Instant getDatePrevue() {
        return datePrevue;
    }

    public void setDatePrevue(Instant datePrevue) {
        this.datePrevue = datePrevue;
    }

    public Instant getDateReelle() {
        return dateReelle;
    }

    public void setDateReelle(Instant dateReelle) {
        this.dateReelle = dateReelle;
    }

    public Integer getOrdrePassage() {
        return ordrePassage;
    }

    public void setOrdrePassage(Integer ordrePassage) {
        this.ordrePassage = ordrePassage;
    }

    public boolean isUrgente() {
        return urgente;
    }

    public void setUrgente(boolean urgente) {
        this.urgente = urgente;
    }

    public double getQuantiteEstimee() {
        return quantiteEstimee;
    }

    public void setQuantiteEstimee(double quantiteEstimee) {
        this.quantiteEstimee = quantiteEstimee;
    }

    public double getQuantiteRecoltee() {
        return quantiteRecoltee;
    }

    public void setQuantiteRecoltee(double quantiteRecoltee) {
        this.quantiteRecoltee = quantiteRecoltee;
    }

    public String getStatut() {
        return statut;
    }

    public void setStatut(String statut) {
        this.statut = statut;
    }

    public String getAgriculteurId() {
        return agriculteurId;
    }

    public void setAgriculteurId(String agriculteurId) {
        this.agriculteurId = agriculteurId;
    }

    public RefVerger getVerger() {
        return verger;
    }

    public void setVerger(RefVerger verger) {
        this.verger = verger;
    }

    public String getDemandeId() {
        return demandeId;
    }

    public void setDemandeId(String demandeId) {
        this.demandeId = demandeId;
    }

    public String getAlerteId() {
        return alerteId;
    }

    public void setAlerteId(String alerteId) {
        this.alerteId = alerteId;
    }

    public String getTourneeId() {
        return tourneeId;
    }

    public void setTourneeId(String tourneeId) {
        this.tourneeId = tourneeId;
    }

    public List<Object> getSaisies() {
        return saisies;
    }

    public void setSaisies(List<Object> saisies) {
        this.saisies = saisies;
    }
}
