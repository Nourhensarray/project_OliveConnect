package tn.isims.oliveconnect.entity;

import lombok.Data;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.index.Indexed;
import java.time.Instant;

@Data
@Document(collection = "parametres_import")
public class ParametreImport {
    @Id private ObjectId id;
    @Indexed(unique = true)
    private CibleImport entiteCible;
    private String periodicite;
    private String fichier;
    private boolean actif;
    private Instant derniereExecution;
    private ObjectId configureParId;
}
