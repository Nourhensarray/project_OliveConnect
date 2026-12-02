package tn.isims.oliveconnect.repository;

import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;
import tn.isims.oliveconnect.entity.Collecte;
import tn.isims.oliveconnect.entity.StatutCollecte;

import java.util.List;

public interface CollecteRepository extends MongoRepository<Collecte, ObjectId> {

    List<Collecte> findByStatutOrderByUrgenteDescDatePrevueAsc(StatutCollecte statut);

    List<Collecte> findAllByOrderByUrgenteDescDatePrevueAsc();

    List<Collecte> findByAgriculteurIdOrderByDatePrevueDesc(ObjectId agriculteurId);

    List<Collecte> findByTourneeIdOrderByOrdrePassageAsc(ObjectId tourneeId);

    boolean existsByDemandeId(ObjectId demandeId);

    boolean existsByAlerteId(ObjectId alerteId);
}
