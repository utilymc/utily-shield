# Utily Shield 0.1.0 Alpha

Die erste Alpha von Utily Shield: Schutz vor bösartigen Ressourcenpaketen, angefangen bei Schriften.

## Neu

- **Schriftschutz (Minecraft2Shell)**: Jede Schrift aus einem Ressourcenpaket lädt ohne Hinting (`FT_LOAD_NO_HINTING` und `FT_LOAD_NO_AUTOHINT`), sodass FreeType die Hinting-Programme der Schrift nie ausführt. Dort läuft der Angriff Minecraft2Shell
- **Kein Weg drumherum**: Schriften, die FreeType allein wegen ihres Familiennamens als „tricky“ behandelt und in jedem Fall mit Hinting laden würde, werden nicht geladen
- **Jede Paketquelle**: dein Ressourcenpaket-Ordner, Server-Ressourcenpakete und Welt-Ressourcenpakete
- **Im Hintergrund**: kein Menü und keine Abfragen, Ressourcenpakete funktionieren weiter
- **Minecraft 1.21 bis 26.4**: eine Jar pro Version, Fabric Loader 0.17 oder neuer, keine Fabric API nötig
- **Mit Utily oder allein**: Ist Utily installiert, erscheint Shield als Teil von Utily

## Gut zu wissen

- Text in Schriften aus Ressourcenpaketen sieht ohne Hinting etwas weicher aus. Die eigenen Schriften von Minecraft sind Bitmaps und bleiben gleich.
- Shield ist eine zusätzliche Schicht und ersetzt keine Updates: Halte Minecraft und deine Mods aktuell und nimm Ressourcenpakete nur von Servern an, denen du vertraust.
- Das ist eine Alpha. Shader, Bilder und Sounds aus Paketen sind noch nicht abgedeckt. Als Nächstes kommt eine Sandbox, in der FreeType abgeschottet läuft.
- Open Source unter GPL-3.0.
