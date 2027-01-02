# Quakenburg

Die Stadt der Enten auf der Erde: bunte Fachwerk- und Giebelhäuser um einen Teich, Rathaus mit Uhrturm, Markt, Werkstatt und Hafen, alles geschützt.
Die Tabellen unten sind der Vertrag zwischen Resource Pack und Space und zwischen den Teilen der Stadt; wer etwas daran ändert, ändert sie hier zuerst.

[Alle Funktionen](../features.md) · Schalter: [`duckTown`](../configuration/switches.md#stations) · Befehl: [`/bases quakenburg`](stations.md#menü-einer-basis)

Eine fertige Stadt bleibt beim Ausschalten stehen und geschützt. Bewohner, Warp und Angebote fragen den Schalter deshalb selbst.

## Bauen

Ist die Erdstation fertig und der Schalter an, sucht `TownSiting` einmal den Platz, 136 bis 520 Blöcke von der Station. Die Stadt ist rund mit 50 Blöcken
Radius, dazu 8 Blöcke Übergang ins Gelände. Ein Platz zählt nur, wenn alles stimmt:

1. Er liegt in der Weltgrenze und außerhalb jeder geschützten Zone, ohne Fluss, Meer, Strand, Sumpf oder Gebirge. Flache Biome kommen vor Wäldern.
2. Kein Chunk davon wurde länger als eine Minute besucht (`getInhabitedTime`, alle Spieler zusammen).
3. Von der Oberfläche bis 6 Blöcke unter dem Boden liegt nur, was dort von selbst wächst oder liegt (`TownGround`, eine Liste des Erlaubten). Ein einziger
   anderer Block, auch eine Werkbank oder Fackel, schließt den Platz aus.

Vor dem ersten Block prüft sie Punkt 3 noch einmal. Findet sie nichts, gibt es keine Stadt, eine Warnung im Log und beim nächsten Start einen neuen Versuch. Dörfer des
Spiels zählen als gebaut. Der Platz steht als `quakenburg_town` in der Welt, ab da ist er geschützt; ein Neustart mitten im Bau baut dort weiter.

**Straße** (`town/road/`): vom Rand der Station zum nächsten Tor, zu Fuß ohne Stufe über einen Block. Sie bleibt bis zu 56 Blöcke neben der geraden Linie,
4 Blöcke weg von allem, was jemand gebaut haben kann, und ändert keinen Block von Station und Stadt.

1. Zuerst folgt sie dem Gelände, wie es ist: Sie ändert nur die oberste Schicht des Bodens, über Wasser liegt eine Holzbrücke.
2. Führt so kein Weg hin (Klippen), wird sie bis zu 12 Blöcke tief eingeschnitten oder auf Erde oder einer Brücke erhöht, aber nie neben Wasser, Lava oder
   Kellern eingeschnitten.

Terrakotta zählt nur in Badlands als Boden, Korallen nur im Meer (`TownNature`). Außerhalb der Zonen ist die Straße nicht geschützt. Gibt es keinen Weg, etwa
hinter einer langen Mauer, steht es im Log, und es bleibt der Warp `quakenburg`; der nächste Start versucht es wieder.

**Was wo steht** (`town/build/`, Mittelpunkt 0/0, Norden oben):

| Teil | Klasse | Wo |
|---|---|---|
| schiefe Häuser | `HouseShape`, `HouseRoof` | Häuser 2, 5, 7, 9, 10, 12 bis 15: gelehnt, spitz, einseitig oder oben breiter, mit krummem Schornstein |
| Bäckerei, Gummistiefel, Friseur „Federschnitt“ | `Shop`, `ShopKit`, `Picture` | Häuser 1, 6 und 11, jedes mit einer großen Figur auf dem Dach |
| Rohrpost | `TubePost` | hinter den Häusern im Süden mit Bogen über die Straße; Werkstatt – Rathaus – Häuser 11 und 14 – Kiosk |
| Teichbahn | `CableCar` | Türme bei -20/4 und 19/4 mit Leiter und Glocke, siehe [Teichbahn](#teichbahn) |
| Schornstein der Werkstatt | `WorkshopKit` | hinter der Werkstatt, sein Rauch steigt hoch |
| Kiosk „Quakenburger Bote“, Musikbühne, Bänke, Wäscheleinen | `TownLife` | Rathausplatz -8/-19, Wiese 17/11, um Teich, Markt und Hafen, über der Südstraße und im Garten 20/31 |

**Ladepad:** Mit `battery` wird ein Bodenblock vor der Werkstatt zum [Ladepad](tools.md#akku-und-abnutzung), abseits der Wege und Orte
(`TownBlueprint.padFloors`, `TownPad`), auch in einer schon fertigen Stadt, einmal je Welt.

**Upgrade-Bank:** Mit `suitModules` kommt sie in die Werkstatt, zwischen Werkbank und Kessel oder an eines der Fenster (`TownBlueprint.benches`, `TownBench`), einmal
je Welt und auch in eine schon fertige Stadt: nur wo der Boden wie gebaut ist und darüber Luft. Ihr eigenes Aussehen braucht Pack 6.4.0, vorher sieht sie aus wie auf dem Mond.

**Nachrüsten:** Fertige Städte aus 2.7.0 bekommen die Teichbahn einmal nach (`TownRefit`, Merker `quakenburg_cable_car` an der Welt). `CableCar.refits` nennt die Teile:
zwei Kabinen aus Blöcken weg, je Station Leiter, Glocke und Zäune dazu. Städte bis 3.1.0 bekommen danach die Vorsprünge (`CableCar.ledges`, `quakenburg_cable_ledge`) und die
Briefkästen (`LetterBoxes`, `quakenburg_letter_boxes`). Jeder Schritt läuft einmal je Welt. Ein Teil wird nur im Ganzen geändert und nur, wenn jeder Block noch wie gebaut ist; sonst bleibt es, und im Log
steht eine Warnung. Hängt noch eine alte Kabine im Weg, fährt die Gondel nicht, bis ein Admin sie mit `/build` abbaut.

**Briefkästen** hängen an 15 Häusern: ein leeres gemeißeltes Bücherregal auf einem Zaun. Früher waren es Bienenstöcke, an denen InteractionVisualizer Honig anzeigte.

`TownDraft.add` setzt nur, wo noch nichts ist, und bricht sonst ab: So schneidet nichts Neues in etwas Altes. Alles ist
ein eigener Entwurf; nichts darf eine bekannte Entenstadt nachbauen oder darauf anspielen.

## Orte

`town/Towns` kennt die fertigen Städte: `onReady` meldet jede einmal je Start auf der globalen Region, auch bei ausgeschaltetem Schalter. `TownPlace.at(spot)`
macht aus einem Ort des `TownLayout` eine Stelle in der Welt. Mittelpunkt und Boden der Stadt sind im Layout 0/0/0, Norden ist oben.

| Art (`TownLayout.Kind`) | Was dort ist | Namen | An Wegen |
|---|---|---|---|
| `HOME` | im Haus | `home_<n>` | ja, durch die Tür |
| `DOOR` | vor dem Haus mit derselben Nummer | `door_<n>` | ja |
| `STALL` | hinter einem Marktstand, Blick zur Kundschaft | `stall_<n>` | ja |
| `JETTY` | Kante eines Stegs, der nächste Schritt geht ins Wasser | `jetty_<n>` | ja |
| `SWIM` | im Wasser von Teich, Kanal und Hafen | `swim_<n>` | ja, schwimmend |
| `HARBOUR` | am Kai | `harbour_<n>` | ja |
| `HALL` | vor dem Rathaus, Platz der Bürgermeisterin | `hall` | ja |
| `WORKSHOP` | vor der Werkstatt, Platz des Erfinders | `workshop` | ja |
| `BANK` | auf dem Rathausplatz, Platz der Bank-Ente | `bank` | ja |
| `TOUR` | Halt der Führung, in ihrer Reihenfolge | `tour_<ort>` | ja |
| `REPAIR` | vor etwas, das kaputtgehen kann | `repair_clock`, `repair_pump`, `repair_crane` | ja |
| `HIDE` | Versteck, für Spieler zu Fuß erreichbar | `hide_<n>` | nein |
| `LETTER_BOX` | Briefkasten, der Block selbst | `letter_box_<n>` | nein |
| `BUOY` | Boje; je zwei sind ein Tor, das letzte liegt hinter dem Start ([Teichrennen](#teichrennen)) | `buoy_<n>` | nein |
| `CROSSING` | nur Ecke oder Kreuzung der Wege | `way_<n>` | ja |

Wege (`Way`) sind gerade und gehen in beide Richtungen: `WALK` zu Fuß, `SWIM` im Wasser, `DOOR` durch eine Haustür. Türen öffnen sich nicht von selbst.
Namen von Orten haben `_` und keinen Punkt, sonst hält `MessagesTest` sie für Texte.

## Rollen

`town/residents/ResidentRole`, das Zeichen dazu ist ein `NpcMarker` wie bei den [Figuren der Stationen](stations.md#zeichen-über-dem-kopf). `RoleActions` führt aus, was ein Klick bewirkt: Jeder Teil trägt mit `set` seine Aktion ein. Mit `before` kommt etwas davor, das nur manche Spieler betrifft: Gibt es `false` zurück, ist das Nächste dran. Hat niemand etwas zu tun, sagt die Ente nur einen Satz.

| Rolle | Wer | Zeichen über dem Kopf |
|---|---|---|
| `CITIZEN` | alle anderen | – |
| `SHOP` | Händler am Markt | `town/marker/shop` |
| `MISSIONS` | Bürgermeisterin Mathilde | `town/marker/missions` |
| `WORKSHOP` | Professor Zahnrad | `town/marker/workshop` |
| `BANK` | Kasimir. Er öffnet, was `/bank` von Core öffnet; ohne Geld, Bank oder Recht sagt er nur einen Satz (`BankCounter`) | `town/marker/bank` |
| `HARBOUR` | Hafenmeister | `town/marker/harbour` |
| `GUIDE` | Fridolin | `town/marker/guide` |

## Bewohner

Einundzwanzig Enten, drei davon mit [Küken](#küken). Die Liste mit Rolle, Kleidung und Lieblingsorten ist `Townsfolk`. Ein bis drei Sätze je Ente stehen unter `town.resident.<name>.lines`.

- **Tag und Nacht:** Wer einen Posten hat (Rathaus, Bank, Werkstatt, Hafen, Markt, Fridolin), bleibt dort, damit man ihn immer findet. Die zwölf anderen laufen und
  schwimmen tagsüber zwischen Orten ihrer Lieblingsarten, je Ort eine Ente. Nachts sitzen alle, die zwölf vor ihrer Haustür. In die Häuser gehen sie erst mit der
  zweiten Version.
- **Aufbau:** Ein unsichtbares Huhn trägt Körper, Kleidung und Zeichen als `ItemDisplay` und ist zugleich das, was man anklickt. Zusammen sind es
  70 Entities, 3 je Führung und [die Küken](#küken), solange jemand in der Nähe ist.
- **Bedrock** zeigt keine `ItemDisplay`s. Mit dem Bedrock-Pack ab 7.0.0 steht an den Füßen der Ente ein unsichtbarer Rüstungsständer, der die ganze Ente als Modell trägt, dazu einer mit dem
  Zeichen und ein `TextDisplay` mit dem Namen (`BedrockDuck`). Die Version weiß Core von Geyser auf demselben Server. Wer das Laden des Packs ablehnt, sieht nur den Namen: Das sagt Geyser nicht.
- **Ohne passendes Pack** ist die Ente auf Java und Bedrock ein gewöhnliches Huhn mit Namen (`PlainDuck`). Huhn und Bedrock-Ente gibt es nur, solange jemand in der Nähe sie braucht (`SpareFigure`).
- **Bewegung:** `DuckWalk` rechnet den Weg auf den geraden Wegen des Layouts, das Huhn folgt ihm ohne Schwerkraft und Kollision. Kein Pathfinder: Ecken und Steine halten
  niemanden auf, und auf Folia geht es genauso. Die Bilder der Bewegung laufen nur, solange jemand die Ente sieht.
- **Nichts bleibt übrig:** Keine Ente wird gespeichert. Jede trägt die Kennung dieses Starts (`cyberente:town_resident`); was eine andere hat, verschwindet beim Laden.
  `Residents` sieht jede Sekunde nach, wer fehlt, etwa nach dem Laden eines Chunks.

## Küken

Drei Mütter, erkennbar am Strickschal: Hedda mit vier gelben, Wiebke mit drei braunen und Greta mit vier aprikosenfarbenen Küken. Sie wachsen nicht und vermehren sich nicht.

- **In der Reihe:** Die Mutter merkt sich die letzten Blöcke ihres Wegs (`Trail`), jedes Küken geht genau dort, das erste 1 Block hinter ihr, die anderen je 0,62 weiter. So kommen sie um
  Ecken, über Brücken und ins Wasser, ohne etwas zu suchen. `ChickRow` rechnet das ohne Server.
- **Kehrt sie um,** warten sie, treten zur Seite, wo Platz ist, und reihen sich ein, wenn sie vorbei ist. Auf schmalen Stellen läuft sie zwischen ihnen durch.
- **Nachts** sitzen sie um sie herum vor der Haustür. So fangen sie auch an.
- **Klick:** Das Küken piepst (der Quak-Laut, viel höher; ohne Pack das Huhn), die Mutter wartet so lange. Im Gehen und Schwimmen hört man es nur.
- **Von selbst** piepst tagsüber alle 40 bis 100 Sekunden eins aus der Reihe (`PeepTimer`), deutlich leiser als nach einem Klick.
- **Entities:** Körper gibt es nur, solange jemand die Mutter sieht, und 10 Sekunden länger (`Brood`): je Küken ein unsichtbares Huhn und ein `ItemDisplay`, dazu ein Rüstungsständer, wenn ein
  Bedrock-Spieler mit Pack da ist, und ein Küken des Spiels, wenn jemand ohne Pack da ist. Mit vier Küken sind das 8 bis 16, mit dreien 6 bis 12, ohne Zuschauer keins.
- **Folia:** Die Mutter rechnet auf ihrer Region die Plätze aus, jedes Küken geht auf seiner eigenen dorthin. Geht die Mutter verloren, verschwinden sie von selbst.

## Fridolin

Er grüßt einmal je Besuch, wer zu Fuß in die Stadt kommt; ein neuer Besuch beginnt nach fünf Minuten woanders. Abschalten kann das jeder für sich in seinem Menü oder mit
`/bases quakenburg guide off` (`Setting` `town-guide`). Bedrock bekommt den Befehl geschrieben statt eines Knopfs im Chat.

Für eine Führung läuft eine eigene Kopie los, die nur dieser Spieler sieht; den am Teich sieht er so lange nicht. Die Halte sind die Orte der Art `TOUR` in ihrer Reihenfolge, die Texte
stehen in `TourStop`. Ab 6 Blöcken Abstand wartet er, ruft alle 8 Sekunden und gibt nach einer Minute auf.
Ein Rechtsklick auf ihn überspringt den Halt, ein Schlag bricht ab (Bedrock: Tippen zeigt beides zur Auswahl). Vor beidem fragt er nach. Den nächsten Halt merkt sich `TourMemory` am Spieler (`town_tour`): Ab der zweiten Führung wählt man, ob es dort weitergeht, von vorn oder bei einem
anderen Halt. Höchstens acht Führungen laufen gleichzeitig.

## Teichbahn

Kostenlos über den Teich, 32 Blöcke in 12 Sekunden. Code: `town/cable/`.

- **Rufen:** Rechtsklick auf ein Schild unten am Turm oder auf die Glocke oben. Ist die Gondel unterwegs, merkt sie es sich und kommt danach.
- **Fahren:** Klick auf die Gondel, vier Plätze. 4 Sekunden nach dem Ersten geht es los, voll nach einer. Drüben steigen alle auf den Vorsprung neben der Gondel aus.
- **Nie im Wasser:** Wer unterwegs aussteigt oder sie verliert (`/kill`, Schalter aus), steht auf dem näheren Bahnsteig. Wer dabei den Server verlässt oder beim Stopp darin sitzt,
  merkt sich seinen Bahnsteig (`cable_car_exit` am Spieler) und steht beim Wiederkommen dort. Tote und Teleportierte bleiben, wo sie sind (`RiderExits`).
- **Vorsprung:** An beiden Stationen führt vom Bahnsteig ein Steg neben die Gondel, zwei Blöcke breit und oben offen, auch für Größere. Ein Klick auf Zaun oder Tor genügt zum Einsteigen.
- **Enten:** Jeder Sitz hat einen Platz auf dem Boden (`GondolaModel.companion`). Das Aufzieh-Entchen fährt dort mit; später nehmen ihn auch Haustiere (`CableCars.companionPlace`).
- **Aufbau:** Ein unsichtbares Schwein ohne Schwerkraft trägt die Gondel aus `BlockDisplay`s (`GondolaModel`, ohne Pack), vier weitere sind die Sitze, eine `Interaction` nimmt die Klicks an.
  Bedrock zeigt keine `BlockDisplay`s: Dort sitzt jeder in einer eigenen Lore, die nur Bedrock sieht.
- **Unsichtbare** (`/vanish`) können weder rufen noch einsteigen: Die Gondel würde sie verraten.
- **Takt:** `CableTrip` und `CableMotion` rechnen ohne Server. Die Gondel gibt es nur, solange ihre Station geladen ist. Steht etwas im Weg, bleibt sie stehen und lässt alle aussteigen.
- **Nichts bleibt übrig:** Gondel und Tafel werden nicht gespeichert und tragen die Kennung dieses Starts (`TownFixtures`, `cyberente:town_fixture`).

## Quak-Klicker

Neben dem ersten Steg schwebt ein großer Keks (`town/clicker/QuackClicker`), auch in Städten, die schon stehen.

- **Schlagen** (Bedrock: antippen): ein Teichkeks mehr. Die Zahl steht über der Hotbar, alle 100 klingelt es.
- **Nur eine Zahl:** Ins Inventar kommt nichts. Sie steht am Spieler (`quack_clicker`), also je Server.
- **Bedrock** sieht einen kleinen Keks, ein Pack braucht es nicht.

## Teichrennen

Mit dem Entenboot allein auf Zeit, als Mission oder gegeneinander. Code: `town/pond/`.

- **Wo:** Hafenmeister Fiete, Fridolins Menü oder `/bases quakenburg race`. Dafür reicht `duckTown`, der Schalter `races` ist egal.
- **Strecke** (`PondCourse`): Tor 1, 2, 3 in den Hafen, über 2 und 1 zurück, um die Entenstatue (letztes Bojenpaar) und wieder durch Tor 1 ins Ziel. Von welcher Seite man durch ein Tor fährt, ist egal.
- **Wohin als Nächstes** (`PondView`): ein großer Pfeil vor dem Spieler (nur Java), ein Schild über dem nächsten Tor, grüne Funken auf den Bojen und oben eine Leiste mit Pfeil, Tor, Runde und Zeit.
  Alles sieht nur der Fahrer selbst.
- **Gegeneinander:** bis zu 8, 1 bis 3 Runden, mit Einsatz. Warteraum, Countdown, Topf, Ergebnis und Rückweg sind die der [Autorennen](races.md), nur der Ort (`PondGround`) ist ein anderer.
  Boote stoßen nicht zusammen, deshalb passen mehrere Rennen auf den Teich.
- **Entenboot** (`duckboat`): in `vehicle-models.json` mit `"town": true`, gibt es nur geliehen, als Item und im Shop nicht. Fährt 29 km/h. Das Modell hat das Pack ab 7.2.0; mit einem älteren
  sieht Java Blöcke und Bedrock ein Rennboot.

## Bestzeiten

Jede Runde auf dem Teich zählt, je Spieler die beste. Sie stehen neben der [Strecke der Autorennen](races.md) in `space_race_times`, unter der Kennung `quakenburg_pond_2`
(`town/times/PondTimes`; `…_1` war die kürzere Strecke ohne Rückweg). Wer eine Boje versetzt, zählt sie hoch, dann beginnen die Zeiten von vorn. Die fünf besten zeigt eine Tafel am Steg des Rennens und der Knopf „Bestzeiten“
im Menü des Teichrennens. Der Schalter `races` ist dafür egal.

## Missionen

Mathilde hat sieben Missionen (Stufen und Coins: [alle Missionen](missions.md#alle-missionen)). Sie brauchen die fertige Stadt, `duckTown` und
`missions`. Code: `town/missions/`, die Orte kommen aus dem `TownLayout`.

| Mission | Was man tut | Coin-Item |
|---|---|---|
| Teekränzchen | Seerosentee und Teichkekse vom Markt bringen, halb und halb | 5 |
| Gästehaus | Daunenkissen und Schilfkörbe vom Markt bringen, halb und halb | 8 |
| Pakete für Quakenburg | Paket bei einer Ente abholen, einer anderen bringen: Markt, Hafen, Werkstatt, Rathaus. Ein Klick genügt; das Paket gilt nur für diesen Schritt | 10 |
| Briefe austragen | Mathilde gibt Briefe mit. Der richtige Briefkasten glitzert, ein Rechtsklick wirft den Brief ein. Wer seine Briefe verliert, bekommt bei ihr neue | 10 |
| Glitzerfedern suchen | Eine Feder nach der anderen finden. Über der Hotbar steht eiskalt bis heiß. Nur wer sucht, sieht sie | 15 |
| Teichrennen | Am ersten Steg liegt ein geliehenes [Entenboot](#teichrennen), der Bug zeigt zum ersten Tor. Dort läuft die Zeit los. Zu langsam heißt nur: noch einmal. Danach steht man wieder am Steg | 15 |
| Es klemmt und klappert | Uhr, Pumpe und Kran reparieren. Rechtsklick in 5 Blöcken Umkreis, jedes Mal 2 Messingzahnräder, 1 Kupferfeder, 1 Uhrwerk | 10 |

- **Zeit im Rennen:** Länge der Strecke durch 3 Blöcke je Sekunde, jede weitere Runde der Stufe 0,5 schneller, höchstens 4. Ein Boot schafft rund 8, in den Kurven weniger.
- **Weg zum Paket:** Kompass und Seitenleiste führen zum ersten Platz der Ente (`stall_1`, `harbour_1` …), am Markt nimmt es jeder Händler.
- **Andere Städte:** Die Briefe brauchen nur Orte der Art `LETTER_BOX` im `TownLayout` (`LetterTask`, Art `town_letters`).
- Boot, Feder und Paket werden nicht gespeichert. Wer geht oder abbricht, bei dem verschwinden sie; beim Weitermachen sind sie wieder da.

## Waren

Gruppe „Entenmarkt“ in der [`shop.json`](../configuration/shop.md), Station `quakenburg`; ein Klick auf einen Händler (`SHOP`) öffnet sie mit dem Schalter `shop`. Preise:
[Entenmarkt](../economy.md#alle-preise). Vega kauft keine Ware zurück, Rezepte gibt es nicht. Teichkekse kann man essen, auch satt
(2 Hunger); ältere werden beim ersten Rechtsklick dazu.

| Ware | `item` |
|---|---|
| Seerosentee | `water_lily_tea` |
| Teichkekse | `pond_biscuits` |
| Daunenkissen | `pillow` |
| Schilfkorb | `reed_basket` |
| Messingzahnrad | `brass_gear` |
| Kupferfeder | `copper_spring` |
| Uhrwerk | `clockwork` |

## Werkstatt

Ein Klick auf Professor Zahnrad zeigt, was gerade an ist (`town/workshop/`). Ein Paket für ihn kommt zuerst; ist nichts an, sagt er nur einen Satz.

| Angebot | Nur mit | Was dahinter steckt |
|---|---|---|
| Upgrade-Bank | `suitModules` | die [gewöhnliche Bank](suit.md#upgrade-bank), auch wenn der Block fehlt |
| Geräte reparieren | `battery` | die [Reparatur der Bank](tools.md#akku-und-abnutzung) zum selben Preis, nur die Geräte, die abgenutzt sind |
| Fahrzeuge umlackieren | Geld und ein Fahrzeug-Schalter | eingepackte Autos, Boote, UFOs, Schiffe und Flugzeuge aus dem Inventar, 16 Farben, [10 Coins](../economy.md#alle-preise) je Stück. Ladung, Stufen und eigener Name bleiben |
| Erfindungen bauen | `shop` | Teile gegen Erfindung, ohne Coins |

- **Nie bezahlt und nichts bekommen:** Beim Umlackieren liegt das Fahrzeug selbst als Bestellung in der Kasse des Shops (`ShopTill`), gekauft wird das lackierte. Teile und Erfindung tauschen in einem
  Schritt den Platz im Inventar.
- Geliehenes aus Missionen wird nicht umlackiert.

## Erfindungen

`town/inventions/`, `/give <spieler> cyberente:<id>`. Sie gehören zu `duckTown` und gehen in allen Welten außer der Rennwelt.

| Erfindung | `<id>` | Was sie kann | Teile |
|---|---|---|---|
| Federleicht-Schirm | `feather_umbrella` | in der Haupthand gehalten fällt man langsam, ohne Schaden | 6 Daunenkissen, 6 Kupferfedern, 4 Uhrwerke, 16 Federn |
| Teichtreter-Stiefel | `pond_boots` | wie Lederstiefel, im Wasser so schnell wie mit Wasserläufer III; nutzen sich beim Schwimmen ab, alle 10 Sekunden um 1 von 195 | 8 Messingzahnräder, 8 Kupferfedern, 2 Uhrwerke, Lederstiefel, 8 Seerosenblätter |
| Aufzieh-Entchen | `wind_up_duckling` | läuft dem Besitzer nach und fährt mit ihm Gondel, eins je Spieler; der nächste Klick packt es ein | 3 Uhrwerke, 4 Messingzahnräder, 2 Kupferfedern, 1 Daunenkissen, 2 gelbe Wolle |
| Quakophon | `quackophone` | quakt für alle in 24 Blöcken, danach 8 Sekunden Pause. Fremdes stellt jeder unter [Töne](more.md#töne) leiser oder aus. Mit `upgrades` an der Upgrade-Bank, auch bei Professor Zahnrad, in drei Stufen: 5, 3, 1 Sekunden, tiefer und bis 51 Blöcke weit | 2 Uhrwerke, 4 Messingzahnräder, 2 Kupferfedern, 8 Kupferbarren |

- **Benutzen:** Rechtsklick, auf Bedrock antippen. Schirm und Stiefel brauchen keinen Klick.
- **Entchen:** ein Küken des Spiels, das auf eigenen Füßen geht; Java mit Pack 6.4.0 sieht stattdessen das Modell. Es wird nie gespeichert, ist geschützt wie die Enten und tritt auf keine Druckplatte.
  Es verschwindet, wenn der Besitzer geht, stirbt, die Welt wechselt, unsichtbar wird oder es hergibt, und auch, wenn er weit wegfliegt.
- **Tempo der Stiefel** (`WaterSpeed`): ein Attribut, das nie gespeichert wird und nur da ist, solange man sie trägt und sie erlaubt sind. Geyser gibt dieses Attribut nicht an Bedrock weiter, nur die
  Verzauberung. Darum haben die getragenen Stiefel dort so lange Wasserläufer III; eine eigene Verzauberung bleibt unberührt.
- **`/vanish`:** kein Entchen, und das Quaken hört nur der Unsichtbare selbst.
- **Keine Last ohne Benutzung:** Einen Task gibt es nur für den, der Schirm, Stiefel oder Entchen gerade benutzt.
- **Kein Verlust:** Werkbank, Crafter, Braustand, Schleifstein und Amboss nehmen keine Erfindung als Zutat (`InventionGuard`). Die Stiefel flickt Leder am Amboss.

## Modelle im Pack

Alle im Namensraum `cyberente`, zu setzen mit `setItemModel`; nur die Erfindungen und die Bank haben einen anderen Weg. Neue Modelle müssen im Pack erscheinen, bevor Space sie benutzt.

| Modell | Was |
|---|---|
| `duck/body` | Körper; aus `custom_model_data` `colors[0]` die Farbe der Federn, `colors[1]` die des Bauchs |
| `duck/outfit/<name>` | Kleidung darüber: `market`, `harbour`, `mayor`, `banker`, `straw_hat`, `kerchief`, `knit_cap`, `shawl`; die letzten drei mit der Farbe des Stoffs in `colors[0]` |
| `duck/chick` | Küken; `colors[0]` der Flaum, `colors[1]` der Bauch (`Down`). Mit `shawl` ab Pack 7.0.0 |
| `duck/fridolin`, `duck/zahnrad` | ganze eigene Modelle |
| `duck/bedrock/<aussehen>` | nur für Bedrock, die ganze Ente in ihren Farben: `fridolin`, `zahnrad` oder `<kleidung>_<gefieder>`, mit eigenem Stoff dahinter `_<farbe>` (`rrggbb`, klein); Küken `chick_<farbe>` mit `lemon`, `cocoa`, `apricot`. Was die Ente tut, steht im linken Bein des Ständers: 0 steht, 1 läuft, 2 schwimmt, 3 quakt, 4 sitzt; ab 1 mal 10 plus 5 Grad um Z. Ein neues Aussehen in `Townsfolk` braucht ein neues Modell im Pack |
| `town/marker/<zeichen>` | Zeichen über dem Kopf, siehe [Rollen](#rollen) und [Stationen](stations.md#zeichen-über-dem-kopf) |
| `town/gear_small`, `town/gear_large`, `town/apparatus_boiler`, `town/apparatus_telescope`, `town/apparatus_coil` | Schmuck der Werkstatt |
| `town/<ware>` | Waren: `pillow`, `reed_basket`, `water_lily_tea`, `pond_biscuits`, `brass_gear`, `copper_spring`, `clockwork` |
| `feather_umbrella`, `pond_boots`, `wind_up_duckling`, `quackophone` | Erfindungen: als `strings[0]` in `custom_model_data` auf Phantomhaut, Lederstiefeln, Feder und Bockshorn. Beim Entchen ist `floats[0]` `bild / 16`: 0 steht, 1–8 läuft |
| `suit_bench_town` | Upgrade-Bank der Werkstatt: brauner Pilzblock mit Haut im Norden und Süden (`BenchLook.TOWN`) |

**Bilder der Bewegung** für alle Modelle unter `duck/`: `custom_model_data` `floats[0]` ist `bild / 16`. 0 steht, 1–4 watschelt, 5–6 schwimmt, 7–8 quakt, 9 sitzt.
**Sound:** `cyberente:duck.quack`.

## Texte

Nur Deutsch, alle in `storage/messages.json` (eine englische Datei gibt es nicht). Jeder Teil hat seinen Anfang:

| Anfang | Teil |
|---|---|
| `feature.duck-town`, `warp.quakenburg` | Schalter und Warp |
| `town.build.` | Stadt, `town.build.sign-` für ihre Schilder (höchstens vier Zeilen), `TownSigns` schreibt sie beim Bauen |
| `town.resident.`, `town.guide.` | Bewohner und Fridolin |
| `town.cable.`, `town.race.`, `town.times.` | Teichbahn, Teichrennen, Bestzeiten |
| `town.mission.`, `town.goods.` | Missionen, Waren |
| `town.workshop.`, `town.invention.` | Werkstatt, Erfindungen |

`MessagesTest` verlangt, dass jeder Text im Code benutzt wird. Zusammengesetzte Schlüssel (`town.resident.<name>.…`) dort in `usedKeys` ergänzen.

## Wem was gehört

| Teil | Dateien |
|---|---|
| Stadt | `town/*`, `town/build/`, `planets/SiteBuild`, `TownChecks` im Servertest |
| Bewohner | `town/residents/`, `town/guide/`, `npc/NpcViewers.seesSkin`, `TownResidentChecks`, `ChickChecks`, `TownVisitChecks` |
| Teichbahn, Teichrennen und Bestzeiten | `town/cable/`, `town/pond/`, `town/times/`, `PondRaceChecks`, `TownRefit`, `TownFixtures`, `TownCableChecks`, `TownRideChecks`, `TownRefitChecks` |
| Missionen und Waren | `town/missions/`, `town/goods/`, `missions/`, `shop/` |
| Werkstatt und Erfindungen | `town/workshop/`, `town/inventions/`, `TownBench`, `suit/bench/`, `vehicles/VehiclePaint`, `InventionChecks`, `TownBenchChecks`, `TownWorkshopChecks` |
| gemeinsam | `TownSetup` (je Teil eine eigene Methode), `messages.json`, `help.json` |
