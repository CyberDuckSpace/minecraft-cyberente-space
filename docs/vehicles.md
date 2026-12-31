# Fahrzeuge für Entwickler

Alle Fahrzeuge (Autos, Boote, UFO, Raumschiffe, Flugzeuge) sagen auf dieselbe Weise, was sie können. Leiste, Menü, Plätze auf Bedrock und die Wörter
von `/vehicle` entstehen aus dieser Liste. Alles liegt in `vehicles/`.

| Klasse | Aufgabe |
|---|---|
| `VehicleAction` | Was es überhaupt gibt: Wort für `/vehicle`, Name und Bild |
| `VehicleTool` | Eine Aktion eines bestimmten Fahrzeugs: was sie tut, wann es sie gibt (`when`), ihr Name gerade (`labelled`), die Zahl darin |
| `ControlLayout` | Welche Taste und welcher Platz der Leiste was auslöst. Kennt kein Fahrzeug; was eins nicht kann, wird übersprungen |
| `ControlGroup` | Auto, Boot, Schiff, Flugzeug: je eine übliche Belegung |
| `ControlChoice` | Die Belegung eines Spielers, beim Fahren immer wieder gefragt |
| `VehicleTools` | Führt alles aus, für jedes Fahrzeug gleich; bringt Hupe und Bordmenü mit |
| `VehicleBar`, `PacketBar` | Bilder über der Leiste, nur beim Client |
| `Vehicle`, `Vehicles` | Das Fahrzeug (`tools()`, `canUse(action)`, …) und alle Flotten |
| `DriverListener`, `ActionCommands` | Tasten und `/vehicle <wort>`, ohne ein Fahrzeug zu kennen |
| `OnboardMenu`, `FootMenu`, `TravelMenu`, `AnimalMenu` | Die Menüs, einmal beschrieben mit `Menus` aus Core |
| `ControlStyle`, `ControlMenu` | Leiste oder ein Bild (Bereich `vehicles` in `/settings`) und die Belegung |
| `HornGroup`, `Horns`, `BuiltInHorns` | Welche Hupen eine Art hat und welche der Spieler gewählt hat |
| `Engine`, `EngineKind`, `EngineSpeaker` | Der Motor: wann er zu hören ist, wie er klingt, wer ihn hört |
| `VehicleSound` | Töne, die mitfahren (Hupe, Motor) |
| `VehicleDye` | Umfärben mit Farbstoff |
| `Owners`, `OwnerRules`, `OwnerTag` | Wem es gehört und wann es frei wird; `Fleet`, `VehicleDye`, `CargoHold` und `Freighters` fragen dort |
| `VehicleBackups`, `BackupDatabase` | Sicherung eben hingestellter Fahrzeuge gegen einen Absturz, siehe unten |

**Hupe und Farbe** hat jedes Fahrzeug von selbst: `VehicleTools` legt die Hupe an, gefärbt wird mit Farbstoff (`VehicleDye`). Farben stehen in `CarColors`, für jede braucht das Resource-Pack seine Modelle. Hat ein einzelnes
Fahrzeug eine eigene Hupe (`ownHorn`, etwa aus `/give`), geht sie vor.

**Töne, die mitfahren,** hängen über `VehicleSound` am Fahrer, nie am Sitz: Der ist stumm (`setSilent`), und Java-Clients spielen nichts ab, was an einer
stummen Entity hängt. Der Server merkt davon nichts, `VehicleSoundTest` prüft es. Wer den Fahrer nicht sieht (`/vanish`), hört den Ton am Ort des
Fahrzeugs. Einmalige Töne (Einsteigen, Landen, Laderaum) bleiben am Ort. Der Motor ist kein Dauerton: Etwa jede Sekunde startet ein kurzer Ton,
der den letzten überblendet, und klingt nach dem Aussteigen von selbst aus. Neue Art: Eintrag in `EngineKind`, dazu der Sound im Resource-Pack.
Auf Bedrock hängt Geyser den Ton ab dem Stand vom 30.11.2026 an den Fahrer, ältere Versionen spielen ihn dort ab, wo das Fahrzeug gerade war.

**Neue Aktion:** Eintrag in `VehicleAction`, Text für den Namen, ein Platz in `ControlGroup`, und das Fahrzeug nennt ein `VehicleTool` dafür:

```java
VehicleTool.of(VehicleAction.ROCKET, this::count, this::fire).when(this.rockets::isEnabled)
```

**Neues Fahrzeug:** `Vehicle` und `Fleet` umsetzen, im Konstruktor `VehicleTools` mit seiner `ControlGroup` und seinen Aktionen anlegen und die Flotte in
`VehicleModule#open` anmelden.

**Leiste:** Der Client bekommt je Platz ein `ClientboundSetPlayerInventoryPacket`, das Inventar auf dem Server ändert sich nie. Paper hat dafür keine
Methode, deshalb sucht `PacketBar` das Paket beim Start; findet es keins, stehen die Namen als Text in der Actionbar. Der Server schickt bei
Änderungen das echte Item, darum kommen die Bilder jede Sekunde neu. Auf Java sind sie Papier mit fremdem Aussehen, sonst würde der Client
einen Block setzen. Fallen lassen und Klicks auf ein Bild bricht `DriverListener` ab.

**Bedrock:** Nur ein Wechsel des Platzes kommt sicher an. Dort wirkt ein Tipp sofort, der Fahrer bleibt auf dem leeren ersten Platz.

**`DriverGrip`:** Java meldet Rechtsklicks mit leerer Hand nicht, darum ist um den Fahrer etwas zum Klicken, außer mit dem eigenen Item in der Hand.

**Sicherung beim Hinstellen** (`VehicleBackups`): Die Wurzel eines Fahrzeugs speichert Paper erst mit ihrem Chunk, oft Minuten später; die Spielerdatei
ohne das Item kann früher gespeichert sein. Wird ein Item verbraucht (`Fleet#placeFrom`), kommen deshalb zuerst Ort und Item in `space_vehicle_backups`.
Danach in einem Schritt: Wurzel mit der Nummer der Sicherung, Item aus der Hand, Nummer in die Spielerdatei, Datei speichern. Die Sicherung endet, wenn die
Wurzel von der Platte geladen wird, das Fahrzeug seinen Chunk verlässt (`tick`), eingepackt (`packed`, beim Besitzer mit derselben Speicherung) oder
abgebaut wird. Lädt nach einem Start der Chunk einer Sicherung ohne ihre Wurzel, stellt `Fleet#restore` das Fahrzeug wieder hin, wenn die Spielerdatei die
Nummer hat; sonst hat der Spieler noch das Item. Ohne Datenbank wird ohne Sicherung hingestellt.

**Mit Absicht nicht vereinheitlicht:** Licht (geht von selbst an), Rammen und Schwimmen und `ShipAbility`, also was nur Raumschiffe brauchen, etwa Laderaum, Tiere und Reisen.

## Flugzeuge

Ein Flugzeug ist ein `ShipKind` mit `isPlane()`: `Ship`, `ShipFleet`, Laderaum, Items und Modelle sind dieselben wie bei den Raumschiffen, die Form ohne Pack steht in
`ship-models.json`. Anders ist nur:

- Es hat kein `VehicleAction.FLY`, und `ShipHangar.flownBy` kennt es nicht. Darum gibt es nirgends eine Reise.
- `ShipHelm` fragt den Piloten nach `PlaneStart` (Einstellung `plane-start` in `PlaneServices`). `HOVER` ist `ShipFlight.steer` wie beim UFO, `RUN_UP` rechnet `RunUp`.
  Ein weiteres Fahrzeug, das beides kann, braucht nur `ShipHelm.needsRunUp`.
- `Airspace` hält es vor der Weltgrenze und vor ungeladenen Chunks an. `RunwayView` ist der Pfeil zur Startbahn.

`RunUp`, `Airspace` und `RunwayView` sind reine Rechnung und mit zufälligen Läufen getestet (`RunUpTest`, `AirspaceTest`).

## Waffen

Wer wo getroffen werden darf, steht nur in `combat/HitRules`. Jede Waffe fragt `canHit(angreifer, ziel)` und verletzt mit `HitRules.hurt`, jeder Laser mit `hurtByLaser`, dann
gelten PvP der Welt, andere Plugins und die Party von selbst. Angreifen kann jedes Lebewesen, auch eine Wache.
Einen Strahl bis zum ersten Block oder Ziel liefert `combat/RegionRay`, er endet an der Region. Die Regeln für Spieler: [Raketen und Laser](features/vehicles.md#raketen-und-laser-des-jägers).

**Laser** haben mit `combatGear` eine eigene Schadensart (`cyberente:laser` im Datapack der Jar), die durch normale Schilde geht. Nur `hurtByLaser` benutzt sie:
Wer von dort verletzt, ob Laser Gun, Fahrzeug, Wache oder Räuber, wird vom Energieschild aufgehalten. Schutz gegen Laser in einem Anzug gehört auch dorthin.

**Bewaffnete Fahrzeuge** setzen `ArmedVehicle` um (`place()`, `forward()`, `guns()`) und nennen ein `VehicleLaser`, einen `RocketLauncher` oder beides als `VehicleTool`; ein `GunSight` zielt für
beide. Wohin die Waffen zeigen, sagt das Fahrzeug mit `aim(blick)`: ohne eigene Regel nach vorne, bis 60 Grad zur Seite. `mount(punkt)` ist der Ort der Mündung.

**Panzerwagen** ist jedes Auto mit `"turret"` in `vehicle-models.json`: `muzzle` (dort kommt der Laser heraus), `center` (x, z, darum dreht sich der Turm) und `hinge` (darum geht die
Kanone hoch und runter). Bei den Teilen steht `"turret": "base"` oder `"gun"`. `CarTurret` folgt dem Blick, `TurretPose` rechnet die Winkel, `ArmorListener` hält Schaden ab.
Mit Pack zeichnet `PackTurret` den Turm als zwei eigene Item-Displays. Sie sind „Luft“ mit dem Namen des Teils in `custom_model_data`: Ein altes Pack zeigt dort nichts und am Auto
weiter den festen Turm. Die Zahl 1 am Auto sagt dem neuen Pack, dass es den festen weglässt; ein altes Plugin schickt sie nicht.

## Strahl und Frachtboxen

- `ShipKind.beam()` gibt die Stärke (`BeamPower`: Reichweite, Tempo, Anzahl, Plätze, Boxen). Alles fragt `Ship.beam()`, dort kommen später Verbesserungen dazu.
- `ShipCargo` ist, was Schiffe über Boxen wissen müssen, `CargoShips`, was Boxen über Schiffe wissen müssen. Ein Schiff hat eine feste Nummer für seine Ladung
  (`Ship.cargoId`), sie geht mit ins Item. Die Boxen selbst stehen nie im Schiff, nur in der Datenbank.
