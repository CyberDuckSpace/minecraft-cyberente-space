# Funktionen

Was CyberEnte-Space kann. Jede Funktion lässt sich einzeln abschalten, siehe [Konfiguration](configuration.md).

| Funktion | Beschreibung | Befehl / Auslöser | Konfiguration |
|---|---|---|---|
| 🌙 Mond | Survival-Welt (`MOON`) mit Hügeln, Kratern in drei Größen (große mit Zentralberg), Tiefenschiefer mit Erzen und Tunneln, geringe Schwerkraft (Effekte für 10 Sekunden, die nachgeladen werden, solange man dort ist), in dichten Räumen normale. **Luft:** Ein Raum hat Luft, wenn er rundum dicht ist und eine Tür oder Falltür hat (offen oder zu), höchstens 20.000 Blöcke groß; das gilt für die Station und für alles, was Spieler bauen, auf Mond und Mars. Durch ein Loch entweicht die Luft mit Wolken, nach 10 Sekunden gilt drinnen die Schwerkraft des Planeten; ist es zu, ist die Luft zurück. Zäune, Gitter, Mauern und Blätter sind nicht dicht. Die Garage ist offen und hat erst Luft, wenn ihr Tor zugebaut ist. **Schutz:** Station, Landebahn und Gang kann niemand abbauen, sprengen oder verschieben; was Spieler hineinstellen und die Ernte im Gewächshaus schon. Admins schalten das Bauen mit `/build` frei. Die Leiste oben zeigt statt der Uhrzeit die Tag- oder Nachtseite (wechselt alle 1000 Blöcke von West nach Ost, die Station liegt auf der Tagseite). Vier eigene Biome mit schwarzem Himmel und Sternen: Hochland, Mare (dunkle, flache Basaltebene), Eiskrater (Eis am Kraterboden als Wasserquelle) und Kristallfeld (Amethystnadeln); um 0/0 ruhiges Hochland. Strukturen in neuen Chunks: alte Landestelle, abgestürzte Sonde, verlassener Außenposten, Monolith und unterirdische Kristallgrotte, mit Beutetruhen (außer Monolith); sie kommen aus dem Datapack und lassen sich mit `/locate structure cyberente:moon_lander` (`moon_probe`, `moon_outpost`, `moon_monolith`, `moon_grotto`) finden. Einmal pro Mondwelt baut das Plugin eine große Raumstation am Welt-Spawn (Kuppel, Gewächshaus, Labor, Quartier, Garage, Abwehr-Laser); steht dort schon etwas, auf dem nächsten freien Platz (Koordinaten im Log). Daneben entsteht eine Landebahn für UFOs (Radius 20, fünf Landeplätze, vier Lichtmasten), auch bei Stationen, die schon standen. Ein Gang mit einer Tür an beiden Enden führt von dort in die Station, mit Stufen, wenn die Landebahn höher oder tiefer liegt; Gebautes von Spielern wird nie ersetzt. In der Nähe von Spielern erscheinen Mondkühe mit Glashelm, ihre Kälber bekommen ihn, wenn sie ausgewachsen sind. Mondkühe laufen rückwärts (Moonwalk). **Meteoroiden:** etwa alle 10 Minuten je Spieler stürzt einer in der Nähe ein, 4 s vorher sicht- und hörbar; kleiner Krater mit Meteorit (Magma, Schwarzstein, etwas Erz), höchstens 2 Herzen Schaden, mit Abstand weniger; nie nahe Gebautem, außer ein Laser fängt ihn ab. **Abwehr-Laser:** craftbar (Amethystscherbe oben, Mitte Eisen-Diamant-Eisen, unten Eisen-Redstoneblock-Eisen), steht wie ein Leuchtfeuer auf 3×3 Metallblöcken mit freiem Himmel, der Kopf schwebt und dreht sich darüber (eigenes Modell ab Pack 3.0.9, sonst Block-Displays), schützt 64 Blöcke im Umkreis (Rechtsklick blendet die Grenze ein und aus, darüber steht der Abstand), nur auf dem Mond; Rechtsklick zeigt den Status. Nach dem Update den Server ganz neu starten (Biome laden beim Start) und eine bestehende Mondwelt neu anlegen | automatisch in jeder `MOON`-Welt | – |
| 💎 Missionen | Drei Missionsleiter: **Luna** in jeder Mondstation, **Ares** in jeder Marsstation, **Orion** neben dem Spawn der Lobby. Rechtsklick öffnet die Missionen, jeder hat seine eigenen. Eine Mission hat drei Stufen, die letzte geht beliebig oft; Belohnung sind Items, Erfahrung und **Space Coins**, auszahlen kann sie jeder Missionsleiter. Es gibt fünf Typen (Abbau, Rettung, Bergung, Transport, Kampf) mit eigenem Level, neue Missionen schaltet man damit frei. Alle Missionen: [unten](#missionen) | Rechtsklick auf einen Missionsleiter, `/mission` | `config.json` (`missions`), [`missions.json`](configuration.md#missionen); `mysql.json` von Core |
| 🚗 Fahrzeuge | Autos und Boote als Item: hinstellen, einsteigen, fahren, stehen lassen, wieder einpacken. Ein Fahrzeug bleibt in der Welt, auch nach einem Neustart. `/vehicle` gibt eins mit gewähltem Modell, Farbe und Hupe. **Bedienung:** Rechtsklick mit dem Item auf einen Block stellt es hin, Boote auch direkt aufs Wasser (höchstens `maxCarsPerChunk` je Chunk), Rechtsklick auf das Fahrzeug steigt ein (der Erste fährt), Schleichen und Rechtsklick oder drei Schläge packen ein leeres Fahrzeug ein. Jeder darf jedes leere Fahrzeug fahren und einpacken; wer es hingestellt hat, wird nur gespeichert. **Modelle:** Klassisch und Limousine (4 Plätze), Sportwagen, Kleinwagen, Raumauto und Kampfauto (2), Bus (6), dazu die Boote Rennboot (2), Motorboot (4) und Fischerboot (6), je 12 Farben und eine eigene Höchstgeschwindigkeit; das Raumauto fährt auf Mond und Mars 100 km/h. Das **Kampfauto** rammt ab 14 km/h Mobs, mit der Leertaste beißt es zu (und hupt): 5 Herzen Schaden bis etwa 2 Blöcke vor dem Auto, einmal pro Sekunde; gezähmte Tiere, Dorfbewohner und Spieler sind sicher. **Fahren:** W Gas, S Bremse und rückwärts, A/D lenken (Bedrock: Blickrichtung), Leertaste hupt (sechs Hupen, mit Pack als eigene Sounds), Shift steigt aus. Fährt Stufen von einem Block hoch, Tacho in der Actionbar, bremst an Wänden. **Boote** schwimmen an der Oberfläche, fahren auf Wasser schnell und kriechen an Land; am Ufer bleiben sie stehen. **Aussehen:** ohne Pack aus Blöcken (Maße in `vehicle-models.json`), mit dem [Resource Pack](https://github.com/keksgauner/minecraft-cyberente-resource-pack) als genaues Modell, auch auf Bedrock; für Mods siehe [Autos und Mods](concepts/cars.md) | `/vehicle` bzw. `/fahrzeug`, `/vehicle model [model]`, `/vehicle color [color]`, `/vehicle horn [kind]`; `/menu` unter Fahrzeuge | `vehicle.json` |
| 🛸 UFO | Craftbare fliegende Untertasse für vier Spieler ([Rezept](#-rezepte)), die wie ein Auto in der Welt bleibt, auch nach einem Neustart. Rechtsklick mit dem Item auf einen Block stellt sie hin, Rechtsklick auf das UFO steigt ein (der Erste fliegt), Schleichen und Rechtsklick oder drei Schläge packen ein leeres UFO ein. **Fliegen:** W/S, A/D, Leertaste hoch, Sprinten runter; Bedrock lenkt mit dem Blick. Shift steigt aus; in der Luft sinken Spieler und leeres UFO langsam zu Boden. **Reisen:** Taste F (Hände tauschen) oder ein Flug an den Rand des Himmels öffnet die Auswahl: Erde (Hauptwelt), Hauptstation (Lobby), Mond, Mars, je nach eingeschalteten Funktionen und vorhandenen Welten. Das UFO schießt mit allen Mitfliegern in den Himmel, wechselt die Welt und landet von selbst auf einem freien Landeplatz, auf der Erde am Spawn oder daneben; dort wird nichts gebaut. F bricht den Start ab. **Blitz und Traktorstrahl:** Linksklick des Piloten schießt höchstens zweimal pro Sekunde einen Blitz nach unten, der allen direkt darunter (bis 14 Blöcke tief, Radius 2,5) drei Herzen nimmt; Spielern nur, wenn PvP erlaubt ist. Rechtsklick wechselt den Strahl, die Actionbar zeigt ihn an: **einsaugen** zieht Spieler bis auf den nächsten freien Platz im UFO, Tiere und Spieler ohne freien Platz bis zu 6 Blöcke hoch; **festhalten** lässt alle 5 Blöcke unter dem UFO schweben und nimmt sie im Flug mit; dann aus. Danach sinken alle ohne Schaden, der langsame Fall endet bei Spielern höchstens drei Sekunden nach der Landung. Nicht getroffen und gezogen werden Mitflieger, Zuschauer, Unsichtbare (`/vanish`), fliegende Spieler, Unverwundbare, Missionsleiter und Bosse, in der Lobby niemand. Mit Resource Pack eigenes Modell, sonst Block-Displays, auf Bedrock über Geyser; im Inventar ohne Pack ein Netherstern | Item craften, `/cyberente give ufo` | `config.json` (`ufo`) |
| 🔴 Mars | Welt (`MARS`) aus rotem Sandstein mit Kratern, höhere Sprünge (nicht in dichten Räumen, siehe Mond), Survival-Modus, eigenes Erz. Eine kleine Station mit Landeplatz entsteht einmal pro Welt am Spawn oder auf dem nächsten freien Platz; steht sie am Spawn, liegt der Welt-Spawn danach in ihrer Kuppel | `/worlds` | `config.json` |
| 🛰️ Lobby | Die Hauptstation: leere Welt (`LOBBY`) mit einer schwebenden Raumstation um 0/0, aus Vanilla-Blöcken: Glaskuppel (Radius 14) mit dem Spawn in der Mitte (0/101/0, Boden auf Höhe 100), vier Wege mit farbiger Linie, ein Ring außen herum (Radius 32) und vier Plattformen mit leerem Torrahmen für Portale oder NPCs (Mitte 38 Blöcke vom Spawn; Norden hellblau, Osten grün, Süden orange, Westen magenta). Alles liegt im Umkreis von 44 Blöcken und entsteht beim Erzeugen der Chunks. UFOs landen auf einer freien Plattform; hinstellen, einsteigen, starten und einpacken geht dort trotz Schutz. Schwarzer Himmel mit Sternen (Biom `cyberente:lobby` aus dem Datapack, nach dem Update den Server ganz neu starten). **Schutz:** kein Schaden, kein Hunger, kein Bauen und Abbauen, keine Explosionen, kein Feuer, keine Mobs von selbst; wer herunterfällt (unter Höhe 76), steht wieder am Spawn der Welt. **Serverwechsel:** Wer von einem anderen Server kommt, landet in der Lobby; `/return` bringt zurück an die letzte Position, auch nach einem Neustart. Bauen dürfen Admins, die `/build` eingeschaltet haben. Anlegen mit `/worlds generate lobby NORMAL LOBBY`, betreten mit `/worlds tp lobby` | automatisch in jeder `LOBBY`-Welt | `config.json` (`lobby`) |
| 🧑‍🚀 Raumanzug | Helm mit Visier, Oberteil, Hose und Stiefel, gecraftet aus dem jeweiligen Netherit-Teil ([Rezept](#-rezepte)). Schutz und Haltbarkeit wie Netherit; Verzauberungen, Schaden, Rüstungsbesatz und Amboss-Name bleiben beim Craften erhalten, auch im Crafter. **Schneller abbauen:** jedes Teil +12,5 %, der ganze Anzug +50 %, in jeder Welt, mit jedem Werkzeug und auch beim Mondkristall-Erz (das ohne Anzug so lange dauert wie Eisenerz). Man braucht ihn nirgends, ohne ihn gibt es keinen Nachteil. Ohne Resource Pack sieht er aus wie Netherit; wer das Pack hat, bekommt eigene Icons und eine eigene Textur, auch auf Bedrock. Spieler ohne Pack sehen am Körper eines Trägers mit Pack keine Rüstung. Das Plugin rechnet mit einem Pack, das den Anzug enthält: erst das Pack aktualisieren | Item craften, `/cyberente give suit_helmet` (`suit_chestplate`, `suit_leggings`, `suit_boots`) | `config.json` (`suit`) |
| 🐔 Chicken anbauen | Rohes oder gebratenes Hähnchen auf Ackerboden pflanzen und ein Huhn beschwören: ein Küken steigt aus dem Boden, dreht sich immer schneller in einer Partikel-Spirale und wird nach 10 Sekunden mit einem Effekt zum Huhn; jede Beschwörung hat einen zufälligen anderen Stil (Magie, Feuer, Natur, Frost, Party, Seelen: eigene Partikel, Klänge, Drehrichtung, Steigen gerade/kreisend/hüpfend, Schluss-Effekt; nie zweimal derselbe hintereinander) (pro Ackerboden nur eine Beschwörung gleichzeitig, sonst kein Hähnchen verbraucht); optional mit Zufalls-Belohnung (Hase, Blitz, Partikel oder kleine Loot-Struktur daneben) | Hähnchen auf Ackerboden setzen | `config.json` (`chicken`, `chicken_reward`) |
| 🎲 Zufallsrezepte-Welt | In einer eigenen Welt ergibt jedes Rezept an Werkbank und Crafter ein anderes Item, fest pro Welt und Seed; Entdeckungen werden gemerkt. Nur einzeln craften (kein Shift-Klick), Endertruhen und Portale sind dort gesperrt; Sonderrezepte (Färben, Reparieren, Karten kopieren, Feuerwerk …) bleiben normal | `/recipes` | `worlds.json` von CyberEnte: `worlds.<welt>.randomRecipes`, `recipeSeed`; [Konzept](random-recipes.md) |
| 🌍 Welten verwalten | Welten anlegen, entladen, löschen und betreten, Gruppen mit eigenem Inventar bilden. Generatoren: `MOON`, `MARS`, `LOBBY`, `LUCKY_BLOCK`, `TEST` | `/worlds`, `/menu` (Welten) | `config.json` (`worlds`); `worlds.json` von CyberEnte |
| 📊 Seitenleiste | Rechts am Rand: Logo, Servername, Versionen von Space und Core, Welt, Space Coins und die aktive Mission mit Stand, Ziel und Abgabe (Geld und Mission höchstens 5 Sekunden alt). Der Servername ist `network.server` in der `config.json` von Core, ohne ihn steht dort „CyberEnte“. Das Logo sehen Java-Spieler mit Resource Pack. Zeigt ein anderes Plugin oder `/scoreboard` dort schon etwas an, bleibt sie weg. Anzeigen in der Tabliste und unter den Namen (Tode, Leben) bleiben. Nicht auf Folia | automatisch, `/sidebar` | `config.json` (`scoreboard`) |
| 🎚️ Schalter | Funktionen im laufenden Betrieb an- und ausschalten, ohne Neustart | `/space` | `config.json` |

## 🔨 Rezepte

An der Werkbank. Die Rezepte stehen auch im Rezeptbuch. OPs bekommen die Items mit `/cyberente give <item>`
(`ufo`, `moon_laser`, `moon_crystal`, `mars_ore`, `suit_helmet`, `suit_chestplate`, `suit_leggings`, `suit_boots`, `vehicle_<modell>`).

<img src="images/recipes/ufo.svg" alt="Rezept: UFO" width="420">

Oben nur **ein** Glas in der Mitte, unten einzelne Diamanten, keine Diamantblöcke.

<img src="images/recipes/moon_laser.svg" alt="Rezept: Abwehr-Laser" width="420">

**Raumanzug:** Jedes Teil hat dieselbe Anordnung, nur die Zutat oben in der Mitte und das Netherit-Teil wechseln.

<img src="images/recipes/suit.svg" alt="Rezept: Raumanzug" width="420">

Die Zutat **X**: Glas (Helm), Redstoneblock (Oberteil), Eisenbarren (Hose), Schleimball (Stiefel).

**Fahrzeuge:** Die Zutat oben links und rechts bestimmt das Modell. Craften geht nur mit `recipes` in `vehicle.json`.

<img src="images/recipes/vehicle_classic.svg" alt="Rezept: Klassisches Auto" width="400">
<img src="images/recipes/vehicle_sports.svg" alt="Rezept: Sportwagen" width="400">
<img src="images/recipes/vehicle_sedan.svg" alt="Rezept: Limousine" width="400">
<img src="images/recipes/vehicle_compact.svg" alt="Rezept: Kleinwagen" width="400">
<img src="images/recipes/vehicle_van.svg" alt="Rezept: Bus" width="400">
<img src="images/recipes/vehicle_rover.svg" alt="Rezept: Raumauto" width="400">
<img src="images/recipes/vehicle_battle.svg" alt="Rezept: Kampfauto" width="400">
<img src="images/recipes/vehicle_speedboat.svg" alt="Rezept: Rennboot" width="400">
<img src="images/recipes/vehicle_motorboat.svg" alt="Rezept: Motorboot" width="400">
<img src="images/recipes/vehicle_fishingboat.svg" alt="Rezept: Fischerboot" width="400">

## Missionen

| Mission | Bei | Typ | Stufen | Coins | Ab |
|---|---|---|---|---|---|
| Mondkristalle | Luna | Abbau | 8, 16, 32 | 10, 25, 60 | sofort |
| Mondkühe retten | Luna | Rettung | 2, 3, 4 | 20, 35, 60 | sofort |
| Sonde bergen | Luna | Bergung | 1, 2, 3 | 15, 35, 60 | sofort |
| Funkmasten reparieren | Luna | Bergung | 1, 2, 3 | 25, 50, 85 | Bergung Level 2 |
| Piraten vertreiben | Luna | Kampf | 3, 5, 7 | 30, 55, 90 | 3 Stufen Mondkühe retten |
| Marserz | Ares | Abbau | 8, 16, 32 | 15, 35, 80 | sofort |
| Rover reparieren | Ares | Bergung | 1, 2, 3 | 20, 45, 80 | sofort |
| Gefangene befreien | Ares | Rettung | 1, 2, 3 | 40, 75, 120 | Rettung Level 2 |
| Wächter ausschalten | Ares | Kampf | 4, 6, 8 | 35, 65, 100 | Kampf Level 2 |
| Fracht liefern | Orion | Transport | 1, 2, 3 | 30, 60, 100 | sofort |
| Proben zweier Planeten | Orion | Abbau | 16, 32, 64 | 30, 60, 110 | Abbau Level 3 |
| Signalkette | Orion | Transport | 2, 3, 4 | 35, 65, 110 | Transport Level 2 |

- **Level:** Jede geschaffte Stufe zählt für ihren Typ, auch alle von früher. Level 2 bis 10 kommen mit 3, 7, 12, 18, 25, 33,
  42, 52 und 63 Stufen. Gesperrte Missionen stehen grau im Menü, mit dem, was fehlt.
- **Mehrere annehmen:** Bis zu 5 Missionen gleichzeitig, aber nur bei der aktiven geht es voran, und nur sie steht in der
  Seitenleiste. Beim Annehmen wählt man „Jetzt verfolgen“ oder „Für später merken“, wechseln geht jederzeit kostenlos mit
  `/mission` oder bei jedem Missionsleiter. Die anderen ruhen: Sie behalten Stand und ausgegebene Items, aber Bauten, Kühe,
  Gefangene und Gegner verschwinden und kommen beim Verfolgen wieder (Gefangene muss man dann neu befreien). Abgeben kann man
  nur für die aktive. Ist sie geschafft oder abgebrochen, geht es mit der nächsten weiter.
- **Abbrechen** kostet nichts: keine Coins, keine Pause, kein Level. Weg sind nur der Stand in dieser Stufe und die Items, die
  diese Mission ausgegeben hat; Abgegebenes gibt es nicht zurück. Eine abgebrochene Tagesmission bleibt für heute offen.
- **Pause:** Nach einer Stufe macht nur diese Mission 5 Minuten Pause. Das Menü zeigt die Restzeit.
- **Tagesmission:** Jeder Missionsleiter hat für jeden Spieler eine am Tag, ausgewählt beim ersten Besuch aus dem, was
  freigeschaltet ist. Eine Stufe davon bringt doppelte Coins und braucht keine Pause. Um Mitternacht (Zeit des Servers) kommt
  die nächste.
- **Ziele:** Sie hängen an Spieler und Stufe, jeder hat also ein eigenes. Ziel und Abgabe stehen im Menü, bei `/mission` und in
  der Seitenleiste. Bauten am Ziel ersetzen nur Luft, lassen sich nicht abbauen und verschwinden wieder. Das funktioniert auch
  in längst erkundeten Welten.
- **Mondkühe retten:** Etwa 100 Blöcke vor der Station steht eine Herde, sobald der Spieler näher als 40 Blöcke ist. Sie folgt
  Weizen (einen gibt Luna mit) oder einer eigenen Leine, unterwegs fallen alle 10 s Meteoroiden ohne Krater und Erz. Jede Kuh,
  die in der Station ankommt, wird gezählt und abgeholt; für tote kommen neue nach. Spieler können sie nicht schlagen, und sie
  hinterlassen nichts.
- **Sonde bergen:** 180 bis 320 Blöcke vor der Station steht eine Sonde mit Lichtstrahl. Ein Klick gibt den Datenspeicher, dann
  verschwindet sie. Er gilt nur für den Spieler und diese Sonde; geht er verloren, steht sie wieder da.
- **Reparieren:** Am Ziel (ebenso weit weg) steht ein Funkmast oder Rover mit dunkler Lampe. Ein Klick mit dem Material im
  Inventar repariert ihn: für einen Mast 6 Eisenbarren, 8 Redstone und 4 Kupferbarren, für einen Rover 6 Eisenbarren, 4 Redstone
  und 8 Kohle.
- **Kampf:** 100 bis 150 Blöcke vor der Station steht ein Lager. Ab 40 Blöcken erscheinen die Gegner, höchstens 4
  gleichzeitig. Sie greifen nur Spieler an, verändern keine Blöcke, brennen nicht und hinterlassen nur Erfahrung. Geht der
  Spieler weg, verschwinden sie. In einer friedlichen Welt gibt es diese Missionen nicht.
- **Gefangene befreien:** Drei Wächter bewachen das Lager. Sind sie besiegt, macht ein Rechtsklick auf einen Gefangenen alle
  frei. Sie folgen dem Spieler und zählen, sobald sie auf dem Gelände der Marsstation sind. Verletzen kann sie niemand.
- **Fracht liefern:** abwechselnd von Luna zu Ares und zurück. Das Paket gilt nur für den Spieler und diese Lieferung; geht es
  verloren, gibt der Absender ein neues.
- **Signalkette:** Leuchtfeuer anklicken, abwechselnd auf Mond und Mars.
- **Ausgegebene Items:** Den Weizen für die Kühe, den Datenspeicher und die Fracht gibt die Mission selbst aus. Sie sind
  markiert und verschwinden, sobald ihre Stufe oder Lieferung vorbei oder abgebrochen ist: aus Inventar, Händen, Cursor, Werkbank, Endertruhe
  und aus Bündeln und Shulker-Kisten darin; aus einer Kiste, wenn der Spieler sie öffnet; war er offline, beim nächsten
  Betreten. Beim Wegwerfen, beim Tod und bei anderen Spielern verschwinden sie auch. Man kann sie weder verarbeiten noch
  verfüttern oder aufhängen. Wer sie verliert oder keinen Platz im Inventar hatte, bekommt sie dort neu, wo es sie gab. Eigene
  Items bleiben immer, auch gleiche.
- **Sternpunkte** von früher werden beim nächsten Betreten 1:1 zu Space Coins; ist das Geld in Core aus, folgt die Auszahlung
  später.
- **Erze der Planeten:** Mondkristall-Erz in neuen Mond-Chunks zwischen Höhe -40 und 80, Marserz in neuen Mars-Chunks zwischen
  -50 und 40; beide werden so schnell abgebaut wie Eisenerz und geben ab der Steinspitzhacke ein Stück (Glück und Behutsamkeit
  ändern nichts). Aussehen der Kristalle ab Pack 3.0.11, Marserz und Datenspeicher ab Pack 3.0.15, ohne Pack ein Pilzblock.
