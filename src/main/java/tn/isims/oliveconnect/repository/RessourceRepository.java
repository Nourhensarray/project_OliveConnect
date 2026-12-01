package tn.isims.oliveconnect.repository;

import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;
import tn.isims.oliveconnect.entity.EtatRessource;
import tn.isims.oliveconnect.entity.Ressource;

import java.util.List;

public interface RessourceRepository extends MongoRepository<Ressource, ObjectId> {

    List<Ressource> findByEtatOrderByTypeAscCodeAsc(EtatRessource etat);

    List<Ressource> findAllByOrderByTypeAscCodeAsc();

    boolean existsByCode(String code);

    boolean existsByCodeAndIdNot(String code, ObjectId id);
}
