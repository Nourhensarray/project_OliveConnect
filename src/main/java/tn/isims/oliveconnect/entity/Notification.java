package tn.isims.oliveconnect.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "notifications")
public class Notification {

    @Id
    private ObjectId id;

    private ObjectId destinataireId;
    private TypeNotification type;
    private String message;
    private Instant dateEnvoi;
    private Boolean lue;
    private String entiteType;
    private ObjectId entiteId;
}
