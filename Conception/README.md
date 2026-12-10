# Conception

Ce dossier contient les diagrammes UML du projet, faits avec PowerDesigner.

## Les fichiers

- `diagramme-classes.moo` : le diagramme de classes.
- `cas-utilisation.moo` : les cas d'utilisation, en deux diagrammes :
  - Visiteur et Client
  - Vendeur, Administrateur et Transporteur

## Ce qu'on a corrigé

### Dans le diagramme de classes

- Les statuts (`StatutCommande`, `EtatOffre`...) sont maintenant de vraies énumérations, avec leurs valeurs en majuscules.
- On a enlevé le lien entre Catégorie et Administrateur : l'admin gère les catégories, mais il ne les possède pas.
- On a enlevé le lien entre Vendeur et Produit : un vendeur passe par sa boutique et ses offres pour vendre un produit.
- On a enlevé les méthodes comme `seConnecter()` ou `creerCategorie()` : ce travail sera fait dans le code (couches service et dao), pas dans les objets.
- Les méthodes ont maintenant leurs paramètres. Exemple : `reserverStock(quantite : int)`.
- Ajout de `numero` dans Commande : c'est le numéro écrit sur la facture.
- Ajout de `sel` dans Utilisateur : il sert à sécuriser le mot de passe.
- Ajout de `ANNULEE` dans `StatutSousCommande` : pour quand le client annule sa commande.

### Dans les cas d'utilisation

- Les deux diagrammes sont dans un seul fichier.
- Les fautes de frappe sont corrigées (`s'inscrire`, `s'authentifier`, `Administrateur`...).
- Ajouter, modifier et retirer une offre font partie de « Gérer panier ».
- « Définir prix » est rattaché à « Gérer offre », car le prix est dans l'offre.
- « S'authentifier » est relié directement aux acteurs : il faut être connecté avant de faire le reste.

## Reste à faire

- Exporter les diagrammes en images PNG pour le rapport.
