# Welten

Planeten, Hauptstation und eigene Welten. Was in jeder Station gilt (Luft, Schutz, Lager), steht unter [Stationen](stations.md).

[Alle Funktionen](../features.md)

[Mond](#mond) · [Gefährlicher Mond](#gefährlicher-mond) · [Anzug der Mondkühe](#anzug-der-mondkühe) · [Mars](#mars) · [Leben auf dem Mars](#leben-auf-dem-mars) · [Verdania](#verdania) · [Erde, Nether und End](#erde-nether-und-end) · [Lobby](#lobby) · [Welten verwalten](#welten-verwalten) · [Zufallsrezepte-Welt](#zufallsrezepte-welt)

## Mond

Survival-Welt (`MOON`) mit Hügeln, Kratern in drei Größen (große mit Zentralberg), Tiefenschiefer mit Erzen und Tunneln, geringe Schwerkraft (Effekte für 10
Sekunden, die nachgeladen werden, solange man dort ist), in dichten Räumen normale.

**Aufruf:** automatisch in jeder `MOON`-Welt

- **Leiste oben:** zeigt statt der Uhrzeit die Tag- oder Nachtseite (wechselt alle 1000 Blöcke von West nach Ost, die Station liegt auf der Tagseite).
- **Biome:** Vier eigene Biome mit schwarzem Himmel und Sternen: Hochland, Mare (dunkle, flache Basaltebene), Eiskrater (Eis am Kraterboden als Wasserquelle)
  und Kristallfeld (Amethystnadeln); um 0/0 ruhiges Hochland.
- **Strukturen:** in neuen Chunks: alte Landestelle, abgestürzte Sonde, verlassener Außenposten, Monolith und unterirdische Kristallgrotte, mit Beutetruhen
  (außer Monolith); sie kommen aus dem Datapack und lassen sich mit `/locate structure cyberente:moon_lander` (`moon_probe`, `moon_outpost`, `moon_monolith`,
  `moon_grotto`) finden.
- **Station:** Einmal pro Mondwelt baut das Plugin eine große Raumstation am Welt-Spawn (Kuppel, Gewächshaus, Labor, Quartier, Garage, Abwehr-Laser); steht
  dort schon etwas, auf dem nächsten freien Platz (Koordinaten im Log).
- **Landebahn:** Daneben entsteht eine Landebahn für UFOs (Radius 20, fünf Landeplätze, vier Lichtmasten), auch bei Stationen, die schon standen. Ein Gang mit
  einer Tür an beiden Enden führt von dort in die Station, mit Stufen, wenn die Landebahn höher oder tiefer liegt; Gebautes von Spielern wird nie ersetzt.
- **Mondkühe:** In der Nähe von Spielern erscheinen Mondkühe mit Glashelm, ihre Kälber bekommen ihn, wenn sie ausgewachsen sind. Etwa jede vierte Mondkuh
  läuft rückwärts (Moonwalk), die anderen laufen normal.
- **Meteoroiden:** etwa alle 10 Minuten je Spieler stürzt einer in der Nähe ein, 4 s vorher sicht- und hörbar; kleiner Krater mit Meteorit (Magma,
  Schwarzstein, etwas Erz), höchstens 2 Herzen Schaden, mit Abstand weniger; nie nahe Gebautem, außer ein Laser fängt ihn ab.
- **Abwehr-Laser:** craftbar (Amethystscherbe oben, Mitte Eisen-Diamant-Eisen, unten Eisen-Redstoneblock-Eisen), steht wie ein Leuchtfeuer auf 3×3
  Metallblöcken mit freiem Himmel, der Kopf schwebt und dreht sich darüber (eigenes Modell ab Pack 3.0.9, sonst Block-Displays), schützt 64 Blöcke im Umkreis
  (Rechtsklick blendet die Grenze ein und aus, darüber steht der Abstand), nur auf dem Mond; Rechtsklick zeigt den Status.
- **Laser der Station:** In neuen Stationen steht er auf einem Turm mit roten Warnlichtern zwischen Kuppel, Labor und Garage, sein Umkreis deckt die ganze
  Station ohne die Flügel und die Mitte des Landeplatzes; das Gerät und das Schild am Fuß des Turms zeigen dasselbe wie ein Rechtsklick oben. Ältere Stationen
  behalten ihn, wo er ist.
- **Nach einem Update:** den Server ganz neu starten (Biome laden beim Start) und eine bestehende Mondwelt neu anlegen.

## Gefährlicher Mond

Mit `meteor_showers` fallen Meteoroiden öfter, größer und stärker, etwa alle 45 Minuten ein Schauer von einer Minute mit 15 Sekunden Vorwarnung. Ein Schatten
am Boden zeigt den Einschlag. Unter einem Dach und in geschützten Zonen passiert nichts, Bauten und Fahrzeuge bleiben ganz, Tiere spüren nur den leichten
Schaden. Die Rettungsmission hat immer leichte. Mit `moon_monsters` kommen Monster nur auf der Nachtseite, wenige auf einmal, und weit draußen selten 2–3
schwächere Plünderer.

## Anzug der Mondkühe

Außer dem Glashelm tragen erwachsene Mondkühe einen Raumanzug: ohne Resource Pack eine weiße Hülle, mit Pack Anzug mit Tanks und Antenne. Auf Bedrock steckt
er im Modell des Helms (nur mit Pack).

## Mars

Welt (`MARS`) aus rotem Sandstein mit Kratern, höhere Sprünge (nicht in dichten Räumen, siehe [Luft](stations.md#luft)), Survival-Modus, eigenes Erz. Eine
kleine Station mit Landeplatz entsteht einmal pro Welt am Spawn oder auf dem nächsten freien Platz; steht sie am Spawn, liegt der Welt-Spawn danach in ihrer
Kuppel.

**Aufruf:** `/worlds` · **Einstellen:** `config.json`

## Leben auf dem Mars

- **Monster** (`mars_monsters`): Trupps aus 3–5 **Plünderern** mit Anführer und Laserwaffen (sie zielen hör- und sichtbar, wer ausweicht, wird nicht
  getroffen), schnelle **Staubläufer** im Rudel und langsame, starke **Felsbrocken**. Sie erscheinen 28–40 Blöcke entfernt, nie nahe an geschützten Zonen oder
  am Ziel der gemerkten Mission, nachts und weit draußen öfter. Sie jagen nur Spieler, lassen Blöcke und Fahrzeuge ganz und verschwinden, wenn 80 Blöcke weit
  niemand ist. Beute nur für Spieler und nur für 25 je Stunde.
- **Tiere** (`mars_animals`): **Rostschaf** (rostfarbene Wolle, Eisenklümpchen) und **Panzerling** (großes Gürteltier, Hornschilde), beide züchtbar wie ihre
  Verwandten.
- Werte: [Konfiguration](../configuration.md#leben-auf-mond-und-mars).

## Verdania

**Aufruf:** Raumschiff, `/warp`

Mit dem Schalter `verdania`. Das Plugin legt die Welt `verdania` einmal an und baut ihre Station, wie bei Erde, Nether und End.

- **Landschaft:** Hügel, Seen und zwei Biome: Dschungel mit leuchtenden Bäumen, Hain aus Moos mit riesigen leuchtenden Pilzen. Normale Schwerkraft,
  überall Luft. Von selbst erscheinen hier keine Monster.
- **Station:** Kuppel mit Silva, Nova und Vega, Schlafraum, Lager mit Stationskiste, drei Landeplätze und ein Gehege für gerettete Tiere. Nur sie ist geschützt, draußen kann jeder
  bauen. Die Schalter `safe_zones`, `guards`, `station_shops` und `station_chest` gelten auch hier.
- **Portale** auf Verdania führen nirgendwohin. Nach dem Tod geht es ohne Bett zur Station von Verdania; ist die Lobby die Heimat, dorthin.
- **Leuchtharz** (`glow_resin`): in Klumpen im Boden, selten schaut einer heraus. Ab der Steinspitzhacke ein Stück. Vega kauft es, die Upgrade-Bank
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

## Erde, Nether und End

**Aufruf:** Raumschiff, Portal auf der Erde, `/warp`, `/bases`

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

## Lobby

Die Hauptstation: leere Welt (`LOBBY`) mit einer schwebenden Raumstation um 0/0, aus Vanilla-Blöcken: Glaskuppel (Radius 14) mit dem Spawn in der Mitte
(0/101/0, Boden auf Höhe 100), vier Wege mit farbiger Linie, ein Ring außen herum (Radius 32) und vier Plattformen als Landeplätze, über denen alles frei
bleibt (Mitte 38 Blöcke vom Spawn; Norden hellblau, Osten grün, Süden orange, Westen magenta). Alles liegt im Umkreis von 44 Blöcken und entsteht beim
Erzeugen der Chunks.

**Aufruf:** automatisch in jeder `LOBBY`-Welt · **Einstellen:** `config.json` (`lobby`)

- **Alte Torrahmen:** Die leeren Torrahmen früherer Lobbys verschwinden beim ersten Laden von selbst, sofern niemand sie verändert hat.
- **Landen:** UFOs landen auf einer freien Plattform; hinstellen, einsteigen, starten und einpacken geht dort trotz Schutz.
- **Himmel:** Schwarzer Himmel mit Sternen (Biom `cyberente:lobby` aus dem Datapack, nach dem Update den Server ganz neu starten). Die Leiste oben zeigt wie
  auf dem Mond keine Uhrzeit, sondern „Raumstation · Tagseite“.
- **Schutz:** kein Schaden, kein Hunger, kein Bauen und Abbauen, keine Explosionen, kein Feuer, keine Mobs von selbst; wer herunterfällt (unter Höhe 76), wird
  im Bogen dorthin zurückgeschleudert, wo er zuletzt sicher stand, und beim dritten Mal in Folge zum Spawn gebracht (nach 30 s auf der Station zählt es neu).
  Ist der Weg versperrt, wird er dorthin teleportiert. Wer über die Grenze fliegt oder gleitet (64 Blöcke um die Mitte, Höhe 76 bis 150), wird genauso
  zurückgestoßen, auch in Kreativ; frei sind nur Bauende (`/build`) und Zuschauer mit diesem Recht.
- **Serverwechsel:** Wer von einem anderen Server kommt, landet in der Lobby; `/return` bringt zurück an die letzte Position, auch nach einem Neustart. Die Begrüßung nennt den Befehl und das Ziel (Welt, X und Z).
- **Heimat:** Mit `lobby_home` kommt niemand mehr von selbst in die Hauptwelt: Erster Beitritt, Beitritt mit letzter Position dort und `/spawn` führen in die
  Lobby; ein mitgenommenes Reittier bleibt in der Hauptwelt.
- **Krankenstation:** Wer stirbt, wacht aus jeder Welt hier auf, auch mit Bett: ein eigener Raum neben der Kuppel mit vier Heilkapseln, die Tür zwischen zwei
  Säulen führt in die Halle.
- **Warps:** Hauptstation, Mondstation, Landeplatz auf dem Mond und Marsstation sind feste Warps (`/warp` von CyberEnte, dort einzuschalten), sobald sie
  stehen. Mit `world_warps` bekommt auch jede andere Welt einen, nur die Hauptwelt mit Nether und End nicht.
- **Anlegen und Bauen:** Bauen dürfen Admins, die `/build` eingeschaltet haben. Anlegen mit `/worlds generate lobby NORMAL LOBBY`, betreten mit `/worlds tp
  lobby`.

## Welten verwalten

Welten anlegen, entladen, löschen und betreten, Gruppen mit eigenem Inventar bilden. Generatoren: `MOON`, `MARS`, `LOBBY`, `LUCKY_BLOCK`, `TEST`.

**Aufruf:** `/worlds`, `/menu` (Welten) · **Einstellen:** `config.json` (`worlds`); `worlds.json` von CyberEnte

## Zufallsrezepte-Welt

In einer eigenen Welt ergibt jedes Rezept an Werkbank und Crafter ein anderes Item, fest pro Welt und Seed; Entdeckungen werden gemerkt. Nur einzeln craften
(kein Shift-Klick), Endertruhen und Portale sind dort gesperrt; Sonderrezepte (Färben, Reparieren, Karten kopieren, Feuerwerk …) bleiben normal.

**Aufruf:** `/recipes` · **Einstellen:** `worlds.json` von CyberEnte: `worlds.<welt>.randomRecipes`, `recipeSeed`; [Konzept](../random-recipes.md)
