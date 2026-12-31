# Quakenburg

Die Stadt der Enten auf der Erde: bunte Fachwerk- und Giebelhäuser um einen Teich, Rathaus mit Uhrturm, Markt, Werkstatt und Hafen, alles geschützt.
Die Tabellen unten sind der Vertrag zwischen Resource Pack und Space und zwischen den Teilen der Stadt; wer etwas daran ändert, ändert sie hier zuerst.

[Alle Funktionen](../features.md) · Schalter: [`duckTown`](../configuration/switches.md#stations) · Befehl: `/town`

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

**Nachrüsten:** Fertige Städte aus 2.7.0 bekommen die Teichbahn einmal nach (`TownRefit`, Merker `quakenburg_cable_car` an der Welt). `CableCar.refits` nennt die Teile:
zwei Kabinen aus Blöcken weg, je Station Leiter, Glocke und Zäune dazu. Ein Teil wird nur im Ganzen geändert und nur, wenn jeder Block noch wie gebaut ist; sonst bleibt es, und im Log
steht eine Warnung. Hängt noch eine alte Kabine im Weg, fährt die Gondel nicht, bis ein Admin sie mit `/build` abbaut.

Briefkästen hängen an jedem Haus. `TownDraft.add` setzt nur, wo noch nichts ist, und bricht sonst ab: So schneidet nichts Neues in etwas Altes. Alles ist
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
| `BUOY` | Boje; je zwei in der Reihenfolge des Rennens sind ein Tor | `buoy_<n>` | nein |
| `CROSSING` | nur Ecke oder Kreuzung der Wege | `way_<n>` | ja |

Wege (`Way`) sind gerade und gehen in beide Richtungen: `WALK` zu Fuß, `SWIM` im Wasser, `DOOR` durch eine Haustür. Türen öffnen sich nicht von selbst.
Namen von Orten haben `_` und keinen Punkt, sonst hält `MessagesTest` sie für Texte.

## Rollen

`town/residents/ResidentRole`. `RoleActions` führt aus, was ein Klick bewirkt: Jeder Teil trägt mit `set` seine Aktion ein. Mit `before` kommt etwas davor, das nur manche Spieler betrifft: Gibt es `false` zurück, ist das Nächste dran. Hat niemand etwas zu tun, sagt die Ente nur einen Satz.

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

Achtzehn Enten, die Liste mit Rolle, Kleidung und Lieblingsorten ist `Townsfolk`. Ein bis drei Sätze je Ente stehen unter `town.resident.<name>.lines`.

- **Tag und Nacht:** Wer einen Posten hat (Rathaus, Bank, Werkstatt, Hafen, Markt, Fridolin), bleibt dort, damit man ihn immer findet. Die neun anderen laufen und
  schwimmen tagsüber zwischen Orten ihrer Lieblingsarten, je Ort eine Ente. Nachts sitzen alle, die neun vor ihrer Haustür. In die Häuser gehen sie erst mit der
  zweiten Version.
- **Aufbau:** Ein unsichtbares Huhn trägt Körper, Kleidung und Zeichen als `ItemDisplay` und ist zugleich das, was man anklickt. Wer das Pack nicht hat oder
  mit Bedrock spielt, sieht stattdessen ein gewöhnliches Huhn, das nur da ist, solange es so jemand sieht. Zusammen sind es 61 Entities, dazu höchstens 18
  Hühner und 3 je Führung.
- **Bewegung:** `DuckWalk` rechnet den Weg auf den geraden Wegen des Layouts, das Huhn folgt ihm ohne Schwerkraft und Kollision. Kein Pathfinder: Ecken und Steine halten
  niemanden auf, und auf Folia geht es genauso. Die Bilder der Bewegung laufen nur, solange jemand die Ente sieht.
- **Nichts bleibt übrig:** Keine Ente wird gespeichert. Jede trägt die Kennung dieses Starts (`cyberente:town_resident`); was eine andere hat, verschwindet beim Laden.
  `Residents` sieht jede Sekunde nach, wer fehlt, etwa nach dem Laden eines Chunks.

## Fridolin

Er grüßt einmal je Besuch, wer zu Fuß in die Stadt kommt; ein neuer Besuch beginnt nach fünf Minuten woanders. Abschalten kann das jeder für sich in seinem Menü oder mit
`/town guide off` (`Setting` `town-guide`). Bedrock bekommt den Befehl geschrieben statt eines Knopfs im Chat.

Für eine Führung läuft eine eigene Kopie los, die nur dieser Spieler sieht; den am Teich sieht er so lange nicht. Die Halte sind die Orte der Art `TOUR` in ihrer Reihenfolge, die Texte
stehen in `TourStop`. Ab 6 Blöcken Abstand wartet er, ruft alle 8 Sekunden und gibt nach einer Minute auf. Höchstens acht Führungen laufen gleichzeitig.

## Teichbahn

Kostenlos über den Teich, 32 Blöcke in 12 Sekunden. Code: `town/cable/`.

- **Rufen:** Rechtsklick auf ein Schild unten am Turm oder auf die Glocke oben. Ist die Gondel unterwegs, merkt sie es sich und kommt danach.
- **Fahren:** Klick auf die Gondel, vier Plätze. 4 Sekunden nach dem Ersten geht es los, voll nach einer. Drüben steigen alle auf den Bahnsteig aus.
- **Nie im Wasser:** Wer unterwegs aussteigt oder sie verliert (`/kill`, Schalter aus), steht auf dem näheren Bahnsteig. Wer dabei den Server verlässt oder beim Stopp darin sitzt,
  merkt sich seinen Bahnsteig (`cable_car_exit` am Spieler) und steht beim Wiederkommen dort. Tote und Teleportierte bleiben, wo sie sind (`RiderExits`).
- **Aufbau:** Ein unsichtbares Schwein ohne Schwerkraft trägt die Gondel aus `BlockDisplay`s (`GondolaModel`, ohne Pack), vier weitere sind die Sitze, eine `Interaction` nimmt die Klicks an.
  Bedrock zeigt keine `BlockDisplay`s: Dort sitzt jeder in einer eigenen Lore, die nur Bedrock sieht.
- **Takt:** `CableTrip` und `CableMotion` rechnen ohne Server. Die Gondel gibt es nur, solange ihre Station geladen ist. Steht etwas im Weg, bleibt sie stehen und lässt alle aussteigen.
- **Nichts bleibt übrig:** Gondel und Tafel werden nicht gespeichert und tragen die Kennung dieses Starts (`TownFixtures`, `cyberente:town_fixture`).

## Bestzeiten

Jede Runde der Mission „Teichrennen“ zählt, je Spieler die beste. Sie stehen neben der [Strecke der Autorennen](races.md) in `space_race_times`, unter der Kennung `quakenburg_pond_1`
(`town/times/PondTimes`). Wer eine Boje versetzt, zählt sie hoch, dann beginnen die Zeiten von vorn. Die fünf besten zeigt eine Tafel am Steg des Rennens und der Knopf „Bestzeiten auf dem
Teich“ in Fridolins Menü. Der Schalter `races` ist dafür egal.

## Missionen

Mathilde hat sechs Missionen (Stufen und Coins: [alle Missionen](missions.md#alle-missionen)). Sie brauchen die fertige Stadt, `duckTown` und
`missions`. Code: `town/missions/`, die Orte kommen aus dem `TownLayout`.

| Mission | Was man tut | Coin-Item |
|---|---|---|
| Teekränzchen | Seerosentee und Teichkekse vom Markt bringen, halb und halb | 5 |
| Gästehaus | Daunenkissen und Schilfkörbe vom Markt bringen, halb und halb | 8 |
| Pakete für Quakenburg | Paket bei einer Ente abholen, einer anderen bringen: Markt, Hafen, Werkstatt, Rathaus. Ein Klick genügt; das Paket gilt nur für diesen Schritt | 10 |
| Glitzerfedern suchen | Eine Feder nach der anderen finden. Über der Hotbar steht eiskalt bis heiß. Nur wer sucht, sieht sie | 15 |
| Teichrennen | Am ersten Steg liegt ein geliehenes Boot. Die Zeit läuft ab dem ersten Tor (je zwei `BUOY`), das nächste leuchtet. Zu langsam heißt nur: noch einmal | 15 |
| Es klemmt und klappert | Uhr, Pumpe und Kran reparieren. Rechtsklick in 5 Blöcken Umkreis, jedes Mal 2 Messingzahnräder, 1 Kupferfeder, 1 Uhrwerk | 10 |

- **Zeit im Rennen:** Länge der Strecke durch 3 Blöcke je Sekunde, jede weitere Runde der Stufe 0,5 schneller, höchstens 4,5. Ein Boot schafft rund 8.
- **Weg zum Paket:** Kompass und Seitenleiste führen zum ersten Platz der Ente (`stall_1`, `harbour_1` …), am Markt nimmt es jeder Händler.
- Boot, Feder und Paket werden nicht gespeichert. Wer geht oder abbricht, bei dem verschwinden sie; beim Weitermachen sind sie wieder da.

## Waren

Gruppe „Entenmarkt“ in der [`shop.json`](../configuration/shop.md), Station `quakenburg`; ein Klick auf einen Händler (`SHOP`) öffnet sie mit dem Schalter `shop`. Preise:
[Entenmarkt](../economy.md#alle-preise). Vega kauft keine Ware zurück, Rezepte gibt es nicht.

| Ware | `item` |
|---|---|
| Seerosentee | `water_lily_tea` |
| Teichkekse | `pond_biscuits` |
| Daunenkissen | `pillow` |
| Schilfkorb | `reed_basket` |
| Messingzahnrad | `brass_gear` |
| Kupferfeder | `copper_spring` |
| Uhrwerk | `clockwork` |

## Modelle im Pack

Alle im Namensraum `cyberente`, zu setzen mit `setItemModel`. Neue Modelle müssen im Pack erscheinen, bevor Space sie benutzt.

| Modell | Was |
|---|---|
| `duck/body` | Körper; aus `custom_model_data` `colors[0]` die Farbe der Federn, `colors[1]` die des Bauchs |
| `duck/outfit/<name>` | Kleidung darüber: `market`, `harbour`, `mayor`, `banker`, `straw_hat`, `kerchief`, `knit_cap`; die letzten zwei mit der Farbe des Stoffs in `colors[0]` |
| `duck/fridolin`, `duck/zahnrad` | ganze eigene Modelle |
| `town/marker/<zeichen>` | Zeichen über dem Kopf, siehe [Rollen](#rollen) |
| `town/gear_small`, `town/gear_large`, `town/apparatus_boiler`, `town/apparatus_telescope`, `town/apparatus_coil` | Schmuck der Werkstatt |
| `town/<ware>` | Waren: `pillow`, `reed_basket`, `water_lily_tea`, `pond_biscuits`, `brass_gear`, `copper_spring`, `clockwork` |
| `town/invention/<id>` | Erfindungen (zweite Version) |

**Bilder der Bewegung** für alle Modelle unter `duck/`: `custom_model_data` `floats[0]` ist `bild / 16`. 0 steht, 1–4 watschelt, 5–6 schwimmt, 7–8 quakt, 9 sitzt.
**Sound:** `cyberente:duck.quack`.

## Texte

Nur Deutsch, alle in `storage/messages.json` (eine englische Datei gibt es nicht). Jeder Teil hat seinen Anfang:

| Anfang | Teil |
|---|---|
| `feature.duck-town`, `warp.quakenburg` | Schalter und Warp |
| `town.build.` | Stadt, `town.build.sign-` für ihre Schilder (höchstens vier Zeilen), `TownSigns` schreibt sie beim Bauen |
| `town.resident.`, `town.guide.` | Bewohner und Fridolin |
| `town.cable.`, `town.times.` | Teichbahn, Bestzeiten |
| `town.mission.`, `town.goods.`, `town.invention.` | Missionen, Waren, Erfindungen |

`MessagesTest` verlangt, dass jeder Text im Code benutzt wird. Zusammengesetzte Schlüssel (`town.resident.<name>.…`) dort in `usedKeys` ergänzen.

## Wem was gehört

| Teil | Dateien |
|---|---|
| Stadt | `town/*`, `town/build/`, `planets/SiteBuild`, `TownChecks` im Servertest |
| Bewohner | `town/residents/`, `town/guide/`, `npc/NpcViewers.seesSkin`, `TownResidentChecks`, `TownVisitChecks` |
| Teichbahn und Bestzeiten | `town/cable/`, `town/times/`, `TownRefit`, `TownFixtures`, `TownCableChecks`, `TownRideChecks`, `TownRefitChecks` |
| Missionen und Waren | `town/missions/`, `town/goods/`, `town/inventions/`, `missions/`, `shop/` |
| gemeinsam | `TownSetup` (je Teil eine eigene Methode), `messages.json`, `help.json` |
