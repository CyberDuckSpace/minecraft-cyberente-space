# Quakenburg

Die Stadt der Enten auf der Erde: bunte Fachwerk- und Giebelhäuser um einen Teich, Rathaus mit Uhrturm, Markt, Werkstatt und Hafen, alles geschützt.
**In Arbeit:** Stadt und Bewohner stehen, Missionen und Waren fehlen noch. Die Tabellen unten sind der Vertrag zwischen Resource Pack und Space und zwischen den
Teilen der Stadt; wer etwas daran ändert, ändert sie hier zuerst.

[Alle Funktionen](../features.md)

[Schalter](#schalter) · [Bauen](#bauen) · [Orte](#orte) · [Rollen](#rollen) · [Bewohner](#bewohner) · [Fridolin](#fridolin) · [Modelle im Pack](#modelle-im-pack) · [Texte](#texte) · [Wem was gehört](#wem-was-gehört)

## Schalter

`Feature.DUCK_TOWN`: in der `config.json` `stations.duckTown`, im Befehl `duck_town` (`/space features enable duck_town`), Standard aus, braucht `earth`.
Eine fertige Stadt bleibt beim Ausschalten stehen und geschützt, wie die Stationen. Bewohner, Warp und Angebote fragen den Schalter deshalb selbst.

## Bauen

Ist die Erdstation fertig und der Schalter an, sucht `TownSiting` einmal den Platz, 136 bis 520 Blöcke von der Station. Die Stadt ist rund mit 50 Blöcken
Radius, dazu 8 Blöcke Übergang ins Gelände. Ein Platz zählt nur, wenn alles stimmt:

1. Er liegt in der Weltgrenze und außerhalb jeder geschützten Zone, ohne Fluss, Meer, Strand, Sumpf oder Gebirge. Flache Biome kommen vor Wäldern.
2. Kein Chunk davon wurde länger als eine Minute besucht (`getInhabitedTime`, alle Spieler zusammen).
3. Von der Oberfläche bis 6 Blöcke unter dem Boden liegt nur, was dort von selbst wächst oder liegt (`TownGround`, eine Liste des Erlaubten). Ein einziger
   anderer Block, auch eine Werkbank oder Fackel, schließt den Platz aus.

Vor dem ersten Block prüft sie Punkt 3 noch einmal. Findet sie nichts, gibt es keine Stadt, eine Warnung im Log und beim nächsten Start einen neuen Versuch. Dörfer des
Spiels zählen als gebaut. Der Platz steht als `quakenburg_town` in der Welt, ab da ist er geschützt; ein Neustart mitten im Bau baut dort weiter.

**Straße** (`town/road/`): vom Rand der Station zum nächsten Tor, mit Abstand zu Gebautem und Holzbrücken über Wasser. Sie ändert nur die oberste Schicht des
Bodens und ist außerhalb der Zonen nicht geschützt. Gibt es keinen Weg, bleibt der Warp `quakenburg`.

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
| `TOUR` | Halt der Führung, in ihrer Reihenfolge | `tour_<ort>` | ja |
| `REPAIR` | vor etwas, das kaputtgehen kann | `repair_clock`, `repair_pump`, `repair_crane` | ja |
| `HIDE` | Versteck, für Spieler zu Fuß erreichbar | `hide_<n>` | nein |
| `BUOY` | Boje; je zwei in der Reihenfolge des Rennens sind ein Tor | `buoy_<n>` | nein |
| `CROSSING` | nur Ecke oder Kreuzung der Wege | `way_<n>` | ja |

Wege (`Way`) sind gerade und gehen in beide Richtungen: `WALK` zu Fuß, `SWIM` im Wasser, `DOOR` durch eine Haustür. Türen öffnen sich nicht von selbst.
Namen von Orten haben `_` und keinen Punkt, sonst hält `MessagesTest` sie für Texte.

## Rollen

`town/residents/ResidentRole`. `RoleActions` führt aus, was ein Klick bewirkt: Jeder Teil trägt mit `set` seine Aktion ein; ohne Aktion sagt die Ente nur einen Satz.

| Rolle | Wer | Zeichen über dem Kopf |
|---|---|---|
| `CITIZEN` | alle anderen | – |
| `SHOP` | Händler am Markt | `town/marker/shop` |
| `MISSIONS` | Bürgermeisterin Mathilde | `town/marker/missions` |
| `WORKSHOP` | Professor Zahnrad | `town/marker/workshop` |
| `BANK` | Bank-Ente (zweite Version) | `town/marker/bank` |
| `HARBOUR` | Hafenmeister | `town/marker/harbour` |
| `GUIDE` | Fridolin | `town/marker/guide` |

## Bewohner

Achtzehn Enten, die Liste mit Rolle, Kleidung und Lieblingsorten ist `Townsfolk`. Ein bis drei Sätze je Ente stehen unter `town.resident.<name>.lines`.

- **Tag und Nacht:** Wer einen Posten hat (Rathaus, Werkstatt, Hafen, Markt, Fridolin), bleibt dort, damit man ihn immer findet. Die zehn anderen laufen und
  schwimmen tagsüber zwischen Orten ihrer Lieblingsarten, je Ort eine Ente. Nachts sitzen alle, die zehn vor ihrer Haustür. In die Häuser gehen sie erst mit der
  zweiten Version.
- **Aufbau:** Ein unsichtbares Huhn trägt Körper, Kleidung und Zeichen als `ItemDisplay` und ist zugleich das, was man anklickt. Wer das Pack nicht hat oder
  mit Bedrock spielt, sieht stattdessen ein gewöhnliches Huhn, das nur da ist, solange es so jemand sieht. Zusammen sind es 60 Entities, dazu höchstens 18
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

## Modelle im Pack

Alle im Namensraum `cyberente`, zu setzen mit `setItemModel`. Das Pack mit diesen Modellen muss vor Space erscheinen.

| Modell | Was |
|---|---|
| `duck/body` | Körper; aus `custom_model_data` `colors[0]` die Farbe der Federn, `colors[1]` die des Bauchs |
| `duck/outfit/<name>` | Kleidung darüber: `market`, `harbour`, `mayor`, `banker`, `straw_hat`, `kerchief`, `knit_cap`; die letzten zwei mit der Farbe des Stoffs in `colors[0]` |
| `duck/fridolin`, `duck/zahnrad` | ganze eigene Modelle |
| `town/marker/<zeichen>` | Zeichen über dem Kopf, siehe [Rollen](#rollen) |
| `town/gear_small`, `town/gear_large`, `town/apparatus_boiler`, `town/apparatus_telescope`, `town/apparatus_coil` | Schmuck der Werkstatt |
| `town/<ware>` | Waren: `pillow`, `reed_basket`, `lily_tea`, `pond_biscuits`, `brass_gear`, `copper_spring`, `clockwork` |
| `town/invention/<id>` | Erfindungen (zweite Version) |

**Bilder der Bewegung** für alle Modelle unter `duck/`: `custom_model_data` `floats[0]` ist `bild / 16`. 0 steht, 1–4 watschelt, 5–6 schwimmt, 7–8 quakt, 9 sitzt.
**Sound:** `cyberente:duck.quack`.

## Texte

Nur Deutsch, alle in `storage/messages.json` (eine englische Datei gibt es nicht). Jeder Teil hat seinen Anfang:

| Anfang | Teil |
|---|---|
| `feature.duck-town`, `warp.quakenburg` | Schalter und Warp |
| `town.build.` | Stadt |
| `town.resident.`, `town.guide.` | Bewohner und Fridolin |
| `town.mission.`, `town.goods.`, `town.invention.` | Missionen, Waren, Erfindungen |

`MessagesTest` verlangt, dass jeder Text im Code benutzt wird. Zusammengesetzte Schlüssel (`town.resident.<name>.…`) dort in `usedKeys` ergänzen.

## Wem was gehört

| Teil | Dateien |
|---|---|
| Stadt | `town/*`, `town/build/`, `planets/SiteBuild`, `TownChecks` im Servertest |
| Bewohner | `town/residents/`, `town/guide/`, `npc/NpcViewers.seesSkin`, `TownResidentChecks` |
| Missionen und Waren | `town/missions/`, `town/goods/`, `town/inventions/`, `missions/`, `shop/` |
| gemeinsam | `TownSetup` (je Teil eine eigene Methode), `messages.json`, `help.json` |
