package tn.isims.oliveconnect.entity;

import lombok.Data;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.Instant;

@Data
@Document(collection = "releves_maturite")
public class ReleveMaturite {
    @Id private ObjectId id;
    private ObjectId vergerId;
    private Instant dateReleve;
    private Double niveau;
    private String source;
}
