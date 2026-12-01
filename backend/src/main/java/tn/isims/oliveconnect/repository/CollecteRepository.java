package tn.isims.oliveconnect.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import tn.isims.oliveconnect.entity.Collecte;

public interface CollecteRepository extends MongoRepository<Collecte, String> {
}
