# API für Missionen

Andere Plugins ergänzen Missionen und steuern sie. Die mitgelieferten Aufgaben sind genauso angemeldet
(`missions/MissionModule`). In der `paper-plugin.yml` des Plugins:

```yaml
dependencies:
  server:
    CyberEnte-Space: { load: BEFORE, required: true, join-classpath: true }
```

## Anmelden

Beim Einschalten des Plugins, nach jedem Start neu. Der Fortschritt der Spieler bleibt gespeichert.

```java
Missions missions = JavaPlugin.getPlugin(CyberEnteSpace.class).getMissions();

missions.registerKind(new MissionKind("ping", settings -> new PingTask(settings.target()), pingWork));
missions.registerLeader(Leader.of("lyra", Component.text("Lyra"), Leader.Home.LOBBY, 3)); // LOBBY: the Space Station
missions.registerMission(json); // wie ein Eintrag in missions.json
```

- **Aufgabenart** (`MissionKind`): der Name für `"type"`, die Aufgabe und was unterwegs passiert. `MissionTask` sagt, was zu tun ist:
  Text, Ziel, Abgabe, Items dafür (`supplies` gibt die Mission aus, `tools` kann man auch im Shop kaufen), ob es gerade geht und ob es für einen Spieler noch etwas bringt (`isPointlessFor`). Menü, Seitenleiste, Party, Aufräumen der Items, Belohnung und Scheitern
  macht das Plugin daraus selbst.
- **Unterwegs** (`FieldWork`): `look` läuft alle 2 Sekunden im Thread jedes Spielers, der die Mission verfolgt. Wer nichts in der Welt
  braucht, lässt es weg. `missions.places().find(…)` sucht einen Platz bei der Station, für dieselbe Stufe immer denselben;
  mit `assignment.distance()` so weit weg, wie die Stufe es sagt. Bevor dort etwas erscheint, fragt `missions.places().mayUse(…)` in der Region des
  Platzes, ob jemand dort gebaut hat; dann findet `find` einen anderen. `missions.workers(assignment)` nennt alle, die gemeinsam daran arbeiten.
  `trip` sagt der Seitenleiste, ob gerade Ziel, Abgabe oder beides zählt (ohne Angabe beides).
- **Missionsleiter** (`Leader`): stehen in den drei Gebäuden neben dem vorhandenen, so viele Blöcke daneben wie angegeben.
  Wer eine eigene Figur hat, meldet ihre Stelle mit `missions.standAt(leader, place)` für Kompass und Weg und öffnet beim Klick mit
  `missions.visit(player, leader, isNear)` das Menü. So macht es Bürgermeisterin Mathilde in Quakenburg.
- **Mission**: Auch Einträge in der `missions.json` dürfen die neue Art und den neuen Leiter nennen. Sie warten, bis das Plugin da ist.

Doppelte Namen und Fehler im Eintrag melden sich als `IllegalArgumentException`.

## Zählen und steuern

Alles geht aus jedem Thread; die Antwort kommt als `CompletableFuture`, nachdem die Datenbank gespeichert hat.

| Methode | Wirkung |
|---|---|
| `count(player, assignment)` | Ein Stück mehr geschafft; `false`, wenn der Spieler die Stufe nicht mehr verfolgt |
| `countStep(player, assignment)` | Wie `count`, für alles, was es je Schritt nur einmal gibt: Machen es zwei einer Party zugleich, zählt einer. Auch `false`, wenn gerade ein anderer Schritt gespeichert wird |
| `handInStep(player, assignment, taken)` | Wie `countStep`, kostet aber Material: `taken` nimmt es aus dem Inventar. Zählt der Schritt nicht, kommt es zurück, auch nach einem Absturz. Im Thread des Spielers |
| `give(uuid, mission)` | Annehmen und verfolgen, ohne Level, Freischaltung und Pause zu prüfen |
| `finish(uuid, mission)` | Stufe geschafft, mit Belohnung |
| `fail(uuid, mission, reason)` | Gescheitert: keine Belohnung, Pause |
| `cancel(uuid, mission)` | Abgebrochen, ohne Pause |
| `all()`, `find(id)`, `accepted(uuid)`, `tracked(uuid)` | Lesen, sofort aus dem Speicher |

`give`, `finish`, `fail` und `cancel` gelten auch für Spieler, die offline sind. `MissionResult` sagt, ob es ging. Eine Mission der Party
endet für alle; `give` ist nur für den Spieler selbst.

## Zuhören

```java
missions.addListener(new MissionListener() {
    @Override
    public void failed(UUID player, Mission mission, FailReason reason) { … }
});
```

Dazu `accepted`, `progressed`, `finished` und `cancelled`, alle in der globalen Region und erst, wenn es gespeichert ist. In der Party
kommt es für jedes Mitglied auf diesem Server.
