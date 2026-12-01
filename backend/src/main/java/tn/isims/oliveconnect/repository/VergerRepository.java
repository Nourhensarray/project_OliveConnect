package tn.isims.oliveconnect.repository;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;
import tn.isims.oliveconnect.entity.Verger;

public interface VergerRepository extends MongoRepository<Verger, String> {

    boolean existsByCode(String code);

    List<Verger> findByAgriculteurId(String agriculteurId);
}
