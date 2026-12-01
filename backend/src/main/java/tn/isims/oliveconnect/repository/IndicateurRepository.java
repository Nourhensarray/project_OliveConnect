package tn.isims.oliveconnect.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import tn.isims.oliveconnect.entity.Indicateur;

public interface IndicateurRepository extends MongoRepository<Indicateur, String> {
}
