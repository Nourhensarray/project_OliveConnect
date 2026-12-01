package tn.isims.oliveconnect.repository;

import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;
import tn.isims.oliveconnect.entity.DemandeRecolte;
import tn.isims.oliveconnect.entity.StatutDemande;

import java.util.List;
import java.util.Optional;

public interface DemandeRecolteRepository extends MongoRepository<DemandeRecolte, ObjectId> {

    Optional<DemandeRecolte> findByNumeroSuivi(String numeroSuivi);

    boolean existsByNumeroSuivi(String numeroSuivi);

    List<DemandeRecolte> findByAgriculteurIdOrderByDateDeclarationDesc(ObjectId agriculteurId);

    List<DemandeRecolte> findByStatutOrderByTypeDescDateDeclarationAsc(StatutDemande statut);
}
