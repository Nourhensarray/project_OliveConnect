package tn.isims.oliveconnect.entity;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

@Document(collection = "demandes_inscription")
public class DemandeInscription {

    @Id
    private String id;
    private String nom;
    private String prenom;
    private String email;
    private String telephone;
    private String adresseVerger;
    private Instant dateDemande;
    private StatutInscription statut;
    private String motifRefus;

    @Field(targetType = FieldType.OBJECT_ID)
    private String traiteParId;

    @Field(targetType = FieldType.OBJECT_ID)
    private String utilisateurId;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public String getPrenom() { return prenom; }
    public void setPrenom(String prenom) { this.prenom = prenom; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getTelephone() { return telephone; }
    public void setTelephone(String telephone) { this.telephone = telephone; }
    public String getAdresseVerger() { return adresseVerger; }
    public void setAdresseVerger(String adresseVerger) { this.adresseVerger = adresseVerger; }
    public Instant getDateDemande() { return dateDemande; }
    public void setDateDemande(Instant dateDemande) { this.dateDemande = dateDemande; }
    public StatutInscription getStatut() { return statut; }
    public void setStatut(StatutInscription statut) { this.statut = statut; }
    public String getMotifRefus() { return motifRefus; }
    public void setMotifRefus(String motifRefus) { this.motifRefus = motifRefus; }
    public String getTraiteParId() { return traiteParId; }
    public void setTraiteParId(String traiteParId) { this.traiteParId = traiteParId; }
    public String getUtilisateurId() { return utilisateurId; }
    public void setUtilisateurId(String utilisateurId) { this.utilisateurId = utilisateurId; }
}
