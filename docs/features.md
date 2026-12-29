# Funktionen

Was CyberEnte-Space kann. Jede Funktion lässt sich einzeln abschalten, siehe [Konfiguration](configuration.md).

| Funktion | Beschreibung | Befehl / Auslöser | Konfiguration |
|---|---|---|---|
| 🌙 Mond | Survival-Welt (`MOON`) mit Hügeln, Kratern in drei Größen (große mit Zentralberg), Tiefenschiefer mit Erzen und Tunneln, geringe Schwerkraft (Effekte für 10 Sekunden, die nachgeladen werden, solange man dort ist), in dichten Räumen normale. **Luft:** Ein Raum hat Luft, wenn er rundum dicht ist und eine Tür oder Falltür hat (offen oder zu), höchstens 20.000 Blöcke groß; das gilt für die Station und für alles, was Spieler bauen, auf Mond und Mars. Durch ein Loch entweicht die Luft mit Wolken, nach 10 Sekunden gilt drinnen die Schwerkraft des Planeten; ist es zu, ist die Luft zurück. Zäune, Gitter, Mauern und Blätter sind nicht dicht. Die Garage ist offen und hat keine Luft. Mit dem Schalter `air_generator` braucht jeder Raum dazu einen [Lufterzeuger](#lufterzeuger-und-luftleitungen). **Schutz:** In Station, Landebahn und Gang und 30 Blöcke darum, auch nach oben und unten, kann niemand etwas abbauen, hinstellen, sprengen oder verschieben, auch keine Bilder, Rahmen, Rüstungsständer und Schilder. Türen, Knöpfe, Druckplatten, Kisten, Öfen, Komposter, Kessel und Betten lassen sich benutzen, Fahrzeuge hinstellen. Die Felder im Gewächshaus kann man ernten, wenn sie reif sind, sie pflanzen sich von selbst neu. Admins schalten das Bauen mit `/build` frei. Mit dem Schalter `zone_border` zeigt eine blaue Wand aus Partikeln, auch hoch in der Luft, wo der Schutz aufhört (jeder kann sie in den `/settings` für sich ausblenden), dazu kommt eine Meldung beim Betreten und Verlassen (nicht in Fahrzeugen, im Zuschauermodus und mit `/build`). Die Leiste oben zeigt statt der Uhrzeit die Tag- oder Nachtseite (wechselt alle 1000 Blöcke von West nach Ost, die Station liegt auf der Tagseite). Vier eigene Biome mit schwarzem Himmel und Sternen: Hochland, Mare (dunkle, flache Basaltebene), Eiskrater (Eis am Kraterboden als Wasserquelle) und Kristallfeld (Amethystnadeln); um 0/0 ruhiges Hochland. Strukturen in neuen Chunks: alte Landestelle, abgestürzte Sonde, verlassener Außenposten, Monolith und unterirdische Kristallgrotte, mit Beutetruhen (außer Monolith); sie kommen aus dem Datapack und lassen sich mit `/locate structure cyberente:moon_lander` (`moon_probe`, `moon_outpost`, `moon_monolith`, `moon_grotto`) finden. Einmal pro Mondwelt baut das Plugin eine große Raumstation am Welt-Spawn (Kuppel, Gewächshaus, Labor, Quartier, Garage, Abwehr-Laser); steht dort schon etwas, auf dem nächsten freien Platz (Koordinaten im Log). Daneben entsteht eine Landebahn für UFOs (Radius 20, fünf Landeplätze, vier Lichtmasten), auch bei Stationen, die schon standen. Ein Gang mit einer Tür an beiden Enden führt von dort in die Station, mit Stufen, wenn die Landebahn höher oder tiefer liegt; Gebautes von Spielern wird nie ersetzt. In der Nähe von Spielern erscheinen Mondkühe mit Glashelm, ihre Kälber bekommen ihn, wenn sie ausgewachsen sind. Etwa jede vierte Mondkuh läuft rückwärts (Moonwalk), die anderen laufen normal. **Meteoroiden:** etwa alle 10 Minuten je Spieler stürzt einer in der Nähe ein, 4 s vorher sicht- und hörbar; kleiner Krater mit Meteorit (Magma, Schwarzstein, etwas Erz), höchstens 2 Herzen Schaden, mit Abstand weniger; nie nahe Gebautem, außer ein Laser fängt ihn ab. **Abwehr-Laser:** craftbar (Amethystscherbe oben, Mitte Eisen-Diamant-Eisen, unten Eisen-Redstoneblock-Eisen), steht wie ein Leuchtfeuer auf 3×3 Metallblöcken mit freiem Himmel, der Kopf schwebt und dreht sich darüber (eigenes Modell ab Pack 3.0.9, sonst Block-Displays), schützt 64 Blöcke im Umkreis (Rechtsklick blendet die Grenze ein und aus, darüber steht der Abstand), nur auf dem Mond; Rechtsklick zeigt den Status. In neuen Stationen steht er auf einem Turm mit roten Warnlichtern zwischen Kuppel, Labor und Garage, sein Umkreis deckt die ganze Station ohne die Flügel und die Mitte des Landeplatzes; das Gerät und das Schild am Fuß des Turms zeigen dasselbe wie ein Rechtsklick oben. Ältere Stationen behalten ihn, wo er ist. Nach dem Update den Server ganz neu starten (Biome laden beim Start) und eine bestehende Mondwelt neu anlegen | automatisch in jeder `MOON`-Welt | – |
| 💎 Missionen | Fünf Missionsleiter: **Luna** in jeder Mondstation, **Gaia** in der Erdstation, **Ares** in jeder Marsstation, **Silva** in der Station auf [Verdania](#verdania), **Orion** neben dem Spawn der Lobby. Rechtsklick öffnet die Missionen, jeder hat seine eigenen. Eine Mission hat drei Stufen, die letzte geht beliebig oft; Belohnung sind Items, Erfahrung und **Space Coins**, auszahlen kann sie jeder Missionsleiter. Es gibt fünf Typen (Abbau, Rettung, Bergung, Transport, Kampf) mit eigenem Level, neue Missionen schaltet man damit frei. Alle Missionen: [unten](#missionen), auch [zusammen in der Party](#missionen-in-der-party) | Rechtsklick auf einen Missionsleiter, `/mission` | `config.json` (`missions`), [`missions.json`](configuration.md#missionen); `mysql.json` von Core |
| 🚗 Fahrzeuge | Autos und Boote als Item: hinstellen, einsteigen, fahren, stehen lassen, wieder einpacken. Steht dort schon ein Fahrzeug (egal welcher Art), kommt es auf den nächsten freien Platz daneben, höchstens zehn Blöcke weiter und nie hinter eine Wand; sonst bleibt es im Inventar. Ein Fahrzeug bleibt in der Welt, auch nach einem Neustart. Fällt es ins Leere, steht es danach am Spawn der Welt, ein leeres UFO nach fünf Sekunden über dem Leeren auch. Admins geben es mit `/give`. **Bedienung:** Rechtsklick mit dem Item auf einen Block stellt es hin, Boote auch direkt aufs Wasser (höchstens `maxCarsPerChunk` je Chunk), Rechtsklick auf das Fahrzeug steigt ein (der Erste fährt), Schleichen und Rechtsklick öffnet das Menü mit „Einpacken“, zwei Schläge bauen es ab, dann liegt es als Item da. Wer es hingestellt hat, dem gehört es, siehe [Besitzer](#besitzer-der-fahrzeuge). **Modelle:** Klassisch und Limousine (4 Plätze), Sportwagen, Kleinwagen, Raumauto und Kampfauto (2), Bus (6), dazu die Boote Rennboot (2), Motorboot (4) und Fischerboot (6), je 16 Farben und eine eigene Höchstgeschwindigkeit; das Raumauto fährt auf Mond und Mars 50 km/h. Das **Kampfauto** rammt ab 14 km/h Mobs, mit der Leertaste beißt es zu, die Hupe liegt dort nur in der Leiste: 5 Herzen Schaden bis etwa 2 Blöcke vor dem Auto, einmal pro Sekunde; gezähmte Tiere, Dorfbewohner und Spieler sind sicher. **Fahren:** W Gas, S Bremse und rückwärts, A/D lenken (Bedrock: Blickrichtung), Leertaste hupt (nicht im Kampfauto; eigene Hupen für Autos, Bus und Boote, sechs davon mit Pack als eigene Sounds), Shift steigt aus. Fährt Stufen von einem Block hoch, Tacho in der Actionbar, bremst an Wänden. **Leiste und Bordmenü:** wie bei allen Fahrzeugen, siehe [Bedienung](#bedienung-der-fahrzeuge). **Boote** schwimmen an der Oberfläche, fahren auf Wasser schnell und kriechen an Land; am Ufer bleiben sie stehen. **Aussehen:** ohne Pack aus Blöcken (Maße in `vehicle-models.json`), mit dem [Resource Pack](https://github.com/keksgauner/minecraft-cyberente-resource-pack) als genaues Modell, auch auf Bedrock (die [Lichter](concepts/cars.md#lichter) sind dort seit Pack 4.1.1 aus); für Mods siehe [Autos und Mods](concepts/cars.md) | `/vehicle` (kurz `/vh`), `/vehicle horn [kind]`; `/menu` unter Fahrzeuge | `vehicle.json` |
| 🛸 UFO | Craftbare fliegende Untertasse für vier Spieler ([Rezept](recipes.md)), die wie ein Auto in der Welt bleibt, auch nach einem Neustart. Rechtsklick mit dem Item auf einen Block stellt sie hin, Rechtsklick auf das UFO steigt ein (der Erste fliegt), Schleichen und Rechtsklick öffnet das Menü mit „Einpacken“, nach zwei Schlägen liegt es als Item da. **Fliegen:** W/S, A/D, Leertaste hoch, Sprinten runter; Bedrock lenkt mit dem Blick. Shift steigt aus; in der Luft fallen Spieler und leeres UFO schnell und werden kurz vor dem Boden abgefangen, von Hand sinkt das UFO genauso. Über dem Leeren steht ein leeres UFO nach fünf Sekunden wieder am Spawn. **Reisen:** „Reiseziel“ in der Leiste oder ein Flug an den Rand des Himmels öffnet die Auswahl: Erde (Hauptwelt), Hauptstation (Lobby), Mond, Mars, je nach eingeschalteten Funktionen und vorhandenen Welten. Das UFO schießt mit allen Mitfliegern in den Himmel, wechselt die Welt und landet von selbst auf einem freien Landeplatz, auf der Erde am Spawn oder daneben; dort wird nichts gebaut. Noch einmal „Reiseziel“ bricht den Start ab. **Belegter Landeplatz:** Stehen dort ein Fahrzeug oder Spieler oder ist ein anderes Schiff dorthin unterwegs, nimmt das UFO einen freien Platz daneben. Ist keiner frei, bleibt es 5 Blöcke über dem, was dort steht, mehrere mit Abstand übereinander, und landet von selbst, sobald frei ist; jede Flugtaste gibt dem Piloten die Steuerung. Ein leeres Schiff sinkt nie auf Fahrzeuge oder Spieler, sondern fliegt auf freien Boden daneben. **Blitz und Traktorstrahl:** Linksklick des Piloten schießt höchstens zweimal pro Sekunde einen Blitz nach unten, der allen direkt darunter (bis 32 Blöcke tief, Radius 3,5) drei Herzen nimmt; Spielern nur, wenn PvP erlaubt ist. Alles andere liegt in der [Leiste](#bedienung-der-fahrzeuge). **Strahl halten** zieht alle unter dem UFO hoch (32 Blöcke tief, 3,5 Blöcke um die Mitte, 5 Blöcke pro Sekunde; der Name in der Leiste zeigt, wie viele erfasst sind), bis sie ganz drin sind: Spieler auf einen freien Platz, bis zu sechs Tiere und andere Mobs (`maxAnimalsInUfo`) in den Platz für Tiere, zahme nur vom Besitzer und nicht in der Lobby. Ohne freien Platz hängen sie direkt darunter. **Tiere absetzen:** in der Leiste das letzte, im Bordmenü jedes einzeln, dort auch ins Inventar; nicht aus mehr als 32 Blöcken Höhe, in Wände, Lava, Feuer oder die Leere und nicht in der Lobby. Ein Tier ist an Bord oder als Item ein vollständiges Abbild (Name, Farbe, Alter, Besitzer, Leben); das Item setzt es mit Rechtsklick auf den Boden genau einmal wieder ab. **Loslassen** hält alle auf ihrer Höhe fest, sie fliegen mit. **Kurz klicken** lässt sie los. **Bedrock**: der Strahl zieht mit jedem Tippen hoch, hält fest, lässt los. Alles geht auch mit `/vehicle` (Menü des Schiffs) und einzelnen [Befehlen](commands.md). Tiere im UFO sind im `Marker` gespeichert und überstehen Neustart, Reise, Ausschalten und Einpacken. **Hupe:** eine der Raumschiffe, gewählt im Bordmenü oder mit `/vehicle horn`. Losgelassene sinken ohne Schaden, der langsame Fall endet bei Spielern höchstens drei Sekunden nach der Landung. Nicht getroffen und gezogen werden Mitflieger, Zuschauer, Unsichtbare (`/vanish`), fliegende Spieler, Unverwundbare, Missionsleiter und Bosse. In der Lobby zieht der Strahl, der Blitz trifft dort niemanden. Ein leuchtender blauer Streifen zeigt dem Piloten, wo vorne ist. Mit Resource Pack eigenes Modell, sonst Block-Displays, auf Bedrock über Geyser; im Inventar ohne Pack ein Netherstern | Item craften, `/give <spieler> cyberente:ufo` | `config.json` (`ufo`) |
| 🚀 Raumschiffe | Vier weitere Schiffe neben dem UFO, aus dem Shop oder von der Werkbank ([Rezepte](recipes.md)); OPs geben sie mit `/give`. [Leiste und Bordmenü](#bedienung-der-fahrzeuge) wie beim UFO, je nach Schiff mit Plätzen für Tiere, Laderaum oder Raketen. Hinstellen, Einsteigen, Steuerung, Reiseauswahl, Landen, Aussteigen und Sinken wie beim UFO. **Späher:** 1 Platz, 117 km/h. **Rettungsschiff:** 6 Plätze, 58 km/h, vier Plätze für Tiere: Rechtsklick des Piloten nimmt Tiere unter dem Schiff mit (aus der Luft 3,5 Blöcke um die Mitte und bis 10 Blöcke tief, am Boden 6 Blöcke rundum), zahme nur vom Besitzer, dazu Gerettete aus Missionen. Ist das Schiff mehr als 16 Blöcke weiter gelandet, lässt der nächste Rechtsklick alle heraus, das Bordmenü auch einzeln oder als Item (Gerettete nicht). In der Lobby steigen keine Tiere ein. **Frachter:** 2 Plätze, 39 km/h, Laderaum mit 54 Plätzen: Rechtsklick des Piloten, `/vehicle cargo` auf jedem Platz, von außen im Menü (Schleichen und Rechtsklick). Eingepackt behält er seine Ladung; über 32 KB Daten (viele volle Shulkerkisten) muss erst etwas heraus, und Schiffe mit Ladung passen nicht in den Laderaum. **Jäger:** 2 Plätze, 84 km/h, Linksklick schießt bis 40 Blöcke weit nach vorne (vier Herzen, 2,5 Schüsse pro Sekunde), dorthin, wohin der Pilot schaut, höchstens 60 Grad zur Seite. Mit `rockets` schießt er dazu Raketen. Beides trifft auch Spieler, wen und wo: [Raketen und Laser](#raketen-und-laser-des-jägers). **Ladung:** Tiere und Items stehen im Schiff in der Welt oder im eingepackten Item, nie in beiden; sie überstehen Neustart, Reise und Einpacken. Ein Schiff mit Ladung, das als Item herumliegt, verschwindet, verbrennt und explodiert nicht. Farbstoff färbt jedes Raumschiff, auch das UFO. Mit Resource Pack eigene Modelle, sonst Block-Displays gleicher Form, auf Bedrock über Geyser | Item craften, `/give <spieler> cyberente:ship_scout`, `ship_rescue`, `ship_freighter`, `ship_fighter` | `config.json` (`ships`) |
| ✈️ Flugzeuge | Sport-, Reise-, Fracht- und Kampfflugzeug für jede Welt, aber nicht zwischen den Planeten. Jeder wählt in `/settings`, ob er mit Anlauf startet oder einfach wie das UFO. Mit dem Schalter `planes`, Einzelheiten: [Flugzeuge](#flugzeuge) |
| 🔴 Mars | Welt (`MARS`) aus rotem Sandstein mit Kratern, höhere Sprünge (nicht in dichten Räumen, siehe Mond), Survival-Modus, eigenes Erz. Eine kleine Station mit Landeplatz entsteht einmal pro Welt am Spawn oder auf dem nächsten freien Platz; steht sie am Spawn, liegt der Welt-Spawn danach in ihrer Kuppel | `/worlds` | `config.json` |
| 👾 Leben auf dem Mars | **Monster** (`mars_monsters`): Trupps aus 3–5 **Plünderern** mit Anführer und Laserwaffen (sie zielen hör- und sichtbar, wer ausweicht, wird nicht getroffen), schnelle **Staubläufer** im Rudel und langsame, starke **Felsbrocken**. Sie erscheinen 28–40 Blöcke entfernt, nie nahe an geschützten Zonen oder am Ziel der gemerkten Mission, nachts und weit draußen öfter. Sie jagen nur Spieler, lassen Blöcke und Fahrzeuge ganz und verschwinden, wenn 80 Blöcke weit niemand ist. Beute nur für Spieler und nur für 25 je Stunde. **Tiere** (`mars_animals`): **Rostschaf** (rostfarbene Wolle, Eisenklümpchen) und **Panzerling** (großes Gürteltier, Hornschilde), beide züchtbar wie ihre Verwandten. Werte: [Konfiguration](configuration.md#leben-auf-mond-und-mars) |
| 🌿 Verdania | Ein Dschungel, der nachts leuchtet, mit Station, eigenen Tieren, Wilderern und Leuchtharz. Einzelheiten: [unten](#verdania) | Raumschiff, `/warp` | `config.json` (`verdania`, `verdania_animals`) |
| ☄️ Gefährlicher Mond | Mit `meteor_showers` fallen Meteoroiden öfter, größer und stärker, etwa alle 45 Minuten ein Schauer von einer Minute mit 15 Sekunden Vorwarnung. Ein Schatten am Boden zeigt den Einschlag. Unter einem Dach und in geschützten Zonen passiert nichts, Bauten und Fahrzeuge bleiben ganz, Tiere spüren nur den leichten Schaden. Die Rettungsmission hat immer leichte. Mit `moon_monsters` kommen Monster nur auf der Nachtseite, wenige auf einmal, und weit draußen selten 2–3 schwächere Plünderer |
| 🐄 Anzug der Mondkühe | Außer dem Glashelm tragen erwachsene Mondkühe einen Raumanzug: ohne Resource Pack eine weiße Hülle, mit Pack Anzug mit Tanks und Antenne. Auf Bedrock steckt er im Modell des Helms (nur mit Pack) |
| 🛰️ Lobby | Die Hauptstation: leere Welt (`LOBBY`) mit einer schwebenden Raumstation um 0/0, aus Vanilla-Blöcken: Glaskuppel (Radius 14) mit dem Spawn in der Mitte (0/101/0, Boden auf Höhe 100), vier Wege mit farbiger Linie, ein Ring außen herum (Radius 32) und vier Plattformen als Landeplätze, über denen alles frei bleibt (Mitte 38 Blöcke vom Spawn; Norden hellblau, Osten grün, Süden orange, Westen magenta). Alles liegt im Umkreis von 44 Blöcken und entsteht beim Erzeugen der Chunks. Die leeren Torrahmen früherer Lobbys verschwinden beim ersten Laden von selbst, sofern niemand sie verändert hat. UFOs landen auf einer freien Plattform; hinstellen, einsteigen, starten und einpacken geht dort trotz Schutz. Schwarzer Himmel mit Sternen (Biom `cyberente:lobby` aus dem Datapack, nach dem Update den Server ganz neu starten). Die Leiste oben zeigt wie auf dem Mond keine Uhrzeit, sondern „Raumstation · Tagseite“. **Schutz:** kein Schaden, kein Hunger, kein Bauen und Abbauen, keine Explosionen, kein Feuer, keine Mobs von selbst; wer herunterfällt (unter Höhe 76), wird im Bogen dorthin zurückgeschleudert, wo er zuletzt sicher stand, und beim dritten Mal in Folge zum Spawn gebracht (nach 30 s auf der Station zählt es neu). Ist der Weg versperrt, wird er dorthin teleportiert. Wer über die Grenze fliegt oder gleitet (64 Blöcke um die Mitte, Höhe 76 bis 150), wird genauso zurückgestoßen, auch in Kreativ; frei sind nur Bauende (`/build`) und Zuschauer mit diesem Recht. **Serverwechsel:** Wer von einem anderen Server kommt, landet in der Lobby; `/return` bringt zurück an die letzte Position, auch nach einem Neustart. **Heimat:** Mit `lobby_home` kommt niemand mehr von selbst in die Hauptwelt: Erster Beitritt, Beitritt mit letzter Position dort und `/spawn` führen in die Lobby; ein mitgenommenes Reittier bleibt in der Hauptwelt. **Krankenstation:** Wer stirbt, wacht aus jeder Welt hier auf, auch mit Bett: ein eigener Raum neben der Kuppel mit vier Heilkapseln, die Tür zwischen zwei Säulen führt in die Halle. **Warps:** Hauptstation, Mondstation, Landeplatz auf dem Mond und Marsstation sind feste Warps (`/warp` von CyberEnte, dort einzuschalten), sobald sie stehen. Mit `world_warps` bekommt auch jede andere Welt einen, nur die Hauptwelt mit Nether und End nicht. Bauen dürfen Admins, die `/build` eingeschaltet haben. Anlegen mit `/worlds generate lobby NORMAL LOBBY`, betreten mit `/worlds tp lobby` | automatisch in jeder `LOBBY`-Welt | `config.json` (`lobby`) |
| 🧑‍🚀 Raumanzug | Helm mit Visier, Oberteil, Hose und Stiefel, gecraftet aus dem jeweiligen Netherit-Teil ([Rezept](recipes.md)). Schutz und Haltbarkeit wie Netherit; Verzauberungen, Schaden, Rüstungsbesatz und Amboss-Name bleiben beim Craften erhalten, auch im Crafter. **Schneller abbauen:** jedes Teil +12,5 %, der ganze Anzug +50 %, in jeder Welt, mit jedem Werkzeug und auch beim Mondkristall-Erz (das ohne Anzug so lange dauert wie Eisenerz). Man braucht ihn nirgends, ohne ihn gibt es keinen Nachteil. Ohne Resource Pack sieht er aus wie Netherit; wer das Pack hat, bekommt eigene Icons und eine eigene Textur, auch auf Bedrock. Spieler ohne Pack sehen am Körper eines Trägers mit Pack keine Rüstung. Das Plugin rechnet mit einem Pack, das den Anzug enthält: erst das Pack aktualisieren | Item craften, `/give <spieler> cyberente:suit_helmet` (`suit_chestplate`, `suit_leggings`, `suit_boots`) | `config.json` (`suit`) |
| 🧰 Module für den Raumanzug | Anzüge gibt es auch aus Leder, Eisen und Diamant (Schutz und Verzauberungen der Rüstung bleiben). Plätze für Module: Leder und Eisen 1, Diamant 2, Netherit 3; Anzüge von früher zählen als Netherit. Jedes Modul hat drei Stufen. **Helm:** Nachtsicht (Mond und Mars / überall / auch gegen Dunkelheit), Scanner (Erze in 8/12/16 Blöcken leuchten 6/9/12 s nur für dich, auf Bedrock führen Partikel hin; alle 30/20/12 s), mehr Luft unter Wasser (2×/4×/8×). **Oberteil:** Rucksack (9/18/27 Plätze, auf dem Rücken zu sehen), Jetpack (in der Luft Springen halten, 2/3,5/5 s, füllt sich am Boden), Schutzschild (2/4/6 Herzen, lädt nach 15/12/10 s ohne Treffer). **Hose:** schneller laufen (10/20/30 %), schneller abbauen (15/30/50 %). **Stiefel:** Sprungdüsen (2/2,7/3,5 Blöcke), weiche Landung (−50/−80/−100 % Fallschaden), Magnet (4/7/10 Blöcke, nicht beim Schleichen). **Anzugbank** in jeder Mond- und Marsstation: kauft und baut ein in einem Schritt, baut Module als Item wieder aus. **Verbessern:** Ein eingebautes Modul wird im Anzug besser, für den Preis der nächsten Stufe und auch mit vollem Inventar. Der Inhalt des Rucksacks bleibt drin, Ausgeschaltetes bleibt aus. Ist das Teil beim Bezahlen weg, liegt die bezahlte Stufe als Item im Inventar. **Rucksack:** Der Inhalt steckt im Anzug und geht überall mit ihm mit; keine Shulkerkisten, gefüllten Bündel und Rucksäcke darin, höchstens 32 KB. Am Boden verschwindet und verbrennt ein voller nicht. Ein Teil mit Modulen geht nicht kaputt, am letzten Haltbarkeitspunkt ruhen sie bis zur Reparatur | Anzugbank in der Station anklicken, `/suit`, `/give <spieler> cyberente:suit_module <modul> <stufe>` | `config.json` (`suit_modules`), `suit.json` |
| 🛡️ Kampfanzug | Aus Raumanzügen werden Kampfanzüge mit wuchtigen Platten und schmalem Visier. **Farbe** für Akzente und Visier: 16 Farbstoffe, kostenlos an der Anzugbank; ohne Resource Pack gefärbtes Leder oder ein passender Rüstungsbesatz, ein eigener Besatz bleibt. **Materialien** (Wirkung von Modulen und Verbesserungen, Plätze): Leder 15 %, 1 · Kette 30 %, 1 · Kupfer 45 %, 1 · Eisen 60 %, 2 · Diamant 80 %, 2 · Netherit 100 %, 3. Rucksack und Nachtsicht wirken überall voll. Alte Anzüge behalten alles, auch mehr Module als Plätze. **Verbesserungen:** Leder, Kette und Kupfer bis Stufe 3, Eisen 4, Diamant 5, Netherit 7; wer schon mehr hat, behält es. Stufe 1 bis 7 in Netherit: Panzerung 0,7 · 1,4 · 2,1 · 2,5 · 2,9 · 3,2 · 3,5 und Laserschutz 4 · 8 · 12 · 13,5 · 15 · 16 · 17 % (jedes Teil; mehr als 10 Punkte Panzerung zusammen zählen doppelt als Härte, weil Minecraft Rüstung nur bis 30 rechnet), Standfestigkeit 8 · 16 · 24 · 30 · 36 · 42 · 48 % (Oberteil), Tempo (Hose) und Sprungkraft (Stiefel) 4 · 8 · 12 · 15 · 18 · 21 · 24 %. Laser machen immer mindestens 20 % Schaden, bevor Schild und Rüstung zählen. Verbesserungen gehören zum Teil; beim Schmieden von Diamant zu Netherit gehen sie mit, danach geht es weiter bis 7. Verzauberungen wirken zusätzlich. **Fenster auf Java:** getragene Teile, ein Platz für ein weiteres Teil, blasse Bilder für leere Modulplätze; Klick baut aus, Umschalt-Klick auf ein Modul im Inventar baut ein. Bedrock, Kreativ und wer Formulare oder Chat gewählt hat, bekommt Listen | Anzugbank in der Station anklicken, `/give <spieler> cyberente:suit_chain_helmet` (auch `copper`, `leather`, `iron`, `diamond`) | `config.json` (`combat_suit`), `suit.json` |
| 🐔 Chicken anbauen | Rohes oder gebratenes Hähnchen auf Ackerboden pflanzen und ein Huhn beschwören: ein Küken steigt aus dem Boden, dreht sich immer schneller in einer Partikel-Spirale und wird nach 10 Sekunden mit einem Effekt zum Huhn; jede Beschwörung hat einen zufälligen anderen Stil (Magie, Feuer, Natur, Frost, Party, Seelen: eigene Partikel, Klänge, Drehrichtung, Steigen gerade/kreisend/hüpfend, Schluss-Effekt; nie zweimal derselbe hintereinander) (pro Ackerboden nur eine Beschwörung gleichzeitig, sonst kein Hähnchen verbraucht); optional mit Zufalls-Belohnung (Hase, Blitz, Partikel oder kleine Loot-Struktur daneben) | Hähnchen auf Ackerboden setzen | `config.json` (`chicken`, `chicken_reward`) |
| 🎲 Zufallsrezepte-Welt | In einer eigenen Welt ergibt jedes Rezept an Werkbank und Crafter ein anderes Item, fest pro Welt und Seed; Entdeckungen werden gemerkt. Nur einzeln craften (kein Shift-Klick), Endertruhen und Portale sind dort gesperrt; Sonderrezepte (Färben, Reparieren, Karten kopieren, Feuerwerk …) bleiben normal | `/recipes` | `worlds.json` von CyberEnte: `worlds.<welt>.randomRecipes`, `recipeSeed`; [Konzept](random-recipes.md) |
| 🚩 Flaggen | Länderflaggen (alle 27 EU-Staaten, Schweiz, Regenbogen, eigene in `flags.json`) wehen an einem selbst gebauten Fahnenmast (an der Spitze oder weiter unten), oben auf einer Säule oder seitlich an einer Wand (je mind. 3 Blöcke hoch) im Wind – stärker bei Regen und Gewitter. Flaggen-Item per Rechtsklick setzen (am Mast und auf der Säule hängt die Flagge rechts, mit Shift links; an der Wand ragt sie heraus), mit der Hand abschlagen, Rechtsklick zeigt Infos. Größe auch als Länge × Höhe (`4x2`). Bedrock-Spieler sehen ein wehendes Modell aus dem Resource Pack. Mit `flag_wind` hat jede Welt einen Wind, der langsam die Richtung wechselt: Flaggen an frei stehenden Masten drehen sich mit | `/flag`, Rechtsklick mit Flaggen-Item | `flags`, `flag_wind` |
| 🏳️ Flaggen-Shop | Iris in der Hauptstation verkauft alle Flaggen für **Space Coins**: Flagge wählen (mit Suche), Größe, kaufen. Ein Rezept gibt es nicht | Iris anklicken, `/npc create flags` | Schalter `flag_shop` (Standard aus), Preise in `flag-settings.json` |
| 🌍 Welten verwalten | Welten anlegen, entladen, löschen und betreten, Gruppen mit eigenem Inventar bilden. Generatoren: `MOON`, `MARS`, `LOBBY`, `LUCKY_BLOCK`, `TEST` | `/worlds`, `/menu` (Welten) | `config.json` (`worlds`); `worlds.json` von CyberEnte |
| 📊 Seitenleiste | Rechts am Rand: Logo, Servername, Versionen von Space und Core, Welt, Space Coins und die aktive Mission mit Stand, Ziel (bis man die Fracht oder den Datenspeicher hat) und Abgabe (keine Zeile, wenn man am Ziel fertig wird), dazu die eigene Position und der Abstand in Klammern, wenn sie in dieser Welt Koordinaten hat (Geld und Mission höchstens 5 Sekunden alt). Der Servername ist `network.server` in der `config.json` von Core, ohne ihn steht dort „CyberEnte“. Das Logo sehen Java-Spieler mit Resource Pack. Zeigt ein anderes Plugin oder `/scoreboard` dort schon etwas an, bleibt sie weg. Anzeigen in der Tabliste und unter den Namen (Tode, Leben) bleiben. Nicht auf Folia | automatisch, `/sidebar` | `config.json` (`scoreboard`) |
| 🛒 Shop | Autos, Boote, Raumschiffe, Sachen für Missionen, Waffen und der Raumanzug für **Space Coins**: Gruppe wählen, dann das Item, dann die Menge; Raumanzüge sind nach Material sortiert, mit Modulplätzen, Wirkung und Preis des ganzen Anzugs; das eigene Geld steht darüber. Mit [`selling`](configuration.md#ankauf) kauft **Vega** neben Nova Sachen an: Man legt sie in ihr Fenster, sieht den Preis an jedem Item und die Summe auf dem Knopf; was man nicht verkauft, kommt beim Schließen zurück, bei vollem Inventar fällt es vor den Spieler. Stirbt er dabei, gehört es zu dem, was er verliert; geht er oder stürzt der Server ab, bekommt er es beim nächsten Mal. Im Kreativmodus kann man sich den Shop nur ansehen. Mit `station_shops` hat jede Station ihr eigenes Angebot, mit `own_gear` kauft man das Werkzeug für Missionen selbst. Was es gerade nicht gibt, weil die Funktion aus ist, steht nicht da. Reicht das Geld nicht oder ist das Inventar voll, wird nichts abgebucht. Bezahlt und geliefert wird genau einmal: Fällt die Datenbank mitten im Kauf aus, geht der Spieler oder stürzt der Server ab, bleibt der Kauf am Spieler gespeichert und wird nachgeholt (nach 30 Sekunden, beim nächsten Betreten, nach dem Respawn oder beim Öffnen des Shops). Ist das Geld in Core aus, sagt der Shop das. **Nova**, die Verkäuferin, steht in jeder Lobby, in der fertigen Mondstation und in der Marsstation; Admins stellen mit `/npc create shop` weitere auf ([NPCs](https://github.com/keksgauner/minecraft-cyberente-core/blob/master/docs/npc.md)). Sie schaut Spieler an und grüßt höchstens alle fünf Minuten. Java-Spieler mit dem Pack sehen ihren eigenen Skin, alle anderen eine Figur aus dem Spiel in grüner Kleidung | `/shop`, Klick auf Nova, `/menu` unter Shop | `config.json` (`shop`), [`shop.json`](configuration.md#shop) |
| 📦 Lager | Jeder Spieler hat in jeder fertigen Station (Mond und Mars) ein eigenes Lager. Es beginnt mit 27 Plätzen, für **Space Coins** kommen Reihen zu 9 Plätzen bis 54 dazu, danach eine zweite Seite. Wer schon mehr hat, behält es; ist das Geld in Core aus, bleibt es, wie es ist. **Zugriff:** Die Kisten der Station öffnen das Lager dort, jede Endertruhe im geschützten Bereich die aller Stationen. Nebenbasen haben je ein eigenes, gefundene stehen mit an der Endertruhe. Neue Stationen haben am Eingang einen Lagerraum mit Kisten und [Stationskiste](#stationskiste), die Endertruhe steht am anderen Ende. Fertige Stationen von früher bekommen einmal zwei Kisten und eine Endertruhe dazu, nur auf freie Plätze; hat jemand alle Plätze für die Endertruhe verbaut, steht es im Log. Eine Kiste mit Inhalt von früher öffnet sich normal, bis sie leer ist; Kisten von Spielern bleiben Kisten. In anderen Welten ändert sich nichts. **Sicherheit:** Jede Änderung steht mit dem Inventar in derselben Spielerdatei und geht dann in die Datenbank, nach einem Absturz oder Ausfall wird sie nachgetragen. Ohne Datenbank bleibt das Lager zu. Solange es auf einem Server offen ist, öffnet es kein anderer | Kisten und Endertruhe in den Stationen | `config.json` (`storage`), [Preise](configuration.md#lager) |
| 🏕️ Basen | Größere Hauptstationen auf Mond und Mars, dazu **Nebenbasen** und **kaputte Basen** draußen in neu erzeugtem Land. Einzelheiten: [unten](#basen) | Hingehen, `/bases`, `/warp base_<name>` | `config.json` (`bases`) |
| 🌍 Erde, Nether, End | Drei eigene, ganz geschützte Welten (`earth`, `nether`, `end`) mit je einer Station, getrennt von der alten Hauptwelt. Einzelheiten: [unten](#erde-nether-und-end) | Raumschiff, Portal auf der Erde, `/warp`, `/bases` | Schalter `earth`, `nether`, `end` |
| 💂 Wachen | Schießen auf Mond und Mars die Monster in den geschützten Zonen ab; außer ihnen wird dort auf Wunsch niemand verletzt. Einzelheiten: [unten](#wachen) | automatisch, wenn ein Spieler in der Nähe ist | `config.json` (`guards`, `safe_zones`) |
| 🔨 Auktionshaus | Spieler verkaufen sich gegenseitig ganze Stapel zum festen Preis, ohne Gebote: mit `/auction` oder an einem Auktionator (`/npc create auction`). **Kaufen:** Liste mit Seiten, sortiert nach neu, billig, Stückpreis oder teuer, nach Sorte oder mit Suche. Vor dem Bezahlen steht alles da, was sonst am Item steht: echter Typ neben einem eigenen Namen, Verzauberungen, Haltbarkeit, Inhalt von Shulkerkisten. Gekauftes liegt im Lager der Station oder Nebenbasis, die man auswählt. **Verkaufen** geht in der Lobby und auf Welten mit Station, denn dorthin kommt zurück, was niemand kauft. Space Coins und Sachen aus Missionen gehen nicht. **Sicherheit:** Jedes Item ist immer an genau einer Stelle: am Spieler, im Angebot oder im Lager. Ein Kauf wird erst reserviert, dann bezahlt, dann übergeben, nach Absturz oder Ausfall geht es dort weiter. Grenzen und Gebühr: [Konfiguration](configuration.md#auktionshaus-und-abholaufträge) |
| 🚚 Abholaufträge | Eine **Verladekiste** steht dort, wo jemand abbaut: auf Welten mit Station, außerhalb des geschützten Bereichs, 54 Plätze. Nur der Besitzer öffnet sie; sie hält Explosionen und Trichtern stand. Für einen Auftrag wählt er die Station oder eine gefundene Nebenbasis und die Zeit (1 bis 24 Stunden) und hinterlegt den Lohn: Je mehr Zeit, desto niedriger der Mindestlohn, mehr bieten geht immer. Dann ist die Kiste versiegelt. Ein anderer nimmt ihn an (höchstens einen, ab da läuft die Zeit), landet mit einem Frachter höchstens 12 Blöcke daneben, lädt ein und landet mit demselben Frachter in der Station: Die Fracht liegt dann im Lager des Kunden, der Lohn auf dem Konto des Fahrers. **Unterwegs** bleibt die Fracht in der Datenbank, am Frachter hängt nur der Auftrag. So kann sie niemand stehlen oder mit dem Laderaum mischen, und wenn der Frachter kaputtgeht, eingepackt wird oder die Zeit um ist, liegt sie wieder in der Kiste. Zurückziehen geht, solange niemand angenommen hat. Ist die Kiste ohne Abbauen verschwunden (Welt neu), holt der Besitzer den Inhalt über „Meine Verladekisten“ ins Lager |
| 📦 Frachtboxen | Mit `cargo_boxes`, [Einzelheiten](#frachtboxen-und-traktorstrahl). Zwei Größen mit eigenem Inhalt statt Verladekisten und losem Laderaum: aufstellen, öffnen, mit dem Gravitationslaser bewegen, leer wieder einpacken; nur der Besitzer und seine Party |
| 🎚️ Schalter | Funktionen im laufenden Betrieb an- und ausschalten, ohne Neustart, im gemeinsamen Fenster mit Core und CyberEnte | `/space features` | `config.json` |

## Wachen

Mit den Schaltern `safe_zones` (kein Schaden) und `guards` (Wachen, keine neuen Monster), für alle geschützten Zonen auf allen Planeten: Stationen, Landeplätze, Gang, Startbahn und Nebenbasen. Andere Welten betrifft er nicht.

- **Kein Schaden:** Spieler, Tiere, Dorfbewohner und alles andere außer Monstern nehmen in der Zone keinen Schaden: nicht durch Monster, Spieler, Stürze,
  Meteoroiden, Explosionen, Feuer oder Hunger. Das gilt immer, auch ohne Wache und für Admins mit `/build`. `/kill` und der Sturz ins Leere wirken weiter, Fahrzeuge lassen
  sich weiter durch Schläge einpacken.
- **Ablauf:** Ist ein Monster in der Zone und ein Spieler höchstens 40 Blöcke entfernt, gräbt sich in seiner Nähe eine Wache in 2 Sekunden aus dem Boden, mit den
  Geräuschen des Wärters, und schießt mit demselben Laser wie die Laser Gun (6 Schaden, alle 0,8 Sekunden), auch wenn `guns` aus ist. Durch Wände schießt sie nicht. Ist sie fertig, nimmt sie das nächste
  Monster, nach 4 ruhigen Sekunden versinkt sie. Geht der letzte Spieler, versinkt sie sofort. Zuschauer zählen nicht.
- **Höchstens 4 Wachen** je Hauptstation (mit allem, was dazugehört) und je Nebenbasis, für jedes Monster eine.
- **Verschont** werden Spieler, Tiere, Dorfbewohner, Gegner und Gerettete aus Missionen, Monster mit Namen oder Leine, gezähmte und stillgelegte (auch im
  Gravitationslaser), unverwundbare und der Enderdrache. Auf Wither und Wärter schießen sie.
- **Keine Beute:** Was eine Wache tötet, lässt weder Items noch Erfahrung fallen; ebenso, was sie nur getroffen hat, wenn danach kein Spieler es tötet. Aufgehobene
  Items kommen zurück, sie können einem Spieler gehören.
- **In der Zone entstehen keine Monster,** weder von selbst noch aus Spawnern. Missionen, Spawn-Eier, Befehle und andere Plugins dürfen es weiter.
- **Wachen** sind unverwundbar, ändern keine Blöcke und werden nie gespeichert. Sie sehen aus wie Eisengolems, auch ohne Resource Pack und auf Bedrock, und
  brauchen 3 Blöcke Höhe. In engeren Räumen kommt keine.

## Lufterzeuger und Luftleitungen

Mit dem Schalter `air_generator`, für Mond und Mars gleich. Ein Raum hat Luft, wenn er dicht ist, eine Tür hat und einen Lufterzeuger erreicht:

- **Lufterzeuger** (Block „Crafter“): steht wie der Abwehr-Laser auf 3×3 Metallblöcken, braucht aber keinen freien Himmel. Er versorgt den Raum,
  den er berührt. Rechtsklick zeigt, ob er läuft.
- **Luftleitung** (gewachstes oxidiertes Kupfergitter): dicht, leitet zu jedem Nachbarblock. Sie beginnt am Gerät, an dessen Metallblöcken oder
  in einem Raum mit Luft und versorgt jeden dichten Raum, den sie berührt. Ein einzelner Block in der Wand verbindet zwei Räume, auch
  neben einer Tür. Hat der Raum dazwischen ein Loch, gibt er nichts weiter.
- **Sofort:** Nach dem Setzen und Abbauen gilt es spätestens nach einer Sekunde, eine Wartezeit gibt es nicht. Löcher verhalten sich wie bisher.
- **Nur die eigenen Items zählen,** normale Crafter und Kupfergitter nicht. Beim Abbauen kommt das Item zurück. Explosionen und Kolben ändern
  nichts daran, Abkratzen mit der Axt auch nicht. Trichter, Werfer und Redstone wirken auf den Lufterzeuger nicht, er nimmt keine Items an.
- **Stationen:** Gerät und Leitungen kommen einmal in jede fertige Station, auch in vorhandene: auf dem Mond vom Zentrum in Gewächshaus, Labor,
  Quartier, alle Flure und den Gang zur Landebahn, auf dem Mars nur das Gerät, dort gibt es einen Raum. Die Flügel und Nebenbasen (Schalter `bases`) haben ihre Leitungen von Anfang an. Sie liegen im Boden und ersetzen
  nur, was noch wie gebaut ist. Für das Gerät gibt es mehrere Plätze; sind alle verändert, steht es im Log.

**Grenzen einer Suche:** 512 Leitungen (`AirSupply.MAX_DUCTS`) und 30.000 Blöcke Luft in anderen Räumen (`MAX_BLOCKS`), ein Raum wie bisher
höchstens 20.000. Gesucht wird nur für Räume, in denen jemand ist, höchstens alle 2 Sekunden, nach mehr als 5.000 Blöcken alle 8, und
sofort nach jeder Änderung an Gerät oder Leitung. Teile in nicht geladenen Chunks sind unbekannt, dann gilt das letzte Ergebnis.

## Basen

Mit dem Schalter `bases`, für Mond und Mars. Gebaut wird nur auf natürlichem Boden: Blöcke von Spielern ersetzt nichts davon.

### Hauptstation

Eine fertige Station mit Landeplatz bekommt einmal zwei **Flügel**, auch in vorhandenen Welten. Jeder hat hinter einer Eisentür eine
Kuppel (Radius 10) mit Garten und drei Räume (innen 13×13), ist dicht und hängt mit Leitungen im Boden am Lufterzeuger der Station.

| Welt | Flügel | Räume | Wo |
|---|---|---|---|
| Mond | Versorgung | Küche, Werkstatt, Lager | Westen, sonst Osten oder Norden |
| Mond | Wissenschaft | Krankenzimmer, Kontrollraum, Schlafraum | Norden, sonst Osten oder Westen |
| Mars | Wohnen | Gewächshaus, Schlafraum, Küche | südlich der Kuppel |
| Mars | Betrieb | Werkstatt, Kontrollraum, Lager | vom Wohnflügel nach Westen, sonst Osten |

Auf dem Mond liegt nie ein Flügel auf der Seite des Landeplatzes oder vor der Garage im Süden. Hat jemand auf allen Plätzen eines
Flügels gebaut oder dort die Station verändert, bleibt sie ohne ihn (das Log nennt den Block, der im Weg ist); beim nächsten Start wird wieder nachgesehen.
Auf dem Mars stehen die Bücherregale an der Südwand der Kuppel im Weg der Tür und kommen weg.

Danach kommt neben den Landeplatz eine **Start- und Landebahn** (61×9, schwarz mit weißen Streifen, Lampen am Rand und orangem Licht an den Enden) mit
einem kurzen Weg dorthin, auf der Höhe des Landeplatzes. Auf dem Mond liegt sie südlich davon, auf dem Mars nördlich; ist dort gebaut, kommen
die anderen Seiten dran, sonst keine (steht im Log, nächster Versuch beim nächsten Start). Geschützt ist sie wie die Station. Abstellen
darf man Fahrzeuge weiterhin überall. Andere Teile fragen Landeplätze und Bahn einer Basis mit `BaseDirectory.airfield` ab.

### Nebenbasen und kaputte Basen

Sie entstehen in neuen Chunks; erkundetes Land bleibt, wie es ist. Die ersten drei Nebenbasen einer Welt sucht das Plugin selbst (höchstens
zwölf Plätze je Start), damit es ein Ziel für Missionen gibt.

- **Abstand:** mindestens 512 Blöcke zum Welt-Spawn und 300 zur Hauptstation. Je Feld von 384×384 Blöcken gibt es höchstens eine Basis, in einem
  von vier Feldern eine Nebenbasis, in drei Vierteln der anderen eine kaputte. Zwei Basen sind mindestens 80 Blöcke auseinander.
- **Boden:** höchstens 10 Blöcke Höhenunterschied, sonst bis zu 24 Blöcke daneben oder gar nicht (auf dem Mond stand an 13 von 16 geprüften Plätzen eine). Eine nach der
  anderen wird gebaut, jede dauert etwa 3 Sekunden.
- **Vier Grundrisse** (`BaseLayout`), jeder gedreht und gespiegelt: ein Raum, Kuppel, Kuppel mit Arbeitsraum, Raum mit Gewächshaus. Alles
  liegt im Umkreis von 16 Blöcken, nur der kleine Landeplatz der Nebenbasen (Radius 6) vor der Tür nicht.

**Ein Ziel für alles** (`compass/WayCompass`): Es gilt immer das zuletzt gewählte. Wer fährt, sieht es an der Nadel in Leiste und Menü, zu Fuß am Kompass im
Inventar; beim Ein- und Aussteigen wechselt das von selbst. In einer anderen Welt ruht das Ziel, bis man dort ist: Wer ein Raumschiff fliegt, wird gefragt, ob er
hinfliegen will, alle anderen lesen, wie sie hinkommen. Das gilt für Basen und Missionen.

**Kompass:** `/bases <base>` gibt einen Kompass zur Basis, `/mission` einen zum Ziel oder zur Abgabe der verfolgten Mission (auch zum Missionsleiter,
am liebsten in derselben Welt). Die Meter stehen in der Actionbar, solange man ihn hält und nicht in einem Fahrzeug sitzt. Er bleibt im eigenen
Inventar und lässt sich nirgends ablegen. Weg ist er 30 Blöcke vor der Mitte der Basis, 10 Blöcke vor dem Ort der
Mission, sobald die Mission dort nichts mehr will, beim Wegwerfen, beim Tod, beim Verlassen
und mit einem neuen Kompass. Bedrock-Spieler sehen einen Leitstein-Kompass, den Geyser übersetzt.

**Nebenbasis:** geschützt wie die Hauptstation (auch 30 Blöcke darum), sobald der erste Block steht. Mit Betten, Werkbank, Ofen, Lufterzeuger, zwei
Lagerkisten, einer [Stationskiste](#stationskiste), Endertruhe und einem Fass mit einmaliger Beute. Jede hat einen Namen (z. B. Aurora auf dem Mond, Olympus auf dem Mars). Wer als
Erster hinkommt, entdeckt sie: Ab dann führt `/warp base_<name>` alle hin (mit `warps` in CyberEnte), und ihr Lager steht an jeder Endertruhe. Das
[Lager](#funktionen) gehört zu Welt und Name; in einer neu erzeugten Welt mit demselben Namen ist es wieder da.

**Kaputte Basis:** derselbe Bau mit Löchern, dunklen Lampen und Spinnweben, nicht geschützt, jeder darf sie abbauen. Ein oder zwei Kisten mit
Beute, manchmal steht noch der Lufterzeuger (nur mit dem Schalter `air_generator`). In einer Kiste liegt dazu ein **Space Coin** als Item über 30 bis
120, wenn Items für Geld in Core eingeschaltet sind. Er entsteht erst, wenn jemand die Kiste zum ersten Mal öffnet oder abbaut, und
für jede Kiste nur einmal.

## Erde, Nether und End

Mit den Schaltern `earth`, `nether` (braucht `earth`) und `end`. Das Plugin legt die Welten einmal an und baut danach nebenbei die Station. Die alte Hauptwelt
mit ihrem Nether und End fasst es nie an.

| Welt | Station | Darin | Ankunft |
|---|---|---|---|
| `earth` | offener Platz in der nächsten flachen Gegend | Gaia, Nova, Vega, sechs Betten, Lager, Portal, drei Landeplätze | Raumschiff, `/warp` |
| `nether` | Schloss ohne Ausgang, auf Pfeilern | Nova, Vega, Lager, Portal | Portal auf der Erde, `/warp` |
| `end` | Glaskuppel auf der Dracheninsel bei 0/68 | Nova, Vega, Lager, zwei Landeplätze | Raumschiff, `/warp` |

- **Schutz:** In der ganzen Welt kann niemand bauen, abbauen, sprengen oder zünden, auch der Drache nicht. Was die Natur tut (Wachsen, Fließen), geht weiter. Nahe
  den Stationen (30 Blöcke) gelten dazu `safe_zones` und `guards`; weiter draußen gibt es Schaden und Monster wie überall. Den Drachen lassen die Wachen in Ruhe.
- **Portale:** Erde und Nether führen zueinander, Endportale auf der Erde ins neue End, das Portal der Dracheninsel zur Erde. Tiere und Items gehen nicht hindurch. Die alten Welten bleiben unter sich.
- **Tod:** Zurück geht es ins Bett, wenn es nicht in einer alten Welt steht, sonst zur Erdstation. Ist die Lobby die Heimat, wie bisher dorthin.
- **Reiseziel „Erde“:** Bis die neue Erde fertig ist, ist es die alte Hauptwelt, danach nur noch die neue.
- **Ladezeit:** Beim Anlegen steht der Server still wie bei `/worlds generate`; wie lange, steht im Log. Zwischen zwei Welten liegen 5 Sekunden.
- **Weiterer Planet:** `Planet`, ein Bauplan und ein Eintrag in `PlanetPlan.all`, der Rest folgt daraus.

## Verdania

Mit dem Schalter `verdania`. Das Plugin legt die Welt `verdania` einmal an und baut ihre Station, wie bei Erde, Nether und End.

- **Landschaft:** Hügel, Seen und zwei Biome: Dschungel mit leuchtenden Bäumen, Hain aus Moos mit riesigen leuchtenden Pilzen. Normale Schwerkraft,
  überall Luft. Von selbst erscheinen hier keine Monster.
- **Station:** Kuppel mit Silva, Nova und Vega, Schlafraum, Lager mit Stationskiste, drei Landeplätze und ein Gehege für gerettete Tiere. Nur sie ist geschützt, draußen kann jeder
  bauen. Die Schalter `safe_zones`, `guards`, `station_shops` und `station_chest` gelten auch hier.
- **Portale** auf Verdania führen nirgendwohin. Nach dem Tod geht es ohne Bett zur Station von Verdania; ist die Lobby die Heimat, dorthin.
- **Leuchtharz** (`glow_resin`): in Klumpen im Boden, selten schaut einer heraus. Ab der Steinspitzhacke ein Stück. Vega kauft es, die Anzugbank
  braucht es für die dritte Stufe von Nachtsicht, Scanner, Luft, Rucksack, sanfter Landung, Standfestigkeit und Sprung, solange `verdania` an ist.
- **Tiere** (`verdania_animals`): friedlich, wenige, mit eigenen Rufen. Körper und Zucht sind die der Verwandten.

  | Tier | Verwandt mit | Zähmen |
  |---|---|---|
  | Leuchtpanda | Panda | – |
  | Kristallhirsch | Lama | nein, auch nicht reiten |
  | Glühpapagei | Papagei | Samen |
  | Nebelkatze | Katze | roher Fisch |

  Ohne Resource-Pack leuchten Blöcke und Pflanzen des Spiels auf ihnen. Junge leuchten erst, wenn sie groß sind, ein Papagei auf der Schulter nicht.
- **Wilderer:** nur in Missionen. Sie schießen mit Lasern wie die Plünderer auf dem Mars.

## Stationskiste

Mit `station_chest`: Die Redstone-Truhe im Lagerraum neuer Stationen und Nebenbasen gehört allen Spielern der Station.

- **Benutzen:** Ein Klick auf ein Item legt den Stapel hinein oder nimmt ihn heraus, Rechtsklick nimmt die Hälfte oder legt eines hinein.
  Mehrere sehen gleichzeitig hinein, auch von zwei Servern: Änderungen erscheinen sofort, von anderen Servern nach etwa einer Sekunde.
  Geliehenes für Missionen und sehr große Items kommen nicht hinein.
- **Erkennen:** Über der Truhe steht „Stationskiste – Gehört allen“. Der erste Klick öffnet ein Menü mit Erklärung, den Seiten (wie voll sie sind) und dem
  Verlauf, der nächste eine Seite.
- **Platz:** 324 Plätze (6 Seiten zu 54), kostenlos und fest. Dazukaufen kann man nichts (User, 2026-12-29). Kisten von früher haben den Platz auch, ihr Inhalt bleibt, wo er
  liegt; wer mehr Seiten hat, behält sie. Früher Eingezahltes bleibt nur vermerkt. Eine Einzahlung, die beim Update noch offen war, kommt zurück.
- **Verlauf:** Wer hat wann was hineingelegt oder genommen, mit Suche.
- **Sicherheit:** Jeder Klick ist ein Auftrag mit eigener Nummer. Er steht mit dem Inventar in der Spielerdatei, bevor die Datenbank
  ihn ausführt, und die führt jede Nummer nur einmal aus. Nach Absturz oder Ausfall fragt der Server mit derselben Nummer noch einmal.
- **Alte Stationen** haben keine. Liegt in der Truhe etwas von früher, bleibt sie eine normale Kiste, bis sie leer ist.

## Bedienung der Fahrzeuge

Für Autos, Boote, UFO, Raumschiffe und Flugzeuge gleich. Wer fährt, sieht in der Leiste Bilder von dem, was das Fahrzeug kann:

| | Java | Bedrock |
|---|---|---|
| Wählen | Mausrad, Zahlentaste | – |
| Benutzen | Rechtsklick | Bild antippen, wirkt sofort |
| Bordmenü | F oder Bild | Bild |
| Eigenes Item, zum Beispiel Essen | Platz 9 | Platz 9 |

Die Bilder sind nur Anzeige: Das Inventar ändert sich nie und ist nach dem Aussteigen oder einem Absturz wie vorher. Solange ein anderes Fenster offen ist,
etwa der Laderaum, sieht man seine echten Items. In der Actionbar steht nur das Tempo, beim Fliegen auch die Höhe.

**Anzeige:** In `/settings` unter Fahrzeug-Steuerung wählt jeder die Leiste (Standard) oder ein einziges Bild, das das Bordmenü als Inventar, Formular oder im
Chat öffnet, dazu die Belegung je Fahrzeugart. Dasselbe steht im Bordmenü unter „Einstellen“.

**Bordmenü:** nur, was das Fahrzeug kann und was auf keiner Taste liegt: Reiseziel, Laderaum, Tiere, Mitfahrer (ein Klick lässt sie aussteigen), Einpacken. Von
außen mit Schleichen und Rechtsklick: Laderaum und Einpacken. Zweimal schlagen packt weiter ein.

**Reiseziel:** Die Nadel zeigt zum Ziel, wenn es in dieser Welt liegt, sonst in Fahrtrichtung. Autos, Boote und Flugzeuge haben sie nur mit einem Ziel. Darunter stehen die Welten
(nur Raumschiffe), die Basen und das Ziel in Worten, etwa „230 m nach Nordosten“.

**Kurz blind beim Reisen:** Über dem Himmel wird es erst eine halbe Sekunde dunkel, für alle an Bord, die das in `/settings` nicht ausgeschaltet haben. Solange fliegt das
Schiff weiter und wechselt dann mit allen zusammen die Welt. Bricht der Pilot vorher ab oder steigt aus, bleibt es mit den anderen hier. Dasselbe Dunkel kommt vor der Ankunft
in der Hauptstation, bei `/return` und `/worlds tp`; es gehört zu CyberEnte.

**Färben:** Rechtsklick mit Farbstoff, für alle, die es fahren dürfen. Verbraucht einen Farbstoff, nicht im Kreativmodus. Alle 16 Farben gehen.

**Hupen:** je Fahrzeugart eigene ([Befehle](commands.md)). Sie bewegen sich mit dem Fahrzeug mit. Wer schon eine gewählt hatte, behält sie überall, bis er eine andere nimmt.

**Motoren:** Autos, Boote, Flugzeuge und Raumschiffe brummen leise, solange jemand fährt, mit der Geschwindigkeit etwas lauter und höher. Nach
fünf Sekunden im Stand ist Ruhe. Zu hören bis 16 Blöcke, immer nur die drei nächsten, viel leiser als jede Hupe. Jeder schaltet sie für sich ab:
`/settings`, Fahrzeug-Steuerung, „Motorgeräusche“. Ohne Resource-Pack haben Raumschiffe und Flugzeuge leise Minecraft-Geräusche, Autos und
Boote bleiben still. Mit einem Pack ohne diese Sounds bleibt es still; der Client schreibt je Sound einmal eine Warnung in sein Log.

## Besitzer der Fahrzeuge

Gilt für Autos, Boote, UFO, Raumschiffe und Flugzeuge. Ein Fahrzeug gehört dem, der es hinstellt. Nur er und seine Party fahren und färben es, packen es ein und öffnen den Laderaum. Übergeben heißt
einpacken und das Item weitergeben.

- **Frei für alle** ist es, wenn der Besitzer 30 Minuten nicht darin saß (egal auf welchem Platz) oder seit 30 Minuten nicht mehr auf dem Server ist, einstellbar in der
  [`config.json`](configuration.md#besitzer-der-fahrzeuge). Es gehört dann dem Nächsten, der es fährt. Bis dahin bleibt es das des alten Besitzers, sobald er wieder da ist und die
  30 Minuten noch nicht um sind.
- Die Zeit läuft nach der Uhr weiter, auch in nicht geladenen Chunks und bei gestopptem Server.
- **Mitfahren** darf jeder, wenn jemand fährt oder der Besitzer drin sitzt. Fährt jemand aus der Party, bleibt es das Fahrzeug des Besitzers.
- **Fremde** lesen beim Klick, wem es gehört und wann es frei wird.
- **Missionen:** Schwere Fracht nimmt der Frachter des Besitzers für ihn und seine Party mit.
- Mit `cyberente.vehicle.admin` darf man immer alles, das Fahrzeug behält dabei seinen Besitzer.
- Fahrzeuge aus der Zeit davor haben keinen Besitzer und sind frei. Hatte eins schon einen, beginnen seine 30 Minuten, wenn es das erste Mal wieder geladen wird.

## Autorennen

Schalter `races` (gehört zu `cars`), aus bis ein Admin ihn einschaltet. Paket `race/`:

- **Strecken** (`race/track`): Baupläne ohne Welt, vier fertige Kurse und eigene aus einer Zufallszahl. Jede Kurve hat mindestens 16 Blöcke Radius, damit auch 100 km/h passen.
  Fertige Kurse ändern sich nie. Wer einen ändert, gibt ihm in `Course` eine neue Kennung, dann beginnen seine Bestzeiten von vorn.
- **Rennwelt** (`space_races`): legt das Plugin selbst an, sie steht nicht in `worlds.json` und ist nach jedem Start neu. So bleibt auch nach einem Absturz keine Strecke stehen. Gelöscht
  wird nur ein Ordner mit der Datei `cyberente-races`. Hat der Mond eine Inventar-Gruppe, gehört sie dazu. Bis zu 8 Strecken stehen gleichzeitig.
- **Autos:** geliehene Sportwagen mit festen 80 km/h, damit Zeiten vergleichbar sind. Niemand kann sie färben, einpacken oder mitnehmen, auch kein Admin.
- **Rennen:** Nur das nächste Tor zählt, und nur vorwärts. Zeiten zählen in Ticks, ein langsamer Server ändert sie nicht. 60 Sekunden ohne Tor heißt raus, nach dem ersten im Ziel
  bleiben 60 Sekunden.
- **Rückweg:** Der alte Platz steht am Spieler, bevor er zur Strecke kommt. Nach Absturz, Abbruch oder Tod geht es dorthin zurück.
- **Geld:** Tabelle `space_race_stakes` in der Datenbank des Lagers. Jeder Einsatz landet genau einmal im Topf oder beim Spieler, offene Einsätze eines Absturzes gehen beim nächsten Start zurück.
- **Bestzeiten:** beste Runde je Spieler und fertigem Kurs, Tabelle `space_race_times` in der gemeinsamen Datenbank, also für alle Server gleich. In der Lobby hängen sie in der Rennecke im
  Südosten, die nur entsteht, wo niemand etwas gebaut hat.

## Raketen und Laser des Jägers

Raketen gibt es mit eingeschaltetem `rockets`. Der Pilot wählt sie in der Leiste (überall auch `/vehicle rocket`) schießt eine dorthin,
wohin er schaut, höchstens 60 Grad zur Seite, alle zwei Sekunden. Jede kostet eine Rakete aus seinem Inventar ([Rezept](recipes.md), Shop
oder `/give <spieler> cyberente:ship_rocket`), im Kreativmodus keine. Startet keine, bleibt sie im Inventar: Es klickt, vor dem Piloten
steht kurz ein rotes X, und nach einer halben Sekunde geht der nächste Versuch. Den Grund liest er höchstens alle 5 Sekunden.

- **Flug:** 50 Blöcke pro Sekunde, 120 Blöcke weit, nicht durch Wände und nicht in ungeladene Chunks. Sie platzt am ersten Block oder Ziel;
  trifft sie nichts, ist sie am Ende weg. Gespeichert wird sie nie. Geht der Pilot offline, stirbt er oder wechselt er die Welt, verschwindet sie.
- **Schaden:** acht Herzen für den Getroffenen, im Umkreis von 3,5 Blöcken nach außen weniger, bis zwei. Wer hinter einem Block steht,
  bekommt nichts. Blöcke und Fahrzeuge bleiben heil.
- **Wer getroffen wird**, gilt genauso für den Laser (`combat/HitRules`): alle, auch Spieler, Tiere und Dorfbewohner. Sicher sind der Pilot und
  seine Mitflieger, seine eigenen Tiere, die Party und ihre Tiere, solange die Party Schaden nicht erlaubt, Spieler im Kreativ- und
  Zuschauermodus, Unsichtbare (`/vanish`) und Unverwundbare wie Missionsleiter.
- **Wo niemand getroffen wird:** in der Lobby, in den geschützten Gebieten der Stationen und Landeplätze und im Umkreis `spawn-protection`
  (`server.properties`) um den Spawn der Hauptwelt. Von dort aus sind Raketen und Laser aller Fahrzeuge aus: ein rotes X vor dem Piloten, es klickt, und er liest ab und zu warum.
- **PvP und Plugins:** Der Treffer zählt als Angriff des Piloten. Ist PvP in der Welt aus oder bricht ein Plugin den Schaden ab, passiert nichts.

- **Rettungsschiff und Frachter** haben einen schwachen Laser zur Verteidigung, auch mit Linksklick und nach denselben Regeln:

| | Schaden | Pause | Reichweite |
|---|---|---|---|
| Jäger, Kampfflugzeug | 4 Herzen | 0,4 s | 80 Blöcke |
| Rettungsschiff, Frachter | 1,5 Herzen | 0,6 s | 50 Blöcke |

## Flugzeuge

Mit dem Schalter `planes`. Vier Modelle in 16 Farben, vom Shop auf dem Mond oder der [Werkbank](recipes.md). Alles, was hier nicht steht, ist wie bei den Raumschiffen:
Hinstellen, Einpacken, Besitzer, Färben, Bordmenü.

| | Plätze | Tempo | Dazu |
|---|---|---|---|
| Sportflugzeug | 1 | 130 km/h | – |
| Reiseflugzeug | 7 | 84 km/h | – |
| Frachtflugzeug | 3 | 65 km/h | Laderaum, Boxen, schwere Fracht und Traktorstrahl wie der Frachter, mit 8 statt 12 Plätzen für Tiere und Spieler, ohne Laser |
| Kampfflugzeug | 2 | 104 km/h | Laser und Raketen wie der [Jäger](#raketen-und-laser-des-jägers) |

- **Wo:** in jeder Welt, auch auf Mond und Mars, nie von einer Welt in die andere. Ganz oben steigen sie nicht weiter.
- **Einfach wie das UFO** (Standard): senkrecht hoch und runter, ohne Taste schweben.
- **Mit Anlauf** (`/settings`, Fahrzeug-Steuerung, „Flugzeug starten“, gilt auf allen Servern): Vorwärts beschleunigt, ab 43 km/h hebt Springen ab; dafür reichen 9 bis 18 Blöcke.
  Ohne Gas gleitet es, unter 43 km/h sinkt es, höchstens 7 Blöcke je Sekunde. Sprinten sinkt, Rückwärts bremst, am Boden rollt es damit zurück. Die Actionbar sagt, was gerade geht.
- **Startbahn:** Mit Anlauf zeigt die Actionbar ab 300 Blöcken Pfeil und Entfernung zum nächsten Ende der Startbahn der Hauptstation. Zu allen Basen führt `/bases`.
- **Sicher:** An einer Wand bleibt es stehen und sinkt. Vor der Weltgrenze hält es an, vor ungeladenen Chunks wartet es und fliegt dann weiter. Es geht nie kaputt, und niemand
  wird verletzt. Steigt der Pilot aus oder verlässt er den Server, landet es von selbst, über dem Leeren kommt es an den Spawn.

## Panzerwagen

Mit eingeschaltetem `armored_car`: ein Auto mit zwei Plätzen, langsamer als alle anderen (29 km/h), aus dem Shop auf dem Mars oder von der [Werkbank](recipes.md). Farben, Hupe, Bordmenü und Besitzer wie
bei jedem Auto.

- **Linksklick** schießt einen Laser aus dem Turm: 60 Blöcke weit, zweieinhalb Herzen, alle 0,7 Sekunden, also schwächer als beim Jäger. **Rechtsklick** schießt eine Rakete aus dem
  Inventar, nur mit `rockets`. Gehupt wird mit der Leertaste. Auf Bedrock tippt man in der Leiste.
- **Turm:** Er folgt dem Blick des Fahrers rundum, höchstens 180 Grad pro Sekunde, die Kanone dazu je 45 Grad hoch und runter. Laser und Raketen gehen dorthin, wohin der Turm
  gerade zeigt, auch wenn er sich noch dreht. Ohne Fahrer bleibt er stehen. Alle auf Java sehen ihn sich drehen, auch ohne Resource Pack; auf Bedrock zeigt das Modell immer nach
  vorne, nur der Schuss folgt.
- Getroffen wird nach denselben Regeln wie beim [Jäger](#raketen-und-laser-des-jägers), nie in geschützten Gebieten.
- **Schutz:** Bei allen, die drin sitzen, kommt nur die Hälfte des Schadens an. Hunger, Ertrinken, Gift und der Sturz ins Leere wirken ganz.
- **Abbauen** braucht fünf Schläge hintereinander statt zwei.

Werte in der [`combat.json`](configuration.md#kampf-sachen), das Tempo in der [`vehicle.json`](configuration.md#vehiclejson).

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
| Nebenbasis versorgen | Luna | Transport | 1, 2, 3 | 35, 70, 110 | Transport Level 2, Schalter `bases` |
| Außenposten versorgen | Ares | Transport | 1, 2, 3 | 35, 70, 110 | Transport Level 2, Schalter `bases` |
| Container bergen | Luna | Transport | 1, 2, 3 | 25, 50, 85 | sofort, mit [`gravity_laser`](#schwere-fracht) |
| Triebwerk holen | Ares | Transport | 1, 2, 3 | 35, 70, 115 | Transport Level 2, mit `gravity_laser` |
| Satellit zum Mars | Orion | Transport | 1, 2, 3 | 50, 100, 160 | Transport Level 3, mit `gravity_laser` |
| Wettersonde suchen | Gaia | Bergung | 1, 2, 3 | 15, 30, 55 | sofort |
| Wettermasten reparieren | Gaia | Bergung | 1, 2, 3 | 25, 50, 85 | Bergung Level 2 |
| Banditen vertreiben | Gaia | Kampf | 3, 5, 7 | 30, 55, 90 | Kampf Level 2 |
| Hilfsgüter holen | Gaia | Transport | 1, 2, 3 | 30, 55, 95 | Transport Level 2, mit `gravity_laser` |
| Leuchtharz sammeln | Silva | Abbau | 6, 10, 16 | 45, 80, 130 | sofort |
| Wilderer vertreiben | Silva | Kampf | 3, 5, 7 | 40, 75, 120 | Kampf Level 2 |
| Seltene Tiere retten | Silva | Rettung | 1, 2, 3 | 40, 70, 110 | Rettung Level 2 |
| Die letzten ihrer Art | Silva | Rettung | 3, 3, 4 | 80, 130, 180 | Rettung Level 3 |

- **Level:** Jede geschaffte Stufe zählt für ihren Typ, auch alle von früher. Level 2 bis 10 kommen mit 3, 7, 12, 18, 25, 33,
  42, 52 und 63 Stufen. Gesperrte Missionen stehen grau im Menü, mit dem, was fehlt.
- **Mehrere annehmen:** Bis zu 5 Missionen gleichzeitig, aber nur bei der aktiven geht es voran, und nur sie steht in der
  Seitenleiste. Beim Annehmen wählt man „Jetzt verfolgen“ oder „Für später merken“, wechseln geht jederzeit kostenlos mit
  `/mission` oder bei jedem Missionsleiter. Die anderen ruhen: Sie behalten Stand und ausgegebene Items, aber Bauten, Kühe,
  Gefangene und Gegner verschwinden und kommen beim Verfolgen wieder (Gefangene muss man dann neu befreien). Abgeben kann man
  nur für die aktive. Ist sie geschafft oder abgebrochen, geht es mit der nächsten weiter.
- **Abbrechen** kostet nichts: keine Coins, keine Pause, kein Level. Weg sind nur der Stand in dieser Stufe und die Items, die
  diese Mission ausgegeben hat; Abgegebenes gibt es nicht zurück. Eine abgebrochene Tagesmission bleibt für heute offen.
- **Scheitern:** Manche Missionen können scheitern; was bei welcher zählt, steht im Menü und ist [einstellbar](configuration.md#missionen).
  Dann ist sie vorbei: keine Belohnung, die ausgegebenen Items sind weg, 5 Minuten Pause, danach geht sie von vorn. Level bleiben. Eine
  gescheiterte Tagesmission ist für heute vorbei. Mitgeliefert:

  | Mission | Scheitert |
  |---|---|
  | Mondkühe retten | nach 20 Minuten |
  | Gefangene befreien | nach 30 Minuten, oder wenn ein befreiter Gefangener stirbt |
  | Piraten vertreiben, Wächter ausschalten | wenn der Spieler im Umkreis von 64 Blöcken um das Ziel stirbt |
  | Container, Triebwerk, Satellit | wenn der Frachter mit dem Objekt zerstört oder eingepackt wird |

  Die Restzeit steht in der Seitenleiste und läuft nur, solange jemand die Mission verfolgt; einen Neustart übersteht sie.
- **Pause:** Nach einer Stufe macht nur diese Mission 5 Minuten Pause. Das Menü zeigt die Restzeit.
- **Tagesmission:** Jeder Missionsleiter hat für jeden Spieler eine am Tag, ausgewählt beim ersten Besuch aus dem, was
  freigeschaltet ist. Eine Stufe davon bringt doppelte Coins und braucht keine Pause. Um Mitternacht (Zeit des Servers) kommt
  die nächste.
- **Weiter weg:** Die erste Stufe liegt immer nah an der Station, spätere bei vielen Missionen 300 bis 1000 Blöcke weit draußen. Das
  steht im Menü, ein Raumschiff lohnt sich dann. Ein Zeitlimit wächst mit: 2 Minuten je 100 Blöcke über 150. Abgegeben wird weiter an der Station.
- **Freier Platz:** Ein Ziel liegt nie in einer geschützten Zone oder hinter der Weltgrenze. Hat dort jemand gebaut, merkt das Plugin es erst,
  wenn der Spieler näher kommt: Dann zieht das Ziel etwa 50 bis 100 Blöcke weiter, der Spieler liest es und sein Kompass zeigt dorthin.
- **Item mit Space Coins:** Die letzte Stufe gibt zusätzlich ein Coin-Item, im Menü steht wie viel. Jedes gibt es genau einmal, auch nach
  einem Absturz; geht es gerade nicht, kommt es beim nächsten Betreten. Sind die Coin-Items in Core aus, geht das Geld aufs Konto.
- **Ziele:** Sie hängen an Spieler und Stufe, jeder hat also ein eigenes. Ziel und Abgabe stehen im Menü, bei `/mission` und in
  der Seitenleiste. Bauten am Ziel ersetzen nur Luft, lassen sich nicht abbauen und verschwinden wieder. Das funktioniert auch
  in längst erkundeten Welten.
- **Mondkühe retten:** Etwa 100 Blöcke vor der Station (Stufe 3: 300 bis 450) steht eine Herde, sobald der Spieler näher als 40 Blöcke ist. Sie folgt
  Weizen (einen gibt Luna mit) oder einer eigenen Leine, unterwegs fallen alle 10 s Meteoroiden ohne Krater und Erz. Jede Kuh,
  die in der Station ankommt, wird gezählt und abgeholt; für tote kommen neue nach. Spieler können sie nicht schlagen, und sie
  hinterlassen nichts. Nur wer die Mission verfolgt, sieht die Kühe leuchten, in der Party alle; auf Bedrock sind es Funken über der Kuh.
- **Sonde bergen:** In Stufe 1 180 bis 320 Blöcke vor der Station steht eine Sonde mit Lichtstrahl. Ein Klick gibt den Datenspeicher, dann
  verschwindet sie. Er gilt nur für den Spieler und diese Sonde; geht er verloren, steht sie wieder da.
- **Reparieren:** Am Ziel (ebenso weit weg) steht ein Funkmast oder Rover mit dunkler Lampe. Ein Klick mit dem Material im
  Inventar repariert ihn: für einen Mast 6 Eisenbarren, 8 Redstone und 4 Kupferbarren, für einen Rover 6 Eisenbarren, 4 Redstone
  und 8 Kohle.
- **Kampf:** In Stufe 1 100 bis 150 Blöcke vor der Station steht ein Lager. Ab 40 Blöcken erscheinen die Gegner, höchstens 4
  gleichzeitig. Sie greifen nur Spieler an, verändern keine Blöcke, brennen nicht und hinterlassen nur Erfahrung. Geht der
  Spieler weg, verschwinden sie. In einer friedlichen Welt gibt es diese Missionen nicht.
- **Gefangene befreien:** Drei Wächter bewachen das Lager. Sind sie besiegt, macht ein Rechtsklick auf einen Gefangenen alle
  frei. Sie folgen dem Spieler und zählen, sobald sie auf dem Gelände der Marsstation sind. Spieler können sie nicht verletzen, alles andere schon, solange die Mission
  daran scheitern kann. Befreite nimmt auch das Rettungsschiff mit.
- **Seltene Tiere retten:** genauso mit drei Wilderern und der Station auf Verdania. Alle Tiere einer Stufe sind von einer Art und nur für die Mission da:
  Man kann sie nicht füttern, zähmen oder behalten, und Tiere von Spielern haben damit nichts zu tun. Bei „Die letzten ihrer Art“ sind es bis zu 1000 Blöcke.
- **Fracht liefern:** abwechselnd von Luna zu Ares und zurück. Das Paket gilt nur für den Spieler und diese Lieferung; geht es
  verloren, gibt der Absender ein neues.
- **Signalkette:** Leuchtfeuer anklicken, abwechselnd auf Mond und Mars.
- **Ausgegebene Items:** Den Weizen für die Kühe, den Datenspeicher, die Fracht, die Laser Gun und den geliehenen Gravitationslaser gibt die Mission selbst aus. Sie sind
  markiert und verschwinden, sobald ihre Stufe oder Lieferung vorbei oder abgebrochen ist: aus Inventar, Händen, Cursor, Werkbank, Endertruhe
  und aus Bündeln und Shulker-Kisten darin; aus einer Kiste, wenn der Spieler sie öffnet; war er offline, beim nächsten
  Betreten. Wegwerfen geht nicht, beim Tod und bei anderen Spielern verschwinden sie. Man kann sie weder verarbeiten noch
  verfüttern oder aufhängen. Wer sie verliert oder keinen Platz im Inventar hatte, bekommt sie dort neu, wo es sie gab. Eigene
  Items bleiben immer, auch gleiche.
- **Sternpunkte** von früher werden beim nächsten Betreten 1:1 zu Space Coins; ist das Geld in Core aus, folgt die Auszahlung
  später.
- **Erze der Planeten:** Mondkristall-Erz in neuen Mond-Chunks zwischen Höhe -40 und 80, Marserz in neuen Mars-Chunks zwischen
  -50 und 40, [Leuchtharz](#verdania) auf Verdania; alle werden so schnell abgebaut wie Eisenerz und geben ab der Steinspitzhacke ein Stück (Glück und Behutsamkeit
  ändern nichts). Aussehen der Kristalle ab Pack 3.0.11, Marserz und Datenspeicher ab Pack 3.0.15, ohne Pack ein Pilzblock.

### Schwere Fracht

Mit eingeschaltetem `gravity_laser`. Container, Triebwerk und Satellit bewegt nur der Gravitationslaser. Der Missionsleiter leiht ihn für
die Mission (nicht mit `own_gear`), einen eigenen gibt es im Shop (150 Coins); er geht genauso, aber auch nur für Objekte der eigenen Mission oder der Party.

| | Java | Bedrock |
|---|---|---|
| Anheben, loslassen | Rechtsklick, bis 12 Blöcke weit | Tippen oder Linksklick |
| Näher, weiter weg (bis 8 Blöcke) | Schleichen und Mausrad | Schleichen und tippen: 2 Blöcke weiter, am Ende wieder nah; oder schleichen und den Platz wechseln |

- **Bewegen:** Das Objekt folgt dem Blick, ein Strahl zeigt, wer es hält. Es geht nicht durch Wände, aber in geschützte Zonen, und ändert
  keine Blöcke, schwebt über Hindernisse, die nicht zu hoch sind, und lässt sich weder einstecken noch schieben. Ohne Laser sinkt es zu
  Boden.
- **Gewicht:** Ein Laser reicht immer, mehrere sind schneller. Volles Tempo (10 Blöcke pro Sekunde) hat der Container mit einem, das
  Triebwerk mit zwei und der Satellit mit drei Lasern.
- **Start und Ziel:** Das Objekt erscheint, sobald jemand mit der Mission näher als 64 Blöcke am Start ist. Es zählt, wenn es losgelassen in
  der Markierung (3 Blöcke um die Mitte) auf dem Boden liegt.
- **Frachter und Frachtflugzeug:** Wer das Objekt eine Sekunde ruhig hinten an einen Frachter hält, lädt es ein; in jeden passt eins. Ein Klick auf den Frachter mit dem Laser in
  der Hand holt es heraus, auch auf Landeplätzen. Nach 30 Minuten an Bord liegt es wieder am Start. Wird der Frachter eingepackt oder
  zerstört, scheitert die Mission; ohne `fail` in der `missions.json` liegt es dann auch wieder am Start.
- **Nichts geht verloren, nichts verdoppelt sich:** Wer den Laser weglegt, stirbt, den Server verlässt, einsteigt oder die Welt wechselt,
  lässt das Objekt los. Sind alle weg, der Chunk entladen, die Mission nicht mehr aktiv oder der Server neu gestartet, liegt es beim
  nächsten Mal wieder am Start. Mit der Mission verschwindet es.

### Waffen

Mit eingeschaltetem `guns`; ein Item im Shop kostet 200 (Laser Gun), 1200 (Lasergewehr, dazu ein [Rezept](recipes.md)) und 150 Coins (Gravitationslaser).

| | Java | Bedrock |
|---|---|---|
| Laser Gun, Lasergewehr: schießen | Rechtsklick, halten schießt weiter | Tippen oder Linksklick |
| Gravitationslaser: Monster packen | Rechtsklick, bis 12 Blöcke weit | Tippen oder Linksklick |
| Monster wegschleudern | Linksklick | Tippen oder Linksklick |
| Monster loslassen | Rechtsklick | Schleichen und tippen |
| Abstand (bis 8 Blöcke) | Schleichen und Mausrad | Schleichen und den Platz wechseln |

- **Laser Gun:** 6 Schaden (3 Herzen), 32 Blöcke weit, alle 0,75 Sekunden ein Schuss, ohne Munition. Der Missionsleiter leiht sie für
  Kampfmissionen (`defeat`). Blöcke bleiben ganz.
- **Lasergewehr:** 14 Schaden (7 Herzen), 64 Blöcke weit, alle 2,5 Sekunden ein Schuss. Zählt in Kampfmissionen wie eine Laser Gun. Mit Durchschuss trifft es auch Ziele dahinter, bis zum ersten
  Block oder Ziel, das keinen Schaden nimmt, zum Beispiel hinter einem Energieschild.
- **Wen beide treffen:** Monster, wilde Tiere und Spieler, keine Dorfbewohner und keine gezähmten Tiere. Nicht in geschützten Zonen und in der Lobby, und niemanden aus der eigenen Party, solange dort
  „Mitglieder können sich verletzen“ aus ist; durch sie geht der Strahl hindurch. Wer selbst in einer
  geschützten Zone steht, trifft keine Spieler. Der Schaden ist ein normaler Angriff des Schützen: PvP der Welt und
  Schutz-Plugins gelten.
- **Gravitationslaser:** packt zusätzlich Monster bis 1,5 Blöcke Breite und 3 Blöcke Höhe, dafür muss auch `gravity_laser` an sein. Keine Bosse, Wärter,
  Shulker, Reiter, angeleinte oder von anderen stillgelegte Monster. Nach 10 Sekunden lässt er los. Im Strahl greift das Monster nicht an.
- **Schleudern:** Der Schaden kommt vom Tempo beim Aufprall, höchstens 12 (6 Herzen), und zählt für den Spieler. In oder aus geschützten Zonen kommt kein
  Monster. Schwere Fracht schiebt ein Linksklick nur einen Block weiter weg.
- **Niemand bleibt hängen:** Nach Tod, Verlassen, Weltwechsel, entladenem Chunk oder Neustart verhält sich das Monster wieder normal.

### Waffen und Strahlen aufrüsten

Mit eingeschaltetem `upgrades` an der Anzugbank. Jeder Wert hat seine eigene Stufe und wird einzeln verbessert ([Preise](economy.md)).

| Gerät | Wert | ohne | Stufe 1 bis 7 |
|---|---|---|---|
| Laser Gun | Schaden (Herzen) | 3 | 3,5 · 4 · 4,5 · 5 · 5,5 · 6 · 6,5 |
| | Reichweite (Blöcke) | 32 | 38 · 44 · 50 · 57 · 64 · 72 · 80 |
| | Feuertempo (Pause) | 0,75 s | 0,7 · 0,65 · 0,6 · 0,55 · 0,5 s |
| Lasergewehr | Schaden (Herzen) | 7 | 7,5 · 8,5 · 9 · 10 · 10,5 · 11,5 · 12 |
| | Reichweite (Blöcke) | 64 | 72 · 80 · 90 · 100 · 110 · 120 · 128 |
| | Feuertempo (Pause) | 2,5 s | 2,35 · 2,2 · 2,05 · 1,9 · 1,75 · 1,6 · 1,5 s |
| | Durchschuss (Ziele dahinter) | 0 | 1 · 2 |
| Gravitationslaser | Reichweite (Blöcke) | 12 | 14 · 16 · 19 · 22 · 25 · 28 · 32 |
| | Tempo | 100 % | 120 · 140 · 160 · 170 · 180 · 190 · 200 % |
| | Kraft (Breite der Monster, zählt bei Fracht als) | 1,5 · 1 | 1,7 · 1,5 – 2 · 2 – 2,5 · 3 |
| Traktorstrahl | Reichweite (Blöcke) | 32 | 40 · 48 · 56 · 62 · 68 · 74 · 80 |
| | Tempo (Blöcke/s) | 5 | 6,5 · 8 · 10 · 11 · 12 · 13 · 14 |
| | Anzahl (mehr auf einmal) | 0 | 2 · 4 · 8 · 10 · 12 · 14 · 16 |

Bohrer und Mining-Laser: [eigene Tabelle](#bohrer-und-mining-laser), sonst gilt dasselbe.

- **Schiffe** (UFO, Rettungsschiff, Frachter, Frachtflugzeug) rüstet man eingepackt auf, auch beladen; gestapelte UFOs vorher einzeln nehmen. Rettungsschiff und Frachter brauchen
  dafür `tractor_beam`. Wie viel hineinpasst, bleibt gleich.
- **Die Stufen stehen im Item oder im Schiff** und in der Beschreibung des Items, beim Schiff auch im Bordmenü. Sie bleiben beim Aufstellen, Einpacken, Färben, Absturz und
  Serverwechsel. Fällt ein Schiff aus der Welt, kommt dasselbe Schiff mit seinen Stufen zurück.
- **Geräte von früher** mit einer Stufe für alles haben diese Stufe bei jedem Wert. Eine bezahlte, noch nicht eingebaute Stufe von früher verbessert alle Werte zusammen.
- **Schutz:** Geschützte Zonen, Party und Laserschutz gelten auf jeder Stufe gleich, Blöcke bleiben ganz. Bosse und Wärter packt der Gravitationslaser nie.
- **Folia:** Laser Gun, Lasergewehr und Gravitationslaser reichen nur bis zum Rand der eigenen Region.
- **Geliehene Waffen** aus Missionen bekommen keine Stufen. Wer den Gravitationslaser wechselt, hat sofort die Werte des neuen.
- **Bezahlen und Einbauen** ist ein Schritt und geht auch mit vollem Inventar. Ist das Item bis dahin weg, liegt die bezahlte Stufe als Item im Inventar und passt auf jedes gleiche
  Gerät.

### Kampf-Sachen

Mit eingeschaltetem `combat_gear`, aus dem Shop auf dem Mars oder von der [Werkbank](recipes.md). Ohne Resource-Pack sehen sie aus wie das Item, aus dem sie sind.

| Item | Aus | Fähigkeit |
|---|---|---|
| Energieklinge | Eisenschwert | 7 Schaden statt 6 und stößt weit weg, wen sie trifft |
| Energieschild | Schild | hält auch Laser auf und hält fast doppelt so lange |
| Weltraum-Ration | Steak | 10 Hunger statt 8 und mehr Sättigung |
| Med-Kit | goldener Apfel | Rechtsklick heilt sofort 5 Herzen, dann 30 Sekunden Pause; wer nicht verletzt ist, verbraucht keins |

Laser (Laser Gun, Fahrzeuge, Monster) gehen dann durch normale Schilde. Für Kampfmissionen leiht der Leiter Klinge und Schild zur Laser Gun dazu, mit
`own_gear` kauft man sie. Werte: [`combat.json`](configuration.md#kampf-sachen).

### Bohrer und Mining-Laser

Mit eingeschaltetem `mining_tools`, aus dem Shop auf der Erde (300 und 2500 Coins) oder von der [Werkbank](recipes.md). Beide gehen nie kaputt.

| | Java | Bedrock |
|---|---|---|
| Bohrer | Linksklick halten, wie eine Spitzhacke | wie eine Spitzhacke |
| Mining-Laser | Rechtsklick halten | Tippen oder Klicken schaltet ihn an, noch einmal aus. Findet er 2 Sekunden nichts, geht er von selbst aus |
| Nur ein Block | Schleichen | Schleichen |

| Gerät | Wert | ohne | Stufe 1 bis 7 |
|---|---|---|---|
| beide | Tempo | 100 % | 120 · 140 · 170 · 200 · 230 · 260 · 300 % |
| | Fläche (Blöcke) | 1 | 5 (Kreuz) · 9 (3×3) |
| | Glück | 0 | 1 · 2 · 3 |
| Mining-Laser | Reichweite (Blöcke) | 8 | 10 · 12 · 14 · 16 · 18 · 21 · 24 |

- **Wie eine Spitzhacke:** Der Bohrer gräbt so schnell und so hartes Gestein wie eine aus Eisen, der Laser wie eine aus Diamant. Erde, Sand und Schnee gehen genauso schnell. Holz und anderes
  dauert so lange wie mit der Hand.
- **Laser:** Der Block bekommt Risse, die Beute fällt beim Block. Zwischen zwei Blöcken macht er eine Viertelsekunde Pause. Tiere und Monster sind ihm nicht im Weg und nehmen keinen Schaden. Auf Java gräbt
  er mit Linksklick auch wie eine Spitzhacke.
- **Fläche:** liegt in der Ebene der getroffenen Seite. Mit weg kommen nur Gestein und Erde, die nicht härter sind als der getroffene Block und etwas fallen lassen; Erze der Planeten zählen
  als so hart wie Eisenerz in Tiefenschiefer.
- **Glück** wirkt auch bei Mondkristall, Marserz und Leuchtharz, dort hilft die Verzauberung auf Spitzhacken weiter nicht.
- **Schutz:** Jeder einzelne Block läuft durch ein eigenes `BlockBreakEvent` des Spielers, auch in der Fläche. Geschützte Zonen, Lobby, Rennwelt, Ziele von Missionen und Schutz-Plugins gelten wie von
  Hand, dazu Spawn-Schutz und Weltgrenze.
- **Nie:** Bedrock und anderes Unzerstörbares, Kisten und alle Blöcke mit eigenen Daten (Öfen, Schilder, Banner …), Luftleitungen, Anzugbank, Verladekisten, Frachtboxen, Fahrzeuge.
- **Folia:** Der Laser reicht nur bis zum Rand der eigenen Region.
- **Ohne Resource-Pack** sieht der Bohrer aus wie eine Eisenspitzhacke, der Laser wie eine Böenrute.

### Missionen aus anderen Plugins

Andere Plugins können Aufgabenarten, Missionen und Missionsleiter ergänzen und Missionen starten oder beenden:
[API für Missionen](missions-api.md).

### Missionen in der Party

Mit eingeschalteter [Party](https://github.com/keksgauner/minecraft-cyberente-core/blob/master/docs/party.md) in Core haben alle in der Party
dieselbe Mission mit demselben Ziel, auch wer auf einem anderen Planeten oder offline ist. Ohne Party und solange sie aus ist,
bleibt alles wie oben.

- **Annehmen:** Einer nimmt für alle an, ab zwei Mitgliedern. Wer das darf, sagt die Einstellung `missions` der Party (Standard:
  alle). Es zählen Level, Stufe und Pause dessen, der annimmt; die anderen machen auch mit, wenn die Mission bei ihnen noch
  gesperrt ist.
- **Gemeinsam:** Was einer abgibt oder schafft, zählt für alle. Die Belohnung wird geteilt; was nicht aufgeht, bekommt, wer die
  Mission beendet hat.
- **Jeder für sich:** dasselbe Ziel, aber jeder zählt allein und bekommt die ganze Belohnung, einmal. Die Mission endet, wenn alle
  fertig sind.
- **Eine zur Zeit:** Nimmt die Party eine neue an, endet die laufende für alle, nach einer Rückfrage. Auch `/mission cancel` beendet sie für
  alle. Beides darf nur, wer annehmen darf.
- **Scheitern:** Scheitert sie bei einem, dann bei allen. Wer noch daran arbeitete, hat danach die Pause.
- **Beitreten** beendet die eigene laufende Mission, vorher kommt eine Warnung. Dafür ist man sofort bei der Mission der Party dabei.
  Andere eigene Missionen ruhen, solange die Party eine hat, und behalten ihren Stand.
- **Verlassen:** Wer geht, hinausgeworfen wird oder zu lange offline ist, hat die Mission nicht mehr. Die anderen machen weiter, auch
  wenn der Leiter geht. Löst sich die Party auf, endet sie.
- **Belohnung:** Coins kommen beim nächsten Missionsleiter oder beim nächsten Betreten, Items und Erfahrung bei jedem Missionsleiter. Wer
  beim Abschluss offline ist, bekommt seinen Anteil genauso. Für die Level zählt die Stufe bei allen, die die Mission freigeschaltet
  haben.
- **Tagesmission:** Die doppelten Coins bekommt nur, wessen Tagesmission es ist, auf den eigenen Anteil.
- **Unterwegs:** Gegner, Kühe und Gefangene bleiben, solange einer der Party in der Nähe ist. Gefangene folgen dem, der sie zuletzt
  angeklickt hat, und jemand anderem, wenn er geht. Fracht und Datenspeicher kann jeder der Party abgeben, wenn ihr gemeinsam
  zählt.

## Frachtboxen und Traktorstrahl

Zwei Schalter, die man einzeln einschaltet: `cargo_boxes` (braucht `storage`) und `tractor_beam`.

| | UFO | Rettungsschiff | Frachter |
|---|---|---|---|
| Boxen | 1 kleine | 2 kleine | 4, auch große (ebenso das Frachtflugzeug) |
| Tiere und Spieler zusammen | 4 Plätze und 6 Tiere wie bisher, mit `tractor_beam` zusammen begrenzt | 8 | 12 |
| Beladen | Strahl | hinten oder Strahl | hinten oder Strahl |

- **Boxen:** klein 27, groß 54 Plätze, bei Nova in der Hauptstation. Aufstellen auf Welten mit Station, auch in der Station. Jeder hat höchstens 12
  (`auction.json`). Hinein kommt nichts mit eigenem Inhalt: keine Boxen, Shulkerkisten, Bündel, beladenen Schiffe oder Rucksäcke.
- **Einladen:** eine Sekunde ruhig hinten an die Öffnung halten, dann nach dem Ziel wählen. Steht das Schiff an der Zielstation, kommt der Inhalt in das Lager
  des Besitzers, die leere Box bleibt an Bord. Packt man das Schiff ein, bleiben die Boxen darin.
- **Auftrag:** ein Knopf in der Box. Sie ist dann zu, nur der Fahrer bewegt sie. Abgeliefert ist sie, wenn er mit ihr in der Station steht oder landet: Inhalt
  und leere Box liegen im Lager des Kunden, der Fahrer bekommt den Lohn. Gibt er auf oder ist die Zeit um, steht die Box am alten Platz und der Lohn geht zurück.
- **Umstellung:** Stehende Verladekisten werden zu großen Boxen, mit Inhalt und Auftrag. Ist gerade jemand damit unterwegs, erst danach.
- **Wieder aus:** Boxen, die es gibt, kann man noch öffnen, bewegen, ausladen und einpacken. Neue gibt es nicht.
- **Verloren:** Ist die Welt weg oder die Box 24 Stunden in einem Schiff, holt der Besitzer Box und Inhalt in ein Lager (`/auction orders`, Meine Frachtboxen).
- **Strahl:** wie beim UFO. Spieler bekommen freie Sitze und dürfen jederzeit aussteigen, Monster und fremde zahme Tiere bleiben unten. Reichweite, Tempo und Anzahl
  sind Werte des Schiffs (`BeamPower`) und [steigen mit seiner Stufe](#waffen-und-strahlen-aufrüsten).
