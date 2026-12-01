package tn.isims.oliveconnect.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import tn.isims.oliveconnect.entity.ReceptionPressoir;

public interface ReceptionPressoirRepository extends MongoRepository<ReceptionPressoir, String> {
}
