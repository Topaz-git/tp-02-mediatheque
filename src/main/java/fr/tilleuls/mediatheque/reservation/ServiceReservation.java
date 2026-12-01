package fr.tilleuls.mediatheque.reservation;

import fr.tilleuls.mediatheque.emprunt.EmpruntRepository;
import fr.tilleuls.mediatheque.emprunt.ServiceEmprunt;
import fr.tilleuls.mediatheque.model.Adherent;
import fr.tilleuls.mediatheque.model.Categorie;
import fr.tilleuls.mediatheque.model.Document;
import fr.tilleuls.mediatheque.model.Reservation;
import fr.tilleuls.mediatheque.model.StatutReservation;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Réservations de documents. Règles métier : docs/SPEC_RESERVATION.md
 */
public class ServiceReservation {

    private final ReservationRepository reservations;
    private final EmpruntRepository emprunts;
    private final Clock horloge;

    public ServiceReservation(ReservationRepository reservations, EmpruntRepository emprunts, Clock horloge) {
        this.reservations = reservations;
        this.emprunts = emprunts;
        this.horloge = horloge;
    }

    /**
     * US 1 : un adhérent réserve un document.
     *
     * @throws ReservationRefuseeException si la réservation n'est pas possible
     */
    public Reservation reserver(Adherent adherent, Document document) {
        if (!emprunts.estEmprunte(document.code())) {
            throw new ReservationRefuseeException(
                    "Le document " + document.code() + " n'est pas actuellement emprunté");
        }

        boolean dejaReserve = reservations.duDocument(document.code()).stream()
                .filter(reservation -> reservation.statut() == StatutReservation.EN_ATTENTE)
                .anyMatch(reservation -> reservation.adherent().numero().equals(adherent.numero()));
        if (dejaReserve) {
            throw new ReservationRefuseeException(
                    "L'adhérent " + adherent.numero() + " a déjà une réservation en cours sur le document "
                            + document.code());
        }

        long nombreReservations = reservations.deLAdherent(adherent.numero()).stream()
                .filter(reservation -> reservation.statut() == StatutReservation.EN_ATTENTE)
                .count();
        int quota = adherent.categorie() == Categorie.ENFANT ? 1 : 3;
        if (nombreReservations >= quota) {
            throw new ReservationRefuseeException(
                    "Quota atteint pour l'adhérent " + adherent.numero()
                            + " (" + quota + " réservations en cours maximum)");
        }

        Reservation reservation = new Reservation(
                adherent,
                document,
                LocalDate.now(horloge));
        reservations.enregistrer(reservation);
        return reservation;
    }

    /**
     * US 2 : le document vient d'être rendu à l'accueil.
     *
     * @return la réservation mise à disposition, ou vide si personne n'attendait ce document
     */
    public Optional<Reservation> documentRendu(Document document) {
        Optional<Reservation> plusAncienne = reservations.duDocument(document.code()).stream()
                .filter(reservation -> reservation.statut() == StatutReservation.EN_ATTENTE)
                .findFirst();
        if (plusAncienne.isEmpty()) {
            return Optional.empty();
        }

        LocalDate dateLimite = ServiceEmprunt.premierJourDOuverture(
                LocalDate.now(horloge).plusDays(3));
        plusAncienne.orElseThrow().mettreADisposition(dateLimite);
        return plusAncienne;
    }

    /**
     * US 3 : traitement lancé chaque matin par l'accueil.
     *
     * @return les réservations qui viennent d'expirer
     */
    public List<Reservation> expirerReservations() {
        LocalDate aujourdhui = LocalDate.now(horloge);
        List<Reservation> expirees = new ArrayList<>();

        for (Reservation reservation : reservations.toutes()) {
            if (reservation.statut() != StatutReservation.DISPONIBLE
                    || reservation.dateLimiteRetrait() == null
                    || !aujourdhui.isAfter(reservation.dateLimiteRetrait())) {
                continue;
            }

            reservation.expirer();
            expirees.add(reservation);

            reservations.duDocument(reservation.document().code()).stream()
                    .filter(suivante -> suivante.statut() == StatutReservation.EN_ATTENTE)
                    .findFirst()
                    .ifPresent(suivante -> suivante.mettreADisposition(
                            ServiceEmprunt.premierJourDOuverture(aujourdhui.plusDays(3))));
        }

        return List.copyOf(expirees);
    }
}
