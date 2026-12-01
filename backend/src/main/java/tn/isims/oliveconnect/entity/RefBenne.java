package tn.isims.oliveconnect.entity;

import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

public class RefBenne {

    @Field(value = "_id", targetType = FieldType.OBJECT_ID)
    private String id;
    private String code;
    private double capaciteMax;

    public RefBenne() {
    }

    public RefBenne(String id, String code, double capaciteMax) {
        this.id = id;
        this.code = code;
        this.capaciteMax = capaciteMax;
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

    public double getCapaciteMax() {
        return capaciteMax;
    }

    public void setCapaciteMax(double capaciteMax) {
        this.capaciteMax = capaciteMax;
    }
}
