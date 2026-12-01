package fr.tilleuls.mediatheque.reservation;

import fr.tilleuls.mediatheque.emprunt.EmpruntRepositoryEnMemoire;
import fr.tilleuls.mediatheque.model.Adherent;
import fr.tilleuls.mediatheque.model.Categorie;
import fr.tilleuls.mediatheque.model.Document;
import fr.tilleuls.mediatheque.model.Emprunt;
import fr.tilleuls.mediatheque.model.Reservation;
import fr.tilleuls.mediatheque.model.StatutReservation;
import fr.tilleuls.mediatheque.model.TypeDocument;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServiceReservationTest {

    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");

    private final ReservationRepositoryEnMemoire reservations = new ReservationRepositoryEnMemoire();
    private final EmpruntRepositoryEnMemoire emprunts = new EmpruntRepositoryEnMemoire();

    @Test
    void R1_accepter_la_reservation_d_un_document_emprunte() {
        Adherent adherent = adulte("A-0001", "Alice");
        Document document = livre("L-0001");
        marquerEmprunte(document, adulte("A-9999", "Propriétaire"));

        Reservation reservation = serviceAu(LocalDate.of(2026, 11, 10))
                .reserver(adherent, document);

        assertEquals(adherent, reservation.adherent());
        assertEquals(document, reservation.document());
        assertEquals(StatutReservation.EN_ATTENTE, reservation.statut());
    }

    @Test
    void R1_refuser_la_reservation_d_un_document_disponible() {
        Adherent adherent = adulte("A-0001", "Alice");
        Document document = livre("L-0001");

        ReservationRefuseeException refus = assertThrows(
                ReservationRefuseeException.class,
                () -> serviceAu(LocalDate.of(2026, 11, 10)).reserver(adherent, document));

        assertTrue(refus.getMessage().toLowerCase().contains("emprunt"));
    }

    @Test
    void R2_refuser_deux_reservations_en_attente_du_meme_document() {
        Adherent adherent = adulte("A-0001", "Alice");
        Document document = livre("L-0001");
        marquerEmprunte(document, adulte("A-9999", "Propriétaire"));
        ServiceReservation service = serviceAu(LocalDate.of(2026, 11, 10));
        service.reserver(adherent, document);

        assertThrows(ReservationRefuseeException.class,
                () -> service.reserver(adherent, document));
    }

    @Test
    void R3_un_adulte_peut_avoir_trois_reservations_en_attente() {
        Adherent adulte = adulte("A-0001", "Alice");
        marquerTroisDocumentsEmpruntes();

        ServiceReservation service = serviceAu(LocalDate.of(2026, 11, 10));
        service.reserver(adulte, livre("L-0001"));
        service.reserver(adulte, livre("L-0002"));
        service.reserver(adulte, livre("L-0003"));

        assertEquals(3, reservations.deLAdherent(adulte.numero()).stream()
                .filter(reservation -> reservation.statut() == StatutReservation.EN_ATTENTE)
                .count());
    }

    @Test
    void R2_R3_une_reservation_disponible_ne_compte_plus_comme_en_cours() {
        Adherent adulte = adulte("A-0001", "Alice");
        Document disponible = livre("L-0001");
        marquerEmprunte(disponible, adulte("A-9999", "Propriétaire"));
        ServiceReservation service = serviceAu(LocalDate.of(2026, 11, 10));
        service.reserver(adulte, disponible);
        Reservation miseADisposition = service.documentRendu(disponible).orElseThrow();

        Reservation reserveeDeNouveau = service.reserver(adulte, disponible);
        assertEquals(StatutReservation.EN_ATTENTE, reserveeDeNouveau.statut());

        Document second = livre("L-0002");
        Document troisieme = livre("L-0003");
        marquerEmprunte(second, adulte("A-9999", "Propriétaire"));
        marquerEmprunte(troisieme, adulte("A-9999", "Propriétaire"));
        service.reserver(adulte, second);
        service.reserver(adulte, troisieme);

        assertEquals(StatutReservation.DISPONIBLE, miseADisposition.statut());
        assertEquals(3, reservations.deLAdherent(adulte.numero()).stream()
                .filter(reservation -> reservation.statut() == StatutReservation.EN_ATTENTE)
                .count());
    }

    @Test
    void R3_refuser_la_quatrieme_reservation_en_attente_d_un_adulte() {
        Adherent adulte = adulte("A-0001", "Alice");
        marquerTroisDocumentsEmpruntes();
        Document quatrième = livre("L-0004");
        marquerEmprunte(quatrième, adulte("A-9999", "Propriétaire"));

        ServiceReservation service = serviceAu(LocalDate.of(2026, 11, 10));
        service.reserver(adulte, livre("L-0001"));
        service.reserver(adulte, livre("L-0002"));
        service.reserver(adulte, livre("L-0003"));

        assertThrows(ReservationRefuseeException.class,
                () -> service.reserver(adulte, quatrième));
    }

    @Test
    void R3_un_enfant_peut_avoir_une_reservation_en_attente() {
        Adherent enfant = new Adherent("E-0001", "Léo", Categorie.ENFANT);
        Document document = livre("L-0001");
        marquerEmprunte(document, adulte("A-9999", "Propriétaire"));

        Reservation reservation = serviceAu(LocalDate.of(2026, 11, 10))
                .reserver(enfant, document);

        assertEquals(StatutReservation.EN_ATTENTE, reservation.statut());
    }

    @Test
    void R3_refuser_la_deuxieme_reservation_en_attente_d_un_enfant() {
        Adherent enfant = new Adherent("E-0001", "Léo", Categorie.ENFANT);
        Document premier = livre("L-0001");
        Document second = livre("L-0002");
        marquerEmprunte(premier, adulte("A-9999", "Propriétaire"));
        marquerEmprunte(second, adulte("A-9999", "Propriétaire"));

        ServiceReservation service = serviceAu(LocalDate.of(2026, 11, 10));
        service.reserver(enfant, premier);

        assertThrows(ReservationRefuseeException.class,
                () -> service.reserver(enfant, second));
    }

    @Test
    void R4_R5_les_reservations_sont_servies_par_ordre_d_arrivee() {
        Document document = livre("L-0001");
        Adherent premier = adulte("A-0001", "M. Petit");
        Adherent second = adulte("A-0002", "Mme Leroy");
        marquerEmprunte(document, adulte("A-9999", "Mme Dupont"));

        serviceAu(LocalDate.of(2026, 11, 10)).reserver(premier, document);
        serviceAu(LocalDate.of(2026, 11, 12)).reserver(second, document);

        Optional<Reservation> miseADisposition = serviceAu(LocalDate.of(2026, 11, 19))
                .documentRendu(document);

        assertTrue(miseADisposition.isPresent());
        assertEquals(premier, miseADisposition.orElseThrow().adherent());
        assertEquals(StatutReservation.DISPONIBLE, miseADisposition.orElseThrow().statut());
        Reservation suivante = reservations.duDocument(document.code()).get(1);
        assertEquals(second, suivante.adherent());
        assertEquals(StatutReservation.EN_ATTENTE, suivante.statut());
    }

    @Test
    void R6_la_date_limite_est_le_retour_plus_trois_jours() {
        Document document = livre("L-0001");
        Adherent adherent = adulte("A-0001", "Alice");
        marquerEmprunte(document, adulte("A-9999", "Propriétaire"));
        serviceAu(LocalDate.of(2026, 11, 10)).reserver(adherent, document);

        Reservation miseADisposition = serviceAu(LocalDate.of(2026, 11, 18))
                .documentRendu(document).orElseThrow();

        assertEquals(LocalDate.of(2026, 11, 21), miseADisposition.dateLimiteRetrait());
    }

    @Test
    void R6_une_date_limite_un_dimanche_est_reportee_au_mardi() {
        Document document = livre("L-0001");
        Adherent adherent = adulte("A-0001", "Alice");
        marquerEmprunte(document, adulte("A-9999", "Propriétaire"));
        serviceAu(LocalDate.of(2026, 11, 10)).reserver(adherent, document);

        Reservation miseADisposition = serviceAu(LocalDate.of(2026, 11, 19))
                .documentRendu(document).orElseThrow();

        assertEquals(LocalDate.of(2026, 11, 24), miseADisposition.dateLimiteRetrait());
    }

    @Test
    void R6_une_date_limite_un_lundi_est_reportee_au_mardi() {
        Document document = livre("L-0001");
        Adherent adherent = adulte("A-0001", "Alice");
        marquerEmprunte(document, adulte("A-9999", "Propriétaire"));
        serviceAu(LocalDate.of(2026, 11, 10)).reserver(adherent, document);

        Reservation miseADisposition = serviceAu(LocalDate.of(2026, 11, 20))
                .documentRendu(document).orElseThrow();

        assertEquals(LocalDate.of(2026, 11, 24), miseADisposition.dateLimiteRetrait());
    }

    @Test
    void R7_rendre_un_document_sans_reservation_ne_fait_rien() {
        Document document = livre("L-0001");

        Optional<Reservation> resultat = serviceAu(LocalDate.of(2026, 11, 19))
                .documentRendu(document);

        assertFalse(resultat.isPresent());
        assertTrue(reservations.toutes().isEmpty());
    }

    @Test
    void R5_ne_promouvoir_aucune_reservation_apres_qu_elle_est_disponible() {
        Document document = livre("L-0001");
        Adherent adherent = adulte("A-0001", "Alice");
        marquerEmprunte(document, adulte("A-9999", "Propriétaire"));
        ServiceReservation service = serviceAu(LocalDate.of(2026, 11, 10));
        service.reserver(adherent, document);
        Reservation disponible = service.documentRendu(document).orElseThrow();
        LocalDate limiteInitiale = disponible.dateLimiteRetrait();

        Optional<Reservation> resultat = serviceAu(LocalDate.of(2026, 11, 20))
                .documentRendu(document);

        assertFalse(resultat.isPresent());
        assertEquals(limiteInitiale, disponible.dateLimiteRetrait());
        assertEquals(StatutReservation.DISPONIBLE, disponible.statut());
    }

    @Test
    void R8_la_reservation_reste_valide_a_sa_date_limite_incluse() {
        Document document = livre("L-0001");
        Adherent adherent = adulte("A-0001", "Alice");
        marquerEmprunte(document, adulte("A-9999", "Propriétaire"));
        serviceAu(LocalDate.of(2026, 11, 10)).reserver(adherent, document);
        Reservation reservation = serviceAu(LocalDate.of(2026, 11, 18))
                .documentRendu(document).orElseThrow();

        ServiceReservation auDernierJour = serviceAu(LocalDate.of(2026, 11, 21));

        assertTrue(auDernierJour.expirerReservations().isEmpty());
        assertEquals(StatutReservation.DISPONIBLE, reservation.statut());
    }

    @Test
    void R8_R9_une_reservation_expire_le_lendemain_et_la_suivante_devient_disponible() {
        Document document = livre("L-0001");
        Adherent premier = adulte("A-0001", "M. Petit");
        Adherent suivant = adulte("A-0002", "Mme Leroy");
        marquerEmprunte(document, adulte("A-9999", "Mme Dupont"));
        serviceAu(LocalDate.of(2026, 11, 10)).reserver(premier, document);
        serviceAu(LocalDate.of(2026, 11, 12)).reserver(suivant, document);
        Reservation premiere = serviceAu(LocalDate.of(2026, 11, 19))
                .documentRendu(document).orElseThrow();
        assertEquals(LocalDate.of(2026, 11, 24), premiere.dateLimiteRetrait());

        ServiceReservation lendemain = serviceAu(LocalDate.of(2026, 11, 25));
        var expirees = lendemain.expirerReservations();

        assertEquals(1, expirees.size());
        assertEquals(premier, expirees.getFirst().adherent());
        assertEquals(StatutReservation.EXPIREE, premiere.statut());
        Reservation prochaine = reservations.duDocument(document.code()).get(1);
        assertEquals(suivant, prochaine.adherent());
        assertEquals(StatutReservation.DISPONIBLE, prochaine.statut());
        assertEquals(LocalDate.of(2026, 11, 28), prochaine.dateLimiteRetrait());
    }

    @Test
    void R9_repromouvoir_une_reservation_calcule_sa_limite_depuis_l_expiration() {
        Document document = livre("L-0001");
        Adherent premier = adulte("A-0001", "M. Petit");
        Adherent suivant = adulte("A-0002", "Mme Leroy");
        marquerEmprunte(document, adulte("A-9999", "Mme Dupont"));
        serviceAu(LocalDate.of(2026, 11, 10)).reserver(premier, document);
        serviceAu(LocalDate.of(2026, 11, 12)).reserver(suivant, document);
        serviceAu(LocalDate.of(2026, 11, 18)).documentRendu(document);

        serviceAu(LocalDate.of(2026, 11, 22)).expirerReservations();
        Reservation prochaine = reservations.duDocument(document.code()).get(1);

        assertEquals(StatutReservation.DISPONIBLE, prochaine.statut());
        assertEquals(LocalDate.of(2026, 11, 25), prochaine.dateLimiteRetrait());
    }

    @Test
    void R9_une_reservation_a_repousser_tombe_un_dimanche_et_est_au_mardi() {
        Document document = livre("L-0001");
        Adherent premier = adulte("A-0001", "M. Petit");
        Adherent suivant = adulte("A-0002", "Mme Leroy");
        marquerEmprunte(document, adulte("A-9999", "Mme Dupont"));
        serviceAu(LocalDate.of(2026, 11, 10)).reserver(premier, document);
        serviceAu(LocalDate.of(2026, 11, 12)).reserver(suivant, document);
        serviceAu(LocalDate.of(2026, 11, 22)).documentRendu(document);

        serviceAu(LocalDate.of(2026, 11, 26)).expirerReservations();
        Reservation prochaine = reservations.duDocument(document.code()).get(1);

        assertEquals(LocalDate.of(2026, 12, 1), prochaine.dateLimiteRetrait());
    }

    @Test
    void R9_n_promouvoir_aucune_reservation_quand_plus_personne_n_attend() {
        Document document = livre("L-0001");
        Adherent adherent = adulte("A-0001", "Alice");
        marquerEmprunte(document, adulte("A-9999", "Propriétaire"));
        serviceAu(LocalDate.of(2026, 11, 10)).reserver(adherent, document);
        serviceAu(LocalDate.of(2026, 11, 18)).documentRendu(document);

        var expirees = serviceAu(LocalDate.of(2026, 11, 22)).expirerReservations();

        assertEquals(1, expirees.size());
        assertEquals(StatutReservation.EXPIREE, expirees.getFirst().statut());
        assertEquals(1, reservations.duDocument(document.code()).size());
    }

    @Test
    void exemple_complet_les_miserables() {
        Document lesMiserables = new Document("L-MISERABLES", "Les Misérables", TypeDocument.LIVRE);
        Adherent dupont = adulte("A-0001", "Mme Dupont");
        Adherent petit = adulte("A-0002", "M. Petit");
        Adherent leroy = adulte("A-0003", "Mme Leroy");
        marquerEmprunte(lesMiserables, dupont);

        serviceAu(LocalDate.of(2026, 11, 10)).reserver(petit, lesMiserables);
        serviceAu(LocalDate.of(2026, 11, 12)).reserver(leroy, lesMiserables);
        Reservation miseADisposition = serviceAu(LocalDate.of(2026, 11, 19))
                .documentRendu(lesMiserables).orElseThrow();

        assertEquals(petit, miseADisposition.adherent());
        assertEquals(LocalDate.of(2026, 11, 24), miseADisposition.dateLimiteRetrait());

        var expirees = serviceAu(LocalDate.of(2026, 11, 25)).expirerReservations();
        assertEquals(1, expirees.size());
        assertEquals(petit, expirees.getFirst().adherent());

        Reservation leroyReservation = reservations.duDocument(lesMiserables.code()).get(1);
        assertEquals(leroy, leroyReservation.adherent());
        assertEquals(StatutReservation.DISPONIBLE, leroyReservation.statut());
        assertEquals(LocalDate.of(2026, 11, 28), leroyReservation.dateLimiteRetrait());
    }

    @Test
    void le_depot_filtre_les_reservations_par_numero_d_adherent() {
        Adherent alice = adulte("A-0001", "Alice");
        Adherent paul = adulte("A-0002", "Paul");
        Document premier = livre("L-0001");
        Document second = livre("L-0002");
        reservations.enregistrer(new Reservation(alice, premier, LocalDate.of(2026, 11, 10)));
        reservations.enregistrer(new Reservation(paul, second, LocalDate.of(2026, 11, 10)));

        assertEquals(1, reservations.deLAdherent(alice.numero()).size());
        assertEquals(alice, reservations.deLAdherent(alice.numero()).getFirst().adherent());
        assertEquals(1, reservations.deLAdherent(paul.numero()).size());
        assertEquals(paul, reservations.deLAdherent(paul.numero()).getFirst().adherent());
    }

    private void marquerTroisDocumentsEmpruntes() {
        marquerEmprunte(livre("L-0001"), adulte("A-9999", "Propriétaire"));
        marquerEmprunte(livre("L-0002"), adulte("A-9999", "Propriétaire"));
        marquerEmprunte(livre("L-0003"), adulte("A-9999", "Propriétaire"));
    }

    private void marquerEmprunte(Document document, Adherent emprunteur) {
        emprunts.enregistrer(new Emprunt(
                emprunteur,
                document,
                LocalDate.of(2026, 10, 1),
                LocalDate.of(2026, 10, 22)));
    }

    private ServiceReservation serviceAu(LocalDate jour) {
        Clock horloge = Clock.fixed(jour.atStartOfDay(PARIS).toInstant(), PARIS);
        return new ServiceReservation(reservations, emprunts, horloge);
    }

    private static Document livre(String code) {
        return new Document(code, "Livre " + code, TypeDocument.LIVRE);
    }

    private static Adherent adulte(String numero, String nom) {
        return new Adherent(numero, nom, Categorie.ADULTE);
    }
}
