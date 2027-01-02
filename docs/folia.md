# Folia

In welchem Thread was läuft. Grundlagen: [Folia-Doku von CyberEnte](https://github.com/CyberDuckSpace/minecraft-cyberente/blob/master/docs/folia.md).

**Muster, die überall gelten:**

- Was einem Spieler gehört, läuft per `runOn(player)`, was an einem Ort steht, per `runAt(ort)`. Merker an der Welt setzt `runGlobal`.
- Was sich bewegt, hat seinen eigenen Takt (`runOnTimer(entity)`), bewegt sich per `teleportAsync` und fasst nur Entities und Blöcke der eigenen Region an (`isOwnedByCurrentRegion`). Was dort nicht hingehört, gilt als weit weg.
- Was mehrere Threads lesen, steht in einer `ConcurrentHashMap` oder hinter einem Schloss.
- **Weltwechsel:** Folia kennt kein `PlayerChangedWorldEvent`. Darum hört jeder auf unser `WorldChangedEvent`: auf Paper im selben Moment, auf Folia einen Tick nach der Ankunft, immer einmal (`worlds/WorldChanges`).
- **Nachrüsten an Stationen** (Flügel, Bank, Kisten, Luft, Krankenstation …) liest und setzt je Chunk in seiner Region (`StationChunks`); die Flügel plant `runAsync`.
- Die **Datenbank** läuft immer async. Bei Items erst `saveData()`, dann die Datenbank, die Antwort per `runOn(player)`.

## Fahrzeuge

| Aufgabe | Thread | Klasse |
|---|---|---|
| Stehende Fahrzeuge | Gespeichert ist nur ein `Marker`; Sitz, Displays und Klickflächen entstehen in `EntitiesLoadEvent` → `runOn(marker)`. Beim Entladen bleibt der Rest im Speicher und käme mit dem Chunk zurück: beim Auflösen auch entfernen, was `!isValid()` ist (nur `isDead()` überspringen). Der Marker folgt alle 10 Ticks; beim Stopp auf Folia bleibt der letzte Platz (höchstens eine halbe Sekunde alt) | `vehicles/car/CarFleet`, `Car#save` |
| Sitze der Mitfahrer | Tick des Autos: Velocity zum Platz neben dem Fahrersitz, kein Teleport je Tick (auf Folia nur async); weiter als 3 Blöcke weg `teleportAsync` mit Fahrgast. Einsteigen im `PlayerInteractEntityEvent` | `CarBody#moveSeats`, `VehicleListener` |
| Raumschiffe, Reise | Tick per `runOnTimer(seat)`. Auswahl und Landeplatz auf `runGlobal`, dann `runAt(ziel)`. Weltwechsel: Körper entfernen, Pilot, dann Marker teleportieren (Chunk-Ticket am Ziel), dort baut `runOn(marker)` das Schiff neu | `Ship`, `ShipFleet`, `TravelMenu` |
| Parkhilfe | Sucht einmal je Sekunde: Entfernungen auf der Region des Schiffs, Blöcke und Fahrzeuge je Landeplatz mit `runAt(platz)`, Antwort mit `runOn(seat)` | `ShipParking`, `ParkingSearch` |
| Strahl, Laser, Tiere, Laderaum | im Tick oder Klick des Schiffs. Jeder Klick im Laderaum fragt, ob die Region die eigene ist und der Spieler nah genug steht; Änderungen stehen im selben Tick im `Marker` | `UfoBeam`, `CargoHold`, `AnimalBoxes`, `VehicleLaser` |
| Landeplatz reservieren | aus jedem Thread, nur im Speicher. Ob er frei ist, prüft `runAt(ziel)`, danach das Schiff alle 10 Ticks. Nach einem Neustart sinken wartende Schiffe auf freien Boden | `LandingQueue`, `ShipTraffic`, `ShipApproach`, `ShipRest` |
| Bordmenü von außen | Klick im Thread des Spielers, das Fahrzeug kann weit weg sein: erst Region und Abstand prüfen | `OnboardMenu` |
| Wörter von `/vehicle` | Paper baut die Befehle in einem anderen Thread; gefragt wird eine Liste, nie das Fahrzeug | `VehicleWords` |
| Hupe, Motor, Lichter | im Tick des Fahrzeugs; Zuhörer über `seat.getTrackedBy()` und Fahrgäste, keine Welt-Abfrage. Vorspielen beim Wählen je Ton per `runOnLater(player)` | `VehicleSound`, `NearestEngines`, `CarLights`, `Horns#preview` |
| Raketen | Start im Klick, Tick an ihr selbst. Nur in geladene Chunks, die samt Nachbarn zur eigenen Region gehören, und nur, solange auch der Pilot dort ist; sonst verschwindet sie | `combat/` |
| Frachtboxen | Wo eine Box ist, weiß nur die Datenbank. `BoxYard` zeigt sie: `runGlobalTimer` je Sekunde, je fehlender Box `runAt(platz)`. Laden, Strahl und Ausladen im Tick des Schiffs | `cargo/`, `freight/` |

## Welten und Stationen

| Aufgabe | Thread | Klasse |
|---|---|---|
| `/worlds` | Erstellen, Entladen, Löschen per `runGlobal`; auf Folia ohne Canvas gehen nur `tp`, `list` und Gruppen | `worlds/WorldManagement` |
| Meteoroiden, Schauer | `runGlobalTimer` je Minute, Welt und Ort je Spieler; Start per `runAt(einschlag)` nur, wenn die 3×3 Chunks geladen sind und zur Region gehören. Flug nur als Transformation, kein Teleport | `moon/meteor/` |
| Abwehr-Laser | Kopf beim Chunk-Load einen Tick später, Drehung alle 5 Ticks; Schuss per `runAt(laser)`, Platzen per `runAt(einschlag)`. Die Grenze liest keine Blöcke. Gehört der Laser einer anderen Region, tut das Gerät am Turm nichts | `moon/laser/` |
| Monster, Tiere | `runGlobalTimer` je Minute, je Spieler verteilt auf 20 s; nur, wenn die Chunks im Umkreis zur Region gehören. Jedes Monster prüft sich jede Sekunde selbst; Austrag per `EntityRemoveEvent` | `life/` |
| Wachen | `runGlobalTimer` je Sekunde, je Spieler nur nahe einer Zone; jede Wache hat einen Takt von 2 Ticks, ihr Modell auch (`GuardBody`, auf der Region des Mobs). Wer welches Monster hat, steht in einer synchronisierten Liste | `guards/` |
| Luft | je Sekunde im Thread des Spielers, nur Chunks der eigenen Region, sonst gilt das letzte Ergebnis. Der Gang entsteht erst nach Station und Landebahn | `moon/station/RoomAir`, `AirSupply`, `StationAir`, `StationTunnel` |
| Schutz und seine Grenze | Schutz in den Events. Grenze alle 10 Ticks je Spieler, Umrisse je Gebäude einmal berechnet, ohne Blöcke | `worlds/WorldRules`, `StationZone`, `ZoneBorder` |
| Neben- und kaputte Basen | `ChunkLoadEvent` meldet per `runGlobal` nur den Platz, die Chunk-Erzeugung fasst nichts an; gebaut wird eine nach der anderen. Beute im `LootGenerateEvent`, der Space Coin danach per `runAt(kiste)` | `bases/` |
| Kompass | alle 10 Ticks am Spieler; eine andere Welt fällt im Takt auf. Nach einem Tod zeigen gewöhnliche Kompasse erst nach dem nächsten Weltwechsel oder Beitritt zur Hauptbasis (kein `PlayerRespawnEvent`) | `compass/WayCompass` |
| Space Station | Schutz in den Events; Zurückschleudern im Thread des Spielers. Der Generator baut je Chunk, ohne Tasks | `lobby/LobbyRules`, `LobbyFalls`, `LobbyGenerator` |
| Hallen und äußerer Ring | Nacheinander: `runGlobal` liest und schreibt, was fertig ist, geprüft wird auf `ChunkSnapshot`s, gebaut je Chunk mit `runAt` (`StationChunks`). NPCs: erst alle Chunks ansehen, dann im Thread des Platzes aufstellen | `lobby/LobbyExpansion`, `LobbyExtension`, `LobbyClerks` |
| Tutorial | alles am Spieler (`runOnTimer`); Figuren, Auto und Kamera in ihrem eigenen Thread. Beim Serverstopp wird niemand versetzt, das passiert beim nächsten Beitritt | `tutorial/` |
| Space Station als Heimat | `AsyncPlayerSpawnLocationEvent` in einem eigenen Thread, gefragt per `runGlobal` (höchstens 5 s). `PlayerRespawnEvent` meldet Folia nicht: nach jedem Tod wartet ein Timer am Spieler auf die Rückkehr, dann geht es per `teleportAsync` weiter | `lobby/LobbyHome`, `LobbyRevival`, `worlds/FoliaRespawns` |
| Warps | Orte in `ConcurrentHashMap`s, gefüllt im globalen Thread, sobald ein Bauwerk fertig ist | `warps/` |
| Lucky-Block-Inseln | Öffnen einen Tick nach dem Abbau per `runOn(player)`; jeder Block und jedes Mob wird vorher auf die eigene Region geprüft. Startblöcke: `runGlobalTimer` alle 3 s, je Spieler, dann `runAt(platz)`. Aussehen und Licht der Lucky Blocks: nur im `BlockPhysicsEvent`, ohne Tasks. Nach dem Tod zurück zum Start über `FoliaRespawns` | `lucky/` |
| Lager | offenes Lager jeden Tick vergleichen, jede Sekunde und beim Schließen speichern; je Spieler eins nach dem anderen (`StorageQueue`) | `storage/` |
| Stationskiste | jeder sieht Kopien, Klicks sind immer abgebrochen. Die Antwort kommt über `runGlobal`, auch wenn der Spieler neu da ist. Neues von anderen Servern: `runAsyncTimer` je Sekunde, nur offene Seiten | `stationchest/`, `waiting/` |

## Missionen

| Aufgabe | Thread | Klasse |
|---|---|---|
| Unterwegs | alle 2 s je Spieler; alles am Ziel entsteht per `runAt(ziel)`, ein Bau liegt immer in einem Chunk. Aufgeräumt wird nach der Arbeit, 1 s nachdem die Mission ruht und einen Tick nach dem Laden des Chunks. Kühe, Gefangene und Gegner prüfen sich selbst. Gezählt wird async, abgeholt per `runOn(mob)` | `missions/MissionField`, `site/`, `rescue/`, `combat/` |
| Leuchtende Kühe | je Kuh eine unsichtbare zweite, nur für Spieler mit der Mission in derselben Region | `missions/rescue/HerdGlow` |
| Zeitlimit und Scheitern | je Sekunde nur aus dem Speicher; gespeichert alle 10 s, beim Verlassen und Stoppen. Plugins hören es per `runGlobal` | `missions/FailWatch`, `MissionEvents` |
| Items der Missionen | im Thread des Spielers, sobald sich seine Missionen ändern; Kisten im `InventoryOpenEvent` | `missions/gear/` |
| Schwere Objekte | Tick an der Klick-Box, alle Teile am selben Ort. Wer es hält, ist höchstens 34 Blöcke entfernt und in derselben Region, sonst lässt der Laser los. Was im Frachter ist, steht nur im Speicher | `gravity/`, `missions/haul/` |
| Teichbahn | Tick am tragenden Schwein, die Sitze folgen per Velocity wie im Auto. `runGlobalTimer` je Sekunde setzt nur per `runAt(station)` eine fehlende Gondel. Klick und Aussteigen im Thread des Spielers. Beim Stopp auf Folia kommen Fahrgäste erst beim nächsten Join auf den Bahnsteig | `town/cable/` |
| Erfindungen | Schirm, Stiefel und Entchen haben einen Task am Spieler. Steht das Entchen in einer anderen Region, holt es ein Teleport. In der Gondel setzt der Task es alle 2 Ticks auf seinen Platz | `town/inventions/` |
| Fallschirm | reitet auf dem Spieler und hat einen eigenen Task (alle 2 Ticks). Trägt ihn der Spieler nicht mehr, räumt er sich selbst weg | `worlds/Parachutes` |
| Quakenburg | Feder und Boot prüfen sich selbst, Runde und Tore zählt ein Task am Fahrer. Klick auf eine Ente und Reparatur im Thread des Spielers | `town/missions/` |

## Ausrüstung und Weiteres

| Aufgabe | Thread | Klasse |
|---|---|---|
| Laser Gun, Laser-SMG, Lasergewehr, Suche des Gravitationslasers | im Klick; der Strahl geht in Stücken von 4 Blöcken und endet an der Grenze der eigenen Region | `guns/`, `combat/RegionRay` |
| Monster im Gravitationslaser | Tick am Monster, vor dessen eigener Bewegung: Der Laser setzt nur die Geschwindigkeit. Solange es nicht denkt (`setAware(false)`), trägt es `gravity_held`; kommt es so in die Welt (Neustart, Portal), wacht es sofort auf | `gravity/HeldMob`, `HeldMobs` |
| Bohrer, Mining-Laser | Bohrer und Fläche im `BlockBreakEvent`. Der Laser hat je Spieler einen Task, solange er an ist, höchstens ein Block mit Fläche je Tick, nur in der eigenen Region | `mining/` |
| Raumanzug, Module | Attribute am Item, ohne Tasks; Crafter im Thread des Blocks. Nur wer Nachtsicht, Schild, Magnet oder Jetpack trägt, hat einen Task (alle 10 Ticks, im Flug alle 2). Scanner und Magnet lesen nur die eigene Region | `suit/` |
| Upgrade-Bank | Fenster mit einem Task je Tick am Spieler, Klicks wirken einen Tick später. Das Teil auf der Bank steht in den Daten des Spielers | `suit/bench/BenchDesk` |
| Auktionshaus, Abholaufträge | alle 30 s `runAsyncTimer` für Abgelaufenes und Unterbrochenes; Fracht kommt allein in der Datenbank an, ohne Welt. Unterwegs je Sekunde je Fahrer den Frachter in der Nähe suchen | `auction/`, `freight/`, `payments/` |
| Flaggen | Spawnen per `runAt(mast)`, Animation am Anker, Aufräumen beim Disable nur auf Paper. Der Wind hat keinen gemeinsamen Zustand und liest nur geladene Chunks der eigenen Region | `flags/` |
| Schrift in der Space Station | Ein `runGlobalTimer` alle 2 s für alle Texte, `runAt(platz)` setzt die fehlenden und nimmt das alte Schild weg, das im selben Chunk hängt | `lobby/LobbyTexts` |
| Spielecke | Erst die Rennecke, dann die Terrasse über `LobbyExtension` (Snapshots, `runAt(chunk)`), danach bekommt jede Figur ihren Platz; gestartet per `runGlobal` | `lobby/GamesCorner`, `games/` |
| Runden, Tafeln | Ein `runGlobalTimer` je Sekunde bringt alle Runden weiter, jeder Spieler schaut per `runOn(player)` nach seinem Ziel. Die Tafeln prüft ein Timer alle 5 s, gesetzt werden sie per `runAt(platz)` | `rounds/Rounds`, `lobby/StationBoard` |
| Zeichen über NPCs | `runOnTimer(figur)` alle 10 Ticks; Display und Ständer stehen am selben Platz, also in derselben Region. Kommt die Figur mit ihrem Chunk zurück, bevor der Server sie vergessen hat, meldet `EntityAddToWorldEvent` sie ein zweites Mal: `StationNpcs.figures()` verhindert doppelte Zeichen und Figuren | `npc/NpcMarkers`, `MarkerPost` |
| Text und Zeichen über Blöcken | `runGlobalTimer` je Sekunde sammelt die Plätze, `runAt(block)` sieht nach dem Block und setzt das `TextDisplay`; Zeichen wie über NPCs. Kisten findet `ChunkLoadEvent` im Thread ihres Chunks | `labels/` |
| Schwebende Texte | Jede Interaction hat einen `runOnTimer` je Sekunde, das `TextDisplay` steht im selben Block. Das Menü ändert sie per `runOn(text)` | `texts/` |
| Zufallsrezepte | Craften im Thread von Spieler oder Block. Ein `runGlobalTimer` je Sekunde sieht nach der Woche und sagt es jedem Spieler per `runOn(player)`. Letzter Platz im `EntityRemoveFromWorldEvent`, Ankunft per `getChunkAtAsync` und `runAt(platz)`. Nach dem Tod weiter über `FoliaRespawns` | `recipes/` |
| Huhn | Huhn 100 Schritte zu 2 Ticks, Belohnung per `runAt(target)` | `chicken/` |
| Schalter | `runGlobal`; Fahrzeuge entfernen per `runOn(seat)`. Der Zustand ist `volatile` und wird bei jedem Ereignis gefragt | `features/Features` |

## Servertests

`./gradlew serverTestShards -PtestFolia` spielt dieselben Prüfungen auf Folia, auch mit Spielern ohne Client. Grundlagen stehen in der
[Folia-Doku von CyberEnte](https://github.com/CyberDuckSpace/minecraft-cyberente/blob/master/docs/folia.md).

- **Welten:** Im Betrieb legt Folia keine an, beim Start aber jede Dimension eines Datapacks. `prepareWorlds` in `build.gradle` schreibt sie, samt Generator in der `bukkit.yml`.
  Sie heißen `world_minecraft_<name>`, also immer über `SpaceServerTest.world(name)` holen.
- **Station als Hauptwelt:** `-PtestStation` startet einen Server ohne normale Welt und prüft nur `StationServerChecks`, auch auf Paper. Die Welten heißen dort `space_station_minecraft_<name>`.
- **Threads:** Was ein Spieler tut, läuft in `player.act(…)`, Blöcke und Entities in `at(ort, …)`.
- **Gleichzeitig** läuft, was sich nicht stört: `together(…)` gibt jeder Reihe einen eigenen Ort und eigene Spieler, geschaltet wird darin nichts. So hat jede Reihe der Teichbahn
  ihren eigenen Teich (`CablePond`).
- **Warten:** immer auf das Ereignis (`eventually`), nie eine feste Zeit, außer wenn nichts passieren darf. Auf ein Bauwerk wartet `built(…)`, auf Paper laufen die Ticks solange schneller.
- **Ausgelassen** wird, was Welten im Betrieb anlegt, löscht oder entlädt, dazu Rennen (eigene Welt je Server) und der Halt der Teichbahn beim Stopp. Jede Lücke steht mit Grund als `SKIP` im Ergebnis.
