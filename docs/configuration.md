# Konfiguration

Alle Dateien liegen in `plugins/CyberEnte-Space/`.

| Abschnitt | Datei | Inhalt |
|---|---|---|
| [Funktionen](#funktionen) | `config.json` | an und aus, was jeder Schalter bewirkt |
| [Besitzer der Fahrzeuge](#besitzer-der-fahrzeuge) | `config.json` | wann ein Fahrzeug frei wird |
| [`vehicle.json`](#vehiclejson) | `vehicle.json` | Tempo und Hupen |
| [Eigene Welten in der `bukkit.yml`](#eigene-welten-in-der-bukkityml) | `bukkit.yml` | Generatoren |
| [Welt-Gruppen](#welt-gruppen) | `/worlds group` | gemeinsames Inventar |
| [Leben auf Mond und Mars](#leben-auf-mond-und-mars) | `life.json` | Meteoroiden, Monster, Tiere |
| [Missionen](#missionen) | `missions.json` | Missionen, Belohnung, Scheitern |
| [Kampf-Sachen](#kampf-sachen) | `combat.json` | Klinge, Schild, Ration, Med-Kit, Panzerwagen |
| [Waffen und Strahlen](#waffen-und-strahlen) | `upgrades.json` | Stufen und Preise |
| [Akku und Abnutzung](#akku-und-abnutzung) | `battery.json` | Verbrauch, Laden, Reparatur |
| [Upgrade-Bank](#upgrade-bank) | `suit.json` | Module, Verbesserungen, Kampfanzug |
| [Shop](#shop) | `shop.json` | Angebot, NPCs, Ankauf |
| [Lager](#lager) | `config.json` | Reihen und Seiten |
| [Auktionshaus und Abholaufträge](#auktionshaus-und-abholaufträge) | `auction.json` | Grenzen, Gebühr, Lohn |
| [Flaggen](#flaggen) | `flag-settings.json`, `flags.json` | Grenzen, eigene Flaggen |
| [Datenbank](#datenbank) | Core | Tabellen, Daten je Server |
| [Umzug aus CyberEnte](#umzug-aus-cyberente) | – | was übernommen wird |

## Funktionen

`config.json` legt fest, was an ist. Neu installiert ist alles aus. Ändern im Spiel mit `/space features` oder `/space features enable|disable <funktion>` (sofort,
ohne Neustart; im Befehl in `snake_case` wie bei Minecraft, z. B. `armored_car`) oder in der Datei (gilt ab dem nächsten Start). Fehlt in einer vorhandenen Datei ein
Eintrag, wird er ergänzt und ist aus.

Die Schalter stehen nach Themen in Abschnitten; wer selbst Werte hat, hat den Schalter `enabled`. Eine Datei mit `configVersion` unter 4 (alle Schalter
unter `features`, `vehicleOwner` oben) baut das Plugin beim Start einmal so um und behält jeden Wert; nur Namen, die es nicht mehr gibt, fallen weg (Hinweis
im Log, z. B. `station_building`). In Dateien mit `configVersion` unter 3 ist ein fehlender Schalter dabei an.

```json
{
  "configVersion": 4,
  "missions": true,
  "recipes": true,
  "scoreboard": true,
  "worlds": {
    "lobby": true,
    "lobbyHome": true,
    "moon": true,
    "mars": true,
    "earth": false,
    "nether": false,
    "end": false,
    "verdania": false,
    "warps": false,
    "command": true
  },
  "stations": {
    "moon": true,
    "shops": false,
    "chest": false,
    "bases": false,
    "duckTown": false,
    "safeZones": false,
    "guards": false,
    "zoneBorder": false,
    "airGenerator": false
  },
  "life": {
    "cows": true,
    "moonMonsters": false,
    "marsMonsters": false,
    "marsAnimals": false,
    "verdaniaAnimals": false,
    "meteoroids": true,
    "meteorShowers": false,
    "chicken": true,
    "chickenReward": true
  },
  "vehicles": {
    "enabled": true,
    "cars": true,
    "armoredCar": false,
    "bedrockCars": false,
    "boats": true,
    "ufo": true,
    "ships": true,
    "planes": false,
    "rockets": false,
    "tractorBeam": false,
    "races": false,
    "owner": { "unusedMinutes": 30, "awayMinutes": 30 }
  },
  "gear": {
    "suit": true,
    "suitModules": false,
    "combatSuit": false,
    "upgrades": false,
    "battery": false,
    "guns": false,
    "lasers": true,
    "gravityLaser": false,
    "combatGear": false,
    "miningTools": false,
    "ownGear": false
  },
  "trade": {
    "shop": true,
    "selling": false,
    "auction": false,
    "pickupOrders": false,
    "cargoBoxes": false
  },
  "flags": {
    "enabled": true,
    "wind": false,
    "shop": false
  },
  "storage": {
    "enabled": false,
    "maxPages": 2,
    "own": { "rowPrices": [50, 100, 150], "pagePrices": [500] }
  }
}
```

In den Tabellen und im Befehl heißt eine Funktion wie ihr Schlüssel in der Datei. Anders heißen nur: `vehicle` (`vehicles.enabled`), `station`
(`stations.moon`), `stationShops` (`stations.shops`), `stationChest` (`stations.chest`), `worlds` (`worlds.command`), `worldWarps` (`worlds.warps`),
`flags` (`flags.enabled`), `flagWind` (`flags.wind`), `flagShop` (`flags.shop`) und `storage` (`storage.enabled`).

**Fahrzeuge**

| Funktion | Ausgeschaltet heißt |
|---|---|
| `vehicle` | Es gibt gar keine Fahrzeuge, auch `cars`, `boats`, `ufo`, `ships`, `planes` und `rockets` ruhen |
| `cars`, `boats` | Autos oder Boote verschwinden aus der Welt, wer drin sitzt, steigt aus. Ihr Platz bleibt gespeichert, beim Anschalten stehen sie wieder da. Die Items bleiben, lassen sich aber nicht hinstellen. Ohne beide fehlen Menüknopf und Hilfe, ohne `ufo`, `ships` und `planes` auch `/vehicle` |
| `armoredCar` | Standard. Den [Panzerwagen](features/vehicles.md#panzerwagen) gibt es weder im Shop noch mit `/give`, stehende verschwinden wie andere Autos und kommen beim Einschalten wieder. Braucht `cars`. **Eingeschaltet** trifft sein Laser auch Spieler; Raketen schießt er nur mit `rockets` |
| `bedrockCars` | Standard. Bedrock-Spieler sehen das Kampfauto als Modell am Rüstungsständer. **Eingeschaltet** ist es für sie eine eigene Entity mit rollenden Rädern, Maul und Licht. Braucht `cars`, Geyser auf diesem Server und dort die [Erweiterung](concepts/cars.md#eigene-entity-für-bedrock). Fehlt etwas, bleibt das alte Aussehen |
| `ufo` | UFOs verschwinden aus der Welt, wer drin sitzt, steigt aus und sinkt langsam zu Boden. Ihr Platz bleibt gespeichert, beim Anschalten stehen sie wieder da. UFO-Items bleiben, lassen sich aber nicht hinstellen; craften geht nicht |
| `ships` | Dasselbe für Späher, Rettungsschiff, Frachter und Jäger. Laderaum und Tiere bleiben gespeichert, sind aber zu. |
| `planes` | Standard. [Flugzeuge](features/vehicles.md#flugzeuge) gibt es weder im Shop noch an der Werkbank oder mit `/give`; stehende verschwinden wie die Schiffe und kommen beim Einschalten mit Ladung wieder. Eine `shop.json` von früher bekommt die Gruppe „Flugzeuge“ nicht von selbst |
| `rockets` | Standard. Jäger, Kampfflugzeug und Panzerwagen haben nur ihren Laser, Raketen lassen sich weder craften noch kaufen; vorhandene bleiben im Inventar. **Eingeschaltet** schießen sie [Raketen](features/vehicles.md#raketen-und-laser-des-jägers), die auch Spieler treffen |
| `cargoBoxes` | Standard. Es gibt Verladekisten und den losen Laderaum wie bisher. Boxen, die schon da sind, kann man noch öffnen, bewegen, ausladen und einpacken, aber nicht kaufen, aufstellen oder einladen. Braucht `storage` |
| `tractorBeam` | Standard. Das Rettungsschiff nimmt Tiere per Klick mit, der Frachter keine. Das UFO hat seinen Strahl immer |
| `races` | Laufende Rennen fallen aus, Einsätze kommen zurück, alle sind wieder dort, wo sie vorher waren. Die Rennwelt wird gelöscht, `/race`, Menüknopf, Auto und Bestenlisten in der Lobby fehlen. Bestzeiten bleiben. Braucht `cars` und einen Server, der Welten erzeugen kann (nicht Folia) |

**Welten**

| Funktion | Ausgeschaltet heißt |
|---|---|
| `moon` | Keine neuen Mondwelten, kein UFO-Flug zum Mond (zurück schon), keine Schwerkraft. Auch `station`, `cows`, `meteoroids`, `lasers` und `missions` ruhen. Vorhandene Mondwelten bleiben samt Gelände |
| `mars` | Keine neuen Marswelten, keine Missionen auf dem Mars, keine Marsstation, kein UFO-Flug zum Mars, keine höheren Sprünge, wer auf dem Mars ist, wechselt in den Survival-Modus |
| `earth`, `nether`, `end` | Standard. Die Welten werden nicht angelegt; gibt es sie schon, bleiben ihre Stationen geschützt, aber ohne Warp, Reiseziel und Missionen. **Eingeschaltet** legt das Plugin die [Welt](features/worlds.md#erde-nether-und-end) dieses Namens einmal an und baut ihre Station. `nether` braucht `earth`. Gibt es schon eine andere Welt mit dem Namen, passiert nichts, eine Warnung steht im Log. Auf Folia geht das Anlegen nicht |
| `verdania` | Standard. Die Welt wird nicht angelegt; gibt es sie schon, bleibt sie, aber ohne Warp, Reiseziel und Missionen. **Eingeschaltet** legt das Plugin [Verdania](features/worlds.md#verdania) einmal an und baut die Station. Für eine vorhandene andere Welt und Folia gilt dasselbe wie bei `earth` |
| `lobby` | Keine neuen Lobby-Welten, kein UFO-Flug zur Hauptstation; in vorhandenen ruht der Schutz (Schaden, Hunger, Bauen, Mobs, Zurückschleudern bei Sturz und an der Grenze). Wer von einem anderen Server kommt, steht dort, wo er zuletzt war. Auch `lobbyHome` ruht. Die Welt bleibt samt Station |
| `lobbyHome` | Beitritt, Tod und `/spawn` führen wie in Minecraft in die Hauptwelt oder zum Bett. **Eingeschaltet** führen sie in die Lobby, sobald eine geladen ist: Wer beitritt und zuletzt in einer anderen Welt war, bleibt dort. Wer stirbt, kommt aus jeder Welt in die Krankenstation der Lobby, auch mit Bett oder Seelenanker (dessen Ladung verbraucht Minecraft trotzdem). Der Rückweg aus dem Ende ist kein Tod: Da zählt das Bett weiter. Die Krankenstation wird je Lobby einmal gebaut, auch in vorhandenen, aber nur, wenn dort nichts verändert wurde; sonst steht es im Log und es geht zum Spawn der Lobby. `/return` führt nicht in die Hauptwelt. Admins kommen mit `/worlds tp` hin |
| `cows` | Es kommen keine neuen Mondkühe; vorhandene bleiben. „Mondkühe retten“ gibt es solange nicht |
| `meteoroids` | Es fallen keine neuen Meteoroiden, auch nicht beim Retten der Mondkühe |
| `meteorShowers` | Standard. Etwa alle zehn Minuten fällt ein leichter Meteoroid. **Eingeschaltet** kommen sie öfter, größer und mit mehr Schaden, ab und zu als angekündigter Schauer. Werte: [`life.json`](#leben-auf-mond-und-mars) |
| `lasers` | Laser schießen nicht, craften geht nicht; aufgestellte bleiben stehen und lassen sich abbauen |
| `moonMonsters` | Standard. Auf dem Mond erscheinen die üblichen Monster. **Eingeschaltet** nur auf der Nachtseite, höchstens drei auf einmal in der Nähe, und weit draußen selten ein kleiner Trupp Plünderer |
| `marsMonsters` | Standard. Auf dem Mars gibt es keine eigenen Monster, vorhandene verschwinden beim Ausschalten. **Eingeschaltet** erscheinen Plünderer, Staubläufer und Felsbrocken |
| `marsAnimals` | Standard. Es kommen keine neuen Rostschafe und Panzerlinge, vorhandene bleiben |
| `verdaniaAnimals` | Standard. Es kommen keine neuen Tiere auf Verdania, vorhandene bleiben. Braucht `verdania` |
| `worlds` | `/worlds`, Menüknopf und Hilfe fehlen. Vorhandene Welten und Gruppen bleiben, CyberEnte lädt sie beim Start |
| `worldWarps` | Standard. Zu Welten ohne Station führt kein Warp. **Eingeschaltet** bekommt jede geladene Welt einen, der wie sie heißt und zu ihrem Spawn führt, auch neue aus `/worlds`; ist sie weg, fehlt er. Die Hauptwelt, ihr Nether und ihr End bekommen keinen, ebenso Welten, in die schon ein Warp zur Hauptstation oder einer Station führt. Ein eigener Warp gleichen Namens aus `/setwarp` ist solange verdeckt. Die Warps selbst schaltet CyberEnte (`warps`) |
| `recipes` | In allen Welten gelten die normalen Rezepte, `/recipes` fehlt, Endertruhen und Portale gehen auf. Welche Welten Zufallsrezepte haben, bleibt gespeichert |

**Stationen**

| Funktion | Ausgeschaltet heißt |
|---|---|
| `station` | In Mondwelten entstehen weder Station noch Landebahn noch Gang; beim Einschalten werden sie nachgebaut. Fertige bleiben stehen |
| `zoneBorder` | Standard. Wo der geschützte Bereich um Stationen, Landeplätze und Gang aufhört, sieht man nicht. **Eingeschaltet** zeigt eine blaue Wand aus Partikeln die Grenze, auf der Höhe des Spielers und deshalb auch beim Fliegen, jedem nur das Stück im Umkreis von 24 Blöcken (höchstens 200 Partikel alle 10 Ticks). Beim Betreten und Verlassen kommt eine Meldung. Die Wand blendet jeder in den `/settings` für sich aus, die Meldung bleibt. Am Schutz selbst ändert sich nichts |
| `airGenerator` | Standard. Jeder dichte Raum mit Tür hat Luft, auch ohne Gerät. Aufgestellte Lufterzeuger und Luftleitungen bleiben stehen, craften geht nicht. **Eingeschaltet** hat auf Mond und Mars nur noch der Raum Luft, in dem ein [Lufterzeuger](features/stations.md#lufterzeuger-und-luftleitungen) steht oder zu dem eine Leitung führt, auch bei Räumen, die Spieler schon gebaut haben. Fertige Stationen bekommen Gerät und Leitungen einmal eingebaut, wenige Sekunden nach dem Einschalten; Blöcke, die Spieler dort geändert haben, bleiben. Beim Ausschalten bleiben sie stehen |
| `bases` | Standard. Die Stationen bleiben, wie sie sind, draußen entsteht nichts. Fertige Flügel, Bahnen und Basen bleiben stehen, Nebenbasen mit Schutz und Lager, aber ohne Warp und Missionen. **Eingeschaltet** bekommen die Stationen auf Mond und Mars zwei Flügel und eine Start- und Landebahn, auch vorhandene, und in neuen Chunks entstehen [Nebenbasen und kaputte Basen](features/stations.md#basen). Land, das bei ausgeschaltetem Schalter erkundet wurde, bekommt keine mehr |
| `duckTown` | Standard. [Quakenburg](features/duck-town.md), die Stadt der Enten auf der Erde, wird nicht gebaut; eine fertige bleibt stehen und geschützt. Enten, Warp und `/town` fehlen. Braucht `earth`. **Eingeschaltet** entsteht sie einmal nahe der Erdstation, [nur auf unberührtem Land](features/duck-town.md#bauen), mit Straße und Warp `quakenburg`, und die Enten ziehen ein. Mit `missions` und `shop` gibt es dort [Missionen](features/duck-town.md#missionen) und einen [Markt](features/duck-town.md#waren). |
| `safeZones` | Standard. In den geschützten Zonen gibt es Schaden wie überall. **Eingeschaltet** nehmen dort auf allen Planeten nur noch [Monster Schaden](features/stations.md#wachen) |
| `guards` | Standard. In den geschützten Zonen gibt es Monster wie überall. **Eingeschaltet** halten [Wachen](features/stations.md#wachen) die Zonen auf allen Planeten frei. Beim Ausschalten verschwinden sie sofort |
| `storage` | Standard. Kisten und Endertruhen in den Stationen sind normale Kisten und Endertruhen. Was in den Lagern liegt, bleibt gespeichert, offene schließen sich. **Eingeschaltet** öffnen sie das [Lager](features/stations.md#lager) der Spieler, und fertige Stationen bekommen einmal zwei Kisten und eine Endertruhe dazu, wo Platz ist. Beim Ausschalten bleiben sie stehen |
| `stationChest` | Standard. Die Redstone-Truhen der Stationen sind normale Kisten. Was in den Stationskisten liegt, was früher eingezahlt wurde und der Verlauf bleiben gespeichert, offene schließen sich, der Text darüber verschwindet. **Eingeschaltet** öffnen sie die [Stationskiste](features/stations.md#stationskiste). Braucht `storage` |

**Missionen und Kampf**

| Funktion | Ausgeschaltet heißt |
|---|---|
| `missions` | Die Missionsleiter und `/mission` fehlen, der Fortschritt bleibt gespeichert. Kristalle und Marserz lassen sich weiter abbauen, Kühe in Not, Gefangene und Gegner verschwinden |
| `gravityLaser` | Standard. Missionen mit [schwerer Fracht](features/missions.md#schwere-fracht) fehlen, der Gravitationslaser steht nicht im Shop und tut nichts. Schwere Objekte verschwinden und liegen beim Einschalten wieder am Start |
| `guns` | Standard. [Laser Gun und Lasergewehr](features/combat.md#waffen) fehlen in Shop und Kampfmissionen und schießen nicht, das Rezept geht nicht, der Gravitationslaser packt keine Monster. **Eingeschaltet** treffen sie auch Spieler, wenn PvP in der Welt an ist. Monster packt der Gravitationslaser nur, wenn auch `gravityLaser` an ist |
| `combatGear` | Standard. Shop und Kampfmissionen haben die gewohnten Sachen aus Minecraft, ein normaler Schild hält Laser auf. **Eingeschaltet** gibt es [Energieklinge, Energieschild, Weltraum-Ration und Med-Kit](features/combat.md#kampf-sachen), Leiter leihen Klinge und Schild, und Laser gehen durch normale Schilde. Beim Ausschalten bleiben vorhandene Items; die Klinge stößt nicht mehr und das Med-Kit heilt nicht |

**Raumanzug und Werkzeug**

| Funktion | Ausgeschaltet heißt |
|---|---|
| `suit` | Raumanzüge lassen sich nicht craften, die Hilfe fehlt. Fertige bleiben und wirken weiter. Auch `suitModules` ruht |
| `suitModules` | Standard. Es gibt nur Anzüge aus Netherit und keine Module, `/suit` und die Upgrade-Bank tun nichts. **Eingeschaltet** gibt es auch Anzüge aus Leder, Eisen und Diamant und [Module](features/suit-and-tools.md#module-für-den-raumanzug), und jede Hauptstation bekommt einmal eine Upgrade-Bank, wo Platz ist, auch eine schon fertige. Beim Ausschalten bleibt alles in den Anzügen, auch der Inhalt der Rucksäcke: Offene schließen sich, Module wirken nicht. Beim Einschalten ist alles wieder da |
| `combatSuit` | Standard. Anzüge sehen aus wie bisher und wirken in jedem Material voll, es gibt keine aus Kette und Kupfer. **Eingeschaltet** werden alle Anzüge zu [Kampfanzügen](features/suit-and-tools.md#kampfanzug): neues Aussehen mit Farbe, sechs Materialien, Verbesserungen und auf Java ein Fenster an der Upgrade-Bank. Braucht `suitModules` und ein Resource Pack mit dem Kampfanzug. Beim Ausschalten bleiben Verbesserungen und Farbe im Anzug und ruhen |
| `upgrades` | Standard. Laser Gun, Lasergewehr, Energieklinge, Gravitationslaser und Traktorstrahl haben ihre üblichen Werte. **Eingeschaltet** bekommt jeder ihrer Werte an der Upgrade-Bank [eigene Stufen](features/combat.md#waffen-und-strahlen-aufrüsten). Braucht `suitModules`. Beim Ausschalten bleiben gekaufte Stufen gespeichert und ruhen |
| `battery` | Standard. Geräte halten unbegrenzt, nur Klinge und Raumanzug haben ihre normale Haltbarkeit. **Eingeschaltet** haben Waffen, Mining-Geräte, Gravitationslaser und Jetpack [Akku und Abnutzung](features/suit-and-tools.md#akku-und-abnutzung). Braucht `suitModules`, weil man an der Upgrade-Bank repariert. Beim Ausschalten bleiben beide Werte gespeichert und ruhen |
| `miningTools` | Standard. [Bohrer und Mining-Laser](features/suit-and-tools.md#bohrer-und-mining-laser) fehlen im Shop, lassen sich nicht craften und bauen nichts ab. Vorhandene bleiben samt Stufen |

**Handel**

| Funktion | Ausgeschaltet heißt |
|---|---|
| `shop` | `/shop`, Menüknopf und Hilfe fehlen, Nova verschwindet aus den Stationen. Mit `/npc` aufgestellte bleiben und sagen, dass geschlossen ist. Auch `selling`, `stationShops` und `ownGear` ruhen. Ein schon bezahlter Kauf wird trotzdem geliefert |
| `selling` | Standard. Niemand kauft etwas an, Vega fehlt. **Eingeschaltet** steht sie in den Stationen neben Nova, siehe [Ankauf](#ankauf). Beim Ausschalten schließen sich offene Fenster, die Sachen gehen zurück (was nicht ins Inventar passt, fällt vor den Spieler), ein laufender Verkauf wird noch bezahlt |
| `stationShops` | Standard. Jede Nova und `/shop` überall verkaufen alles. **Eingeschaltet** hat jede Station die Gruppen, die in `shop.json` bei `stations` stehen, gekauft wird nur bei Nova, `/shop` zeigt sonst nur, was es wo gibt. Dasselbe gilt für den Ankauf |
| `ownGear` | Standard. Missionsleiter leihen Laser Gun, Gravitationslaser und Weizen. **Eingeschaltet** steht bei der Mission und in `/mission`, was fehlt und wo man es kauft. Was auf diesem Server nicht zu kaufen ist, leihen sie weiter. Fracht und Datenspeicher gibt immer die Mission |
| `auction` | Standard. Niemand kann im Auktionshaus etwas anbieten oder kaufen; ohne `pickupOrders` gibt es auch `/auction` nicht. Offene Angebote laufen weiter und kommen danach ins Lager zurück, angefangene Käufe werden fertig. Braucht `storage` |
| `pickupOrders` | Standard. Verladekisten lassen sich nicht craften oder aufstellen, Aufträge nicht aufgeben, annehmen, einladen oder abliefern. Aufträge und Löhne bleiben gespeichert. Besitzer können ihre Kisten weiter öffnen, Aufträge zurückziehen und leere Kisten abbauen. Wer unterwegs ist, verliert den Auftrag nach seiner Frist, die Fracht bleibt in der Kiste. Braucht `storage`: Ohne Lager bleiben die Kisten zu |

**Sonstiges**

| Funktion | Ausgeschaltet heißt |
|---|---|
| `chicken` | Hähnchen auf Ackerboden tun nichts mehr; laufende Beschwörungen enden normal. Auch `chickenReward` ruht |
| `chickenReward` | Nach dem Beschwören gibt es keine Überraschung (Hase, Blitz, Partikel, Truhe) |
| `scoreboard` | Die Seitenleiste und `/sidebar` fehlen. Wer sie ausgeblendet hat, bei dem bleibt sie es nach dem Einschalten |

## Besitzer der Fahrzeuge

```json
"vehicles": { "owner": { "unusedMinutes": 30, "awayMinutes": 30 } }
```

Nach so vielen Minuten ist ein Fahrzeug [frei für alle](features/vehicles.md#besitzer-der-fahrzeuge): `unusedMinutes` ohne den Besitzer darin (1 bis 43200), `awayMinutes` seit er den
Server verlassen hat (0 bis 43200, 0 = sofort). Gilt ab dem nächsten Start.

## `vehicle.json`

Autos und Boote: Höchstgeschwindigkeiten und Hupen (seit 3.9.1, vorher Abschnitt `vehicle` in `config.json`). Wie bei
`config.json` werden fehlende Schlüssel beim Start ergänzt, Werte außerhalb ihres Bereichs begrenzt (Warnung im Log),
Änderungen brauchen einen Neustart. Die 16 Farben sind fest im Plugin (sie müssen zu den Modellen im Resource
Pack passen).

```json
{
  "configVersion": 4,
  "maxSpeedKmh": 43.2, "maxReverseSpeedKmh": 10.8, "maxWaterSpeedKmh": 5.76,
  "modelMaxSpeedKmh": { "classic": 43.2, "sports": 72.0, "sedan": 54.0, "compact": 36.0, "van": 32.4, "rover": 36.0, "battle": 54.0, "armored": 28.8, "speedboat": 72.0, "motorboat": 54.0, "fishingboat": 32.4 },
  "modelSpaceSpeedKmh": { "rover": 50.0 },
  "maxCarsPerChunk": 8,
  "maxAnimalsInUfo": 6,
  "recipes": false,
  "shipRecipes": true,
  "horns": {
    "classic": { "sound": "minecraft:block.note_block.didgeridoo", "volume": 1.5,
      "notes": [{ "note": 16, "ticks": 5 }, { "note": 16, "ticks": 5 }], "packSound": "cyberente:vehicle/horn.classic" },
    "melody": { "sound": "minecraft:block.note_block.pling", "volume": 1.5,
      "notes": [{ "note": 6, "ticks": 3 }, { "note": 6, "ticks": 3 }, { "note": 6, "ticks": 3 },
                { "note": 11, "ticks": 6 }, { "note": 15, "ticks": 9 }, …zweimal, der letzte Ton 12 Ticks] },
    "siren": { "sound": "minecraft:block.note_block.bit", "volume": 2.5,
      "notes": [{ "note": 15, "ticks": 2 }, { "note": 15, "ticks": 2 }, { "note": 20, "ticks": 2 }] },
    "truck": { "sound": "minecraft:block.note_block.didgeridoo", "volume": 2.5,
      "notes": [{ "note": 4, "ticks": 0 }, { "note": 8, "ticks": 10 }, { "note": 4, "ticks": 0 }, { "note": 8, "ticks": 10 }] },
    "bell": { "sound": "minecraft:block.note_block.bell", "volume": 1.0,
      "notes": [{ "note": 18, "ticks": 3 }, { "note": 18, "ticks": 6 }] },
    "boat": { "sound": "minecraft:block.note_block.didgeridoo", "volume": 3.0,
      "notes": [{ "note": 0, "ticks": 0 }, { "note": 7, "ticks": 8 }, { "note": 0, "ticks": 0 }, { "note": 7, "ticks": 8 }] }
  }
}
```

| Schlüssel | Standard | Bereich | Bedeutung |
|---|---|---|---|
| `configVersion` | `4` | – | Aufbau der Datei, nicht von Hand ändern (2 seit 3.9.2: die Standard-Sounds `cyberente:horn.<art>` aus 3.9.1 werden beim Start in `cyberente:vehicle/horn.<art>` umbenannt; 3 seit 3.9.3: die alte kurze Standard-Melodie wird durch die längere ersetzt; 4 seit 3.9.5: das klassische Auto übernimmt `maxSpeedKmh` in `modelMaxSpeedKmh`; eigene Werte bleiben jeweils) |
| `maxSpeedKmh` | `43.2` | 1–100 | Höchstgeschwindigkeit vorwärts an Land für Modelle, die in `modelMaxSpeedKmh` fehlen (km/h, 1 Block = 1 m) |
| `modelMaxSpeedKmh` | siehe oben | je 1–100 | Höchstgeschwindigkeit vorwärts je Modell, Autos an Land (Boote: auf dem Wasser; an Land kriechen sie mit 3,6 km/h). Jedes Modell erreicht sie in etwa 2 s (schnellere beschleunigen stärker); im Wasser gilt höchstens `maxWaterSpeedKmh`, rückwärts höchstens `maxReverseSpeedKmh`. Fehlende Modelle werden ergänzt |
| `modelSpaceSpeedKmh` | `rover` 50 | je 1–100 | Höchstgeschwindigkeit in Weltraumwelten (Mond, Mars, Gruppe `space`) je Automodell; Modelle, die hier fehlen, fahren dort wie überall |
| `maxReverseSpeedKmh` | `10.8` | 1–100 | Höchstgeschwindigkeit rückwärts |
| `maxWaterSpeedKmh` | `5.76` | 1–100 | Höchstgeschwindigkeit der Autos im Wasser |
| `maxCarsPerChunk` | `8` | 1–50 | So viele Fahrzeuge dürfen in einem Chunk stehen; ein weiteres lässt sich dort nicht hinstellen |
| `maxAnimalsInUfo` | `6` | 1–12 | So viele Tiere passen in ein UFO; ein weiteres bleibt unter ihm hängen |
| `recipes` | `false` | – | Fahrzeuge lassen sich craften: oben Zutat, Glas, Zutat; Mitte Eisenbarren, Redstoneblock, Eisenbarren; unten Leder, leer, Leder, bei Booten in der Mitte ein Eichenboot. Die Zutat bestimmt das Modell (`ingredient` in `vehicle-models.json`, beim Kampfauto ein Eisenschwert). Ausgeschaltet bekommen Spieler Autos und Boote nur aus dem Shop oder von Admins. Gilt nach einem Neustart |
| `shipRecipes` | `true` | – | Dasselbe für UFO, Raumschiffe und Flugzeuge. Auf `false` gibt es sie nur aus dem Shop oder von Admins. Gilt nach einem Neustart |
| `flags` | `/flag` fehlt, Flaggen sind nicht zu sehen und nicht zu setzen. Gesetzte bleiben gespeichert und kommen beim Einschalten wieder |
| `flagWind` | Standard. Jede Flagge zeigt dorthin, wohin sie gesetzt wurde. **Eingeschaltet** hat jede Welt einen Wind, der langsam die Richtung wechselt: Flaggen an [frei stehenden Masten](concepts/flags.md#wind) drehen sich mit, alle anderen wehen gegen den Wind nur schwächer. Braucht `flags`. Beim Umschalten drehen sie sich langsam zum Wind bzw. zurück |
| `flagShop` | Standard. Flaggen gibt es nur mit `/flag item`. **Eingeschaltet** steht Iris in der Hauptstation und verkauft sie, weitere stellt `/npc create flags` auf. Braucht `flags` und Space Coins |
| `horns.classic`, `.melody`, `.siren`, `.truck`, `.bell`, `.boat`, `.ufo` | siehe oben | – | Die sieben Hupen (Klassisch, Melodie, Martinshorn, Lkw, Fahrradklingel, Bootshupe, UFO; das Beispiel oben kürzt Martinshorn und Bootshupe – Standard sind beim Martinshorn je 6 × Ton 15 und 6 × Ton 20 mit 2 Ticks, zweimal hintereinander, bei der Bootshupe 5 × der Akkord 0 + 7 alle 8 Ticks (2 s); Leertaste im Auto, in der Leiste in jedem Fahrzeug, Auswahl mit `/vehicle horn`; die neueren Hupen stehen nicht in der Datei): `sound` = Sound-Name (z. B. `minecraft:block.note_block.bell`; Notenblock-Instrumente: harp, bass, bell, flute, chime, guitar, xylophone, iron_xylophone, cow_bell, didgeridoo, bit, banjo, pling), `volume` 0.1–4 (über 1 weiter hörbar), `notes` 1–32 Töne mit `note` 0–24 wie am Notenblock (12 = Grundton, 24 = eine Oktave höher) und `ticks` 0–20 bis zum nächsten Ton (20 = 1 s; 0 = gleichzeitig mit dem nächsten). Höchstens 5 s je Hupe, der Rest wird abgeschnitten. Während die Tonfolge läuft (und 5 Ticks danach) hupt die Leertaste nicht erneut. Ungültiger Sound oder keine Töne → Standard-Hupe (Warnung im Log). `packSound` = eigener Sound aus dem [Resource Pack](https://github.com/CyberDuckSpace/minecraft-cyberente-resource-pack) (Standard `cyberente:vehicle/horn.<art>`, ab Pack 3.0.4; beim UFO keiner), den Spieler mit Pack einmal statt der Tonfolge hören – Bedrock-Spieler immer, Java-Spieler, wenn der Server ihnen das Pack geschickt hat (Updater oder `server.properties`) und es geladen ist; alle anderen hören die Tonfolge. `""` = immer die Tonfolge. Fehlt der Schlüssel, wird der Standard ergänzt |

**Umzug:** Fehlt `vehicle.json`, wird beim Start einmal die von CyberEnte (`plugins/CyberEnte/vehicle.json`) kopiert. Die
alte Datei bleibt liegen, CyberEnte liest sie nicht mehr. Wer von CyberEnte 3.9.0 oder älter kommt, startet vorher einmal 3.10.7,
sonst gelten Standardwerte.

## Eigene Welten in der `bukkit.yml`

Mond, Mars und Lobby gehen auch als Welt aus der `bukkit.yml`: `generator: CyberEnte-Space:MOON`, `:MARS` oder
`:LOBBY`. Die alte Schreibweise `CyberEnte:MOON` geht weiter.

## Welt-Gruppen

Mond und Mars sind Survival-Welten und können in einer Gruppe sein (`/worlds group`). Für Orions Missionen müssen Mond, Mars
und Lobby in derselben Gruppe sein: Sonst fehlen Fracht und Erze nach dem Weltwechsel im Inventar. Das UFO reist als Fahrzeug mit und
braucht zum Fliegen kein Item.

Erde, Nether und End kommen beim Anlegen in die Gruppe von Mond oder Mars, wenn diese eine haben, sonst in keine. Ändern wie bei allen mit `/worlds group`.

## Leben auf Mond und Mars

`life.json` legt fest, wie gefährlich Mond und Mars sind und was ihre Bewohner hinterlassen. Änderungen gelten nach einem Neustart. Für fehlende und
falsche Werte gilt der Standard (Hinweis im Log).

| Schlüssel | Standard (Mars / Mond) | Bedeutung |
|---|---|---|
| `monsters.lootPerHour` | `25` | So viele Monster und Marstiere zusammen hinterlassen einem Spieler je Stunde eigene Beute, danach nichts mehr |
| `monsters.<planet>.chancePerMinute` | `25` / `3` | Chance in Prozent je Spieler und Minute auf eine Gruppe; auf dem Mars nachts und jeweils weit draußen je die Hälfte mehr |
| `monsters.<planet>.zoneDistance` | `48` / `150` | Mindestabstand von Gruppe und Spieler zu geschützten Zonen (Blöcke) |
| `monsters.<planet>.farDistance` | `400` / `800` | Ab hier von der Station aus gilt es als weit draußen: mehr und größere Gruppen |
| `monsters.<planet>.maxNearPlayer`, `maxPerWorld` | `8`, `40` / `3`, `9` | Höchstens so viele im Umkreis von 56 Blöcken und in der Welt |
| `monsters.<planet>.minSquad`, `maxSquad` | `3`, `5` / `2`, `3` | Größe eines Trupps Plünderer mit Anführer |
| `monsters.<planet>.strengthPercent` | `100` / `60` | Leben und Schaden in Prozent der Werte unter `kinds` |
| `kinds.<art>.health`, `damage`, `loot` | siehe Datei | Leben und Schaden in halben Herzen für `raider`, `raider_leader`, `dust_runner`, `boulder`. Beute: `item`, `min`, `max`, `chance` (Prozent) |
| `animals.chancePerMinute`, `maxNearPlayer` | `30`, `6` | Dasselbe für die Tiere des Mars, `rust_sheep` und `shellback` mit eigener `loot` |
| `verdania.chancePerMinute`, `maxNearPlayer` | `25`, `4` | Dasselbe für die Tiere auf Verdania: `glow_panda`, `crystal_deer`, `glow_parrot` und `fog_cat`, `loot` ist leer |
| `moon.maxMonstersNear` | `3` | Die üblichen Monster auf der Nachtseite des Mondes: Sind so viele im Umkreis von 48 Blöcken, kommen keine neuen |
| `meteoroids.everyMinutes` | `3` | Im Schnitt fällt je Spieler einer in dieser Zeit. Krater mit Erz gibt es nicht öfter als sonst |
| `meteoroids.damage`, `radius` | `12`, `8` | Schaden in der Mitte (halbe Herzen) und wie weit er reicht (Blöcke) |
| `meteoroids.showerEveryMinutes`, `showerRocks` | `45`, `14` | Abstand der Schauer im Schnitt und Meteoroiden je Spieler (höchstens für vier) |

## Missionen

`missions.json` enthält die Missionen aller Missionsleiter. Weitere einfach in die Liste eintragen und neu starten. Einträge mit Fehlern werden übersprungen (Hinweis im Log).

Bringt ein Update neue Missionen mit, hängt das Plugin sie beim Start einmal hinten an; eigene Einträge bleiben, wie sie sind.
Was es schon angehängt hat, steht in `known`: Eine gelöschte Mission kommt deshalb nicht wieder. Wer sie zurück will, löscht
ihre `id` auch dort.

```json
{
  "id": "redstone",
  "name": "Redstone",
  "description": "Das Labor braucht Nachschub.",
  "leader": "luna",
  "type": "mining",
  "requires": { "level": 2, "missions": { "moon_crystal": 3 } },
  "task": { "type": "deliver", "item": "redstone" },
  "repeatLast": false,
  "fail": { "minutes": 20, "on": ["player_died"] },
  "stages": [
    { "amount": 64, "coins": 10, "experience": 50, "items": { "diamond": 1 } }
  ]
}
```

- `id`: Darunter ist der Fortschritt gespeichert, also nicht mehr ändern. Erlaubt sind `a-z`, `0-9` und `_`.
- `leader`: wer sie anbietet, `luna` (Mond), `ares` (Mars), `gaia` (Erde), `silva` (Verdania), `orion` (Lobby) oder `mathilde` (Quakenburg). Fehlt er, richtet es sich nach der Aufgabe:
  Mondkristalle, Kühe und Sonden bei Luna, Marserz bei Ares, andere Items bei beiden. Weitere Missionsleiter bringt ein
  Plugin über die [API](missions-api.md) mit, hier steht dann seine `id`.
- `type`: für welches Level sie zählt, `mining`, `rescue`, `salvage`, `transport` oder `combat`. Fehlt er, passt er zur Aufgabe.
- `requires`: was man vorher braucht, darf fehlen. `level` ist das Level im Typ der Mission (1 bis 10), `missions` sagt, wie viele
  Stufen anderer Missionen geschafft sein müssen. Gibt es eine davon nicht mehr, gilt sie nicht als Bedingung.
- `task`: was zu tun ist. `amount` in der Stufe zählt, wie viel davon.

  | `type` | Aufgabe |
  |---|---|
  | `deliver` | Items bringen, dazu gehört `item` oder `items` mit mehreren; die Zahlen sind die Anteile, `amount` die Summe |
  | `rescue_cows` | Mondkühe in die Raumstation führen; höchstens 6 stehen gleichzeitig bereit |
  | `recover_probe` | Datenspeicher aus Sonden holen, eine Sonde nach der anderen; `target` ist `moon` (Standard) oder `earth` |
  | `repair` | `target` ist `radio_mast` (Mond), `rover` (Mars) oder `weather_mast` (Erde), `items` das Material für jedes Stück |
  | `defeat` | Gegner besiegen, `target` ist `pirates` (Mond), `guards` (Mars), `bandits` (Erde) oder `poachers` (Verdania) |
  | `rescue_people` | Gefangene auf dem Mars befreien und in die Station bringen; höchstens 4 gleichzeitig |
  | `rescue_animals` | Seltene Tiere auf Verdania von Wilderern befreien und in die Station bringen; höchstens 4 gleichzeitig |
  | `transport` | Fracht abwechselnd zwischen Luna und Ares liefern |
  | `signal` | Leuchtfeuer einschalten, abwechselnd auf Mond und Mars |
  | `haul` | [Schwere Fracht](features/missions.md#schwere-fracht) mit dem Gravitationslaser bewegen, nur mit `gravityLaser`: `target` ist `container`, `engine` oder `satellite`, `from` der Start und `to` das Ziel, dazu das Beispiel unten |
  | `town_errand` | Pakete zwischen den Enten von Quakenburg zustellen |
  | `town_search` | Versteckte Glitzerfedern in Quakenburg finden |
  | `pond_race` | Runden mit dem Boot auf dem Teich, jede mit weniger Zeit |
  | `town_repair` | Uhr, Pumpe und Kran in Quakenburg reparieren, `items` ist das Material für jedes Stück |

  Weitere Arten bringen Plugins über die [API](missions-api.md) mit. Fehlt das Plugin, wird die Mission übersprungen.

  Die letzten vier brauchen die fertige Stadt und den Schalter `duckTown`. Alle anderen außer `deliver` brauchen die fertige Station auf ihrem Planeten (`transport` und `signal` auf Mond und Mars, `haul` bei Start und Ziel), sonst fehlen
  sie im Menü. `defeat` braucht außerdem eine Welt, die nicht friedlich ist.
  Bei `haul` heißt `moon`, `mars` oder `earth` ein Platz, den das Plugin für jeden Spieler und jedes Objekt sucht. Einen festen gibt man mit X und Z an:

  ```json
  "task": { "type": "haul", "target": "engine", "from": "moon", "to": "mars 120 -340" }
  ```

  Feste Plätze dürfen auch in den geschützten Zonen liegen.
- `item`: ein Minecraft-Item, `cyberente:moon_crystal`, `cyberente:mars_ore`, `cyberente:glow_resin` oder eine [Ware der Enten](features/duck-town.md#waren) (`cyberente:pillow` …). Umbenannte oder verzauberte Items nimmt er nicht an.
- `fail`: woran die Mission [scheitert](features/missions.md#alle-missionen). Fehlt es, scheitert sie nie, so auch jede Mission aus einer älteren
  Datei; dort trägt man es selbst nach. `minutes` ist das Zeitlimit, in `on` stehen die Gründe:

  | Grund | Wann | Bei |
  |---|---|---|
  | `player_died` | Der Spieler stirbt im Umkreis von 64 Blöcken um das Ziel, ohne Ziel überall | allen |
  | `rescue_died` | Eine Kuh, ein befreiter Gefangener oder ein seltenes Tier stirbt | `rescue_cows`, `rescue_people`, `rescue_animals` |
  | `cargo_destroyed` | Der Frachter mit dem Objekt wird zerstört oder eingepackt | `haul` |
- `repeatLast`: ob sich die letzte Stufe wiederholen lässt.
- `coinItem`: wie viele Space Coins die letzte Stufe zusätzlich als Item gibt, bei jeder Wiederholung. Fehlt es, ist es die Hälfte ihrer
  `coins`; `0` heißt keins.
- `distance` in einer Stufe: wie weit das Ziel von der Station weg ist, `[300, 500]` sind 300 bis 500 Blöcke (erlaubt 80 bis 5000). Fehlt es,
  liegt es nah. Es gilt nicht für `deliver`, `transport`, Nebenbasen und feste Plätze, bei `haul` nur für den Start. `fail.minutes` gilt für ein nahes Ziel, für
  weite kommen 2 Minuten je 100 Blöcke über 150 dazu.

Eine Datei von früher bekommt Entfernungen und `coinItem` einmal beim Start: nur bei mitgelieferten Missionen, deren Aufgabe und Stufenzahl noch
stimmen, `coinItem` nur bei unverändertem Lohn. Danach stehen `"distances": true` und `"coinItems": true` darin, und was ein Admin löscht, bleibt weg.
- `items`: Belohnung, darf fehlen.

Gemeinsame [Missionen in der Party](features/missions.md#missionen-in-der-party) gibt es, sobald in Core `party` eingeschaltet ist. Einen
eigenen Schalter haben sie nicht. Wer in einer Party Missionen annehmen darf, stellt ihr Leiter mit `/party settings` ein.

## Kampf-Sachen

`combat.json`, gelesen beim Start. Ein falscher Wert steht im Log, dann gilt der mitgelieferte. Schon vorhandene Klingen, Schilde und Rationen behalten ihre Werte. Preise stehen in der [`shop.json`](#shop).

```json
{
  "energyBlade": { "damage": 7, "push": 1.2 },
  "energyShield": { "durability": 600 },
  "spaceRation": { "food": 10, "saturation": 18 },
  "medKit": { "heal": 10, "cooldownSeconds": 30 },
  "armoredCar": { "protectionPercent": 50, "hits": 5, "laserDamage": 5 }
}
```

- `damage`, `heal`, `laserDamage`: zwei sind ein Herz. `push`: ein normaler Schlag hat 0,4.
- `durability`: ein normaler Schild hat 336. `food`, `saturation`: ein Steak hat 8 und 12,8.
- `protectionPercent`: so viel Schaden hält der Panzerwagen von den Insassen ab. `hits`: so viele Schläge bauen ihn ab.

## Waffen und Strahlen

`upgrades.json` legt fest, was die Stufen (`upgrades`) bringen und kosten. Änderungen gelten nach einem Neustart, auch für schon gekaufte Stufen.

```json
{
  "laser_gun": {
    "damage": [
      { "damage": 7.3, "coins": 60, "crystals": 2 },
      { "damage": 8.6, "coins": 150, "crystals": 4 },
      { "damage": 9.9, "coins": 350, "crystals": 12, "ore": 10 }
    ]
  }
}
```

Jeder Wert eines Geräts hat eine Liste, der erste Eintrag ist Stufe 1.

| Gerät | Liste | Inhalt | Erlaubt | Ohne Stufe | Höchstens |
|---|---|---|---|---|---|
| `laser_gun` | `damage` | `damage`: Schaden je Schuss, 2 sind ein Herz | 6 bis 20 | 6 | 10 |
| | `range` | `range`: Blöcke | 32 bis 80 | 32 | 7 |
| | `pause` | `pauseTicks`: Pause zwischen zwei Schüssen, 20 sind eine Sekunde | 10 bis 15 | 15 | 5 |
| `laser_rifle` | `damage` | `damage`: wie bei `laser_gun` | 14 bis 30 | 14 | 10 |
| | `range` | `range`: Blöcke | 64 bis 128 | 64 | 7 |
| | `pause` | `pauseTicks`: wie bei `laser_gun` | 20 bis 50 | 50 | 10 |
| | `pierce` | `moreTargets`: so viele Ziele dahinter trifft ein Schuss auch | 0 bis 2 | 0 | 2 |
| `energy_blade` | `hit` | `moreDamage`: so viel mehr als `damage` in der [`combat.json`](#kampf-sachen), 2 sind ein Herz | 0 bis 20 | 0 | 10 |
| `gravityLaser` | `range` | `reach`: Blöcke; festhalten kann er bis zwei Drittel davon | 12 bis 32 | 12 | 7 |
| | `speed` | `speedPercent`: Tempo von Monstern und Fracht | 100 bis 200 | 100 | 7 |
| | `strength` | `monsterWidth`: so breite Monster packt er, höchstens 3 Blöcke hoch | 1,5 bis 3 | 1,5 | 5 |
| | | `lasers`: zählt bei schwerer Fracht wie so viele Laser | 1 bis 3 | 1 | |
| `tractorBeam` | `range` | `reach`: Blöcke nach unten | 32 bis 80 | 32 | 7 |
| | `lift` | `blocksPerSecond`: Tempo beim Hochziehen | 5 bis 20 | 5 | 7 |
| | `targets` | `moreTargets`: so viele mehr hält er gleichzeitig | 0 bis 24 | 0 | 7 |

| `mining_drill` | `speed` | `speedPercent`: Tempo, 100 ist eine Eisenspitzhacke | 100 bis 400 | 100 | 7 |
| | `area` | `blocks`: ab 5 ein Kreuz, ab 9 3×3 | 1 bis 9 | 1 | 2 |
| | `luck` | `luck`: wie die Verzauberung Glück | 0 bis 3 | 0 | 3 |
| `mining_laser` | `speed`, `area`, `luck` | wie beim Bohrer, 100 ist eine Diamantspitzhacke | | | |
| | `range` | `reach`: Blöcke | 8 bis 32 | 8 | 7 |

Der Preis steht im selben Eintrag, wie bei der [Upgrade-Bank](#upgrade-bank). Eine Stufe mit einem Fehler fällt weg (Hinweis im Log), die nächsten rücken auf. Fehlt eine Liste, gilt die
mitgelieferte. Ein Gerät, das in einer vorhandenen Datei fehlt, trägt das Plugin beim Start nach. Eine leere Liste nimmt den Wert aus der Bank. Hat ein Item mehr Stufen als die Datei, gilt die höchste.

**Datei aus Space 2.1 bis 2.4:** Der Schaden von Laser Gun und Lasergewehr hatte 7 Stufen, bis 2.6 auch das Feuertempo des Lasergewehrs. Eine unveränderte Liste bekommt beim Start die 10 von heute, eine mit eigenen Werten oder Preisen bleibt.

**Datei aus Space 2.0** (eine Liste `levels` je Gerät): Sie wird beim Start einmal umgeschrieben, die alte liegt daneben als `upgrades-old.json`. Eigene Werte bleiben, mit so vielen Stufen
wie bisher. Ein eigener Preis galt für alle Werte zusammen und wird auf sie verteilt. Unveränderte Werte und Preise bekommen die neuen.

## Akku und Abnutzung

`battery.json` legt fest, wie lange Geräte mit `battery` halten, wie schnell sie laden und was eine Reparatur kostet. Gelesen beim Start, Änderungen gelten auch für vorhandene Geräte.

```json
{
  "devices": {
    "laser_gun": { "usesPerCharge": 300, "usesUntilWorn": 3000, "repair": { "coins": 40, "crystals": 8 } },
    "jetpack": { "usesPerCharge": 240, "usesPerDurability": 2, "repair": { "coins": 150, "crystals": 30 } }
  },
  "warnBelowPercent": 20,
  "padSecondsForFullCharge": 60,
  "cellPercent": 100
}
```

- Geräte: `laser_gun`, `laser_rifle`, `mining_drill`, `mining_laser`, `gravity_laser`, `energy_blade`, `jetpack`.
- `usesPerCharge`: so oft geht es mit vollem Akku, 1 bis 1000000. Einmal ist ein Schuss, Hieb oder Treffer, bei Gravitationslaser und Jetpack eine Sekunde.
- `usesUntilWorn`: so oft, bis man es reparieren muss. 0 heißt nie.
- `usesPerDurability` (`energy_blade`, `jetpack`): so oft, bis das Item einen Punkt seiner normalen Haltbarkeit verliert. 0 heißt nie, die Klinge verliert dann nur wie jedes Schwert einen je Treffer.
- `repair`: Preis für ein ganz abgenutztes Gerät, `coins` **oder** Material (`crystals`, `ore`, `resin`). Wer früher kommt, zahlt nur den Anteil, aufgerundet. [Alle Preise](economy.md#alle-preise)
- `padSecondsForFullCharge`: so lange braucht ein Ladepad für einen leeren Akku, 1 bis 3600. Alle Geräte laden gleichzeitig.
- `cellPercent`: so viel lädt eine Energiezelle, 1 bis 100.
- `warnBelowPercent`: ab hier wird der Akku rot, 0 bis 100. Für die Abnutzung gilt dasselbe von oben.

## Upgrade-Bank

`suit.json` legt fest, was Module und Verbesserungen kosten und wie stark der Kampfanzug ist. Änderungen gelten nach einem Neustart.

```json
{
  "modules": {
    "night_vision": [
      { "coins": 40, "crystals": 4, "ore": 0 },
      { "coins": 80, "crystals": 6, "ore": 4 },
      { "coins": 150, "crystals": 8, "ore": 8 }
    ]
  },
  "materials": {
    "iron": { "effectPercent": 60, "slots": 2, "maxLevel": 4 }
  },
  "improvements": {
    "speed": {
      "values": [4, 8, 12],
      "levels": [
        { "coins": 150, "crystals": 8, "ore": 2 },
        { "coins": 400, "crystals": 12, "ore": 10 },
        { "coins": 1000, "crystals": 16, "ore": 20 }
      ]
    }
  }
}
```

- Module: `night_vision`, `scanner`, `air`, `backpack`, `jetpack`, `shield`, `speed`, `mining`, `jump_jets`, `soft_landing`,
  `magnet`. Jedes braucht genau drei Einträge, einen je Stufe. Fehlt eins oder hat es einen Fehler, gilt der mitgelieferte Preis (Hinweis im Log).
- `materials` (nur mit `combatSuit`): `leather`, `chain`, `copper`, `iron`, `diamond`, `netherite`. `effectPercent` (1 bis 100): wie stark Module und
  Verbesserungen darin wirken. `slots` (1 bis 3): Plätze für Module; eingebaute bleiben auch, wenn es weniger werden. `maxLevel` (1 bis 7): so weit gehen
  Verbesserungen in diesem Material. Wer schon mehr hat, behält es.
- `improvements` (nur mit `combatSuit`): `protection` (Rüstungspunkte), `laser_protection`, `steadiness`, `speed`, `jump` (Prozent). `values`: was Stufe 1, 2, 3 …
  in Netherit insgesamt bringt, 1 bis 7 Zahlen von 0 bis 100; bei einem Fehler gelten alle mitgelieferten (Hinweis im Log). `levels`: Preis je Stufe, höchstens so viele wie
  `values`; eine leere Liste nimmt die Verbesserung aus der Bank, gekaufte Stufen wirken weiter. Laserschutz aller Teile zusammen höchstens 80 %, egal was hier steht.
- **Datei aus Space 2.0** (`perLevel`): Sie wird beim Start einmal umgeschrieben, die alte liegt daneben als `suit-old.json`. Vorhandene Stufen wirken wie vorher. Drei Preise
  bekommen die Stufen 4 bis 7 dazu, nie billiger als die eigenen davor; wer mehr oder weniger eingetragen hat, behält seine Zahl. Bei einem eigenen `perLevel` wachsen die
  neuen Stufen im gleichen Verhältnis.
- Fehlt `materials` oder `improvements` in einer älteren Datei, wird es beim Start ergänzt.
- `coins`: Space Coins, 0 bis 1.000.000. Ist das Geld in Core ausgeschaltet, zahlt man nur Kristalle und Erz.
- `crystals`, `ore`, `resin`: Mondkristalle, Marserz und Leuchtharz, 0 bis 2304, ohne Angabe 0. Ist `moon`, `mars` oder `verdania` ausgeschaltet, wird das Erz dieses
  Planeten nicht verlangt. Eine Datei von früher bekommt `resin` bei den Modulen einmal, wo der Preis
  sonst unverändert ist; danach steht `"resin": true` darin.

Standen in einer Station auf allen drei Plätzen schon Blöcke, steht das im Log. Dann stellt ein Admin die Bank selbst auf: `/build`, dann
`/give <spieler> cyberente:suit_bench`. Sie arbeitet nur im geschützten Bereich einer Station.

## Shop

`shop.json` enthält das Angebot von `/shop`, in Gruppen. Änderungen gelten nach einem Neustart. Einträge mit Fehlern werden
übersprungen (Hinweis im Log). Warum die
Preise so sind, steht in [Preise und Verdienst](economy.md).

**Preise eines Updates übernehmen:** Updates ändern eine vorhandene Datei nicht. `/shop admin reset confirm` (auch in der Konsole) kopiert sie nach
`shop-<Datum>_<Zeit>.json` daneben und nimmt sofort die mitgelieferte; Eigenes trägt man danach wieder ein. Ist der Shop aus, geht dasselbe von Hand: Datei
umbenennen und neu starten.

```json
{
  "groups": [
    {
      "name": "Werkzeug",
      "icon": "iron_pickaxe",
      "stations": ["moon"],
      "items": [
        { "item": "iron_pickaxe", "price": 15 },
        { "item": "moon_laser", "price": 250 }
      ]
    }
  ],
  "purchases": {
    "name": "Vega",
    "dailyLimitPercent": 30,
    "groups": [
      {
        "name": "Ernte und Brennstoff",
        "stations": ["lobby"],
        "items": [
          { "item": "wheat", "amount": 8, "price": 1 }
        ]
      }
    ]
  }
}
```

- `name`, `icon`: Knopf der Gruppe; das Symbol ist ein Item wie bei `item`, auch eins von uns (`suit_helmet`). Ohne
  Resource-Pack und auf Bedrock im Formular sieht man das eigene Bild nicht.
- `stations`: wo es die Gruppe mit eingeschaltetem `stationShops` gibt: `lobby`, `moon`, `mars`, `earth`, `nether`, `end`, `verdania`, spätere Planeten
  genauso, `quakenburg` für den Markt der Enten, dazu einzelne Nebenbasen mit ihrem Namen (`Aurora`, `Tycho 2`). Ohne Angabe überall. Nennt eine Gruppe eine Nebenbasis, hat diese nur
  noch solche Gruppen und die ohne Angabe, sonst hat sie das Angebot ihres Planeten; Angebot und Ankauf zählen getrennt. `other` aus alten Dateien gibt es
  nur bei NPCs, die alles haben.
- `item`: ein Item wie bei `/give <spieler> cyberente:…` (`ufo`, `suit_helmet` …), eine Variante davon (`vehicle:rover`) oder ein Minecraft-Item. Was es nicht gibt oder ausgeschaltet
  ist, steht nicht im Shop; unbekannte Namen nennt das Log beim Start.
- `amount`: wie viele man auf einmal bekommt, 1 bis 2304, ohne Angabe 1. Bei stapelbaren Items kann man auch die doppelte,
  vierfache und achtfache Menge nehmen.
- `price`: Preis dafür in Space Coins, 1 bis 1.000.000.
- `without`: nur im Shop, solange es dieses andere Item nicht gibt, zum Beispiel weil sein Schalter aus ist:
  `{ "item": "iron_sword", "price": 12, "without": "energy_blade" }`.

Was `news` nennt (`Gruppe`, `Gruppe: Station` oder `Gruppe: Item`), trägt das Plugin in eine vorhandene Datei einmal nach. Eine Gruppe, die nicht mehr genau
so ist, wie sie mitgeliefert wurde, bleibt unverändert, und was ein Admin löscht, kommt nicht wieder. Alles ältere trägt man selbst ein, zum Beispiel
`{ "item": "gravity_laser", "price": 150 }`, `{ "item": "laser_gun", "price": 200 }`, `{ "item": "ship_rocket", "amount": 8, "price": 30 }`,
bei den [Kampf-Sachen](features/combat.md#kampf-sachen) `{ "item": "energy_blade", "price": 120 }`, `{ "item": "energy_shield", "price": 150 }`,
`{ "item": "space_ration", "amount": 8, "price": 20 }`, `{ "item": "med_kit", "price": 35 }`, `{ "item": "vehicle:armored", "price": 4000 }`, wobei Eisenschwert,
Schild, Steak und goldener Apfel ein `without` bekommen, Bogen und Pfeile eins mit `laser_gun`,
und die Fahrzeuge (`vehicle:compact`, `vehicle:classic` …, Modelle wie bei [`/vehicle model`](commands.md)).

Nicht hineinschreiben, was Missionen suchen (`moon_crystal`, `mars_ore`, `glow_resin`): Sonst lässt sich mit Kaufen und Abgeben Geld verdienen. Die
Waren vom Entenmarkt sind die Ausnahme: Ihre Preise passen zum Lohn. Wer sie senkt oder in `purchases` aufnimmt, macht daraus ein Geschäft.

### Angebot eines NPCs

`/npc create shop <angebot>` stellt Nova auf, `sell` statt `shop` Vega. Das Angebot ist `all`, `lobby`, `moon`, `mars`, `earth`, `nether`, `end`, `verdania`, `quakenburg` oder der Name einer Nebenbasis. Ohne Angabe gilt
die Station oder Nebenbasis, in der sie stehen, woanders alles; so auch bei allen, die schon stehen. Ändern: NPC ansehen und `/npc set shop <angebot>`, oder
schleichen und ihn anklicken. Es steht in der `npcs.json` von Core und wirkt nur mit `stationShops`. Gibt es die Nebenbasis nicht mehr, bleibt ihr Angebot; einen
Namen, den niemand kennt, behandelt der Shop wie keine Angabe.

### Ankauf

`purchases` ist, was Vega kauft (Schalter `selling`). Fehlt es in einer Datei von früher, gilt das mitgelieferte.

- `name`: wie sie heißt. `dailyLimitPercent`: so viel kann jeder Spieler am Tag damit verdienen, in Prozent vom teuersten Angebot, das es gerade zu kaufen
  gibt (1 bis 1000, mitgeliefert sind es 3000 Coins), auf allen Servern derselben Gruppe von `missions` zusammen. Mit `dailyLimit` statt dessen gilt eine feste Zahl; das alte `500` stellt
  das Plugin einmal um. Der Tag wechselt um Mitternacht der Serverzeit.
- `groups`: wie oben, ohne `icon`. `price` bekommt der Spieler für `amount` Stück, gekauft werden nur ganze Packen.
- Sie kauft nur, was genau so aussieht wie neu: nichts Verzaubertes, Benanntes, Beschädigtes, Gefülltes und nichts Geliehenes.
- Der Preis muss unter dem liegen, was das Item oder alle Zutaten dafür im Shop kosten. Sonst kauft sie es nicht, und das Log nennt es
  beim Start.

## Lager

`storage` in `config.json` legt fest, was mehr Platz kostet (`enabled` ist der [Schalter](#funktionen)). Änderungen gelten nach einem Neustart.

- `maxPages`: so viele Seiten je Lager (1 bis 36). Wer mehr hat, behält sie.
- `own`: für das eigene Lager. Die Stationskiste hat fest 324 Plätze; ein `station` von früher darf stehen bleiben, es wirkt nicht mehr.
- `rowPrices`: die Reihen der ersten Seite nach den ersten drei, je 9 Plätze. `pagePrices`: Seite 2, 3, 4 …, gleich mit 54 Plätzen.
  Preise in Space Coins, 1 bis 1.000.000. Fehlt einer, gibt es ab da nichts mehr zu kaufen; nach einem Fehler in der Liste zählen nur
  die Preise davor (Hinweis im Log).

Gibt es noch eine `storage.json`, kommen ihre Preise beim ersten Start zu `own.pagePrices`, die Datei heißt danach `storage.json.old`.

Die Sperren in der Datenbank tragen die ID des Servers aus `network.server.id` von Core. Core hat sie beim ersten Start aus der
`storage-server.txt` von früher übernommen, so bleiben alte Sperren gültig; die Datei liest Space nicht mehr. Wer einen Server kopiert und beide
mit derselben Datenbank betreibt, gibt der Kopie eine neue ID.

## Auktionshaus und Abholaufträge

`auction.json` legt die Grenzen fest. Änderungen gelten nach einem Neustart. Für fehlende und falsche Werte gilt der Standard (Hinweis im Log).

```json
{
  "offers": {
    "maxPerPlayer": 10,
    "hours": 72,
    "minPrice": 1,
    "maxPrice": 1000000,
    "feePercent": 0
  },
  "pickupOrders": {
    "maxCrates": 3,
    "hours": 2,
    "times": [
      { "hours": 1, "factor": 3 },
      { "hours": 24, "factor": 1 }
    ],
    "minWage": 1,
    "maxWage": 1000000
  }
}
```

- `offers`: Angebote je Spieler (1 bis 100), wie lange sie stehen (1 bis 8760 Stunden), kleinster und größter Preis für den ganzen
  Stapel (1 bis 1.000.000.000) und die Gebühr in Prozent (0 bis 50, abgerundet). Sie geht vom Preis ab, den der Verkäufer bekommt, und
  verschwindet. Für ein Angebot gelten Dauer und Gebühr vom Zeitpunkt, an dem es aufgegeben wurde.
- `pickupOrders`: Verladekisten je Spieler (1 bis 100), kleinster und größter Lohn.
  - `times`: Zeiten zur Auswahl für den, der zahlt (1 bis 8760 Stunden, mitgeliefert 1, 2, 6, 12 und 24), und ihr Faktor (0 bis 100). Mindestlohn: `minWage` plus ein Coin je
    100 Blöcke, mal Faktor, aufgerundet, nie über `maxWage`. In eine andere Welt zählen immer 2000 Blöcke. Die Zeit läuft ab dem Annehmen.
  - `hours`: die Zeit für Aufträge von früher ohne eigene, und die einzige, wenn `times` leer ist.
- `cargoBoxes.maxPerPlayer`: Frachtboxen je Spieler, 1 bis 100, zusammen mit alten Verladekisten.

## Flaggen

Bis CyberEnte 3.11.6 waren die Flaggen dort. Beim ersten Start mit einem neueren CyberEnte übernimmt Space einmal Schalter, Grenzen und `flags.json` aus
`plugins/CyberEnte/` und schreibt die `flag-settings.json`; danach zählen nur noch die Dateien hier. Neu installiert sind sie aus. Solange CyberEnte die
Flaggen noch selbst hat, bleiben sie dort und der Schalter `flags` hier tut nichts.

### `flag-settings.json`

Grenzen, gelesen beim Start. Werte außerhalb ihres Bereichs werden auf die Grenze gesetzt (einmal eine Warnung im Log), in der Datei bleiben sie stehen.

```json
{ "maxPerChunk": 8, "maxDisplays": 128, "updatePeriod": 4, "maxDesignSize": 64, "maxLength": 8.0, "maxHeight": 6.0,
  "priceSmall": 150, "priceMedium": 300, "priceLarge": 600 }
```

| Schlüssel | Standard | Bereich | Bedeutung |
|---|---|---|---|
| `maxPerChunk` | `8` | 1–256 | Höchstens so viele Flaggen pro Chunk; ein Limit pro Spieler gibt es nicht |
| `maxDisplays` | `128` | 1–1024 | Entwürfe, die mehr Block-Displays brauchen, werden beim Laden übersprungen |
| `updatePeriod` | `4` | 1–20 | Alle wie viele Ticks die Flaggen-Welle neu berechnet wird; der Client interpoliert dazwischen |
| `maxDesignSize` | `64` | 8–256 | Größte Breite und Höhe eines Entwurfs in `flags.json` (Pixel) |
| `maxLength` | `8.0` | 1–32 | Größte Länge eines Flaggen-Items in Blöcken (`/flag item <design> <länge>` bzw. `<länge>x<höhe>`) |
| `maxHeight` | `6.0` | 0,5–32 | Größte Höhe einer gestreckten Flagge in Blöcken (`<länge>x<höhe>`) |
| `priceSmall`, `priceMedium`, `priceLarge` | `150`, `300`, `600` | 1–1000000 | Preis einer kleinen, mittleren und großen Flagge bei Iris (`flagShop`) |

### `flags.json`

Eigene Flaggen-Entwürfe. Mitgeliefert sind die 27 EU-Staaten (`be`, `bg`, `cy`, `cz`, `de`, `dk`, `ee`, `es`, `fi`, `fr`, `gr`, `hr`, `hu`, `ie`, `it`, `lt`, `lu`, `lv`, `mt`, `nl`, `at`, `pl`, `pt`, `ro`, `se`, `si`, `sk`), dazu `ch` und `regenbogen` (Liste im Spiel: `/flag designs`); Einträge in `plugins/CyberEnte-Space/flags.json` ergänzen sie bzw. ersetzen einen mitgelieferten Entwurf mit derselben ID. Zwei Formen:

```json
{
  "fr": {
    "name": "Frankreich",
    "stripes": { "direction": "vertical", "colors": ["blue_concrete", "white_concrete", "red_concrete"] },
    "width": 15, "height": 10,
    "banner": { "base": "white", "patterns": [["stripe_left", "blue"], ["stripe_right", "red"]] }
  },
  "ch": {
    "name": "Schweiz",
    "palette": { "R": "red_concrete", "W": "white_concrete" },
    "rows": ["RRRRRRRRRR", "RRRRWWRRRR", "…"],
    "banner": { "base": "red", "patterns": [["straight_cross", "white"], ["border", "red"]] }
  }
}
```

- `stripes` (Richtung `horizontal` oder `vertical`) für Streifenflaggen, `palette` + `rows` (eine Zeile pro Pixelreihe, oben zuerst) für alles andere.
- Farben sind Block-Materialien (Beton, Wolle, Terrakotta …).
- `banner` ist Pflicht: so sieht das Flaggen-Item aus, und Bedrock-Spieler sehen dieses Banner statt der Flagge. Muster als `[muster, farbe]`, unterste Ebene zuerst.
- Fehlerhafte Entwürfe werden mit einer Warnung im Log übersprungen. Wird ein Entwurf entfernt, bleiben gesetzte Flaggen in der Datenbank, werden aber nicht mehr angezeigt.

## Datenbank

### Daten je Server

Alle Tabellen von Space stehen in der Datenbank von Core und haben die Spalte `scope` (ADR-074): Jeder Server liest und schreibt nur unter seinem
Schlüssel, also seiner ID oder einer Gruppe aus `network.server.sync` in der `config.json` von Core. Haben zwei Server dieselbe Datenart in derselben
Gruppe, teilen sie diese Daten.

| Datenart in `sync` | Tabellen |
|---|---|
| `missions` | `space_missions`, `space_daily_missions`, `space_points`, `space_coin_rewards`, `space_party_missions`, `space_party_workers`, `space_party_rewards`, `space_reward_grants`, `space_hand_ins`, `space_sales`, `space_sale_days` (Ankauf) |
| `space` | `flags`, `space_storage`, `space_storage_deliveries`, `space_station_chest`, `space_station_chest_log`, `space_crates`, `space_cargo_boxes`, `space_orders`, `space_vehicle_controls`, `space_vehicle_backups`, `space_race_times` |
| `bank` | `space_auction`, `space_race_stakes`, `space_payouts` |

Standard ist nur `bank` geteilt: Auktionshaus, Einsätze und Auszahlungen gelten dann für alle Server, Missionen, Lager, Flaggen und Fracht für jeden für sich.
`space_station_chest_payments` hat keinen Schlüssel, dort stehen nur Einzahlungen von früher. Tabellen von vor dem Umbau benennt Core beim ersten Start in
`old_<name>` um, die neuen beginnen leer.

Kommt eine Datenart in eine andere Gruppe, kopiert Core beim Start, was der neuen Gruppe fehlt; die alten Zeilen bleiben als Sicherung. Nicht kopiert
werden der Verlauf der Stationskisten, die Missionen der Partys mit ihren noch nicht abgeholten Anteilen, herausgegebene Belohnungen, gezählte Abgaben, die Sicherungen eben
hingestellter Fahrzeuge und die Angebote des Auktionshauses:
Sie bleiben unter dem alten Schlüssel.

### Tabellen

Missionen speichern in der Datenbank aus der `mysql.json` von Core. Die Tabellen `space_missions` (Fortschritt),
`space_daily_missions` (Tagesmissionen), `space_points` (verdiente Punkte und was davon als Space Coins ausgezahlt ist),
`space_coin_rewards` (Coin-Items, die noch ausstehen),
`space_party_missions` und `space_party_workers` (Mission jeder Party), `space_party_rewards` (noch nicht abgeholte Anteile),
`space_reward_grants` (herausgegebene Belohnungen, bis sie in der Spielerdatei dieses Servers stehen) und `space_hand_ins` (gezählte Abgaben, bis die Spielerdatei nicht mehr danach fragt) legt das Plugin selbst an und ergänzt neue Spalten. Ohne Verbindung meldet der Missionsleiter das nach etwa 30 Sekunden, abgegebene Items kommen zurück, sobald sie wieder da ist.

Die Lager stehen in `space_storage` (eine Zeile je Seite mit Inhalt, Plätzen und Sperre) und `space_storage_deliveries` (Items, die auf Platz im
Lager warten). Ein Lager gehört zum Namen der Welt: Wird sie unter demselben Namen neu erstellt, sind die Sachen noch da. Fällt die
Datenbank aus, während ein Lager offen ist, schließt es sich; die Änderung bleibt am Spieler und wird alle 30 Sekunden und beim nächsten
Start nachgetragen. Bis dahin bleibt es gesperrt, auch auf anderen Servern derselben Gruppe von `space`.

Die Stationskisten stehen in `space_station_chest` (eine Zeile je Seite, sobald sie jemand öffnet; früher Eingezahltes in `paid` an Seite 1, nur noch als Vermerk), der Verlauf in
`space_station_chest_log`, Einzahlungen von früher in `space_station_chest_payments`: Was dort noch `OPEN` ist, gibt der Server beim Start zurück und setzt es auf `REFUSED`. Server derselben Gruppe von `space` teilen die Kisten. Der Verlauf wird
nicht gelöscht, im Spiel stehen die letzten 200 Einträge.

Das Auktionshaus steht in `space_auction` (eine Zeile je Angebot, sie bleibt nach dem Ende ohne das Item), Verladekisten und Frachtboxen in `space_crates`, wo eine Box ist, in `space_cargo_boxes`,
Abholaufträge in `space_orders` und Geld, das Spieler noch bekommen, in `space_payouts`. Der Inhalt einer Verladekiste ist ein Fach in
`space_storage` mit der Basis `crate:<id>`; `sealed!` als Sperre heißt, dass sie einen Auftrag hat, `removed!`, dass sie abgebaut ist. Ein hinterlegter Lohn steht auf keinem
Konto, sondern nur im Auftrag. Server derselben Gruppe von `bank` sehen dieselben Angebote; abgelaufene gibt der Server zurück, auf dem sie eingestellt
wurden, ins Lager dort. Aufträge gelten nur auf dem Server, auf dem die Kiste steht.

## Umzug aus CyberEnte

`features.chickenReward` aus der `config.json` von CyberEnte wird nicht übernommen, dafür gibt es `chickenReward`.
Geänderte Texte von `/worlds` und der Flaggen kopiert CyberEnte beim Umstieg einmal aus seiner `messages.json` hierher.
Zufallsrezepte-Welten bleiben, wie sie sind: Sie stehen weiter in der `worlds.json` von CyberEnte.
