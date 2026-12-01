package tn.isims.oliveconnect.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import tn.isims.oliveconnect.entity.RoleConfig;

public interface RoleConfigRepository extends MongoRepository<RoleConfig, String> {
}
