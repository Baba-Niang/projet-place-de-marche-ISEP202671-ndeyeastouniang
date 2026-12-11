package sn.isep.marche.service;
import sn.isep.marche.modele.EvenementSuivi;
import sn.isep.marche.modele.Expedition;
import sn.isep.marche.modele.TypeEvenement;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
public class TransporteurSimule implements ServiceTransporteur {
    private final Map<String, List<EvenementSuivi>> historiquesSuivi = new ConcurrentHashMap<>();
    private boolean simulerEchecLivraison = false;

    public TransporteurSimule() {
    }

    public TransporteurSimule(boolean simulerEchecLivraison) {
        this.simulerEchecLivraison = simulerEchecLivraison;
    }

    // Active ou désactive la simulation d'un échec de livraison (utile pour les tests JUnit).
    
    public void setSimulerEchecLivraison(boolean simulerEchecLivraison) {
        this.simulerEchecLivraison = simulerEchecLivraison;
    }

    /**
     * EF-26 : Génère la séquence d'événements horodatés pour une expédition
     * (PREPAREE, EXPEDIEE, EN_TRANSIT, puis LIVREE ou ECHEC).
     */
    @Override
    public List<EvenementSuivi> genererEvenements(Expedition expedition) {
        if (expedition == null || expedition.getNumeroSuivi() == null || expedition.getNumeroSuivi().isBlank()) {
            throw new IllegalArgumentException("L'expédition ou son numéro de suivi est invalide.");
        }

        LocalDateTime maintenant = LocalDateTime.now();
        List<EvenementSuivi> evenements = new ArrayList<>();

        EvenementSuivi evPreparee = new EvenementSuivi(
                null, expedition.getId(), TypeEvenement.PREPAREE,
                maintenant, "Entrepôt Vendeur", "Colis préparé et étiqueté par le vendeur."
        );
        evPreparee.setExpedition(expedition);
        evenements.add(evPreparee);

        EvenementSuivi evExpediee = new EvenementSuivi(
                null, expedition.getId(), TypeEvenement.EXPEDIEE,
                maintenant.plusHours(2), "Agence " + expedition.getTransporteur(),
                "Colis pris en charge par le transporteur."
        );
        evExpediee.setExpedition(expedition);
        evenements.add(evExpediee);

        EvenementSuivi evTransit = new EvenementSuivi(
                null, expedition.getId(), TypeEvenement.EN_TRANSIT,
                maintenant.plusHours(12), "Plateforme logistique Dakar",
                "Colis en cours d'acheminement vers la zone de livraison."
        );
        evTransit.setExpedition(expedition);
        evenements.add(evTransit);

        if (simulerEchecLivraison) {
            EvenementSuivi evEchec = new EvenementSuivi(
                    null, expedition.getId(), TypeEvenement.ECHEC,
                    maintenant.plusDays(1), "Adresse de livraison",
                    "Échec de livraison : destinataire absent lors du passage."
            );
            evEchec.setExpedition(expedition);
            evenements.add(evEchec);
        } else {
            EvenementSuivi evLivree = new EvenementSuivi(
                    null, expedition.getId(), TypeEvenement.LIVREE,
                    maintenant.plusDays(1), "Adresse de livraison",
                    "Colis livré et remis au destinataire."
            );
            evLivree.setExpedition(expedition);
            evenements.add(evLivree);
        }

        historiquesSuivi.put(expedition.getNumeroSuivi(), evenements);
        return Collections.unmodifiableList(evenements);
    }

    
    // Retourne l'historique des événements associés à un numéro de suivi(EF-27)

    @Override
    public List<EvenementSuivi> consulterSuivi(String numeroSuivi) {
        if (numeroSuivi == null || numeroSuivi.isBlank()) {
            return Collections.emptyList();
        }
        List<EvenementSuivi> historique = historiquesSuivi.get(numeroSuivi);
        if (historique == null) {
            return Collections.emptyList();
        }
        return Collections.unmodifiableList(historique);
    }
    
}
