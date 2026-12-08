package tn.isims.oliveconnect.config;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import org.bson.types.ObjectId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataAccessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import tn.isims.oliveconnect.entity.Adhesion;
import tn.isims.oliveconnect.entity.Affectation;
import tn.isims.oliveconnect.entity.Alerte;
import tn.isims.oliveconnect.entity.CapacitePressoir;
import tn.isims.oliveconnect.entity.CibleImport;
import tn.isims.oliveconnect.entity.Collecte;
import tn.isims.oliveconnect.entity.DemandeInscription;
import tn.isims.oliveconnect.entity.DemandeRecolte;
import tn.isims.oliveconnect.entity.EtatRessource;
import tn.isims.oliveconnect.entity.ImportExecution;
import tn.isims.oliveconnect.entity.Indicateur;
import tn.isims.oliveconnect.entity.Notification;
import tn.isims.oliveconnect.entity.ParametreImport;
import tn.isims.oliveconnect.entity.Parcelle;
import tn.isims.oliveconnect.entity.Pressoir;
import tn.isims.oliveconnect.entity.QualiteOlive;
import tn.isims.oliveconnect.entity.ReceptionPressoir;
import tn.isims.oliveconnect.entity.RefBenne;
import tn.isims.oliveconnect.entity.RefPressoir;
import tn.isims.oliveconnect.entity.RefRessource;
import tn.isims.oliveconnect.entity.RefUser;
import tn.isims.oliveconnect.entity.RefVariete;
import tn.isims.oliveconnect.entity.RefVerger;
import tn.isims.oliveconnect.entity.RejetImport;
import tn.isims.oliveconnect.entity.ReleveMaturite;
import tn.isims.oliveconnect.entity.Ressource;
import tn.isims.oliveconnect.entity.Role;
import tn.isims.oliveconnect.entity.RoleConfig;
import tn.isims.oliveconnect.entity.SourceStatutVerger;
import tn.isims.oliveconnect.entity.StatutAlerte;
import tn.isims.oliveconnect.entity.StatutCollecte;
import tn.isims.oliveconnect.entity.StatutDemande;
import tn.isims.oliveconnect.entity.StatutInscription;
import tn.isims.oliveconnect.entity.StatutTournee;
import tn.isims.oliveconnect.entity.StatutVerger;
import tn.isims.oliveconnect.entity.StatutVergerInfo;
import tn.isims.oliveconnect.entity.Tournee;
import tn.isims.oliveconnect.entity.TypeAlerte;
import tn.isims.oliveconnect.entity.TypeMateriel;
import tn.isims.oliveconnect.entity.TypeNotification;
import tn.isims.oliveconnect.entity.TypeOlive;
import tn.isims.oliveconnect.entity.TypeRecolte;
import tn.isims.oliveconnect.entity.TypeRessource;
import tn.isims.oliveconnect.entity.User;
import tn.isims.oliveconnect.entity.Variete;
import tn.isims.oliveconnect.entity.Verger;
import tn.isims.oliveconnect.repository.AlerteRepository;
import tn.isims.oliveconnect.repository.CollecteRepository;
import tn.isims.oliveconnect.repository.DemandeInscriptionRepository;
import tn.isims.oliveconnect.repository.DemandeRecolteRepository;
import tn.isims.oliveconnect.repository.DroitRepository;
import tn.isims.oliveconnect.repository.IndicateurRepository;
import tn.isims.oliveconnect.repository.NotificationRepository;
import tn.isims.oliveconnect.repository.PressoirRepository;
import tn.isims.oliveconnect.repository.ReceptionPressoirRepository;
import tn.isims.oliveconnect.repository.RessourceRepository;
import tn.isims.oliveconnect.repository.RoleConfigRepository;
import tn.isims.oliveconnect.repository.TourneeRepository;
import tn.isims.oliveconnect.repository.UserRepository;
import tn.isims.oliveconnect.repository.VarieteRepository;
import tn.isims.oliveconnect.repository.VergerRepository;
import tn.isims.oliveconnect.service.RoleService;

@Component
@Profile("!test")
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final DroitRepository droitRepository;
    private final RoleConfigRepository roleConfigRepository;
    private final UserRepository userRepository;
    private final VarieteRepository varieteRepository;
    private final VergerRepository vergerRepository;
    private final PressoirRepository pressoirRepository;
    private final RessourceRepository ressourceRepository;
    private final DemandeInscriptionRepository demandeInscriptionRepository;
    private final DemandeRecolteRepository demandeRecolteRepository;
    private final TourneeRepository tourneeRepository;
    private final CollecteRepository collecteRepository;
    private final ReceptionPressoirRepository receptionPressoirRepository;
    private final AlerteRepository alerteRepository;
    private final NotificationRepository notificationRepository;
    private final IndicateurRepository indicateurRepository;
    private final MongoTemplate mongoTemplate;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.demo-data.enabled:false}")
    private boolean demoDataEnabled;

    public DataInitializer(
            DroitRepository droitRepository,
            RoleConfigRepository roleConfigRepository,
            UserRepository userRepository,
            VarieteRepository varieteRepository,
            VergerRepository vergerRepository,
            PressoirRepository pressoirRepository,
            RessourceRepository ressourceRepository,
            DemandeInscriptionRepository demandeInscriptionRepository,
            DemandeRecolteRepository demandeRecolteRepository,
            TourneeRepository tourneeRepository,
            CollecteRepository collecteRepository,
            ReceptionPressoirRepository receptionPressoirRepository,
            AlerteRepository alerteRepository,
            NotificationRepository notificationRepository,
            IndicateurRepository indicateurRepository,
            MongoTemplate mongoTemplate,
            PasswordEncoder passwordEncoder) {
        this.droitRepository = droitRepository;
        this.roleConfigRepository = roleConfigRepository;
        this.userRepository = userRepository;
        this.varieteRepository = varieteRepository;
        this.vergerRepository = vergerRepository;
        this.pressoirRepository = pressoirRepository;
        this.ressourceRepository = ressourceRepository;
        this.demandeInscriptionRepository = demandeInscriptionRepository;
        this.demandeRecolteRepository = demandeRecolteRepository;
        this.tourneeRepository = tourneeRepository;
        this.collecteRepository = collecteRepository;
        this.receptionPressoirRepository = receptionPressoirRepository;
        this.alerteRepository = alerteRepository;
        this.notificationRepository = notificationRepository;
        this.indicateurRepository = indicateurRepository;
        this.mongoTemplate = mongoTemplate;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        try {
            seedDroits();
            seedRoles();
            if (demoDataEnabled) {
                seedDefaultUsersAndData();
                log.warn("Les comptes et donnees de demonstration sont actives.");
            } else {
                log.info("Initialisation des comptes et donnees de demonstration desactivee.");
            }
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

        User farmer1 = userRepository.findByEmail("agriculteur@oliveconnect.tn").orElse(null);
        if (farmer1 == null) {
            farmer1 = new User(
                    "Trabelsi",
                    "Karim",
                    "agriculteur@oliveconnect.tn",
                    passwordEncoder.encode("Olive123!"),
                    Role.AGRICULTEUR
            );
            farmer1.setTelephone("+216 22 111 222");
            farmer1.setAdhesion(new Adhesion("ADH-2026-001", "Route de Mahdia Km 12, Sfax", Instant.now()));
            farmer1 = userRepository.save(farmer1);
        }

        User farmer2 = userRepository.findByEmail("sami.agriculteur@oliveconnect.tn").orElse(null);
        if (farmer2 == null) {
            farmer2 = new User(
                    "Masmoudi",
                    "Sami",
                    "sami.agriculteur@oliveconnect.tn",
                    passwordEncoder.encode("Olive123!"),
                    Role.AGRICULTEUR
            );
            farmer2.setTelephone("+216 23 444 555");
            farmer2.setAdhesion(new Adhesion("ADH-2026-002", "Chihia, Sfax", Instant.now()));
            farmer2 = userRepository.save(farmer2);
        }

        User rc = seedDemoUserIfAbsent("rc@olive.tn", "Collecte", "Responsable", "123456", Role.RESPONSABLE_COLLECTE);
        User chef = seedDemoUserIfAbsent("chef@olive.tn", "Équipe", "Chef", "123456", Role.CHEF_EQUIPE);
        User logistique = seedDemoUserIfAbsent("logistique@olive.tn", "Logistique", "Responsable", "123456", Role.RESPONSABLE_LOGISTIQUE);
        User rp = seedDemoUserIfAbsent("rp@olive.tn", "Pressoir", "Responsable", "123456", Role.RESPONSABLE_PRESSOIR);

        List<Variete> varietes = seedVarietes();
        List<Verger> vergers = seedVergersAndMaturite(farmer1, farmer2, varietes);
        List<Pressoir> pressoirs = seedPressoirsAndCapacites();
        List<Ressource> ressources = seedRessources();

        seedDemandesInscription(admin, farmer2);
        List<DemandeRecolte> demandes = seedDemandesRecolte(farmer1, farmer2, rc, vergers);
        List<Tournee> tournees = seedTournees(rc, chef, pressoirs, ressources);

        seedSampleCollectesAndReceptions(rp.getId(), vergers, demandes, tournees, ressources, pressoirs);
        List<Alerte> alertes = seedAlertes(farmer1, farmer2, rc, vergers);
        seedNotifications(admin, farmer1, rc, chef, logistique, rp, vergers, tournees, alertes, demandes);
        seedIndicateurs(vergers, tournees);
        seedImportsData(admin.getId());
    }

    private User seedDemoUserIfAbsent(String email, String nom, String prenom, String password, Role role) {
        return userRepository.findByEmail(email).orElseGet(() -> {
            User demoUser = new User(nom, prenom, email, passwordEncoder.encode(password), role);
            return userRepository.save(demoUser);
        });
    }

    private List<Variete> seedVarietes() {
        if (varieteRepository.count() == 0) {
            varieteRepository.saveAll(List.of(
                    Variete.builder().code("CHEM").nom("Chemlali").typeOlive(TypeOlive.HUILE)
                            .rendementMoyen(24.5).periodeRecolte("Novembre - Janvier").build(),
                    Variete.builder().code("CHET").nom("Chetoui").typeOlive(TypeOlive.HUILE)
                            .rendementMoyen(22.0).periodeRecolte("Octobre - Décembre").build(),
                    Variete.builder().code("MESK").nom("Meski").typeOlive(TypeOlive.TABLE)
                            .rendementMoyen(16.0).periodeRecolte("Septembre - Novembre").build(),
                    Variete.builder().code("OUES").nom("Oueslati").typeOlive(TypeOlive.MIXTE)
                            .rendementMoyen(21.0).periodeRecolte("Octobre - Janvier").build()
            ));
        }
        return varieteRepository.findAll();
    }

    private List<Verger> seedVergersAndMaturite(User farmer1, User farmer2, List<Variete> varietes) {
        RefVariete vChem = toRefVariete(varietes, 0);
        RefVariete vChet = toRefVariete(varietes, 1);
        RefVariete vMesk = toRefVariete(varietes, 2);
        RefVariete vOues = toRefVariete(varietes, 3);

        Instant now = Instant.now();
        if (vergerRepository.count() == 0) {
            ObjectId farmer1Id = toObjectId(farmer1.getId());
            ObjectId farmer2Id = toObjectId(farmer2.getId());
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
                            .parcelles(List.of(
                                    Parcelle.builder().code("P-SFX01-A").superficie(8.5).nbArbres(250).variete(vChem).build(),
                                    Parcelle.builder().code("P-SFX01-B").superficie(6.0).nbArbres(170).variete(vChet).build()
                            ))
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
                            .parcelles(List.of(
                                    Parcelle.builder().code("P-SFX02-A").superficie(5.2).nbArbres(150).variete(vChem).build(),
                                    Parcelle.builder().code("P-SFX02-B").superficie(3.0).nbArbres(90).variete(vMesk).build()
                            ))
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
                            .parcelles(List.of(
                                    Parcelle.builder().code("P-SFX03-A").superficie(6.5).nbArbres(180).variete(vOues).build(),
                                    Parcelle.builder().code("P-SFX03-B").superficie(4.5).nbArbres(130).variete(vChet).build()
                            ))
                            .build()
            ));
        } else {
            List<Verger> existingVergers = vergerRepository.findAll();
            boolean changed = false;
            int idx = 0;
            for (Verger v : existingVergers) {
                if (v.getStatut() == null) {
                    v.setStatut(StatutVergerInfo.builder()
                            .valeur(StatutVerger.NON_MUR)
                            .source(SourceStatutVerger.INITIAL)
                            .campagne("2026-2027")
                            .date(now)
                            .build());
                    changed = true;
                }
                if (v.getLocalisation() == null) {
                    v.setLocalisation(new GeoJsonPoint(10.76, 34.74));
                    changed = true;
                }
                if (v.getParcelles() == null || v.getParcelles().isEmpty()) {
                    RefVariete var1 = (idx % 2 == 0) ? vChem : vOues;
                    RefVariete var2 = (idx % 2 == 0) ? vChet : vMesk;
                    double sup = v.getSuperficie() != null && v.getSuperficie() > 0 ? v.getSuperficie() : 8.0;
                    int arbres = v.getNbArbres() != null && v.getNbArbres() > 0 ? v.getNbArbres() : 220;
                    v.setParcelles(List.of(
                            Parcelle.builder().code(v.getCode() + "-P1").superficie(sup * 0.6).nbArbres((int) (arbres * 0.6)).variete(var1).build(),
                            Parcelle.builder().code(v.getCode() + "-P2").superficie(sup * 0.4).nbArbres(arbres - (int) (arbres * 0.6)).variete(var2).build()
                    ));
                    changed = true;
                }
                idx++;
            }
            if (changed) {
                vergerRepository.saveAll(existingVergers);
            }
        }

        List<Verger> vergers = vergerRepository.findAll();
        if (mongoTemplate.count(new Query(), ReleveMaturite.class) == 0 && !vergers.isEmpty()) {
            Verger v1 = vergers.get(0);
            Verger v2 = vergers.size() > 1 ? vergers.get(1) : v1;
            Verger v3 = vergers.size() > 2 ? vergers.get(2) : v1;
            mongoTemplate.insertAll(List.of(
                    buildReleveMaturite(v1.getId(), now.minus(3, ChronoUnit.DAYS), 78.0, "CAPTEUR"),
                    buildReleveMaturite(v1.getId(), now.minus(6, ChronoUnit.HOURS), 84.5, "CAPTEUR"),
                    buildReleveMaturite(v2.getId(), now.minus(1, ChronoUnit.DAYS), 91.0, "MANUEL"),
                    buildReleveMaturite(v3.getId(), now.minus(2, ChronoUnit.DAYS), 46.0, "CAPTEUR")
            ));
        }
        return vergers;
    }

    private List<Pressoir> seedPressoirsAndCapacites() {
        if (pressoirRepository.count() == 0) {
            pressoirRepository.saveAll(List.of(
                    Pressoir.builder().code("PRS-SFX-01").nom("Pressoir El Baraka")
                            .adresse("Zone Industrielle Poudrière, Sfax")
                            .localisation(new GeoJsonPoint(10.761, 34.739))
                            .capaciteJournaliere(45000.0).build(),
                    Pressoir.builder().code("PRS-SFX-02").nom("Huilerie Sidi Mansour")
                            .adresse("Route Sidi Mansour Km 8, Sfax")
                            .localisation(new GeoJsonPoint(10.822, 34.788))
                            .capaciteJournaliere(32000.0).build(),
                    Pressoir.builder().code("PRS-MHD-01").nom("Pressoir Sahel Mahdia")
                            .adresse("Route de Sfax Km 4, Mahdia")
                            .localisation(new GeoJsonPoint(11.041, 35.502))
                            .capaciteJournaliere(28000.0).build()
            ));
        }

        List<Pressoir> pressoirs = pressoirRepository.findAll();
        if (mongoTemplate.count(new Query(), CapacitePressoir.class) == 0 && !pressoirs.isEmpty()) {
            Instant today = Instant.now().truncatedTo(ChronoUnit.DAYS);
            List<CapacitePressoir> caps = new ArrayList<>();
            double[] disponibles = { 34000.0, 26500.0, 24000.0 };
            for (int i = 0; i < pressoirs.size(); i++) {
                CapacitePressoir c = new CapacitePressoir();
                c.setPressoirId(pressoirs.get(i).getId());
                c.setDateApplication(today);
                c.setDateMaj(Instant.now());
                c.setCapaciteDisponible(disponibles[i % disponibles.length]);
                c.setSource("MANUEL");
                caps.add(c);
            }
            mongoTemplate.insertAll(caps);
        }
        return pressoirs;
    }

    private List<Ressource> seedRessources() {
        if (ressourceRepository.count() == 0) {
            ressourceRepository.saveAll(List.of(
                    Ressource.builder().type(TypeRessource.OUVRIER).code("OUV-01")
                            .libelle("Équipe Récolte Nord - Ali Ben Amor").etat(EtatRessource.DISPONIBLE)
                            .nom("Ben Amor").prenom("Ali").telephone("+216 21 300 101").specialite("Gaulage & Tri").build(),
                    Ressource.builder().type(TypeRessource.OUVRIER).code("OUV-02")
                            .libelle("Équipe Récolte Sud - Mourad Karray").etat(EtatRessource.DISPONIBLE)
                            .nom("Karray").prenom("Mourad").telephone("+216 24 300 202").specialite("Conduite Engins").build(),
                    Ressource.builder().type(TypeRessource.TRACTEUR).code("TRC-01")
                            .libelle("Tracteur John Deere 5090").etat(EtatRessource.DISPONIBLE)
                            .immatriculation("192 TU 4512").capaciteTraction(12000.0).build(),
                    Ressource.builder().type(TypeRessource.TRACTEUR).code("TRC-02")
                            .libelle("Tracteur New Holland TD5").etat(EtatRessource.MAINTENANCE)
                            .immatriculation("188 TU 3390").capaciteTraction(10500.0).build(),
                    Ressource.builder().type(TypeRessource.BENNE).code("BNE-01")
                            .libelle("Benne Agricole 6T").etat(EtatRessource.DISPONIBLE)
                            .capaciteMax(6000.0).chargeActuelle(1800.0).build(),
                    Ressource.builder().type(TypeRessource.BENNE).code("BNE-02")
                            .libelle("Benne Haute Capacité 8T").etat(EtatRessource.DISPONIBLE)
                            .capaciteMax(8000.0).chargeActuelle(0.0).build(),
                    Ressource.builder().type(TypeRessource.MATERIEL).code("MAT-01")
                            .libelle("Filets de récolte 10x10m").etat(EtatRessource.DISPONIBLE)
                            .typeMateriel(TypeMateriel.FILET).quantiteStock(45).seuilApprovisionnement(10).build(),
                    Ressource.builder().type(TypeRessource.MATERIEL).code("MAT-02")
                            .libelle("Vibreurs télescopiques").etat(EtatRessource.DISPONIBLE)
                            .typeMateriel(TypeMateriel.VIBRATEUR).quantiteStock(8).seuilApprovisionnement(4).build()
            ));
        }
        return ressourceRepository.findAll();
    }

    private void seedDemandesInscription(User admin, User farmer2) {
        if (demandeInscriptionRepository.count() > 0) {
            return;
        }
        Instant now = Instant.now();

        DemandeInscription d1 = new DemandeInscription();
        d1.setNom("Gharbi");
        d1.setPrenom("Youssef");
        d1.setEmail("youssef.gharbi@olive-tn.com");
        d1.setTelephone("+216 25 710 820");
        d1.setAdresseVerger("Route de Tunis Km 18, Sakiet Ezzit, Sfax");
        d1.setDateDemande(now.minus(1, ChronoUnit.DAYS));
        d1.setStatut(StatutInscription.EN_ATTENTE);

        DemandeInscription d2 = new DemandeInscription();
        d2.setNom("Masmoudi");
        d2.setPrenom("Sami");
        d2.setEmail("sami.agriculteur@oliveconnect.tn");
        d2.setTelephone("+216 23 444 555");
        d2.setAdresseVerger("Chihia, Sfax");
        d2.setDateDemande(now.minus(10, ChronoUnit.DAYS));
        d2.setStatut(StatutInscription.VALIDEE);
        d2.setTraiteParId(admin.getId());
        d2.setUtilisateurId(farmer2.getId());

        DemandeInscription d3 = new DemandeInscription();
        d3.setNom("Jemni");
        d3.setPrenom("Nabil");
        d3.setEmail("nabil.jemni@exemple.tn");
        d3.setTelephone("+216 29 900 112");
        d3.setAdresseVerger("Zone non vérifiée, Gabès");
        d3.setDateDemande(now.minus(7, ChronoUnit.DAYS));
        d3.setStatut(StatutInscription.REFUSEE);
        d3.setMotifRefus("Justificatif de parcelle manquant ou hors périmètre coopérative.");
        d3.setTraiteParId(admin.getId());

        demandeInscriptionRepository.saveAll(List.of(d1, d2, d3));
    }

    private List<DemandeRecolte> seedDemandesRecolte(User farmer1, User farmer2, User rc, List<Verger> vergers) {
        if (demandeRecolteRepository.count() == 0 && !vergers.isEmpty()) {
            Instant now = Instant.now();
            Verger v1 = vergers.get(0);
            Verger v2 = vergers.size() > 1 ? vergers.get(1) : v1;
            Verger v3 = vergers.size() > 2 ? vergers.get(2) : v1;
            ObjectId rcId = toObjectId(rc.getId());

            demandeRecolteRepository.saveAll(List.of(
                    DemandeRecolte.builder()
                            .numeroSuivi("DR-2026-001")
                            .type(TypeRecolte.PLANIFIEE)
                            .dateSouhaitee(now.plus(3, ChronoUnit.DAYS))
                            .quantiteEstimee(5200.0)
                            .remarque("Accès camion facile par la route principale.")
                            .statut(StatutDemande.SOUMISE)
                            .dateDeclaration(now.minus(12, ChronoUnit.HOURS))
                            .agriculteurId(toObjectId(farmer1.getId()))
                            .verger(new RefVerger(v1.getId(), v1.getCode(), v1.getNom()))
                            .build(),
                    DemandeRecolte.builder()
                            .numeroSuivi("DR-2026-002")
                            .type(TypeRecolte.URGENTE)
                            .dateSouhaitee(now.plus(1, ChronoUnit.DAYS))
                            .quantiteEstimee(4800.0)
                            .remarque("Forte maturité constatée sur la parcelle Sud.")
                            .statut(StatutDemande.VALIDEE)
                            .dateDeclaration(now.minus(2, ChronoUnit.DAYS))
                            .agriculteurId(toObjectId(farmer1.getId()))
                            .verger(new RefVerger(v2.getId(), v2.getCode(), v2.getNom()))
                            .traiteParId(rcId)
                            .build(),
                    DemandeRecolte.builder()
                            .numeroSuivi("DR-2026-003")
                            .type(TypeRecolte.PLANIFIEE)
                            .dateSouhaitee(now.plus(5, ChronoUnit.DAYS))
                            .quantiteEstimee(6100.0)
                            .remarque("Prévoir 2 bennes et équipe gaulage.")
                            .statut(StatutDemande.VALIDEE)
                            .dateDeclaration(now.minus(4, ChronoUnit.DAYS))
                            .agriculteurId(toObjectId(farmer2.getId()))
                            .verger(new RefVerger(v3.getId(), v3.getCode(), v3.getNom()))
                            .traiteParId(rcId)
                            .build(),
                    DemandeRecolte.builder()
                            .numeroSuivi("DR-2026-004")
                            .type(TypeRecolte.PLANIFIEE)
                            .dateSouhaitee(now.plus(10, ChronoUnit.DAYS))
                            .quantiteEstimee(2900.0)
                            .remarque("Demande anticipée sur variété tardive.")
                            .statut(StatutDemande.REFUSEE)
                            .motifRefus("Taux de maturité insuffisant (46%), replanifier dans 2 semaines.")
                            .dateDeclaration(now.minus(5, ChronoUnit.DAYS))
                            .agriculteurId(toObjectId(farmer2.getId()))
                            .verger(new RefVerger(v3.getId(), v3.getCode(), v3.getNom()))
                            .traiteParId(rcId)
                            .build()
            ));
        }
        return demandeRecolteRepository.findAll();
    }

    private List<Tournee> seedTournees(User rc, User chef, List<Pressoir> pressoirs, List<Ressource> ressources) {
        if (tourneeRepository.count() == 0 && !pressoirs.isEmpty()) {
            Instant now = Instant.now();
            ObjectId rcId = toObjectId(rc.getId());
            RefUser chefRef = new RefUser(toObjectId(chef.getId()), chef.getNom(), chef.getPrenom());

            Pressoir p1 = pressoirs.get(0);
            Pressoir p2 = pressoirs.size() > 1 ? pressoirs.get(1) : p1;
            RefPressoir rp1 = new RefPressoir(p1.getId(), p1.getCode(), p1.getNom());
            RefPressoir rp2 = new RefPressoir(p2.getId(), p2.getCode(), p2.getNom());

            List<Affectation> aff1 = buildAffectations(ressources, now.minus(6, ChronoUnit.DAYS), now.minus(5, ChronoUnit.DAYS), rcId, 0, 2);
            List<Affectation> aff2 = buildAffectations(ressources, now.minus(3, ChronoUnit.HOURS), now.plus(5, ChronoUnit.HOURS), rcId, 2, 5);
            List<Affectation> aff3 = buildAffectations(ressources, now.plus(1, ChronoUnit.DAYS), now.plus(2, ChronoUnit.DAYS), rcId, 4, 7);

            tourneeRepository.saveAll(List.of(
                    Tournee.builder()
                            .code("TRN-2026-001")
                            .heureDebut(now.minus(6, ChronoUnit.DAYS))
                            .heureFin(now.minus(5, ChronoUnit.DAYS))
                            .statut(StatutTournee.TERMINEE)
                            .quantiteTotale(16350.0)
                            .chefEquipe(chefRef)
                            .planifieParId(rcId)
                            .pressoir(rp1)
                            .affectations(aff1)
                            .build(),
                    Tournee.builder()
                            .code("TRN-2026-002")
                            .heureDebut(now.minus(3, ChronoUnit.HOURS))
                            .heureFin(now.plus(5, ChronoUnit.HOURS))
                            .statut(StatutTournee.DEMARREE)
                            .quantiteTotale(10150.0)
                            .chefEquipe(chefRef)
                            .planifieParId(rcId)
                            .pressoir(rp1)
                            .affectations(aff2)
                            .build(),
                    Tournee.builder()
                            .code("TRN-2026-003")
                            .heureDebut(now.plus(1, ChronoUnit.DAYS))
                            .heureFin(now.plus(1, ChronoUnit.DAYS).plus(8, ChronoUnit.HOURS))
                            .statut(StatutTournee.PLANIFIEE)
                            .quantiteTotale(11300.0)
                            .chefEquipe(chefRef)
                            .planifieParId(rcId)
                            .pressoir(rp2)
                            .affectations(aff3)
                            .build()
            ));
        }
        return tourneeRepository.findAll();
    }

    private void seedSampleCollectesAndReceptions(
            String rpId,
            List<Verger> vergers,
            List<DemandeRecolte> demandes,
            List<Tournee> tournees,
            List<Ressource> ressources,
            List<Pressoir> pressoirs) {
        if (vergers.isEmpty()) {
            return;
        }
        Instant base = Instant.now().minus(15, ChronoUnit.DAYS);
        Verger v1 = vergers.get(0);
        Verger v2 = vergers.size() > 1 ? vergers.get(1) : v1;
        Verger v3 = vergers.size() > 2 ? vergers.get(2) : v1;

        ObjectId tournee1Id = !tournees.isEmpty() ? tournees.get(0).getId() : new ObjectId();
        ObjectId tournee2Id = tournees.size() > 1 ? tournees.get(1).getId() : tournee1Id;
        ObjectId tournee3Id = tournees.size() > 2 ? tournees.get(2).getId() : tournee1Id;

        ObjectId dem1Id = !demandes.isEmpty() ? demandes.get(0).getId() : new ObjectId();
        ObjectId dem2Id = demandes.size() > 1 ? demandes.get(1).getId() : dem1Id;
        ObjectId dem3Id = demandes.size() > 2 ? demandes.get(2).getId() : dem1Id;

        if (collecteRepository.count() == 0) {
            collecteRepository.saveAll(List.of(
                    buildCollecte(v1, base, base.plus(2, ChronoUnit.HOURS), false, 8500, 8900, StatutCollecte.TERMINEE, dem1Id, tournee1Id),
                    buildCollecte(v1, base.plus(4, ChronoUnit.DAYS), base.plus(4, ChronoUnit.DAYS).minus(1, ChronoUnit.HOURS), false, 7200, 7450, StatutCollecte.TERMINEE, dem2Id, tournee1Id),
                    buildCollecte(v2, Instant.now().minus(2, ChronoUnit.HOURS), null, true, 5400, 2900, StatutCollecte.EN_COURS, dem2Id, tournee2Id),
                    buildCollecte(v2, Instant.now().plus(1, ChronoUnit.DAYS), null, false, 4800, 0, StatutCollecte.PLANIFIEE, dem3Id, tournee3Id),
                    buildCollecte(v3, Instant.now().plus(3, ChronoUnit.DAYS), null, false, 6900, 0, StatutCollecte.A_PLANIFIER, dem3Id, null)
            ));
        }

        if (receptionPressoirRepository.count() == 0) {
            List<Ressource> bennes = ressources.stream()
                    .filter(r -> r.getType() == TypeRessource.BENNE)
                    .toList();
            RefBenne benne1 = !bennes.isEmpty()
                    ? new RefBenne(bennes.get(0).getId().toHexString(), bennes.get(0).getCode(),
                            bennes.get(0).getCapaciteMax() != null ? bennes.get(0).getCapaciteMax() : 6000)
                    : new RefBenne(new ObjectId().toHexString(), "BNE-01", 6000);
            RefBenne benne2 = bennes.size() > 1
                    ? new RefBenne(bennes.get(1).getId().toHexString(), bennes.get(1).getCode(),
                            bennes.get(1).getCapaciteMax() != null ? bennes.get(1).getCapaciteMax() : 8000)
                    : new RefBenne(new ObjectId().toHexString(), "BNE-02", 8000);

            Pressoir p1 = !pressoirs.isEmpty() ? pressoirs.get(0) : null;
            RefPressoir pressoir1 = p1 != null
                    ? new RefPressoir(p1.getId(), p1.getCode(), p1.getNom())
                    : new RefPressoir(new ObjectId(), "PRS-SFX-01", "Pressoir El Baraka");

            String t1Hex = tournee1Id.toHexString();
            String t2Hex = tournee2Id.toHexString();
            receptionPressoirRepository.saveAll(List.of(
                    buildReception(base.plus(1, ChronoUnit.DAYS), 5400, 5500, QualiteOlive.EXTRA, 0.90, t1Hex, benne1, pressoir1, rpId),
                    buildReception(base.plus(4, ChronoUnit.DAYS), 5100, 5200, QualiteOlive.BONNE, 0.85, t1Hex, benne1, pressoir1, rpId),
                    buildReception(base.plus(2, ChronoUnit.DAYS), 6400, 6500, QualiteOlive.EXTRA, 0.80, t2Hex, benne2, pressoir1, rpId),
                    buildReception(base.plus(6, ChronoUnit.DAYS), 7200, 7300, QualiteOlive.BONNE, 0.90, t2Hex, benne2, pressoir1, rpId)
            ));
        }
    }

    private List<Alerte> seedAlertes(User farmer1, User farmer2, User rc, List<Verger> vergers) {
        if (alerteRepository.count() == 0 && !vergers.isEmpty()) {
            Instant now = Instant.now();
            Verger v1 = vergers.get(0);
            Verger v2 = vergers.size() > 1 ? vergers.get(1) : v1;
            Verger v3 = vergers.size() > 2 ? vergers.get(2) : v1;
            ObjectId f1Id = toObjectId(farmer1.getId());
            ObjectId f2Id = toObjectId(farmer2.getId());
            ObjectId rcId = toObjectId(rc.getId());

            alerteRepository.saveAll(List.of(
                    Alerte.builder()
                            .clientRequestId("seed-alr-001")
                            .type(TypeAlerte.MATURITE)
                            .description("Indice de maturité supérieur à 85% sur Domaine El Olives Nord.")
                            .position(v1.getLocalisation())
                            .urgente(true)
                            .statut(StatutAlerte.NOUVELLE)
                            .dateSignalement(now.minus(4, ChronoUnit.HOURS))
                            .agriculteurId(f1Id)
                            .verger(new RefVerger(v1.getId(), v1.getCode(), v1.getNom()))
                            .build(),
                    Alerte.builder()
                            .clientRequestId("seed-alr-002")
                            .type(TypeAlerte.PLUIE)
                            .description("Risque d'averses prévu demain matin sur la zone de Mahdia-Sfax.")
                            .position(v2.getLocalisation())
                            .urgente(true)
                            .statut(StatutAlerte.EN_TRAITEMENT)
                            .dateSignalement(now.minus(1, ChronoUnit.DAYS))
                            .datePriseEnCharge(now.minus(20, ChronoUnit.HOURS))
                            .agriculteurId(f1Id)
                            .verger(new RefVerger(v2.getId(), v2.getCode(), v2.getNom()))
                            .traiteParId(rcId)
                            .build(),
                    Alerte.builder()
                            .clientRequestId("seed-alr-003")
                            .type(TypeAlerte.RAVAGEURS)
                            .description("Présence localisée de mouche de l'olive sur bordure Est.")
                            .position(v3.getLocalisation())
                            .urgente(false)
                            .statut(StatutAlerte.TRAITEE)
                            .dateSignalement(now.minus(5, ChronoUnit.DAYS))
                            .datePriseEnCharge(now.minus(4, ChronoUnit.DAYS))
                            .dateTraitement(now.minus(3, ChronoUnit.DAYS))
                            .agriculteurId(f2Id)
                            .verger(new RefVerger(v3.getId(), v3.getCode(), v3.getNom()))
                            .traiteParId(rcId)
                            .build(),
                    Alerte.builder()
                            .clientRequestId("seed-alr-004")
                            .type(TypeAlerte.AUTRE)
                            .description("Piste agricole dégagée suite aux travaux de nivellement.")
                            .position(v1.getLocalisation())
                            .urgente(false)
                            .statut(StatutAlerte.CLOTUREE)
                            .dateSignalement(now.minus(9, ChronoUnit.DAYS))
                            .datePriseEnCharge(now.minus(8, ChronoUnit.DAYS))
                            .dateTraitement(now.minus(7, ChronoUnit.DAYS))
                            .dateCloture(now.minus(6, ChronoUnit.DAYS))
                            .agriculteurId(f1Id)
                            .verger(new RefVerger(v1.getId(), v1.getCode(), v1.getNom()))
                            .traiteParId(rcId)
                            .build()
            ));
        }
        return alerteRepository.findAll();
    }

    private void seedNotifications(
            User admin, User farmer1, User rc, User chef, User logistique, User rp,
            List<Verger> vergers, List<Tournee> tournees, List<Alerte> alertes, List<DemandeRecolte> demandes) {
        if (notificationRepository.count() > 0) {
            return;
        }
        Instant now = Instant.now();
        ObjectId demandeId = !demandes.isEmpty() ? demandes.get(0).getId() : new ObjectId();
        ObjectId tourneeId = tournees.size() > 1 ? tournees.get(1).getId() : (!tournees.isEmpty() ? tournees.get(0).getId() : new ObjectId());
        ObjectId alerteId = !alertes.isEmpty() ? alertes.get(0).getId() : new ObjectId();
        ObjectId vergerId = !vergers.isEmpty() ? vergers.get(0).getId() : new ObjectId();

        notificationRepository.saveAll(List.of(
                Notification.builder()
                        .destinataireId(toObjectId(admin.getId()))
                        .type(TypeNotification.INSCRIPTION)
                        .message("Nouvelle demande d'adhésion reçue de Youssef Gharbi.")
                        .dateEnvoi(now.minus(2, ChronoUnit.HOURS))
                        .lue(false)
                        .entiteType("DemandeInscription")
                        .entiteId(vergerId)
                        .build(),
                Notification.builder()
                        .destinataireId(toObjectId(farmer1.getId()))
                        .type(TypeNotification.DEMANDE)
                        .message("Votre demande urgente DR-2026-002 a été validée par le responsable collecte.")
                        .dateEnvoi(now.minus(5, ChronoUnit.HOURS))
                        .lue(false)
                        .entiteType("DemandeRecolte")
                        .entiteId(demandeId)
                        .build(),
                Notification.builder()
                        .destinataireId(toObjectId(rc.getId()))
                        .type(TypeNotification.ALERTE)
                        .message("Alerte maturité urgente signalée sur Domaine El Olives Nord.")
                        .dateEnvoi(now.minus(4, ChronoUnit.HOURS))
                        .lue(false)
                        .entiteType("Alerte")
                        .entiteId(alerteId)
                        .build(),
                Notification.builder()
                        .destinataireId(toObjectId(chef.getId()))
                        .type(TypeNotification.PLANIFICATION)
                        .message("Tournée TRN-2026-002 démarrée avec destination Pressoir El Baraka.")
                        .dateEnvoi(now.minus(3, ChronoUnit.HOURS))
                        .lue(false)
                        .entiteType("Tournee")
                        .entiteId(tourneeId)
                        .build(),
                Notification.builder()
                        .destinataireId(toObjectId(logistique.getId()))
                        .type(TypeNotification.AVANCEMENT)
                        .message("Benne BNE-01 affectée à la tournée TRN-2026-002 (taux de charge 30%).")
                        .dateEnvoi(now.minus(3, ChronoUnit.HOURS))
                        .lue(false)
                        .entiteType("Tournee")
                        .entiteId(tourneeId)
                        .build(),
                Notification.builder()
                        .destinataireId(toObjectId(rp.getId()))
                        .type(TypeNotification.RECEPTION)
                        .message("Réception confirmée pour la tournée TRN-2026-001 (5 400 kg EXTRA).")
                        .dateEnvoi(now.minus(1, ChronoUnit.DAYS))
                        .lue(true)
                        .entiteType("ReceptionPressoir")
                        .entiteId(tourneeId)
                        .build()
        ));
    }

    private void seedIndicateurs(List<Verger> vergers, List<Tournee> tournees) {
        if (indicateurRepository.count() > 0 || vergers.isEmpty()) {
            return;
        }
        Instant now = Instant.now();
        Instant debut = now.minus(30, ChronoUnit.DAYS);
        String t1Id = !tournees.isEmpty() ? tournees.get(0).getId().toHexString() : null;
        String t2Id = tournees.size() > 1 ? tournees.get(1).getId().toHexString() : t1Id;

        Verger v1 = vergers.get(0);
        Verger v2 = vergers.size() > 1 ? vergers.get(1) : v1;
        Verger v3 = vergers.size() > 2 ? vergers.get(2) : v1;

        indicateurRepository.saveAll(List.of(
                buildIndicateur("RENDEMENT_VERGER", 16350.0, 2, debut, now, v1.getId().toHexString(), null),
                buildIndicateur("RENDEMENT_VERGER", 10150.0, 2, debut, now, v2.getId().toHexString(), null),
                buildIndicateur("RENDEMENT_VERGER", 7100.0, 1, debut, now, v3.getId().toHexString(), null),
                buildIndicateur("DELAI_COLLECTE", 4.5, 2, debut, now, null, t1Id)
        ));
    }

    private void seedImportsData(String adminId) {
        ObjectId adminObjId = toObjectId(adminId);

        if (mongoTemplate.count(new Query(), ParametreImport.class) == 0) {
            Instant now = Instant.now();
            ParametreImport p1 = new ParametreImport();
            p1.setEntiteCible(CibleImport.VERGERS);
            p1.setPeriodicite("0 0 2 * * *");
            p1.setFichier("vergers_sfax_2026.csv");
            p1.setActif(true);
            p1.setDerniereExecution(now.minus(1, ChronoUnit.DAYS));
            p1.setConfigureParId(adminObjId);

            ParametreImport p2 = new ParametreImport();
            p2.setEntiteCible(CibleImport.RESSOURCES);
            p2.setPeriodicite("0 0 3 * * *");
            p2.setFichier("ressources_coop.csv");
            p2.setActif(true);
            p2.setDerniereExecution(now.minus(2, ChronoUnit.DAYS));
            p2.setConfigureParId(adminObjId);

            ParametreImport p3 = new ParametreImport();
            p3.setEntiteCible(CibleImport.MATURITE);
            p3.setPeriodicite("0 0 */6 * * *");
            p3.setFichier("maturite_capteurs.json");
            p3.setActif(false);
            p3.setDerniereExecution(now.minus(3, ChronoUnit.DAYS));
            p3.setConfigureParId(adminObjId);

            mongoTemplate.insertAll(List.of(p1, p2, p3));
        }

        List<ParametreImport> params = mongoTemplate.findAll(ParametreImport.class);
        if (mongoTemplate.count(new Query(), ImportExecution.class) == 0 && !params.isEmpty()) {
            Instant now = Instant.now();
            ObjectId p1Id = params.get(0).getId();
            ObjectId p2Id = params.size() > 1 ? params.get(1).getId() : p1Id;
            ObjectId p3Id = params.size() > 2 ? params.get(2).getId() : p1Id;

            ImportExecution e1 = new ImportExecution();
            e1.setParametreId(p1Id);
            e1.setDateExecution(now.minus(1, ChronoUnit.DAYS));
            e1.setFichier("vergers_sfax_2026.csv");
            e1.setNbLignesLues(24);
            e1.setNbRejets(1);
            e1.setStatut("PARTIEL");

            ImportExecution e2 = new ImportExecution();
            e2.setParametreId(p2Id);
            e2.setDateExecution(now.minus(2, ChronoUnit.DAYS));
            e2.setFichier("ressources_coop.csv");
            e2.setNbLignesLues(12);
            e2.setNbRejets(0);
            e2.setStatut("SUCCES");

            ImportExecution e3 = new ImportExecution();
            e3.setParametreId(p3Id);
            e3.setDateExecution(now.minus(3, ChronoUnit.DAYS));
            e3.setFichier("maturite_capteurs.json");
            e3.setNbLignesLues(15);
            e3.setNbRejets(2);
            e3.setStatut("ECHEC");

            mongoTemplate.insertAll(List.of(e1, e2, e3));
        }

        List<ImportExecution> execs = mongoTemplate.findAll(ImportExecution.class);
        if (mongoTemplate.count(new Query(), RejetImport.class) == 0 && !execs.isEmpty()) {
            ObjectId e1Id = execs.get(0).getId();
            ObjectId e3Id = execs.size() > 2 ? execs.get(2).getId() : e1Id;

            RejetImport r1 = new RejetImport();
            r1.setImportId(e1Id);
            r1.setLigne(14);
            r1.setMotif("Code verger dupliqué (VRG-SFX-01)");
            r1.setContenuBrut("{\"code\":\"VRG-SFX-01\",\"superficie\":14.5}");

            RejetImport r2 = new RejetImport();
            r2.setImportId(e3Id);
            r2.setLigne(5);
            r2.setMotif("Niveau de maturité hors intervalle [0..100]");
            r2.setContenuBrut("{\"vergerCode\":\"VRG-SFX-02\",\"niveau\":125}");

            RejetImport r3 = new RejetImport();
            r3.setImportId(e3Id);
            r3.setLigne(11);
            r3.setMotif("Verger introuvable pour le code VRG-INCONNU");
            r3.setContenuBrut("{\"vergerCode\":\"VRG-INCONNU\",\"niveau\":62}");

            mongoTemplate.insertAll(List.of(r1, r2, r3));
        }
    }

    private List<Affectation> buildAffectations(
            List<Ressource> ressources, Instant debut, Instant fin, ObjectId affecteParId, int startIdx, int endIdx) {
        List<Affectation> list = new ArrayList<>();
        if (ressources.isEmpty()) {
            return list;
        }
        for (int i = startIdx; i < Math.min(endIdx, ressources.size()); i++) {
            Ressource r = ressources.get(i);
            list.add(Affectation.builder()
                    .id(new ObjectId())
                    .ressource(new RefRessource(r.getId(), r.getCode(), r.getLibelle(), r.getType()))
                    .dateDebut(debut)
                    .dateFin(fin)
                    .quantite(r.getType() == TypeRessource.MATERIEL ? 5 : 1)
                    .affecteParId(affecteParId)
                    .build());
        }
        return list;
    }

    private static RefVariete toRefVariete(List<Variete> varietes, int index) {
        if (varietes.isEmpty()) {
            return null;
        }
        Variete v = varietes.get(Math.min(index, varietes.size() - 1));
        return new RefVariete(v.getId(), v.getCode(), v.getNom(), v.getTypeOlive());
    }

    private static ObjectId toObjectId(String id) {
        return id != null && ObjectId.isValid(id) ? new ObjectId(id) : new ObjectId();
    }

    private ReleveMaturite buildReleveMaturite(ObjectId vergerId, Instant dateReleve, double niveau, String source) {
        ReleveMaturite rm = new ReleveMaturite();
        rm.setVergerId(vergerId);
        rm.setDateReleve(dateReleve);
        rm.setNiveau(niveau);
        rm.setSource(source);
        return rm;
    }

    private Collecte buildCollecte(
            Verger v, Instant datePrevue, Instant dateReelle,
            boolean urgente, double estimee, double recoltee, StatutCollecte statut,
            ObjectId demandeId, ObjectId tourneeId) {
        Collecte c = new Collecte();
        c.setDatePrevue(datePrevue);
        c.setDateReelle(dateReelle);
        c.setUrgente(urgente);
        c.setQuantiteEstimee(estimee);
        c.setQuantiteRecoltee(recoltee);
        c.setStatut(statut);
        c.setAgriculteurId(v.getAgriculteurId());
        c.setVerger(new RefVerger(v.getId(), v.getCode(), v.getNom()));
        c.setDemandeId(demandeId != null ? demandeId : new ObjectId());
        c.setTourneeId(tourneeId);
        return c;
    }

    private ReceptionPressoir buildReception(
            Instant dateReception, double poidsNet, double chargee,
            QualiteOlive qualite, double tauxRemplissage, String tourneeId,
            RefBenne benne, RefPressoir pressoir, String enregistreParId) {
        ReceptionPressoir r = new ReceptionPressoir();
        r.setDateReception(dateReception);
        r.setPoidsNet(poidsNet);
        r.setQuantiteChargee(chargee);
        r.setQualite(qualite);
        r.setTauxRemplissage(tauxRemplissage);
        r.setConfirmee(true);
        r.setTourneeId(tourneeId);
        r.setBenne(benne);
        r.setPressoir(pressoir);
        r.setEnregistreParId(enregistreParId);
        return r;
    }

    private Indicateur buildIndicateur(
            String type, double somme, int nb, Instant debut, Instant fin, String vergerId, String tourneeId) {
        Indicateur ind = new Indicateur();
        ind.setType(type);
        ind.setSomme(somme);
        ind.setNb(nb);
        ind.setPeriodeDebut(debut);
        ind.setPeriodeFin(fin);
        ind.setDateCalcul(fin);
        ind.setVergerId(vergerId);
        ind.setTourneeId(tourneeId);
        return ind;
    }
}
