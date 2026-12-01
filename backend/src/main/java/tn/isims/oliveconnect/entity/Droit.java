package tn.isims.oliveconnect.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "droits")
public class Droit {

    @Id
    private String code;

    private String description;

    private String categorie;

    public Droit() {
    }

    public Droit(String code, String description, String categorie) {
        this.code = code;
        this.description = description;
        this.categorie = categorie;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getCategorie() {
        return categorie;
    }

    public void setCategorie(String categorie) {
        this.categorie = categorie;
    }
}
