package tn.isims.oliveconnect.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;
import tn.isims.oliveconnect.entity.Role;
import tn.isims.oliveconnect.entity.User;

public interface UserRepository extends MongoRepository<User, String> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, String id);

    boolean existsByAdhesionNumeroAdherent(String numeroAdherent);

    boolean existsByAdhesionNumeroAdherentAndIdNot(String numeroAdherent, String id);

    List<User> findByRole(Role role);

    long countByRole(Role role);

    long countByActif(boolean actif);
}
