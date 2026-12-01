package tn.isims.oliveconnect.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.mapping.Field;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RefVariete {

    @Field("_id")
    private ObjectId id;

    private String code;
    private String nom;
    private TypeOlive typeOlive;
}
