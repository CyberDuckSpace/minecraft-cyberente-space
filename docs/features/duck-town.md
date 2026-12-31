# Quakenburg

Die Stadt der Enten auf der Erde: bunte Fachwerk- und Giebelhäuser um einen Teich, Rathaus mit Uhrturm, Markt, Werkstatt und Hafen, alles geschützt.
**In Arbeit:** Die Stadt steht, Bewohner und Angebote fehlen noch. Die Tabellen unten sind der Vertrag zwischen Resource Pack und Space und zwischen den
Teilen der Stadt; wer etwas daran ändert, ändert sie hier zuerst.

[Alle Funktionen](../features.md)

[Schalter](#schalter) · [Bauen](#bauen) · [Orte](#orte) · [Rollen](#rollen) · [Modelle im Pack](#modelle-im-pack) · [Texte](#texte) · [Wem was gehört](#wem-was-gehört)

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

**Was wo steht** (`town/build/`, Mittelpunkt 0/0, Norden oben):

| Teil | Klasse | Wo |
|---|---|---|
| schiefe Häuser | `HouseShape`, `HouseRoof` | Häuser 2, 5, 7, 9, 10, 12 bis 15: gelehnt, spitz, einseitig oder oben breiter, mit krummem Schornstein |
| Bäckerei, Gummistiefel, Friseur „Federschnitt“ | `Shop`, `ShopKit`, `Picture` | Häuser 1, 6 und 11, jedes mit einer großen Figur auf dem Dach |
| Rohrpost | `TubePost` | hinter den Häusern im Süden mit Bogen über die Straße; Werkstatt – Rathaus – Häuser 11 und 14 – Kiosk |
| Teichbahn | `CableCar` | Türme bei -20/4 und 19/4, zwei Kabinen, bewegt sich nicht |
| Schornstein der Werkstatt | `WorkshopKit` | hinter der Werkstatt, sein Rauch steigt hoch |
| Kiosk „Quakenburger Bote“, Musikbühne, Bänke, Wäscheleinen | `TownLife` | Rathausplatz -8/-19, Wiese 17/11, um Teich, Markt und Hafen, über der Südstraße und im Garten 20/31 |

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

## Modelle im Pack

Alle im Namensraum `cyberente`, zu setzen mit `setItemModel`. Das Pack mit diesen Modellen muss vor Space erscheinen.

| Modell | Was |
|---|---|
| `duck/body` | Körper; Farbe der Federn aus `custom_model_data` `colors[0]` |
| `duck/outfit/<name>` | Kleidung darüber: `market`, `harbour`, `mayor`, `banker`, `straw_hat`, `kerchief`, `knit_cap` |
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
| `town.build.` | Stadt, `town.build.sign-` für ihre Schilder (höchstens vier Zeilen), `TownSigns` schreibt sie beim Bauen |
| `town.resident.`, `town.guide.` | Bewohner und Fridolin |
| `town.mission.`, `town.goods.`, `town.invention.` | Missionen, Waren, Erfindungen |

`MessagesTest` verlangt, dass jeder Text im Code benutzt wird. Zusammengesetzte Schlüssel (`town.resident.<name>.…`) dort in `usedKeys` ergänzen.

## Wem was gehört

| Teil | Dateien |
|---|---|
| Stadt | `town/*`, `town/build/`, `planets/SiteBuild`, `TownChecks` im Servertest |
| Bewohner | `town/residents/`, `town/guide/`, `npc/NpcViewers` (`seesSkin` ist noch nicht öffentlich), `TownResidentChecks` |
| Missionen und Waren | `town/missions/`, `town/goods/`, `town/inventions/`, `missions/`, `shop/` |
| gemeinsam | `TownSetup` (je Teil eine eigene Methode), `messages.json`, `help.json` |
