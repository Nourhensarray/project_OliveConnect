package tn.isims.oliveconnect.repository;

import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;
import tn.isims.oliveconnect.entity.Variete;

import java.util.List;

public interface VarieteRepository extends MongoRepository<Variete, ObjectId> {

    List<Variete> findAllByOrderByNomAsc();
}
