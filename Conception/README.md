# Conception — Place de marché multi-vendeurs

Ce dossier contient la modélisation UML du projet, réalisée avec **PowerDesigner 16.7**.

| Fichier | Contenu |
|---|---|
| `diagramme-classes.moo` | Diagramme de classes : entités, énumérations, associations et interfaces du domaine |
| `cas-utilisation.moo` | Un seul modèle avec **deux diagrammes** de cas d'utilisation : *Visiteur et Client*, puis *Vendeur, Administrateur et Transporteur* |

> Pour ouvrir un `.moo` : PowerDesigner → **Fichier → Ouvrir**.
> Les images PNG des diagrammes permettent de les consulter sans PowerDesigner.

---

## Corrections apportées (10 décembre 2026)

### Diagramme de classes
1. **Énumérations déclarées correctement.** Les 8 types de statut (`StatutBoutique`, `StatutCommande`, `StatutSousCommande`, `StatutPaiement`, `EtatOffre`, `TypeMouvement`, `TypeEvenement`, `TriRecherche`) portent désormais le stéréotype `<<enumeration>>`. Le code de chaque valeur est en majuscules (`EN_ATTENTE`…), comme en Java.
2. **Association Catégorie ↔ Administrateur supprimée.** L'administrateur *gère* les catégories (c'est une action, montrée dans les cas d'utilisation), mais il ne les *possède* pas.
3. **Association Vendeur ↔ Produit supprimée.** Le catalogue de produits est commun à toute la plateforme. Un vendeur est relié à un produit à travers sa boutique et ses offres : `Vendeur → Boutique → Offre → Produit`.
4. **Opérations déplacées hors des entités.** `creerCategorie()`, `supprimerCategorie()`… et `sInscrire()`, `seConnecter()` ont été retirées. Un objet ne peut pas se créer ni s'enregistrer lui-même : ces traitements iront dans les couches `service` et `dao` du code.

### Cas d'utilisation
5. **Les deux diagrammes sont réunis dans un seul modèle.** Les acteurs et le cas `s'authentifier` sont maintenant partagés.
6. **Fautes corrigées :** `s'inscrire`, `Passerelle_paiement`, `Administrateur`, `s'authentifier`, `Mettre_à_jour_suivi`.
7. **Panier simplifié.** `ajouter / modifier / retirer offre` étaient en `<<extend>>`. Or un `<<extend>>` désigne un comportement *facultatif*, alors que ces actions sont le contenu même de « Gérer panier ». Elles sont donc intégrées à ce cas.
8. **« Définir prix » est rattaché à « Gérer offre ».** Le prix est un attribut de la classe `Offre`, pas de `Produit`.
9. **Authentification traitée de la même façon partout.** `s'authentifier` est relié aux acteurs. C'est une **précondition** des autres cas, pas une étape incluse dans chacun d'eux. On évite ainsi une flèche `<<include>>` vers chaque cas.

### Reste à faire
- Ajouter les codes **EF** du cahier des charges aux cas du diagramme *Vendeur, Administrateur et Transporteur*.
- Exporter les diagrammes en PNG.
