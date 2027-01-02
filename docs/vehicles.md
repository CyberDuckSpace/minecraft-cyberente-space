# Fahrzeuge für Entwickler

Alle Fahrzeuge (Autos, Boote, UFO, Raumschiffe, Flugzeuge) sagen auf dieselbe Weise, was sie können. Leiste, Menü, Plätze auf Bedrock und die Wörter von `/vehicle` entstehen aus dieser Liste. Alles liegt in
`vehicles/`. Für Spieler: [Fahrzeuge](features/vehicles.md).

| Paket | Inhalt |
|---|---|
| `vehicles` | was alle Fahrzeuge teilen: `Vehicle`, `Fleet`, `VehicleTools`, `/vehicle`, Menüs, `vehicle.json`; `VehicleModule` setzt alles zusammen |
| `controls` | Aktionen, Tasten, Belegungen, Leiste |
| `horn`, `engine` | Hupen, Motoren |
| `weapons` | Laser und Raketen für alle |
| `owners`, `backup` | Besitzer und Leihwagen-Zeichen, Sicherung frisch hingestellter Fahrzeuge |
| `model` | Aussehen und Maße: Modelle, Farben, wer was sieht |
| `bedrock` | Ersatzfiguren und eigene Entities für Bedrock |
| `car` | Autos und Boote |
| `ship` | Raumschiffe und Flugzeuge: Arten, Items, Landen, Parken, Autopilot |
| `ship.flight` | wie sie fliegen: Steuerung von Hand, Reise, Start und Landung der Flugzeuge |
| `ship.animals` | Tiere an Bord und der Traktorstrahl (UFO, Rettungsschiff, Frachter) |
| `ship.cargo` | Laderaum und Frachter |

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
| `VehicleBackups`, `BackupDatabase` | [Sicherung](#sicherung-beim-hinstellen) eben hingestellter Fahrzeuge gegen einen Absturz |

**Neue Aktion:** Eintrag in `VehicleAction`, Text für den Namen, ein Platz in `ControlGroup`, und das Fahrzeug nennt ein `VehicleTool` dafür:

```java
VehicleTool.of(VehicleAction.ROCKET, this::count, this::fire).when(this.rockets::isEnabled)
```

**Angebot auf Zeit:** `PARK` hat keinen Platz in `ControlGroup`. `VehicleTools` zeigt es auf dem achten Platz der Leiste, solange es da ist, und dessen Taste löst es sofort aus.

**Neues Fahrzeug:** `Vehicle` und `Fleet` umsetzen, im Konstruktor `VehicleTools` mit seiner `ControlGroup` und seinen Aktionen anlegen und die Flotte in `VehicleModule#open` anmelden.

**Mit Absicht nicht vereinheitlicht:** Licht (geht von selbst an), Rammen und Schwimmen und `ShipAbility`, also was nur Raumschiffe brauchen, etwa Laderaum, Tiere und Reisen.

## Leiste, Farbe und Töne

- **Leiste:** Der Client bekommt je Platz ein `ClientboundSetPlayerInventoryPacket`, das Inventar auf dem Server ändert sich nie. Paper hat dafür keine Methode, deshalb sucht `PacketBar` das Paket beim
  Start; findet es keins, stehen die Namen als Text in der Actionbar. Der Server schickt bei Änderungen das echte Item, darum kommen die Bilder jede Sekunde neu. Auf Java sind sie Papier mit fremdem
  Aussehen, sonst würde der Client einen Block setzen. Fallen lassen und Klicks auf ein Bild bricht `DriverListener` ab.
- **Bedrock:** Nur ein Wechsel des Platzes kommt sicher an. Dort wirkt ein Tipp sofort, der Fahrer bleibt auf dem leeren ersten Platz.
- **`DriverGrip`:** Java meldet Rechtsklicks mit leerer Hand nicht, darum ist um den Fahrer etwas zum Klicken, außer mit dem eigenen Item in der Hand.
- **Farbe:** Die 16 stehen in `CarColors`, für jede braucht das Resource Pack seine Modelle.
- **Hupe** legt `VehicleTools` an. Hat ein einzelnes Fahrzeug eine eigene (`ownHorn`, etwa aus `/give`), geht sie vor.
- **Töne, die mitfahren,** hängen über `VehicleSound` am Fahrer, nie am Sitz: Der ist stumm (`setSilent`), und Java-Clients spielen nichts ab, was an einer stummen Entity hängt. Der Server merkt davon nichts,
  `VehicleSoundTest` prüft es. Wer den Fahrer nicht sieht (`/vanish`), hört den Ton am Ort des Fahrzeugs. Einmalige Töne (Einsteigen, Landen, Laderaum) bleiben am Ort. Auf Bedrock hängt Geyser den Ton
  ab dem Stand vom 30.11.2026 an den Fahrer, ältere spielen ihn dort ab, wo das Fahrzeug gerade war.
- **Motor:** kein Dauerton. Etwa jede Sekunde startet ein kurzer Ton, der den letzten überblendet. Neue Art: Eintrag in `EngineKind`, dazu der Sound im Resource Pack.

## Sicherung beim Hinstellen

Paper speichert die Wurzel eines Fahrzeugs erst mit ihrem Chunk, oft Minuten später; die Spielerdatei ohne das Item kann früher gespeichert sein. Wird ein Item verbraucht (`Fleet#placeFrom`), kommen deshalb
zuerst Ort und Item in `space_vehicle_backups`. Danach in einem Schritt: Wurzel mit der Nummer der Sicherung, Item aus der Hand, Nummer in die Spielerdatei, Datei speichern.

- **Ende:** wenn die Wurzel von der Platte geladen wird, das Fahrzeug seinen Chunk verlässt (`tick`), eingepackt (`packed`, beim Besitzer mit derselben Speicherung) oder abgebaut wird.
- **Nach einem Absturz:** Lädt der Chunk einer Sicherung ohne ihre Wurzel, stellt `Fleet#restore` das Fahrzeug wieder hin, wenn die Spielerdatei die Nummer hat; sonst hat der Spieler noch das Item.
- Ohne Datenbank wird ohne Sicherung hingestellt.

## Flugzeuge

Ein Flugzeug ist ein `ShipKind` mit `isPlane()`: `Ship`, `ShipFleet`, Laderaum, Items und Modelle sind dieselben wie bei den Raumschiffen, die Form ohne Pack steht in `ship-models.json`. Anders ist nur:

- Es hat kein `VehicleAction.FLY`, und `ShipHangar.flownBy` kennt es nicht. Darum gibt es nirgends eine Reise.
- `ShipHelm` fragt den Piloten nach `PlaneStart` (Einstellung `plane-start` in `PlaneServices`). `HOVER` ist `ShipFlight.steer` wie beim UFO, `RUN_UP` rechnet `RunUp`. Ein weiteres Fahrzeug, das beides kann,
  braucht nur `ShipHelm.needsRunUp`.
- `Airspace` hält es vor der Weltgrenze und vor ungeladenen Chunks an. `RunwayView` ist der Pfeil zur Startbahn.

`RunUp`, `Airspace` und `RunwayView` sind reine Rechnung und mit zufälligen Läufen getestet (`RunUpTest`, `AirspaceTest`).

## Waffen

Wer wo getroffen werden darf, steht nur in `combat/HitRules`. Jede Waffe fragt `canHit(angreifer, ziel)` und verletzt mit `HitRules.hurt`, jeder Laser mit `hurtByLaser`, dann gelten PvP der Welt, andere Plugins
und die Party von selbst. Angreifen kann jedes Lebewesen, auch eine Wache. Einen Strahl bis zum ersten Block oder Ziel liefert `combat/RegionRay`, er endet an der Region. Die Regeln für Spieler:
[Bordwaffen](features/combat.md#bordwaffen).

- **Laser** haben mit `combatGear` eine eigene Schadensart (`cyberente:laser` im Datapack der Jar), die durch normale Schilde geht. Nur `hurtByLaser` benutzt sie: Wer von dort verletzt, wird vom Energieschild
  aufgehalten. Schutz gegen Laser in einem Anzug gehört auch dorthin.
- **Bewaffnete Fahrzeuge** setzen `ArmedVehicle` um (`place()`, `forward()`, `guns()`) und nennen ein `VehicleLaser`, einen `RocketLauncher` oder beides als `VehicleTool`; ein `GunSight` zielt für beide. Wohin die
  Waffen zeigen, sagt das Fahrzeug mit `aim(blick)`: ohne eigene Regel nach vorne, bis 60 Grad zur Seite. `mount(punkt)` ist der Ort der Mündung.
- **Panzerwagen** ist jedes Auto mit `"turret"` in `vehicle-models.json`: `muzzle` (dort kommt der Laser heraus), `center` (x, z, darum dreht sich der Turm) und `hinge` (darum geht die Kanone hoch und runter). Bei
  den Teilen steht `"turret": "base"` oder `"gun"`. `CarTurret` folgt dem Blick, `TurretPose` rechnet die Winkel, `ArmorListener` hält Schaden ab.
- **Turm mit Pack:** `PackTurret` zeichnet ihn als zwei eigene Item-Displays. Sie sind „Luft“ mit dem Namen des Teils in `custom_model_data`: Ein altes Pack zeigt dort nichts und am Auto weiter den festen Turm.
  Die Zahl 1 am Auto sagt dem neuen Pack, dass es den festen weglässt; ein altes Plugin schickt sie nicht.

## Strahl und Frachtboxen

- `ShipKind.beam()` gibt die Stärke (`BeamPower`: Reichweite, Tempo, Anzahl, Plätze, Boxen). Alles fragt `Ship.beam()`, dort kommen die Stufen dazu.
- `ShipCargo` ist, was Schiffe über Boxen wissen müssen, `CargoShips`, was Boxen über Schiffe wissen müssen. Ein Schiff hat eine feste Nummer für seine Ladung (`Ship.cargoId`), sie geht mit ins Item. Die Boxen
  selbst stehen nie im Schiff, nur in der Datenbank.

## Wer was sieht

Jeder sieht dasselbe Auto so gut, wie sein Spiel es kann. Der Server entscheidet pro Spieler (`CarViewers#viewOf`); fahren, treffen und speichern macht immer er, keine Mod ist nötig.

| Spieler | sieht | Entity |
|---|---|---|
| Java ohne Pack | Blöcke | `BlockDisplay` |
| Java mit Pack | Modell aus dem Pack | `ItemDisplay` mit Item-Modell `cyberente:car_<…>` |
| Java mit Mod | dasselbe Modell mit drehenden und lenkenden Rädern, auch ohne Pack | dasselbe `ItemDisplay` |
| Bedrock (Geyser) | Modell aus dem Pack, Räder und Maul bewegen sich nicht | unsichtbarer Rüstungsständer mit dem Item auf dem Kopf |
| Bedrock mit [`bedrockCars`](configuration/vehicles.md#kampfauto-auf-bedrock) | nur das Kampfauto: bewegtes Modell | [eigene Entity](#eigene-entity-für-bedrock) |

Ein Modell kann in `vehicle-models.json` mit `"pack": "7.2.0"` sagen, ab welchem Pack es da ist. Mit einem älteren sieht Java Blöcke und Bedrock ein Rennboot.

`<…>` ist die Farbe beim klassischen Auto, sonst `<modell>_<farbe>`.

### Java-Mod

Das [Java-Addon](https://github.com/CyberDuckSpace/minecraft-cyberente-java-addon) registriert den Kanal `cyberente:cars`. Der Server schickt darüber nichts und zeigt dann das `ItemDisplay` auch ohne Pack. Die Mod
bringt eine Kopie der Modelle mit, mit Pack gelten die des Packs. Räder, Lenkung und Neigung leitet sie aus Weg und Drehung (`left_rotation`) ab. Damit das so bleibt:

- Item-Modelle heißen `cyberente:car_…`, Reifen haben die Textur `cyberente:item/car/tire`, vorne ist -Z.
- Item-Definitionen bestehen nur aus `model`, `composite` und `range_dispatch`.
- Nach Änderungen an den Autos im Pack in der Mod `scripts/copy_car_assets.py` ausführen.

### Maul des Kampfautos

Das Zubeißen (`BiteAnimation`) dauert 16 Ticks, der Schaden kommt im 5. Der Server schickt nur eine Zahl, das Pack hat für jede ein Modell. Eine Mod kann ihre eigene Animation starten, sobald die Zahl von 0 auf
mehr springt.

| Zahl | Tick | Maul |
|---|---|---|
| 0 (oder keine) | sonst | zu, am Auto |
| 0,05 / 0,1 | 1–2 / 3 | reißt auf |
| 0,2 | 4 | weit offen, schießt vor |
| 1 | 5, 8, 9 | zu, ganz draußen (0,7 Blöcke) |
| 0,95 | 6–7 | draußen, halb offen (kaut) |
| 0,86 bis 0,29 | 10–14 | zu, zieht sich zurück; die Zahl ist, wie weit es draußen ist |

### Bedrock

Das Resource Pack liefert Geyser aus, mit Modellen, Animationen und bewegten Knochen. Behavior Pack und Skripte des Bedrock-Addons gehen nicht, sie laufen nur auf einem Bedrock-Server. Ob ein Spieler das Addon hat,
sagt der Client nicht.

### Eigene Entity für Bedrock

[Einschalten und Grenzen](configuration/vehicles.md#kampfauto-auf-bedrock).

- **Erweiterung** (`src/geyser`): meldet nur Entity und Eigenschaften an. Geyser fragt danach, bevor ein Plugin läuft, deshalb ein eigenes Jar.
- **Plugin** (`GeyserEntities`): Auf dem Sitz reitet zusätzlich eine leere Textanzeige mit (`BedrockCarEntity`). Geyser macht daraus in `ServerSpawnEntityEvent` das Auto. Der Rüstungsständer taugt dafür nicht: Er
  ist unsichtbar, das Auto wäre es dann auch.
- **Rückfall:** Den Rüstungsständer blendet das Plugin je Spieler erst aus, wenn Geyser ersetzt hat. Nach dem ersten Fehler bekommen ihn alle zurück, und im Log steht eine Warnung. Wer das Pack nicht hat
  (`BedrockPacks` in Core), behält das alte Aussehen.
- **Eigenschaften:** `color` (Platz in `CarColors.NAMES`), `speed` (halbe Blöcke je Sekunde, minus = rückwärts), `driven`, `dark`, `braking`, `bite`. Ein Paket gibt es nur beim Wechsel. Die Lenkung rechnet der Client
  aus der Drehung. Die Namen stehen in Erweiterung, `BedrockCar`, Pack und Addon gleich.
- **Geyser 3** lädt die Erweiterung nicht mehr (`api` in `extension.yml`).

### Turm auf Bedrock

Der Turm des Panzerwagens ist Teil des Modells am Rüstungsständer. Wohin er zeigt, sagt `BedrockSignal` mit demselben linken Bein wie bei den Lichtern.

- Winkel um X = Drehung nach rechts ÷ 2 (0 bis 179), um Y = Neigung nach unten + 46 (1 bis 66), beides + 0,5. Beides 0: Turm zeigt nach vorne. Um Z steht weiter der Zustand.
- Beim Drehen ein Paket alle zwei Ticks (`AIM_TICKS`), im Stand keins, nur für Bedrock-Spieler in der Nähe. Dazwischen dreht das Pack weiter. Das Item wird nie neu geschickt.
- Der Turm steht auf 2 Grad genau, der Schuss fliegt genau. Ein altes Pack beachtet die Winkel nicht und zeigt ihn nach vorne. Zahlen nur zusammen mit `scripts/bedrock_turret.py` im Pack ändern.

### Lichter auf Bedrock

Das Modell am Rüstungsständer weiß nicht, ob jemand fährt, bremst oder wie dunkel es ist. `BedrockSignal` sagt es ihm mit dem linken Bein des Ständers, das niemand sieht. Geyser macht aus dessen Winkel `q.skin_id`, das
Pack liest sie dort (`docs/development.md` im Pack).

- Winkel um Z = Zustand × 10 + 5 Grad, bei 0 kein Winkel. Zustand = Summe aus 1 (Fahrer), 2 (dunkel), 4 (bremst).
- Autos und Boote (`CarLights`): dunkel ab Lichtstufe 7, wieder hell ab 10, gefragt zweimal je Sekunde. Bremslichter bleiben mindestens 6 Ticks an. Raumschiffe melden nur den Piloten.
- Ohne Fahrer ist der Zustand ab dem nächsten Tick 0. Ein Paket gibt es nur beim Wechsel und nur für Bedrock-Spieler.
- Ein altes Pack beachtet das Bein nicht. Ein neues lässt ohne diese Angabe alles aus, was einen Fahrer braucht.
- Die Lichter sind im Pack seit 4.1.1 aus.
