package tn.isims.oliveconnect.entity;

import java.util.ArrayList;
import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

@Document(collection = "vergers")
public class Verger {

    @Id
    private String id;

    @Indexed(name = "code_1", unique = true)
    private String code;

    private String nom;
    private boolean actif;

    @Field(targetType = FieldType.OBJECT_ID)
    private String agriculteurId;

    private GeoPoint localisation;
    private List<Parcelle> parcelles = new ArrayList<>();
    private double superficie;
    private int nbArbres;
    private VergerStatut statut;

    private String region;
    private String varietePrincipale;

    public Verger() {
    }

    public Verger(String code, String nom, boolean actif, String agriculteurId,
                  String region, double superficie, int nbArbres,
                  String varietePrincipale, VergerStatut statut,
                  GeoPoint localisation, List<Parcelle> parcelles) {
        this.code = code;
        this.nom = nom;
        this.actif = actif;
        this.agriculteurId = agriculteurId;
        this.region = region;
        this.superficie = superficie;
        this.nbArbres = nbArbres;
        this.varietePrincipale = varietePrincipale;
        this.statut = statut;
        this.localisation = localisation;
        this.parcelles = parcelles != null ? new ArrayList<>(parcelles) : new ArrayList<>();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public boolean isActif() {
        return actif;
    }

    public void setActif(boolean actif) {
        this.actif = actif;
    }

    public String getAgriculteurId() {
        return agriculteurId;
    }

    public void setAgriculteurId(String agriculteurId) {
        this.agriculteurId = agriculteurId;
    }

    public GeoPoint getLocalisation() {
        return localisation;
    }

    public void setLocalisation(GeoPoint localisation) {
        this.localisation = localisation;
    }

    public List<Parcelle> getParcelles() {
        return parcelles;
    }

    public void setParcelles(List<Parcelle> parcelles) {
        this.parcelles = parcelles != null ? new ArrayList<>(parcelles) : new ArrayList<>();
    }

    public double getSuperficie() {
        return superficie;
    }

    public void setSuperficie(double superficie) {
        this.superficie = superficie;
    }

    public int getNbArbres() {
        return nbArbres;
    }

    public void setNbArbres(int nbArbres) {
        this.nbArbres = nbArbres;
    }

    public VergerStatut getStatut() {
        return statut;
    }

    public void setStatut(VergerStatut statut) {
        this.statut = statut;
    }

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        this.region = region;
    }

    public String getVarietePrincipale() {
        return varietePrincipale;
    }

    public void setVarietePrincipale(String varietePrincipale) {
        this.varietePrincipale = varietePrincipale;
    }
}
