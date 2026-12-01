package tn.isims.oliveconnect.entity;

import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

public class RefPressoir {

    @Field(value = "_id", targetType = FieldType.OBJECT_ID)
    private String id;
    private String code;
    private String nom;

    public RefPressoir() {
    }

    public RefPressoir(String id, String code, String nom) {
        this.id = id;
        this.code = code;
        this.nom = nom;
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
}
