# Utily Shield 0.1.1 Alpha

Ein Hotfix für 0.1.0: Ressourcenpakete mit einer Schrift ohne Glyphen laden wieder.

## Behoben

- **Ressourcenpakete mit leerer Schrift**: Ein Paket, dessen TrueType-Schrift eine Unicode-Zeichentabelle, aber keine Glyphen hat (zum Beispiel ohne `maxp`-Tabelle), wurde komplett verworfen. Die Schrift-Sandbox antwortete „keine Zeichentabelle“, dadurch konnte Minecraft seine Standardschrift nicht laden und entfernte das Paket. Jetzt fragt die Sandbox FreeType selbst und antwortet genau wie das FreeType des Spiels: Eine solche Schrift lädt leer und das Paket funktioniert wie ohne Shield.

## Gut zu wissen

- Beim internen Testen mit Server-Ressourcenpaketen gefunden. Der Schutz selbst bleibt gleich: Schriften aus Ressourcenpaketen erreichen weiterhin nie das FreeType des Spiels.
- Zum Aktualisieren die 0.1.0-Jar durch die 0.1.1-Jar für deine Minecraft-Version ersetzen (1.21 bis 26.4, Fabric Loader 0.17 oder neuer, keine Fabric API nötig).
- Open Source unter GPL-3.0.
