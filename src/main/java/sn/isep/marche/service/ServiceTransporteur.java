package sn.isep.marche.service;
import sn.isep.marche.modele.EvenementSuivi;
import sn.isep.marche.modele.Expedition;

import java.util.List;

public interface ServiceTransporteur {


    // Génère les événements de suivi horodatés pour une expédition donnée(EF-26)

    List<EvenementSuivi> genererEvenements(Expedition expedition);

    
    // Consulte l'historique complet des événements de suivi d'un colis via son numéro de suivi(EF-27)
    
    List<EvenementSuivi> consulterSuivi(String numeroSuivi);
    
}
