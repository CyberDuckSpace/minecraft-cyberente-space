# Funktionen

Was CyberEnte-Space kann, je Funktion eine Zeile. Jede lässt sich einzeln abschalten, siehe [Schalter](configuration/switches.md).

## [Fahrzeuge](features/vehicles.md)

| Funktion | Kurz | Befehl | Schalter |
|---|---|---|---|
| 🚗 [Autos und Boote](features/vehicles.md#autos-und-boote) | Als Item hinstellen, fahren, wieder einpacken; zehn Modelle in 16 Farben | `/vehicle` | `cars`, `boats` |
| 🎮 [Bedienung](features/vehicles.md#bedienung) | Leiste, Bordmenü, Reiseziel, Färben, Hupen, Motoren | `/settings` | `vehicle` |
| 🔑 [Besitzer](features/vehicles.md#besitzer) | Wem ein Fahrzeug gehört und wann es frei wird | – | – |
| 🛸 [UFO](features/ships.md#ufo) | Fliegt vier Spieler zwischen den Planeten, mit Traktorstrahl und Blitz | `/vehicle` | `ufo` |
| 🚀 [Raumschiffe](features/ships.md#raumschiffe) | Späher, Rettungsschiff, Frachter und Jäger | `/vehicle` | `ships` |
| 🎯 [Bordwaffen](features/combat.md#bordwaffen) | Laser und Raketen der Fahrzeuge, und wen sie treffen | – | `rockets` |
| ✈️ [Flugzeuge](features/ships.md#flugzeuge) | Sport-, Reise-, Fracht- und Kampfflugzeug für jede Welt | – | `planes` |
| 🛡️ [Panzerwagen](features/vehicles.md#panzerwagen) | Auto mit Turm, Laser und Schutz | – | `armoredCar` |
| 📦 [Frachtboxen und Traktorstrahl](features/ships.md#frachtboxen-und-traktorstrahl) | Boxen mit Inhalt verladen, tragen und liefern | – | `cargoBoxes`, `tractorBeam` |
| 🏁 [Autorennen](features/races.md) | Vier fertige Strecken und eigene, mit Einsatz und Bestzeiten | `/game race` | `races` |

## [Welten](features/worlds.md)

| Funktion | Kurz | Befehl | Schalter |
|---|---|---|---|
| 🌙 [Mond](features/worlds.md#mond) | Survival-Welt mit Kratern, Strukturen, Station, Mondkühen und Abwehr-Laser | `/worlds` | `moon`, `station`, `cows`, `lasers` |
| ☄️ [Meteoroiden](features/worlds.md#meteoroiden) und [Monster](features/worlds.md#monster-auf-dem-mond) auf dem Mond | Einschläge, Schauer, Monster auf der Nachtseite | – | `meteoroids`, `meteorShowers`, `moonMonsters` |
| 🔴 [Mars](features/worlds.md#mars) | Welt aus rotem Sandstein mit Station und eigenem Erz | `/worlds` | `mars` |
| 👾 [Leben auf dem Mars](features/worlds.md#leben-auf-dem-mars) | Plünderer, Staubläufer, Felsbrocken, Rostschaf und Panzerling | – | `marsMonsters`, `marsAnimals` |
| 🌿 [Verdania](features/worlds.md#verdania) | Dschungel, der nachts leuchtet, mit Station, Tieren und Leuchtharz | `/warp` | `verdania`, `verdaniaAnimals` |
| 🌍 [Erde, Nether und End](features/worlds.md#erde-nether-und-end) | Drei Welten mit je einer geschützten Station | `/warp`, `/bases` | `earth`, `nether`, `end` |
| 🦆 [Quakenburg](features/duck-town.md) | Stadt mit achtzehn Enten auf der Erde, Missionen, Markt und Bank, Werkstatt mit Erfindungen, eine Seilbahn über den Teich, Fridolin führt herum | `/bases quakenburg`, `/warp` | `duckTown` |
| 🛰️ [Space Station](features/worlds.md#space-station) | Ankunft, Krankenstation, Landeplätze, Warps | `/return`, `/warp` | `spaceStation`, `spaceStationHome`, `worldWarps` |
| 🎓 [Tutorial](features/worlds.md#tutorial) | Die Leiter zeigen Neuen die Space Station, mit Kameraflügen, Aufgaben und einmaligem Startpaket | `/tutorial` | `tutorial` |
| 🍀 [Lucky-Block-Inseln](features/worlds.md#lucky-block-inseln) | Minispiel auf schwebenden Inseln: Blöcke öffnen, weiterbauen, eigenes Inventar | `/game lucky` | `luckyIslands` |
| 🏆 [Runden mit Einsatz](features/worlds.md#runden-mit-einsatz) | In Lucky Block und Zufallsrezepten: alle zahlen ein, wer gewinnt, bekommt den Topf | `/game lucky round`, `/game recipes round` | `rounds` |
| 🗺️ [Welten verwalten](features/worlds.md#welten-verwalten) | Welten anlegen, entladen, löschen, Gruppen mit eigenem Inventar | `/worlds` | `worlds` |
| 🎲 [Zufallsrezepte](features/worlds.md#zufallsrezepte-welt) | Überleben in eigener Welt, jedes Rezept ergibt ein anderes Item, jede Woche neu | `/game recipes` | `recipes` |
| 🍞 [Brote und Cola](recipes.md) | Fünf Brote und ein Trank, der schnell macht | – | `snacks` |

## [Stationen](features/stations.md)

| Funktion | Kurz | Befehl | Schalter |
|---|---|---|---|
| 💨 [Luft](features/stations.md#luft) | Dichte Räume haben Luft und normale Schwerkraft | – | – |
| 🚧 [Schutz](features/stations.md#schutz) | Was in und um Stationen fest ist, sichtbare Grenze, Admin-Modus mit eigenen Items | `/build` | `zoneBorder` |
| 🎯 [Abwehr-Laser](features/stations.md#abwehr-laser) | Schießen auf Monster und Raketen, eigene mit Menü | – | `defense` |
| 🟠 [Zweiter Ring](features/stations.md#schutz) | Um die Zonen baut auch niemand, aber es gibt Schaden | – | `outerRing` |
| 🫁 [Keine Luft draußen](features/stations.md#ohne-anzug) | Ohne Helm geht auf Mond und Mars die Luft aus, Leihhelm in der Station | – | `vacuum` |
| 🌬️ [Lufterzeuger und Luftleitungen](features/stations.md#lufterzeuger-und-luftleitungen) | Räume brauchen ein Gerät für Luft | – | `airGenerator` |
| 💂 [Wachen](features/stations.md#wachen) | Schießen Monster in den geschützten Zonen ab | – | `guards`, `safeZones` |
| 🏕️ [Basen](features/stations.md#basen) | Flügel, Startbahn, Nebenbasen, kaputte Basen und eigene von Admins, für jede Basis ein Menü mit Kompass und Warp | `/bases` | `bases` |
| 📦 [Lager](features/stations.md#lager) | Eigenes Lager je Station, mit Space Coins erweiterbar | – | `storage` |
| 🧺 [Stationskiste](features/stations.md#stationskiste) | Gemeinsame Kiste für alle | – | `stationChest` |
| 🗑️ [Mülleimer](features/stations.md#mülleimer) | Wirft weg, was man hineinlegt | Rechtsklick | `trashCans` |
| 💬 [Schwebender Text](features/more.md#schwebender-text) | Ein eigener Text, der dort schwebt, wo man ihn hinstellt | – | `floatingText` |

## [Missionen](features/missions.md)

| Funktion | Kurz | Befehl | Schalter |
|---|---|---|---|
| 💎 [Alle Missionen](features/missions.md#alle-missionen) | Sechs Missionsleiter, fünf Typen, Level, Tagesmission | `/mission` | `missions` |
| 🧲 [Schwere Fracht](features/missions.md#schwere-fracht) | Container, Triebwerk und Satellit mit dem Gravitationslaser | `/mission` | `gravityLaser` |
| 👥 [Missionen in der Party](features/missions.md#missionen-in-der-party) | Gemeinsam oder jeder für sich | `/party` | Party in Core |

Andere Plugins ergänzen eigene Missionen über die [API](missions-api.md).

## [Kampf](features/combat.md)

| Funktion | Kurz | Befehl | Schalter |
|---|---|---|---|
| 🔫 [Waffen](features/combat.md#waffen) | Laser Gun, Laser-SMG, Lasergewehr, Monster mit dem Gravitationslaser | – | `guns` |
| ⬆️ [Aufrüsten](features/tools.md#aufrüsten) | Waffen, Mining-Geräte und Strahlen, jeder Wert mit eigenen Stufen | Upgrade-Bank | `upgrades` |
| ⚔️ [Kampf-Sachen](features/combat.md#kampf-sachen) | Energieklinge, Energieschild, Ration und Med-Kit | – | `combatGear` |

## [Raumanzug](features/suit.md) und [Werkzeug](features/tools.md)

| Funktion | Kurz | Befehl | Schalter |
|---|---|---|---|
| 🧑‍🚀 [Raumanzug](features/suit.md) | Anzug wie Netherit, baut schneller ab | – | `suit` |
| 🧰 [Module](features/suit.md#module) | Jetpack, Rucksack, Scanner und mehr in drei Stufen | `/suit` | `suitModules` |
| 🛡️ [Kampfanzug](features/suit.md#kampfanzug) | Sechs Materialien, Farbe, Verbesserungen | Upgrade-Bank | `combatSuit` |
| ⛏️ [Bohrer und Mining-Laser](features/tools.md#bohrer-und-mining-laser) | Flächen abbauen, mit Stufen | – | `miningTools` |
| 🔋 [Akku und Abnutzung](features/tools.md#akku-und-abnutzung) | Geräte laden und reparieren | – | `battery` |

## [Handel](features/trade.md)

| Funktion | Kurz | Befehl | Schalter |
|---|---|---|---|
| 🛒 [Shop](features/trade.md#shop) | Kaufen bei Nova, verkaufen bei Vega | `/shop` | `shop`, `selling`, `stationShops`, `ownGear` |
| 🔨 [Auktionshaus](features/trade.md#auktionshaus) | Stapel zum festen Preis an andere verkaufen | `/auction` | `auction` |
| 🚚 [Abholaufträge](features/trade.md#abholaufträge) | Fracht von anderen Spielern liefern lassen | `/auction` | `pickupOrders` |

## [Weiteres](features/more.md)

| Funktion | Kurz | Befehl | Schalter |
|---|---|---|---|
| 🚩 [Flaggen](features/flags.md) | Wehen an Mast, Säule und Wand, auf Wunsch mit Wind | `/flag` | `flags`, `flagWind` |
| 🏳️ [Flaggen-Shop](features/flags.md) | Iris in der Space Station verkauft alle Flaggen in drei Größen | Iris anklicken, `/npc create flags` | `flagShop` |
| 🐔 [Huhn beschwören](features/more.md#huhn-beschwören) | Hähnchen auf Ackerboden wird zum Huhn | – | `chicken`, `chickenReward` |
| 📊 [Seitenleiste](features/more.md#seitenleiste) | Welt, Space Coins und aktive Mission am Rand | `/sidebar` | `scoreboard` |
| 🔊 [Töne](features/more.md#töne) | Töne einzeln leiser oder ausstellen | `/settings` | – |
