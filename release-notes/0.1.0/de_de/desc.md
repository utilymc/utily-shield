# Utily Shield 0.1.0 Alpha

Die erste Alpha von Utily Shield, das dein Spiel gegen Angriffe von außen absichert. Es fängt mit Schriften an, dem Ziel von Minecraft2Shell.

## Neu

- **Schriften in der Sandbox (Minecraft2Shell)**: Schriften aus Ressourcenpaketen erreichen nie das FreeType des Spiels. Shield lässt FreeType 2.15.0 als WebAssembly in einer Sandbox in Java laufen, sodass ein Angriff darin bleibt
- **Text sieht gleich aus**: Die Sandbox zeichnet Schriften wie Minecraft, mit Hinting
- **Jede Quelle**: dein Ressourcenpaket-Ordner, Server-Ressourcenpakete und Welt-Ressourcenpakete
- **Im Hintergrund**: kein Menü und keine Abfragen, alles funktioniert weiter
- **Minecraft 1.21 bis 26.4**: eine Jar pro Version, Fabric Loader 0.17 oder neuer, keine Fabric API nötig
- **Mit Utily oder allein**: Ist Utily installiert, erscheint Shield als Teil von Utily

## Gut zu wissen

- Schriften, die eine andere Mod selbst in FreeType öffnet, laden ohne Hinting (`FT_LOAD_NO_HINTING` und `FT_LOAD_NO_AUTOHINT`), sodass FreeType ihre Hinting-Programme nie ausführt.
- Shield ist eine zusätzliche Schicht und ersetzt keine Updates: Halte Minecraft und deine Mods aktuell und nimm Ressourcenpakete nur von Servern an, denen du vertraust.
- Das ist eine Alpha. Shader, Bilder und Sounds sind noch nicht in der Sandbox; als Nächstes kommen Shader.
- Open Source unter GPL-3.0.
