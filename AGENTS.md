# CyberEnte-Space – Hinweise für KI-Agenten

Space ist Submodul von [minecraft-cyberente](https://github.com/keksgauner/minecraft-cyberente). Es gelten dessen
Regeln: [rules.md](https://github.com/keksgauner/minecraft-cyberente/blob/master/docs/agents/rules.md) und [conventions.md](https://github.com/keksgauner/minecraft-cyberente/blob/master/docs/agents/conventions.md). Hier nur, was
Space betrifft.

- **Inhalt:** Planeten, Raumschiffe, Missionen und alles, was nicht nah an Vanilla ist. Läuft auf einem eigenen Server
  zusammen mit CyberEnte. Plan und offene Entscheidungen stehen im Hauptrepo in `docs/concepts/space.md`.
- **CyberEnte ist die Bibliothek:** Scheduler, Texte, Datenbank und Bedrock-Erkennung von dort nutzen, nichts kopieren.
  Fehlt etwas, dort öffentlich machen und erst nach dem Release `cyberEnteVersion` in `build.gradle` anheben.
- **Build:** Java 25, `./gradlew build`, Jar `build/libs/CyberEnte-Space-paper.jar`. Die CyberEnte-Jar lädt Gradle aus
  dem GitHub-Release; `-PcyberEnteJar=<Pfad>` nimmt stattdessen eine lokale, noch nicht veröffentlichte.
- **Schalter:** Jede neue Funktion bekommt einen Eintrag in `features/Feature` und fragt ihn bei jedem Ereignis. Doku dazu in
  [docs/configuration.md](docs/configuration.md).
- **Schlüssel** von Items, Welten und Spielern nur über `SpaceKeys`.
