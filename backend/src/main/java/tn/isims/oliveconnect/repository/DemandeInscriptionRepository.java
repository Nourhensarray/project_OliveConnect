package tn.isims.oliveconnect.repository;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

import tn.isims.oliveconnect.entity.DemandeInscription;
import tn.isims.oliveconnect.entity.StatutInscription;

public interface DemandeInscriptionRepository extends MongoRepository<DemandeInscription, String> {
    List<DemandeInscription> findByStatutOrderByDateDemandeAsc(StatutInscription statut);
    boolean existsByEmailIgnoreCaseAndStatut(String email, StatutInscription statut);
}
