package tn.isims.oliveconnect.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import tn.isims.oliveconnect.entity.Droit;

public interface DroitRepository extends MongoRepository<Droit, String> {
}
