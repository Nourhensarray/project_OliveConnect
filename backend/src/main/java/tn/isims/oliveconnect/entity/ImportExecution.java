package tn.isims.oliveconnect.entity;

import lombok.Data;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.Instant;

@Data
@Document(collection = "imports")
public class ImportExecution {
    @Id private ObjectId id;
    private ObjectId parametreId;
    private Instant dateExecution;
    private String fichier;
    private long nbLignesLues;
    private long nbRejets;
    private String statut;
}
