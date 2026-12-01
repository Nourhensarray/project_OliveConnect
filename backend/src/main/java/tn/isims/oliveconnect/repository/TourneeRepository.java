package tn.isims.oliveconnect.repository;

import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;
import tn.isims.oliveconnect.entity.StatutTournee;
import tn.isims.oliveconnect.entity.Tournee;

import java.util.List;

public interface TourneeRepository extends MongoRepository<Tournee, ObjectId> {

    boolean existsByCode(String code);

    List<Tournee> findAllByOrderByHeureDebutDesc();

    List<Tournee> findByStatutOrderByHeureDebutDesc(StatutTournee statut);

    List<Tournee> findByChefEquipeIdOrderByHeureDebutDesc(ObjectId chefEquipeId);
}
