package tn.isims.oliveconnect.entity;

import lombok.Data;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.Instant;

@Data
@Document(collection="capacites_pressoir")
public class CapacitePressoir {
    @Id private ObjectId id;
    private ObjectId pressoirId;
    private Instant dateApplication;
    private Instant dateMaj;
    private Double capaciteDisponible;
    private String source;
}
