package tn.isims.oliveconnect.config;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.bson.types.ObjectId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataAccessException;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import tn.isims.oliveconnect.entity.Adhesion;
import tn.isims.oliveconnect.entity.Collecte;
import tn.isims.oliveconnect.entity.ReceptionPressoir;
import tn.isims.oliveconnect.entity.RefBenne;
import tn.isims.oliveconnect.entity.RefPressoir;
import tn.isims.oliveconnect.entity.RefVerger;
import tn.isims.oliveconnect.entity.Role;
import tn.isims.oliveconnect.entity.RoleConfig;
import tn.isims.oliveconnect.entity.SourceStatutVerger;
import tn.isims.oliveconnect.entity.StatutCollecte;
import tn.isims.oliveconnect.entity.StatutVerger;
import tn.isims.oliveconnect.entity.StatutVergerInfo;
import tn.isims.oliveconnect.entity.User;
import tn.isims.oliveconnect.entity.Verger;
import tn.isims.oliveconnect.repository.CollecteRepository;
import tn.isims.oliveconnect.repository.DroitRepository;
import tn.isims.oliveconnect.repository.ReceptionPressoirRepository;
import tn.isims.oliveconnect.repository.RoleConfigRepository;
import tn.isims.oliveconnect.repository.UserRepository;
import tn.isims.oliveconnect.repository.VergerRepository;
import tn.isims.oliveconnect.service.RoleService;

@Component
@Profile("!test")
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final DroitRepository droitRepository;
    private final RoleConfigRepository roleConfigRepository;
    private final UserRepository userRepository;
    private final VergerRepository vergerRepository;
    private final CollecteRepository collecteRepository;
    private final ReceptionPressoirRepository receptionPressoirRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(
            DroitRepository droitRepository,
            RoleConfigRepository roleConfigRepository,
            UserRepository userRepository,
            VergerRepository vergerRepository,
            CollecteRepository collecteRepository,
            ReceptionPressoirRepository receptionPressoirRepository,
            PasswordEncoder passwordEncoder) {
        this.droitRepository = droitRepository;
        this.roleConfigRepository = roleConfigRepository;
        this.userRepository = userRepository;
        this.vergerRepository = vergerRepository;
        this.collecteRepository = collecteRepository;
        this.receptionPressoirRepository = receptionPressoirRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        try {
            seedDroits();
            seedRoles();
            seedDefaultUsersAndData();
        } catch (DataAccessException ex) {
            log.warn("Initialisation MongoDB ignorée (base inaccessible) : {}", ex.getMessage());
        }
    }

    private void seedDroits() {
        if (droitRepository.count() > 0) {
            return;
        }
        droitRepository.saveAll(RoleService.DEFAULT_DROITS);
    }

    private void seedRoles() {
        for (Role role : Role.values()) {
            RoleConfig existing = roleConfigRepository.findById(role.name()).orElse(null);
            if (existing == null) {
                roleConfigRepository.save(new RoleConfig(
                        role.name(),
                        role.getLibelle(),
                        role.getDefaultDroits()
                ));
            } else if (!role.canAccessDashboard()
                    && existing.getDroits().contains("CONSULTER_TABLEAU_BORD")) {
                existing.setDroits(existing.getDroits().stream()
                        .filter(droit -> !"CONSULTER_TABLEAU_BORD".equals(droit))
                        .toList());
                roleConfigRepository.save(existing);
            }
        }
    }

    private void seedDefaultUsersAndData() {
        for (User existing : userRepository.findAll()) {
            String pwd = existing.getPassword();
            if (pwd != null && pwd.startsWith("{noop}")) {
                existing.setPassword(passwordEncoder.encode(pwd.substring(6)));
                userRepository.save(existing);
            }
        }

        User admin = userRepository.findByEmail("admin@oliveconnect.tn").orElse(null);

        if (admin == null) {
            admin = new User(
                    "Ben Salah",
                    "Amira",
                    "admin@oliveconnect.tn",
                    passwordEncoder.encode("Admin123!"),
                    Role.ADMINISTRATEUR
            );
            admin.setTelephone("+216 74 000 001");
            admin = userRepository.save(admin);
        }

        if (userRepository.findByEmail("agriculteur@oliveconnect.tn").isEmpty()) {
            User agriculteur = new User(
                    "Trabelsi",
                    "Karim",
                    "agriculteur@oliveconnect.tn",
                    passwordEncoder.encode("Olive123!"),
                    Role.AGRICULTEUR
            );
            agriculteur.setTelephone("+216 22 111 222");
            agriculteur.setAdhesion(new Adhesion("ADH-2026-001", "Route de Mahdia Km 12, Sfax", Instant.now()));
            userRepository.save(agriculteur);
        }

        if (userRepository.findByEmail("sami.agriculteur@oliveconnect.tn").isEmpty()) {
            User autreAgriculteur = new User(
                    "Masmoudi",
                    "Sami",
                    "sami.agriculteur@oliveconnect.tn",
                    passwordEncoder.encode("Olive123!"),
                    Role.AGRICULTEUR
            );
            autreAgriculteur.setTelephone("+216 23 444 555");
            autreAgriculteur.setAdhesion(new Adhesion("ADH-2026-002", "Chihia, Sfax", Instant.now()));
            userRepository.save(autreAgriculteur);
        }

        seedDemoUserIfAbsent("rc@olive.tn", "Collecte", "Responsable", "123456", Role.RESPONSABLE_COLLECTE);
        seedDemoUserIfAbsent("chef@olive.tn", "Équipe", "Chef", "123456", Role.CHEF_EQUIPE);
        seedDemoUserIfAbsent("logistique@olive.tn", "Logistique", "Responsable", "123456", Role.RESPONSABLE_LOGISTIQUE);
        seedDemoUserIfAbsent("rp@olive.tn", "Pressoir", "Responsable", "123456", Role.RESPONSABLE_PRESSOIR);

        List<User> farmers = userRepository.findByRole(Role.AGRICULTEUR);
        if (vergerRepository.count() == 0 && !farmers.isEmpty()) {
            User farmer1 = userRepository.findByEmail("agriculteur@oliveconnect.tn")
                    .orElse(farmers.get(0));
            User farmer2 = userRepository.findByEmail("sami.agriculteur@oliveconnect.tn")
                    .orElse(farmers.size() > 1 ? farmers.get(1) : farmer1);

            Instant now = Instant.now();
            ObjectId farmer1Id = ObjectId.isValid(farmer1.getId()) ? new ObjectId(farmer1.getId()) : new ObjectId();
            ObjectId farmer2Id = ObjectId.isValid(farmer2.getId()) ? new ObjectId(farmer2.getId()) : new ObjectId();
            vergerRepository.saveAll(List.of(
                    Verger.builder()
                            .code("VRG-SFX-01")
                            .nom("Domaine El Olives Nord")
                            .actif(true)
                            .agriculteurId(farmer1Id)
                            .superficie(14.5)
                            .nbArbres(420)
                            .statut(StatutVergerInfo.builder()
                                    .valeur(StatutVerger.MATURE)
                                    .source(SourceStatutVerger.INITIAL)
                                    .campagne("2026-2027")
                                    .date(now)
                                    .build())
                            .localisation(new GeoJsonPoint(10.805, 34.812))
                            .parcelles(List.of())
                            .build(),
                    Verger.builder()
                            .code("VRG-SFX-02")
                            .nom("Oliveraie Les Oliviers d'Or")
                            .actif(true)
                            .agriculteurId(farmer1Id)
                            .superficie(8.2)
                            .nbArbres(240)
                            .statut(StatutVergerInfo.builder()
                                    .valeur(StatutVerger.EN_RECOLTE)
                                    .source(SourceStatutVerger.INITIAL)
                                    .campagne("2026-2027")
                                    .date(now)
                                    .build())
                            .localisation(new GeoJsonPoint(10.461, 34.742))
                            .parcelles(List.of())
                            .build(),
                    Verger.builder()
                            .code("VRG-SFX-03")
                            .nom("Parcelle Chihia Sud")
                            .actif(true)
                            .agriculteurId(farmer2Id)
                            .superficie(11.0)
                            .nbArbres(310)
                            .statut(StatutVergerInfo.builder()
                                    .valeur(StatutVerger.NON_MUR)
                                    .source(SourceStatutVerger.INITIAL)
                                    .campagne("2026-2027")
                                    .date(now)
                                    .build())
                            .localisation(new GeoJsonPoint(10.715, 34.775))
                            .parcelles(List.of())
                            .build()
            ));
        } else {
            // Normalise d'éventuels anciens documents vergers
            List<Verger> existingVergers = vergerRepository.findAll();
            boolean changed = false;
            for (Verger v : existingVergers) {
                if (v.getStatut() == null) {
                    v.setStatut(StatutVergerInfo.builder()
                            .valeur(StatutVerger.NON_MUR)
                            .source(SourceStatutVerger.INITIAL)
                            .campagne("2026-2027")
                            .date(Instant.now())
                            .build());
                    changed = true;
                }
                if (v.getLocalisation() == null) {
                    v.setLocalisation(new GeoJsonPoint(10.76, 34.74));
                    changed = true;
                }
            }
            if (changed) {
                vergerRepository.saveAll(existingVergers);
            }
        }

        String actorId = admin != null ? admin.getId() : new ObjectId().toHexString();
        seedSampleCollectesAndReceptions(actorId, vergerRepository.findAll());
    }

    private void seedDemoUserIfAbsent(String email, String nom, String prenom, String password, Role role) {
        if (userRepository.findByEmail(email).isPresent()) {
            return;
        }

        User demoUser = new User(nom, prenom, email, passwordEncoder.encode(password), role);
        userRepository.save(demoUser);
    }

    private void seedSampleCollectesAndReceptions(String adminId, List<Verger> vergers) {
        if (collecteRepository.count() == 0 && !vergers.isEmpty()) {
            Instant base = Instant.now().minus(15, ChronoUnit.DAYS);
            Verger v1 = vergers.get(0);
            Verger v2 = vergers.size() > 1 ? vergers.get(1) : v1;
            Verger v3 = vergers.size() > 2 ? vergers.get(2) : v1;

            String tournee1 = new ObjectId().toHexString();
            String tournee2 = new ObjectId().toHexString();

            collecteRepository.saveAll(List.of(
                    buildCollecte(v1, base, base.plus(2, ChronoUnit.HOURS), false, 8500, 8900, tournee1),
                    buildCollecte(v1, base.plus(4, ChronoUnit.DAYS), base.plus(4, ChronoUnit.DAYS).minus(1, ChronoUnit.HOURS), false, 7200, 7450, tournee1),
                    buildCollecte(v2, base.plus(2, ChronoUnit.DAYS), base.plus(2, ChronoUnit.DAYS).plus(5, ChronoUnit.HOURS), true, 5400, 5100, tournee2),
                    buildCollecte(v2, base.plus(6, ChronoUnit.DAYS), base.plus(6, ChronoUnit.DAYS).plus(1, ChronoUnit.HOURS), false, 4800, 5050, tournee2),
                    buildCollecte(v3, base.plus(3, ChronoUnit.DAYS), base.plus(3, ChronoUnit.DAYS).minus(2, ChronoUnit.HOURS), false, 6900, 7100, tournee1)
            ));

            if (receptionPressoirRepository.count() == 0) {
                RefBenne benne1 = new RefBenne(new ObjectId().toHexString(), "BNE-01", 6000);
                RefBenne benne2 = new RefBenne(new ObjectId().toHexString(), "BNE-02", 8000);
                RefPressoir pressoir = new RefPressoir(new ObjectId(), "PRS-SFX-01", "Pressoir El Baraka");

                receptionPressoirRepository.saveAll(List.of(
                        buildReception(base.plus(1, ChronoUnit.DAYS), 5400, 5500, "EXTRA", 0.90, tournee1, benne1, pressoir, adminId),
                        buildReception(base.plus(4, ChronoUnit.DAYS), 5100, 5200, "BONNE", 0.85, tournee1, benne1, pressoir, adminId),
                        buildReception(base.plus(2, ChronoUnit.DAYS), 6400, 6500, "EXTRA", 0.80, tournee2, benne2, pressoir, adminId),
                        buildReception(base.plus(6, ChronoUnit.DAYS), 7200, 7300, "BONNE", 0.90, tournee2, benne2, pressoir, adminId)
                ));
            }
        }
    }

    private Collecte buildCollecte(
            Verger v, Instant datePrevue, Instant dateReelle,
            boolean urgente, double estimee, double recoltee, String tourneeId) {
        Collecte c = new Collecte();
        c.setDatePrevue(datePrevue);
        c.setDateReelle(dateReelle);
        c.setUrgente(urgente);
        c.setQuantiteEstimee(estimee);
        c.setQuantiteRecoltee(recoltee);
        c.setStatut(StatutCollecte.TERMINEE);
        c.setAgriculteurId(v.getAgriculteurId());
        c.setVerger(new RefVerger(v.getId(), v.getCode(), v.getNom()));
        c.setDemandeId(new ObjectId());
        c.setTourneeId(ObjectId.isValid(tourneeId) ? new ObjectId(tourneeId) : new ObjectId());
        return c;
    }

    private ReceptionPressoir buildReception(
            Instant dateReception, double poidsNet, double chargee,
            String qualite, double tauxRemplissage, String tourneeId,
            RefBenne benne, RefPressoir pressoir, String enregistreParId) {
        ReceptionPressoir r = new ReceptionPressoir();
        r.setDateReception(dateReception);
        r.setPoidsNet(poidsNet);
        r.setQuantiteChargee(chargee);
        r.setQualite(tn.isims.oliveconnect.entity.QualiteOlive.valueOf(qualite));
        r.setTauxRemplissage(tauxRemplissage);
        r.setConfirmee(true);
        r.setTourneeId(tourneeId);
        r.setBenne(benne);
        r.setPressoir(pressoir);
        r.setEnregistreParId(enregistreParId);
        return r;
    }
}
