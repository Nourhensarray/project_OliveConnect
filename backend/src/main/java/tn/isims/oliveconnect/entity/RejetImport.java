package tn.isims.oliveconnect.entity;

import lombok.Data;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@Document(collection = "rejets_import")
public class RejetImport {
    @Id private ObjectId id;
    private ObjectId importId;
    private long ligne;
    private String motif;
    private String contenuBrut;
}
