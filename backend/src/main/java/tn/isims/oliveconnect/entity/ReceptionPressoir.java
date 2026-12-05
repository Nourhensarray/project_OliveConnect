package tn.isims.oliveconnect.entity;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

@Document(collection = "receptions_pressoir")
public class ReceptionPressoir {

    @Id
    private String id;

    private Instant dateReception;
    private double poidsNet;
    private double quantiteChargee;
    private QualiteOlive qualite;
    private Double acidite;
    private Double tauxRemplissage;
    private Double ecartDeclare;
    private boolean confirmee;

    @Field(targetType = FieldType.OBJECT_ID)
    private String tourneeId;

    private RefBenne benne;
    private RefPressoir pressoir;

    @Field(targetType = FieldType.OBJECT_ID)
    private String enregistreParId;

    public ReceptionPressoir() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public Instant getDateReception() {
        return dateReception;
    }

    public void setDateReception(Instant dateReception) {
        this.dateReception = dateReception;
    }

    public double getPoidsNet() {
        return poidsNet;
    }

    public void setPoidsNet(double poidsNet) {
        this.poidsNet = poidsNet;
    }

    public double getQuantiteChargee() {
        return quantiteChargee;
    }

    public void setQuantiteChargee(double quantiteChargee) {
        this.quantiteChargee = quantiteChargee;
    }

    public QualiteOlive getQualite() {
        return qualite;
    }

    public void setQualite(QualiteOlive qualite) {
        this.qualite = qualite;
    }

    public Double getAcidite() {
        return acidite;
    }

    public void setAcidite(Double acidite) {
        this.acidite = acidite;
    }

    public Double getTauxRemplissage() {
        return tauxRemplissage;
    }

    public void setTauxRemplissage(Double tauxRemplissage) {
        this.tauxRemplissage = tauxRemplissage;
    }

    public Double getEcartDeclare() {
        return ecartDeclare;
    }

    public void setEcartDeclare(Double ecartDeclare) {
        this.ecartDeclare = ecartDeclare;
    }

    public boolean isConfirmee() {
        return confirmee;
    }

    public void setConfirmee(boolean confirmee) {
        this.confirmee = confirmee;
    }

    public String getTourneeId() {
        return tourneeId;
    }

    public void setTourneeId(String tourneeId) {
        this.tourneeId = tourneeId;
    }

    public RefBenne getBenne() {
        return benne;
    }

    public void setBenne(RefBenne benne) {
        this.benne = benne;
    }

    public RefPressoir getPressoir() {
        return pressoir;
    }

    public void setPressoir(RefPressoir pressoir) {
        this.pressoir = pressoir;
    }

    public String getEnregistreParId() {
        return enregistreParId;
    }

    public void setEnregistreParId(String enregistreParId) {
        this.enregistreParId = enregistreParId;
    }
}
