package tn.isims.oliveconnect.repository;

import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;
import tn.isims.oliveconnect.entity.Verger;

import java.util.List;
import java.util.Optional;

public interface VergerRepository extends MongoRepository<Verger, ObjectId> {

    List<Verger> findByAgriculteurIdAndActifTrue(ObjectId agriculteurId);

    List<Verger> findByAgriculteurId(ObjectId agriculteurId);

    Optional<Verger> findByIdAndAgriculteurId(ObjectId id, ObjectId agriculteurId);

    boolean existsByCode(String code);

    boolean existsByCodeAndIdNot(String code, ObjectId id);
}
