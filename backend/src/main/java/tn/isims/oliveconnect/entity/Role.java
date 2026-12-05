package tn.isims.oliveconnect.entity;

import java.util.List;

public enum Role {

    ADMINISTRATEUR("Administrateur", List.of(
            "CREER_COMPTE",
            "GERER_COMPTES",
            "GERER_ROLES",
            "CONSULTER_TOUS_VERGERS",
            "CONSULTER_TABLEAU_BORD",
            "GERER_COLLECTES",
            "GERER_TOURNEES",
            "GERER_LOGISTIQUE",
            "GERER_PRESSOIR"
    )),

    AGRICULTEUR("Agriculteur", List.of(
            "CONSULTER_SES_VERGERS",
            "DEMANDER_RECOLTE",
            "SIGNALER_ALERTE"
    )),

    RESPONSABLE_COLLECTE("Responsable de collecte", List.of(
            "CONSULTER_TOUS_VERGERS",
            "CONSULTER_TABLEAU_BORD",
            "GERER_COLLECTES"
    )),

    CHEF_EQUIPE("Chef d'équipe", List.of(
            "CONSULTER_TOUS_VERGERS",
            "GERER_TOURNEES"
    )),

    RESPONSABLE_LOGISTIQUE("Responsable logistique", List.of(
            "GERER_LOGISTIQUE"
    )),

    RESPONSABLE_PRESSOIR("Responsable du pressoir", List.of(
            "CONSULTER_TABLEAU_BORD",
            "GERER_PRESSOIR"
    ));

    private final String libelle;
    private final List<String> defaultDroits;

    Role(String libelle, List<String> defaultDroits) {
        this.libelle = libelle;
        this.defaultDroits = defaultDroits;
    }

    public String getLibelle() {
        return libelle;
    }

    public List<String> getDefaultDroits() {
        return defaultDroits;
    }

    public boolean canAccessDashboard() {
        return this == ADMINISTRATEUR
                || this == RESPONSABLE_COLLECTE
                || this == RESPONSABLE_PRESSOIR;
    }
}
