# Utily Shield 0.1.1 Alpha

Un correctif pour la 0.1.0 : les packs de ressources avec une police sans glyphes se chargent de nouveau.

## Corrigé

- **Packs de ressources avec une police vide** : un pack dont la police TrueType a une table de caractères Unicode mais aucun glyphe (sans table `maxp`, par exemple) était rejeté en entier. La sandbox des polices répondait « pas de table de caractères », Minecraft ne pouvait donc pas charger sa police par défaut et retirait le pack. Désormais la sandbox demande à FreeType lui-même et répond exactement comme le FreeType du jeu : une telle police se charge vide et le pack fonctionne comme sans Shield.

## Bon à savoir

- Trouvé lors de tests internes avec des packs de ressources de serveurs. La protection ne change pas : les polices des packs de ressources n'atteignent toujours jamais le FreeType du jeu.
- Pour mettre à jour, remplace le jar 0.1.0 par le jar 0.1.1 de ta version de Minecraft (1.21 à 26.4, Fabric Loader 0.17 ou plus récent, pas besoin de Fabric API).
- Open source sous GPL-3.0.
