package tn.isims.oliveconnect.entity;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

@Document(collection = "indicateurs")
public class Indicateur {

    @Id
    private String id;

    private String type;
    private double somme;
    private int nb;
    private Instant periodeDebut;
    private Instant periodeFin;
    private Instant dateCalcul;

    @Field(targetType = FieldType.OBJECT_ID)
    private String vergerId;

    @Field(targetType = FieldType.OBJECT_ID)
    private String tourneeId;

    public Indicateur() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public double getSomme() {
        return somme;
    }

    public void setSomme(double somme) {
        this.somme = somme;
    }

    public int getNb() {
        return nb;
    }

    public void setNb(int nb) {
        this.nb = nb;
    }

    public Instant getPeriodeDebut() {
        return periodeDebut;
    }

    public void setPeriodeDebut(Instant periodeDebut) {
        this.periodeDebut = periodeDebut;
    }

    public Instant getPeriodeFin() {
        return periodeFin;
    }

    public void setPeriodeFin(Instant periodeFin) {
        this.periodeFin = periodeFin;
    }

    public Instant getDateCalcul() {
        return dateCalcul;
    }

    public void setDateCalcul(Instant dateCalcul) {
        this.dateCalcul = dateCalcul;
    }

    public String getVergerId() {
        return vergerId;
    }

    public void setVergerId(String vergerId) {
        this.vergerId = vergerId;
    }

    public String getTourneeId() {
        return tourneeId;
    }

    public void setTourneeId(String tourneeId) {
        this.tourneeId = tourneeId;
    }
}
