package tn.isims.oliveconnect.repository;

import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;
import tn.isims.oliveconnect.entity.Pressoir;

import java.util.List;

public interface PressoirRepository extends MongoRepository<Pressoir, ObjectId> {

    List<Pressoir> findAllByOrderByNomAsc();
}
