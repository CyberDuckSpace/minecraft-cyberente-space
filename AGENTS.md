# CyberEnte-Space – Hinweise für KI-Agenten

Space ist Submodul von [minecraft-cyberente](https://github.com/CyberDuckSpace/minecraft-cyberente). Es gelten dessen
Regeln: [rules.md](https://github.com/CyberDuckSpace/minecraft-cyberente/blob/master/docs/agents/rules.md) und [conventions.md](https://github.com/CyberDuckSpace/minecraft-cyberente/blob/master/docs/agents/conventions.md). Wie alles
zusammenhängt, zeigt die [Architektur](https://github.com/CyberDuckSpace/minecraft-cyberente/blob/master/docs/architecture.md). Hier nur, was Space betrifft.

- **Inhalt:** Planeten, Raumschiffe, Missionen und alles, was nicht nah an Vanilla ist. Läuft auf einem eigenen Server
  zusammen mit CyberEnte. Plan und offene Entscheidungen stehen im Hauptrepo in `docs/concepts/space.md`.
- **Core und CyberEnte sind die Brücke zu allem Internen (User, 2026-12-26):** Datenbank, Server-Interna, Scheduler, Texte und
  Bedrock-Erkennung nur darüber nutzen, nichts kopieren oder selbst ansprechen. Fehlt etwas, dort öffentlich machen und erst
  nach dem Release `coreVersion` oder `cyberEnteVersion` in `build.gradle` anheben.
- **Build:** Java 25, `./gradlew build`, Jar `build/libs/CyberEnte-Space-paper.jar`. Die beiden Jars lädt Gradle aus den
  Releases, lokal gehen `-PcoreJar=<Pfad>` und `-PcyberEnteJar=<Pfad>`. Prüfen auf echten Servern: `./gradlew serverTestShards`
  (Paper, mit `-PtestFolia` Folia) oder `serverTestEverywhere`, beim Arbeiten `serverTest -PtestOnly=<Gruppen>`; mit `-PtestDatabase=<host:port>` samt Datenbank.
  Jede neue Prüfgruppe gehört in `src/serverTest/shards.json`, sonst schlägt der Test fehl.
- **Neu installiert ist alles aus** (`SpaceConfig`), in einer vorhandenen Datei kommen fehlende Schalter als aus dazu.
- **Schalter:** Jede neue Funktion bekommt einen Eintrag in `features/Feature` und einen Platz in `features/ConfigLayout` und fragt ihn bei jedem Ereignis. Doku dazu in
  [docs/configuration/switches.md](docs/configuration/switches.md).
- **Datenbank:** `core.getDatabases().openFor(this, Entity.class, …)` in `onEnable`, `close()` in `onDisable` nach dem Scheduler. Repositories
  bauen auf `HibernateDatabase`, Tabellennamen beginnen mit `space_` (Ausnahme: `flags`, aus CyberEnte). Spielerdaten von CyberEnte über dessen Repositories lesen
  (`getDatabases().getPlayerDatabase()` …).
- **Daten je Server (ADR-074):** Jede Entity mit Daten von Spielern oder Welten implementiert `Scoped` und trägt `@DataOf(<Datenart>)`, den Schlüssel gibt
  `getCoreConfig().getDataScopes().key(…)`. Jede Abfrage filtert nach `scope`, eindeutige Schlüssel enthalten ihn; `ScopedTablesTest` prüft die Liste.
- **Schlüssel** von Items, Welten und Spielern nur über `SpaceKeys`.
