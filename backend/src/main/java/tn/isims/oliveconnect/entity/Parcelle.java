package tn.isims.oliveconnect.entity;

public class Parcelle {

    private String code;
    private double superficie;
    private int nbArbres;
    private VarieteRef variete;

    public Parcelle() {
    }

    public Parcelle(String code, double superficie, int nbArbres, VarieteRef variete) {
        this.code = code;
        this.superficie = superficie;
        this.nbArbres = nbArbres;
        this.variete = variete;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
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

    public VarieteRef getVariete() {
        return variete;
    }

    public void setVariete(VarieteRef variete) {
        this.variete = variete;
    }
}
