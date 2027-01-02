# Welten

[Alle Funktionen](../features.md) · Einstellen: [Welten](../configuration/worlds.md) · Was in jeder Station gilt: [Stationen](stations.md)

## Mond

Survival-Welt (`MOON`) mit Hügeln, Kratern in drei Größen, Tiefenschiefer mit Erzen und Tunneln und geringer Schwerkraft, in dichten Räumen normaler.

- **Leiste oben:** zeigt statt der Uhrzeit die Tag- oder Nachtseite (wechselt alle 1000 Blöcke von West nach Ost, die Station liegt auf der Tagseite).
- **Biome:** Hochland (auch um 0/0), Mare (flacher Basalt), Eiskrater (Eis als Wasserquelle) und Kristallfeld (Amethystnadeln), alle mit schwarzem Himmel und Sternen.
- **Strukturen** in neuen Chunks, mit Beutetruhen außer beim Monolith: `/locate structure cyberente:moon_lander`, `moon_probe`, `moon_outpost`, `moon_monolith`, `moon_grotto`.
- **Station:** Einmal pro Mondwelt entsteht am Welt-Spawn eine große Raumstation (Kuppel, Gewächshaus, Labor, Quartier, Garage, Abwehr-Laser), sonst auf dem nächsten freien Platz
  (Koordinaten im Log).
- **Landebahn** daneben (Radius 20, fünf Landeplätze, vier Lichtmasten), mit einem Gang in die Station. Gebautes von Spielern wird nie ersetzt.
- **Mondkühe** mit Glashelm erscheinen in der Nähe von Spielern, erwachsene auch mit Raumanzug (mit Pack Tanks und Antenne, auf Bedrock nur mit Pack). Etwa jede vierte läuft rückwärts.
- **Nach einem Update** der Biome: den Server ganz neu starten und die Mondwelt neu anlegen.

### Meteoroiden

Etwa alle 10 Minuten je Spieler stürzt einer in der Nähe ein, 4 s vorher sicht- und hörbar: kleiner Krater mit Magma, Schwarzstein und etwas Erz, höchstens 2 Herzen Schaden. Nie nahe Gebautem, außer
ein Laser fängt ihn ab.

Mit `meteorShowers` fallen sie öfter, größer und stärker, etwa alle 45 Minuten eine Minute lang ein Schauer mit 15 Sekunden Vorwarnung. Ein Schatten am Boden zeigt den Einschlag. Unter einem Dach und
in geschützten Zonen passiert nichts, Bauten und Fahrzeuge bleiben ganz, Tiere spüren nur den leichten Schaden. Die Rettungsmission hat immer leichte.

### Abwehr-Laser

Von der [Werkbank](../recipes.md) (`lasers`), nur auf dem Mond. Er steht wie ein Leuchtfeuer auf 3×3 Metallblöcken mit freiem Himmel und schützt 64 Blöcke im Umkreis. Rechtsklick zeigt den Status und
blendet die Grenze ein und aus.

In der Station steht er auf einem Turm zwischen Kuppel, Labor und Garage; sein Umkreis deckt die ganze Station ohne die Flügel und die Mitte des Landeplatzes. Gerät und Schild am Fuß des Turms zeigen
dasselbe wie ein Rechtsklick oben.

### Monster auf dem Mond

Mit `moonMonsters` kommen sie nur auf der Nachtseite, wenige auf einmal, und weit draußen selten 2–3 schwächere [Plünderer](#leben-auf-dem-mars).

## Mars

Welt (`MARS`) aus rotem Sandstein mit Kratern, eigenem Erz, höheren Sprüngen (nicht in [dichten Räumen](stations.md#luft)) und Survival-Modus. Eine kleine Station mit Landeplatz entsteht einmal pro
Welt am Spawn oder auf dem nächsten freien Platz; steht sie am Spawn, liegt der Welt-Spawn danach in ihrer Kuppel.

### Leben auf dem Mars

- **Monster** (`marsMonsters`): Trupps aus 3–5 **Plünderern** mit Anführer und Laserwaffen (sie zielen hör- und sichtbar, wer ausweicht, wird nicht getroffen), schnelle **Staubläufer** im Rudel und
  langsame, starke **Felsbrocken**. Sie erscheinen 28–40 Blöcke entfernt, nie nahe an geschützten Zonen oder am Ziel der gemerkten Mission, nachts und weit draußen öfter. Sie jagen nur Spieler,
  lassen Blöcke und Fahrzeuge ganz und verschwinden, wenn 80 Blöcke weit niemand ist. Beute nur für Spieler und nur für 25 je Stunde.
- **Tiere** (`marsAnimals`): **Rostschaf** (Eisenklümpchen) und **Panzerling** (großes Gürteltier, Hornschilde für die [Upgrade-Bank](suit.md#upgrade-bank)), beide züchtbar wie ihre Verwandten.

## Verdania

Mit `verdania`, angelegt wie [Erde, Nether und End](#erde-nether-und-end). Hin: Raumschiff, `/warp`.

- **Landschaft:** Hügel, Seen und zwei Biome: Dschungel mit leuchtenden Bäumen, Hain aus Moos mit riesigen leuchtenden Pilzen. Normale Schwerkraft, überall Luft, von selbst keine Monster.
- **Station:** Kuppel mit Silva, Nova und Vega, Schlafraum, Lager mit Stationskiste, drei Landeplätze und ein Gehege für gerettete Tiere. Nur sie ist geschützt.
- **Portale** auf Verdania führen nirgendwohin. Nach dem Tod geht es ohne Bett zur Station von Verdania; ist die Space Station die Heimat, dorthin.
- **Leuchtharz** (`glow_resin`): in Klumpen im Boden, selten schaut einer heraus. Vega kauft es, höhere Stufen an der Upgrade-Bank brauchen es, solange `verdania` an ist.
- **Tiere** (`verdaniaAnimals`): friedlich, wenige, mit eigenen Rufen. Körper und Zucht sind die der Verwandten. Ohne Resource Pack leuchten Blöcke und Pflanzen des Spiels auf ihnen. Junge leuchten
  erst, wenn sie groß sind, ein Papagei auf der Schulter nicht.

  | Tier | Verwandt mit | Zähmen |
  |---|---|---|
  | Leuchtpanda | Panda | – |
  | Kristallhirsch | Lama | nein, auch nicht reiten |
  | Glühpapagei | Papagei | Samen |
  | Nebelkatze | Katze | roher Fisch |

## Erde, Nether und End

Mit `earth`, `nether` und `end` legt das Plugin die Welten einmal an und baut danach nebenbei die Station. Die alte Hauptwelt mit ihrem Nether und End fasst es nie an.

| Welt | Station | Darin | Ankunft |
|---|---|---|---|
| `earth` | offener Platz in der nächsten flachen Gegend | Gaia, Nova, Vega, sechs Betten, Lager, Portal, drei Landeplätze | Raumschiff, `/warp` |
| `nether` | Schloss ohne Ausgang, auf Pfeilern | Nova, Vega, Lager, Portal | Portal auf der Erde, `/warp` |
| `end` | Glaskuppel auf der Dracheninsel bei 0/68 | Nova, Vega, Lager, zwei Landeplätze | Raumschiff, `/warp` |

- **Schutz:** nur die [Stationen und 30 Blöcke darum](stations.md#schutz). Überall sonst kann man abbauen und bauen (User, 2026-12-30). Den Drachen lassen die Wachen in Ruhe.
- **Portale:** Erde und Nether führen zueinander, Endportale auf der Erde ins neue End, das Portal der Dracheninsel zur Erde. Tiere und Items gehen nicht hindurch. Die alten Welten bleiben unter sich.
- **Tod:** Zurück geht es ins Bett, wenn es nicht in einer alten Welt steht, sonst zur Erdstation. Ist die Space Station die Heimat, dorthin.
- **Reiseziel „Erde“:** Bis die neue Erde fertig ist, ist es die alte Hauptwelt, danach nur noch die neue.
- **Ladezeit:** Beim Anlegen steht der Server still wie bei `/worlds generate`; wie lange, steht im Log. Zwischen zwei Welten liegen 5 Sekunden.
- **Weiterer Planet:** `Planet`, ein Bauplan und ein Eintrag in `PlanetPlan.all`, der Rest folgt daraus.

## Space Station

Früher „Lobby“: eine leere Welt (`SPACE_STATION`) mit einer schwebenden Station: Glaskuppel (Radius 14) mit dem Spawn bei 0/101/0, vier Wege mit farbiger Linie, ein Ring (Radius 32) und vier Plattformen als
Landeplätze (Mitte 38 Blöcke vom Spawn; Norden hellblau, Osten grün, Süden orange, Westen magenta). Dazu kommen [Hallen und ein äußerer Ring](#hallen-und-äußerer-ring); alles liegt im Umkreis von 75 Blöcken.

- **Anlegen und Bauen:** `/worlds generate space_station NORMAL SPACE_STATION`, betreten mit `/worlds tp space_station`, oder gleich als [Hauptwelt](../configuration/worlds.md#space-station-als-hauptwelt). Bauen dürfen Admins mit `/build`.
- **Schutz:** kein Schaden, kein Hunger, kein Bauen, keine Explosionen, kein Feuer, keine Mobs von selbst. Fahrzeuge gehen auf den Plattformen trotzdem.
- **Hinunterfallen** (unter Höhe 76): Man wird im Bogen dorthin zurückgeschleudert, wo man zuletzt sicher stand. Beim dritten Mal in Folge wird man dorthin teleportiert, danach zum Spawn gebracht (nach 30 s auf der Station zählt es neu).
  Ist der Weg versperrt, wird man teleportiert.
- **Grenze:** Wer darüber fliegt oder gleitet (95 Blöcke um die Mitte, Höhe 76 bis 150), wird genauso zurückgestoßen, auch in Kreativ; frei sind nur Bauende und Zuschauer mit diesem Recht.
- **Serverwechsel:** Wer von einem anderen Server kommt, landet hier; `/return` bringt zurück an die letzte Position, auch nach einem Neustart.
- **Menü:** [`/bases space_station`](stations.md#menü-einer-basis).
- **Himmel:** schwarz mit Sternen (Biom aus dem Datapack, nach einem Update den Server ganz neu starten). Die Leiste oben zeigt „Space Station · Tagseite“.
- **Warps:** Space Station, Mondstation, Landeplatz auf dem Mond und Marsstation sind feste Warps, sobald sie stehen (`/warp` von CyberEnte, dort einzuschalten). Für die übrigen Welten gibt es
  [`worldWarps`](../configuration/switches.md#worlds).

### Hallen und äußerer Ring

Nach der ersten Station gebaut, auch in Stationen, die es schon gibt: Mit `spaceStation` entstehen die Teile nach dem Laden der Welt von selbst, einer nach dem anderen (`lobby/LobbyExpansion`).

| Teil | Wo | Was dort ist |
|---|---|---|
| Handelshalle, gelb | Südwesten (-32/32) | Stände für die Bank (mit Tresor) und den Auktionator (mit Waren), daneben die Tafel mit den [neuesten Angeboten](trade.md#auktionshaus) |
| Halle der Basen, blau | Nordwesten (-32/-32) | Erdkugel und Modelle der Planeten; am Tisch in der Mitte öffnet „Basen“ die Liste von [`/bases`](stations.md#menü-einer-basis) |
| Ausbildungshalle, türkis | Nordosten (32/-32) | Bildschirme, Sitze und Bodenproben; hier übt man im [Tutorial](#tutorial) |
| Äußerer Ring | Radius 63 | acht Aussichtsplätze mit Bänken und vier weitere Landeplätze (Mitte 69 Blöcke vom Spawn) |
| Terrasse für Runden | Osten, zwischen Rennecke und Landeplatz | Tafel mit den offenen [Runden mit Einsatz](#runden-mit-einsatz), ohne `rounds` steht dort „Bald“; kommt mit der [Spielecke](#spielecke) |

- **Landen:** Raumschiffe nehmen zuerst die inneren Plätze, dann die äußeren. Erst wenn alle acht besetzt sind, warten sie in der Luft.
- **Gebautes bleibt:** Steht dort schon etwas von Spielern, fehlt nur dieser Teil, das Log nennt die Stelle (`No trade hall in the space station …`). Ist sie wieder frei, kommt er beim nächsten Start.
- **NPCs:** Bank, Auktionator und „Basen“ kommen je Welt einmal, Bank und Auktionator erst, wenn ihre Funktion an ist. Steht in der Station schon einer dieser Art, kommt keiner dazu. Es sind gewöhnliche NPCs:
  Wer sie mit `/npc` versetzt oder entfernt, hat seine Ruhe.

- **Tafeln** (`lobby/StationBoard`): kommen auch in Stationen, die schon stehen, sobald ihr Teil fertig und ihre Funktion an ist. Ein Klick öffnet das Menü, auf Bedrock reicht Antippen. Gespeichert wird keine.
- **Namen an den Wänden** (`lobby/LobbyTexts`, auch in Krankenstation und [Spielecke](#spielecke)): leuchtende Schrift statt Schildern, so groß, wie die Wand es zulässt, auch mit eigenen Texten
  (`space-station.wall.…`). In Stationen, die schon stehen, verschwinden die alten Schilder, sobald die Schrift da ist; andere Schilder bleiben. Bedrock zeigt sie als schwebende Namen. Gespeichert wird keine.

### Heimat und Krankenstation

Mit `spaceStationHome` kommt niemand mehr von selbst in die Hauptwelt: Erster Beitritt, Beitritt mit letzter Position dort und `/spawn` führen in die Space Station; ein mitgenommenes Reittier bleibt in der Hauptwelt.
Wer stirbt, wacht aus jeder Welt in der **Krankenstation** auf, auch mit Bett: ein Raum neben der Kuppel mit vier Maschinen (`lobby/RevivalMachineBlueprint`, auch
in Krankenstationen von früher). Ist die Station die Hauptwelt, führt auch ohne diesen Schalter alles dorthin; er bestimmt dann nur, ob man nach dem Tod in der
Krankenstation aufwacht, auch mit Bett.

**Neues Leben** (`lobby/Rebirth`): Man steht in der geschlossenen Maschine, sieht erst kaum etwas, Funken steigen auf. Nach 2,5 Sekunden öffnet sie sich, und man fällt heraus. Das Glas davor wird nur gesendet, auch
an Spieler in der Nähe. Haben Spieler an den Kapseln gebaut, bleiben sie, und man wacht mit Funken davor auf.

### Tutorial

Mit `tutorial` zeigen die Leiter der Stationen in ein paar Minuten die Space Station (`tutorial/`, Plätze in `lobby/TutorialSpot`). Es beginnt von selbst beim ersten Beitritt auf diesem Server; wer schon
gespielt hat, bekommt einmal einen Hinweis. Sonst `/tutorial` oder „Tutorial“ in `/menu`. Die Halte stehen in `TutorialStop`, ihre Texte unter `tutorial.`:

| Halt | Wer | Was |
|---|---|---|
| Ankunft, Rundflug | Orion | Begrüßung, Kameraflug um die Station |
| Das Menü | Orion | Aufgabe: im Menü auf „Tutorial“ klicken |
| Der Raumanzug | Luna | Flug in die Ausbildungshalle, Aufgabe: den geliehenen Anzug anziehen (braucht `suit`) |
| Fahrzeuge | Ares | Aufgabe: in das orange Auto steigen (braucht `cars`) |
| Abschluss | Orion | Startpaket und erste Mission |

Das ist das **Haupttutorial** mit den Grundlagen. **Nebentutorials** (`Part.SIDE`) wählt man einzeln bei `/tutorial`: Mond, Mars, Erde und Verdania mit Luna, Ares, Gaia und Silva, vor den Modellen in der
Halle der Basen, nur Welten, die an sind. Fürs Startpaket braucht man sie nicht.

| Nebentutorial | Leiter | Aufgabe |
|---|---|---|
| Mond | Luna | mit dem geliehenen Bergbau-Laser einen Kristall abbauen |
| Mars | Ares | mit der geliehenen Waffe drei Zielscheiben treffen |
| Erde | Gaia | eine versteckte Ente finden |
| Verdania | Silva | drei leuchtende Blumen sammeln |

Die Plätze stehen in `lobby/TutorialPlaces`. Kristall, Ziele, Ente und Blumen sieht nur, wer die Aufgabe gerade macht. Geliehenes (`LentItems`) kann man nicht weitergeben, am Ende verschwindet es.

- **Überspringen und Abbrechen** wie bei [Fridolin](duck-town.md): Rechtsklick und Schlag auf die Figur, beides mit Nachfrage. `/tutorial cancel` bricht sofort ab, ebenso gibt es „Abbrechen“ im Menü von `/tutorial`. Gemeinsames liegt in `tour/`. Jeder Halt ist ein Checkpoint; `/tutorial` macht dort
  weiter oder zeigt alle zur Auswahl.
- **Was fehlt, fällt aus:** Halte ohne fertige Halle, mit verbautem Platz oder abgeschalteter Funktion. Steht der Leiter schon dort, spricht er, sonst eine Figur, die nur dieser Spieler sieht.
- **Aufgaben** warten höchstens zwei Minuten, dann geht es weiter.
- **Kameraflug:** Zuschauermodus mit der [Kamera aus Core](https://github.com/CyberDuckSpace/minecraft-cyberente-core/blob/master/docs/camera.md), die Wege stehen in `StationFlights`. Schleichen beendet ihn. Am Ziel steht man schon selbst, mit eigenem Skin und eigener Rüstung, und die Kamera fliegt von hinten in einen hinein (`OwnFigure`, sonst sieht sie niemand). Auf Bedrock gibt es ihn nicht, dort wird kurz ausgeblendet.
- **Zurück wie vorher:** Ort, Spielmodus und Fliegen stehen am Spieler (`BeforeTutorial`), auch nach Abmelden, Absturz oder Serverstopp spätestens beim nächsten Beitritt. Wer stirbt, weggeht oder in eine andere Welt
  kommt, bleibt dort.
- **Startpaket**, einmal je Spieler, der alle Halte des Haupttutorials mitgemacht hat (`StarterPack`, `SeenStops`). Übersprungene und nicht erledigte Aufgaben holt man mit `/tutorial` nach. Darin: Raumanzug aus Leder, 16 Brote und 100 Coins, wenn es Geld gibt. Ohne Platz wartet es. Dazu die Mission „Mondkristalle“, wenn Missionen an sind.
- Höchstens acht Spieler gleichzeitig; wer dann beitritt, startet es später mit `/tutorial`.

## Spielecke

Im Südosten der Space Station steht für jedes Spiel jemand vor seiner Wand, nur solange es offen ist: **Felix** (Lucky Block), **Tilda** (Zufallsrezepte) und **Turbo** (Autorennen), daneben die Rennecke mit Auto und Bestzeiten.
Ein Klick führt hin, ebenso `/game` (Übersicht), `/menu` unter Spiele und `/game <spiel>`. Heraus geht es überall mit `/game leave`.

- **Nachrüsten:** Die Ecke entsteht auch in Stationen, die es schon gibt, sobald eines der Spiele an ist (`lobby/GamesCorner`). Hat dort jemand gebaut, bleibt alles, wie es ist, und Felix und Tilda stehen nahe am Spawn.
- **Eigener Spielmodus:** Lucky Block und Zufallsrezepte sind je ein [Spielmodus](https://github.com/CyberDuckSpace/minecraft-cyberente-core/blob/master/docs/modes.md) mit eigenem Inventar, eigener Endertruhe und eigener Tasche für Coins. **Die Bank ist überall dieselbe:** in einem Modus einzahlen, im anderen abheben. Startgeld, tägliche
  Belohnung und Spielzeit gibt es je Spieler einmal, nicht je Modus. Was zu Space gehört, geht dort nicht: Portale, Shop, Auktionshaus, Lager, Rennen, Missionslohn, Raumschiffe, Space-Geräte und ihre Rezepte. Effekte
  enden beim Verlassen. Beim Autorennen behält man, was man hat.

## Runden mit Einsatz

Mit `rounds` in Lucky Block und Zufallsrezepten: Alle zahlen ein, wer gewinnt, bekommt den Topf. Frei spielen ohne Runde geht immer.

| Spiel | Ziel | Gewinnt | Höchstens |
|---|---|---|---|
| Lucky Block | Zuerst auf der Zielinsel | wer zuerst auf einer Insel etwa 100 Blöcke vom Start steht | 15 min |
| Lucky Block | Wer zuletzt übrig bleibt | wer als Letzter weder gefallen noch gestorben ist | 15 min |
| Lucky Block | Die meisten Lucky Blocks | wer in der Zeit die meisten öffnet | 10 min |
| Zufallsrezepte | Zuerst den Gegenstand craften | wer das angesagte Item zuerst craftet; es geht im Feld des Inventars und ohne Werkzeug | 15 min |
| Zufallsrezepte | Die meisten Entdeckungen | wer in der Zeit die meisten neuen Rezepte findet | 15 min |

- **Öffnen und mitspielen:** `/game lucky round`, `/game recipes round`, `/game` oder die Tafel auf der Terrasse. Wer öffnet, wählt Ziel und Einsatz (auch 0, keine Obergrenze). Bis zu 16 spielen mit. Nach 10 Minuten ohne Start
  schließt die Runde.
- **Bezahlt wird beim Start,** aus der Tasche von Space. Wer zu wenig hat, spielt nicht mit.
- **Mindestens zwei** müssen bezahlt haben und da sein, sonst fällt die Runde aus. Wer nach 20 Sekunden nicht da ist, tot ist oder in einem Fahrzeug sitzt, bleibt draußen und bekommt seinen Einsatz zurück.
- **Gehen:** Bis zum „LOS!“ kommt der Einsatz zurück, danach bleibt er im Topf. Die Welt verlassen und ausloggen zählt als Gehen. Ist nur noch einer übrig, gewinnt er.
- **Sachen** (`RoundHands` je Ziel): Gegeneinander („Wer zuletzt übrig bleibt“) beginnen alle mit leeren Händen. Das Eigene liegt sicher weg und kommt nach der Runde zurück, auch nach Ausloggen oder Absturz, das
  Gefundene verschwindet. Bei allen anderen Zielen spielt jeder für sich, mit seinen Sachen, und behält, was er findet.
- **Gleichstand:** Wer es in derselben Sekunde schafft oder gleich viele Punkte hat, teilt den Topf zu gleichen Teilen. Übrige Coins bekommt, wer zuerst beigetreten ist. Sind beim Überleben nach der Zeit noch mehrere da, teilen sie.
- **Niemand gewinnt,** die Runde wird abgeschaltet oder der Server stoppt: Alle bekommen ihren Einsatz zurück, nach einem Absturz beim nächsten Start.
- **Technik:** `rounds/` kennt nur den Ablauf. Ein Spiel meldet sich mit einem `RoundMode` an (`RoundsModule.add`) und bringt je Ziel ein `RoundGoal` mit, zum Beispiel ein `CountingGoal`. Das Geld führt `stakes/`, dasselbe wie bei den [Rennen](races.md).

## Lucky-Block-Inseln

Ein Minispiel (`luckyIslands`) in einer eigenen Welt (`LUCKY_ISLANDS`): bunte Inseln im leeren Himmel. Hin führen `/game lucky` und Felix in der [Spielecke](#spielecke), zurück `/game leave`.

- **Ablauf:** Man kommt mit leeren Händen auf die Startinsel, öffnet die vier Lucky Blocks dort und baut mit dem, was herauskommt, zur nächsten Insel. Auf jeder steht mindestens einer.
- **Lucky Block:** violett mit Regenbogenrand und Fragezeichen, er leuchtet ([Aussehen](#aussehen-im-pack)). Abbauen öffnet ihn: zu je einem Drittel Gutes, ein Streich oder Gefahr, dazu immer ein paar Blöcke Wolle.
- **Startinsel:** bleibt, wie sie ist, auch bei Explosionen, Feuer und Lava. Ihre Lucky Blocks kommen eine Minute nach dem Öffnen wieder, alle anderen gibt es einmal. Lava, Falltür, Feuerbälle,
  Lohen und Schatztruhe kommen nur weiter draußen.
- **Hinunterfallen:** zurück zum Start, mit allen Sachen. Wer stirbt, verliert sie und steht wieder dort.
- **Getrennt vom Rest:** ein [eigener Spielmodus](#spielecke). Ein Bett setzt keinen Spawn.

| Gut | Streich | Gefahr |
|---|---|---|
| Baumaterial, Werkstatt, Werkzeug, Rüstung, Schwert, Bogen, Essen, Schatz, Garten, Enderperlen, Tiere, drei Lucky Blocks, Heldenkräfte, Regenbogenbrücke, Schatztruhe | Hühnerregen, Abheben, Dunkelheit, Kürbis auf dem Kopf, Spinnweben, vertauschte Leiste, falsches TNT, schlechtes Essen, Fledermäuse, Zischen hinter dir, Trampolin, Schneemänner, Disco-Schafe, Schwindel, falsche Diamanten | TNT, Zombies, Creeper, geladener Creeper, Spinnenreiter, Silberfische, Höhlenspinnen, Hexe, Magmawürfel, Phantome, Gift, Ambosse, Gewitter, Sturmböe, Lohen, Lava, Falltür, Feuerbälle |

### Aussehen im Pack

Der Vertrag mit dem [Resource Pack](https://github.com/CyberDuckSpace/minecraft-cyberente-resource-pack/blob/master/docs/development.md#-lucky-block); wer etwas daran ändert, ändert beide Seiten.

| Was | Wie | Ohne Pack ab 7.0.0 auf dem Server |
|---|---|---|
| Block (`LuckyLook`) | roter Pilzblock mit Haut oben, im Norden, Süden und Westen; darüber ein unsichtbarer Lichtblock | ockerfarbenes Froschlicht |
| Item (`LuckyItem`) | roter Pilzblock mit `cyberente:lucky_block` in `custom_model_data` | Froschlicht mit demselben Eintrag |
| Felix (`NpcSkin`) | Skin `cyberente:entity/npc/felix` | Figur des Spiels in Gelb |
| Tilda, Turbo | Skins `cyberente:entity/npc/tilda` und `turbo` | Figuren in Blau und Rot |

- **Welches Pack:** `BenchPack` fragt beim Start Core. Schon gesetzte Froschlichter bleiben Lucky Blocks, neue bekommen das neue Aussehen. Nach dem Wechsel zurück auf ein älteres Pack bleiben die neuen stehen und sehen dort aus wie ein Pilz.
- **Wer das Pack ablehnt,** sieht einen roten Pilzblock mit weißen Punkten, auch er leuchtet.
- **Verwechslung** (`LuckyPlacing`): In der Welt der Inseln setzt niemand gewöhnliche rote Pilzblöcke oder Froschlichter, und rote Riesenpilze wachsen dort nicht. Nur `/build` darf es. Anderswo ist der Block bloß Schmuck, ohne Licht.
- **Nachbarn:** Ein neuer Pilzblock nimmt allen, die zusammenhängen, die Haut, nicht nur denen direkt daneben. Deshalb bricht `LuckyPhysics` das `BlockPhysicsEvent` des neuen ab, auch bei Befehlen und `/build`. Paper löst das Event für alle Welten aus, sobald jemand zuhört: Angemeldet wird es erst mit der ersten Lucky-Welt. Wird der Platz über einem Lucky Block wieder frei, kommt das Licht zurück. Kolben schieben Lucky Blocks nicht.

## Welten verwalten

Welten anlegen, entladen, löschen und betreten, Gruppen mit eigenem Inventar bilden: [`/worlds`](../commands.md), `/menu` (Welten). Generatoren: `MOON`, `MARS`, `SPACE_STATION`, `LUCKY_ISLANDS`. `LOBBY` gilt für vorhandene Welten weiter.

## Zufallsrezepte-Welt

Ein Spielmodus (`recipes`): eine normale Überlebenswelt, in der jedes Rezept an Werkbank und Crafter ein anderes Item ergibt. Hin führen `/game recipes` und Tilda in der [Spielecke](#spielecke), zurück `/game leave`.

- **Jeden Montag um 4 Uhr** (Zeit des Servers) sind die Rezepte neu gemischt, auch wenn der Server da aus war. Wer dort ist, erfährt es sofort, alle anderen beim nächsten Besuch. Welt, Bauten und Items bleiben, nur die
  Entdeckungen beginnen von vorn. Wer gerade craftet, behält seine Zutaten und sieht das neue Ergebnis.
- **Entdeckungen:** `/game recipes list` zeigt, was man diese Woche herausgefunden hat.
- **Platz:** Wer wiederkommt, steht dort, wo er zuletzt war. Wer stirbt, wacht in seinem Bett von dort auf, sonst am Spawn der Welt. Das Bett in Space bleibt davon unberührt.
- **Getrennt vom Rest:** ein [eigener Spielmodus](#spielecke).
- **Normal bleiben** Sonderrezepte (Färben, Reparieren, Karten kopieren, Feuerwerk …), Ofen, Steinsäge, Schmiedetisch und Brauen.

[Einrichten](../configuration/worlds.md#zufallsrezepte), [Technik](../random-recipes.md).
