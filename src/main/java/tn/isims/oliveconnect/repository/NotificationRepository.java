package tn.isims.oliveconnect.repository;

import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;
import tn.isims.oliveconnect.entity.Notification;

import java.util.List;

public interface NotificationRepository extends MongoRepository<Notification, ObjectId> {

    List<Notification> findByDestinataireIdOrderByDateEnvoiDesc(ObjectId destinataireId);
}
