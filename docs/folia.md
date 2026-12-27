# Folia

Grundlagen stehen in der [Folia-Doku von CyberEnte](https://github.com/keksgauner/minecraft-cyberente/blob/master/docs/folia.md).

| Aufgabe | Thread | Klasse |
|---|---|---|
| Hupe vorspielen beim Wählen | je Notenstart `runOnLater(player, …, tick + 1)`, nur für den Spieler | `vehicles/VehicleListener#previewHorn` |
| Mitfahrer-Sitze des Autos | im Tick des Autos (`runOnTimer(seat)`): Velocity zum Platz neben dem Fahrersitz, kein Teleport je Tick (Folia nur async); weiter als 3 Blöcke weg → `teleportAsync` mit Fahrgast. Einsteigen im `PlayerInteractEntityEvent` (Thread des Klickenden = Region des Autos) | `vehicles/CarBody#moveSeats`, `vehicles/VehicleListener#onInteract` |
| Stehende Autos | gespeichert ist nur ein `Marker`; Sitz, Displays und Klickflächen entstehen in `EntitiesLoadEvent` → `runOn(marker)`. Der Marker folgt dem fahrenden Auto alle 10 Ticks per `teleportAsync`. Beim Stopp auf Folia bleibt der letzte gespeicherte Platz (höchstens eine halbe Sekunde alt) | `vehicles/CarFleet`, `vehicles/Car#save` |
| UFO | Gespeichert ist wie beim Auto nur ein `Marker`. Tick auf `runOnTimer(seat)`; Auswahl und Landeplatz auf `runGlobal`, dann `runAt(ziel)`; Weltwechsel: Körper entfernen, `teleportAsync` des Piloten, danach des Markers (Chunk-Ticket am Ziel), dort baut `runOn(marker)` das UFO neu und setzt alle wieder hinein. Der Traktorstrahl läuft im Tick des UFOs und nimmt nur Entities der eigenen Region | `vehicles/Fleet`, `vehicles/Ufo`, `vehicles/UfoFleet`, `vehicles/UfoBeam` |
| Hupe im Auto (Pack-Sound oder Noten je Zuhörer) | im Tick des Autos (`runOnTimer(seat)`); Zuhörer über `seat.getTrackedBy()` und Fahrgäste, keine Welt-Abfrage | `vehicles/HornSpeaker` |
| Meteoroiden | `runGlobalTimer` je Minute, pro Spieler `runOn(player)` für Welt, Zufall und Ort; Prüfen und Start per `runAt(einschlag)` (nur, wenn die 3×3 Chunks geladen sind und zur Region gehören); Flug per `runOnTimer(display, …, 1, 1)`, nur Transformation, kein Teleport | `moon/meteor/` |
| Abwehr-Laser | Liste in einer `ConcurrentHashMap` (aus jedem Thread lesbar); Kopf beim Chunk-Load per `runAtLater(block, …, 1)`, Drehung per `runOnTimer(kopf, …, 5, 5)`; Bereit-Prüfung und Schuss per `runAt(laser)`/`runAtLater`, der Strahl verschwindet per `runOnLater(strahl)`; Platzen des Meteoroiden per `runAt(einschlag)` | `moon/laser/` |
| Schalter (`/space`) | `runGlobal`; Autos und UFOs entfernen per `runOn(seat)`, Spieler per `runOn(player)`. Der Zustand ist `volatile` und wird bei jedem Ereignis gefragt | `features/Features`, `switches/Switches` in CyberEnte |
| Raumanzug | Schneller abbauen über Attribute am Item, ohne Tasks. Crafter im Thread des Blocks, Aussehen in den Inventar-Events im Thread des Spielers, nach dem Laden des Packs per `runOn(player)` | `suit/SuitListener` |
| Huhn beschwören | `runOnTimer(chicken, …, 1, 2)`, 100 Schritte; Belohnung per `runAt(target)` | `chicken/ChickenPlantListener` |
| Zufallsrezepte | Events im Thread des Spielers bzw. des Blocks; Vertauschungen in einer `ConcurrentHashMap` | `recipes/` |
| `/worlds` | Erstellen, Entladen und Löschen per `runGlobal`, Teleport per `runOn(player)`; auf Folia ohne Canvas gehen nur `tp`, `list` und Gruppen | `worlds/WorldManagement` |
| Lobby | Schutz in den Events, im Thread des Spielers bzw. des Blocks. Sturz ins Nichts: Welt-Spawn per `runGlobal`, Teleport per `runOn(player)` + `teleportAsync`; wer gerade zurückgeholt wird, steht in einem `ConcurrentHashMap`-Set. Die Station baut der Generator je Chunk, ohne Tasks | `lobby/LobbyRules`, `lobby/LobbyGenerator` |
