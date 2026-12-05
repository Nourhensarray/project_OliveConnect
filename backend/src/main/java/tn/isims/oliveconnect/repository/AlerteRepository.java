package tn.isims.oliveconnect.repository;

import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;
import tn.isims.oliveconnect.entity.Alerte;
import tn.isims.oliveconnect.entity.StatutAlerte;

import java.util.List;

public interface AlerteRepository extends MongoRepository<Alerte, ObjectId> {

    List<Alerte> findByAgriculteurIdOrderByDateSignalementDesc(ObjectId agriculteurId);

    List<Alerte> findAllByOrderByUrgenteDescDateSignalementDesc();

    List<Alerte> findByStatutOrderByUrgenteDescDateSignalementDesc(StatutAlerte statut);

    java.util.Optional<Alerte> findByClientRequestIdAndAgriculteurId(String clientRequestId, ObjectId agriculteurId);
}
