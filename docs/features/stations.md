# Stationen

[Alle Funktionen](../features.md) · Schalter: [`stations`](../configuration/switches.md#stations)

## Luft

Auf Mond und Mars hat ein Raum Luft und normale Schwerkraft, wenn er rundum dicht ist und eine Tür oder Falltür hat (offen oder zu), höchstens 20.000 Blöcke groß; auch, was Spieler bauen. Durch ein
Loch entweicht sie mit Wolken, nach 10 Sekunden gilt drinnen die Schwerkraft des Planeten. Zäune, Gitter, Mauern und Blätter sind nicht dicht. Die Garage ist offen und hat keine Luft.

### Ohne Anzug

Mit `vacuum` gibt es draußen auf Mond und Mars keine Luft (`vacuum/Vacuum`):

- **In der geschützten Zone** nur eine große Warnung, alle 30 Sekunden.
- **Außerhalb** läuft die Luft in 30 Sekunden ab (`airSeconds`), zu sehen an den Luftblasen. Danach 1 Herz Schaden je Sekunde bis zum Tod.
- **Sicher:** Helm vom Raumanzug (er allein reicht), Räume mit Luft, Raumschiffe und Flugzeuge, Autos mit `"cabin": true` in `vehicle-models.json`, Kreativ- und Zuschauermodus, Spieler in der Führung.
- **Nach jeder Ankunft** (Beitritt, Respawn, anderer Planet, Teleport über 64 Blöcke) 60 Sekunden Vorrat (`graceSeconds`).
- **Leihhelm:** bei Händlerin und Missionsleitern beim Ansprechen, sofort bei einer Ankunft außerhalb der Zone. Er lässt sich nicht verkaufen und verschwindet beim Verlassen des Planeten und beim Tod.
- **Keine Schleife:** Wer erstickt ist, erstickt erst wieder, wenn er einmal an einem sicheren Ort war.

## Lufterzeuger und Luftleitungen

Mit `airGenerator` braucht jeder Raum auf Mond und Mars dazu einen Lufterzeuger:

- **Lufterzeuger** (Block „Crafter“): steht wie der Abwehr-Laser auf 3×3 Metallblöcken, braucht aber keinen freien Himmel. Er versorgt den Raum, den er berührt. Rechtsklick zeigt, ob er läuft.
- **Luftleitung** (gewachstes oxidiertes Kupfergitter): dicht, leitet zu jedem Nachbarblock. Sie beginnt am Gerät, an dessen Metallblöcken oder in einem Raum mit Luft und versorgt jeden dichten Raum,
  den sie berührt. Ein einzelner Block in der Wand verbindet zwei Räume. Hat der Raum dazwischen ein Loch, gibt er nichts weiter.
- **Nur die eigenen Items zählen,** normale Crafter und Kupfergitter nicht. Beim Abbauen kommt das Item zurück. Explosionen, Kolben und Abkratzen ändern nichts daran, Trichter, Werfer und Redstone
  wirken nicht.
- **Stationen** bekommen Gerät und Leitungen einmal, auch vorhandene: auf dem Mond zu allen Räumen und zum Gang, auf dem Mars nur das Gerät. Sie ersetzen nur, was noch wie gebaut ist; sind alle Plätze
  für das Gerät verändert, steht es im Log. Flügel und Nebenbasen haben ihre Leitungen von Anfang an.
- **Nach einer Änderung** gilt es spätestens nach einer Sekunde.

**Grenzen einer Suche:** 512 Leitungen (`AirSupply.MAX_DUCTS`) und 30.000 Blöcke Luft in anderen Räumen (`MAX_BLOCKS`). Gesucht wird nur für Räume, in denen jemand ist, höchstens alle 2 Sekunden, nach
mehr als 5.000 Blöcken alle 8, und sofort nach jeder Änderung an Gerät oder Leitung. In nicht geladenen Chunks gilt das letzte Ergebnis.

## Schutz

In jeder Station samt Landebahn und Gang und 30 Blöcke darum, auch nach oben und unten, kann niemand etwas abbauen, hinstellen, sprengen oder verschieben. Türen, Knöpfe, Kisten, Öfen, Komposter, Kessel
und Betten lassen sich benutzen, Fahrzeuge hinstellen. Reife Felder im Gewächshaus kann man ernten, sie pflanzen sich von selbst neu. Admins bauen mit `/build`.

**Grenze:** Mit `zoneBorder` zeigt eine blaue Wand aus Partikeln, wo der Schutz aufhört (in den `/settings` ausblendbar), dazu eine Meldung beim Betreten und Verlassen (nicht in Fahrzeugen, im
Zuschauermodus und mit `/build`).

**Zweiter Ring:** Mit `outerRing` gilt um jede Station, jeden Landeplatz und die Stadt noch ein Ring, 15 Blöcke breit (`width`): Bauen und Abbauen geht dort auch nicht, Schaden gibt es aber. Bei
`zoneBorder` zeigt ihn eine orange Wand. Selbst gewählte [Basis-Bereiche](#admin-modus) haben keinen.

- **Was dort schon steht, bleibt** und funktioniert: Kisten, Türen, Rahmen, Kolben und Wasser. Felder lassen sich ernten und bepflanzen. Explosionen und Feuer zerstören nichts.
- **Abbauen** können es nur Admins mit `/build`, oder alle, solange der Schalter aus ist.
- Missionen und Meteoroiden meiden ihn.

### Admin-Modus

`/build` schaltet ihn an und aus (`cyberente.build`, Paket `build`). Die eigenen Sachen sind solange weggelegt, in der Leiste liegen Admin-Items, der Spielmodus ist Kreativ: Normale Blöcke kommen aus dem
Kreativ-Inventar.

| Item | Was es tut |
|---|---|
| Lagerkiste | wird beim Hinstellen zur [Lagerkiste](#lager) der Basis |
| Stationskiste | wird zur [Stationskiste](#stationskiste) der Basis |
| Basis-Bereich | Linksklick erste, Rechtsklick zweite Ecke; Partikel zeigen den Bereich |
| Ladepad | wie das gebaute |
| Landeplatz | Rechtsklick auf freien Boden, 13×13 Blöcke; mittleren Block abbauen: kein Landeplatz mehr |
| Lufterzeuger | wie der gebaute |
| Missionsleiter | der des Planeten, sonst Orion; weg mit `/npc remove` |
| Händlerin | Nova mit dem Shop der Station; weg mit `/npc remove` |

- **Alle gehen auch in fertigen Stationen.** Ein Item fehlt, wenn seine Funktion aus ist. Alle brauchen `cyberente.bases.admin`, zum Bauen allein reicht `cyberente.build`.
- **Nichts kommt hinein, nichts hinaus:** Aufheben, wegwerfen, Kisten, Händler und Abgaben gehen nicht, Menüs von CyberEnte schon. Was am Ende im Admin-Inventar liegt, ist weg.
- **Die eigenen Sachen** (Inventar, Rüstung, Zweithand, Erfahrung, Spielmodus) liegen in der Spielerdatei (`waiting/PutAway`) und kommen genau einmal zurück: beim Ausschalten, Verlassen, Tod, Weltwechsel,
  Stoppen des Servers und nach einem Absturz beim nächsten Beitritt. Hat Core inzwischen alle Inventare geleert, kommt nichts zurück.
- **Neues Item:** eine Klasse mit `AdminItem` oder ein `PlainAdminItem`, in `CyberEnteSpace` angemeldet. Die Leiste hat Platz für acht.

## Abwehr-Laser

Mit `defense` schießen die [Laser gegen Meteoroiden](worlds.md#mond) auf mehr (`defense/DefenseModule`), auf allen Planeten:

| | An Stationen | Von Spielern |
|---|---|---|
| Ziele | fest: Monster, auf dem Mond auch Raketen | im Menü (Rechtsklick): Monster, Raketen, andere Spieler |
| Reichweite | geschützte Zone und 12 Blöcke weiter, höchstens 96 | 32 Blöcke, mit freier Sicht |
| Akku | – | 300 Schuss (`defenseLaserShots` in `battery.json`), laden mit Energiezelle. Ohne `battery` unbegrenzt |

- **Aufstellen:** Rezept und Preis wie bisher, auf 3×3 Metallblöcken unter freiem Himmel. Nicht in geschützten Zonen und im zweiten Ring, höchstens 3 je Spieler (`perPlayer`).
- **Andere Spieler** nur, wenn der Besitzer es einschaltet und PvP in der Welt an ist, nie Besitzer und Party.
- **In geschützten Zonen** trifft ein eigener Laser niemanden.
- **Keine Beute:** Was ein Laser tötet, lässt nur fallen, was es aufgehoben hat.
- **Schon aufgestellte** Laser bleiben, wie sie sind. Abgebaut und neu aufgestellt gehören sie dem, der das tut.
- **Neues Ziel:** eine Klasse mit `TargetKind`, angemeldet mit `DefenseModule.add`.

## Wachen

`safeZones` (kein Schaden) und `guards` (Wachen, keine neuen Monster) gelten für alle geschützten Zonen auf allen Planeten: Stationen, Landeplätze, Gang, Startbahn und Nebenbasen.

- **Kein Schaden:** Spieler, Tiere, Dorfbewohner und alles außer Monstern nehmen in der Zone keinen Schaden, auch nicht durch Stürze, Feuer oder Hunger. Das gilt immer, auch ohne Wache und mit `/build`.
  `/kill` und der Sturz ins Leere wirken weiter, Fahrzeuge lassen sich weiter durch Schläge einpacken.
- **Ablauf:** Ist ein Monster in der Zone und ein Spieler höchstens 40 Blöcke entfernt, gräbt sich in 2 Sekunden eine Wache aus dem Boden und schießt mit dem Laser der Laser Gun (6 Schaden, alle 0,8
  Sekunden), auch wenn `guns` aus ist, nicht durch Wände. Nach 4 ruhigen Sekunden versinkt sie, geht der letzte Spieler, sofort. Zuschauer zählen nicht.
- **Aussehen:** mit Resource Pack ab 7.2.0 ein Roboter in Weiß und Türkis mit Gewehr (`guards/GuardModel`), ohne Pack ein Eisengolem. Der Golem macht weiter alles, `GuardBodies` zeigt nur
  das Modell an seiner Stelle. Auf Bedrock trägt es ein unsichtbarer Rüstungsständer.
- **Höchstens 4 Wachen** je Hauptstation (mit allem, was dazugehört) und je Nebenbasis, für jedes Monster eine.
- **Verschont** werden Spieler, Tiere, Dorfbewohner, Gegner und Gerettete aus Missionen, Monster mit Namen oder Leine, gezähmte, stillgelegte und unverwundbare und der Enderdrache. Auf Wither und Wärter
  schießen sie.
- **Keine Beute:** Was eine Wache tötet oder nur getroffen hat, lässt weder Items noch Erfahrung fallen, außer ein Spieler tötet es. Aufgehobene Items kommen zurück.
- **In der Zone entstehen keine Monster,** weder von selbst noch aus Spawnern. Missionen, Spawn-Eier, Befehle und andere Plugins dürfen es weiter.
- **Wachen** sind unverwundbar, ändern keine Blöcke und werden nie gespeichert. Sie sehen aus wie Eisengolems und brauchen 3 Blöcke Höhe. In engeren Räumen kommt keine.

## Basen

Mit `bases`, für Mond und Mars. Gebaut wird nur auf natürlichem Boden: Blöcke von Spielern ersetzt nichts davon. Finden: hingehen, `/bases`, `/warp base_<name>`.

### Hauptstation

Neue Stationen auf Mond und Mars entstehen auf einmal (`moon/station/StationLayout`), jede Welt merkt sich die Bauweise. Leiter, Händler, Kisten, Bank, Ladeplatte und Lufterzeuger stehen, wo sie immer standen.

| Welt | Bauplan | Aussehen | Dazu |
|---|---|---|---|
| Mond | `LargeMoonStation` | weiß und blau, Glaskuppeln | beide Flügel, Kristallkuppel, Sternwarte mit Teleskop, Solarfeld, Antenne, zwei kleine Landefelder, zweiter Laserturm |
| Mars | `MarsFortress`, `FortressWall` | rote Festung, 149×66 | drei Flügel (mit Krankenstation, Waffenkammer und Halle), Mauer mit Wehrgang und Türmen, Zaun davor, zwei Lasertürme, Übungsplatz, Parkplatz |

- **Tore auf dem Mars:** zwei neben dem Landeplatz, eins im Süden, 5 breit mit Zauntoren. Zu Fuß geht es auch durch die Kuppel und die Halle.
- **Schilder** über den Türen sagen, wohin es geht (`station.sign.*` in `messages.json`).

Stationen von früher bleiben, wie sie sind. Sie bekommen mit `bases` einmal zwei **Flügel**: hinter einer Eisentür eine Kuppel (Radius 10) mit Garten und drei Räume (innen 13×13), am Lufterzeuger der Station.

| Welt | Flügel | Räume | Wo |
|---|---|---|---|
| Mond | Versorgung | Küche, Werkstatt, Lager | Westen, sonst Osten oder Norden |
| Mond | Wissenschaft | Krankenzimmer, Kontrollraum, Schlafraum | Norden, sonst Osten oder Westen |
| Mars | Wohnen | Gewächshaus, Schlafraum, Küche | südlich der Kuppel |
| Mars | Betrieb | Werkstatt, Kontrollraum, Lager | vom Wohnflügel nach Westen, sonst Osten |

Neben den Landeplatz kommt mit `bases` eine **Startbahn** (61×9) mit einem kurzen Weg dorthin, auf dem Mond südlich, auf dem Mars nördlich davon, sonst auf den anderen Seiten. Geschützt ist sie wie die
Station. Code: `BaseDirectory.airfield`.

Ist auf allen Plätzen gebaut, fehlen Flügel oder Bahn. Das Log nennt den Block im Weg, der nächste Start versucht es wieder.

### Nebenbasen

Geschützt wie die Hauptstation, sobald der erste Block steht. Mit Betten, Werkbank, Ofen, Lufterzeuger, zwei Lagerkisten, [Stationskiste](#stationskiste), Endertruhe, einem Fass mit einmaliger Beute und
einem kleinen Landeplatz (Radius 6). Jede hat einen Namen (Aurora auf dem Mond, Olympus auf dem Mars …). Wer als Erster hinkommt, entdeckt sie: Ab dann führt `/warp base_<name>` alle hin (mit `warps` in
CyberEnte), und ihr Lager steht an jeder Endertruhe.

### Eigene Basen

Admins legen sie mit `/bases admin` an (`cyberente.bases.admin`, Paket `bases/own`), auf jedem Planeten, mit `bases`:

1. `/build`, mit dem Werkzeug „Basis-Bereich“ zwei Ecken anklicken: 5 bis 200 Blöcke je Seite, 10 Blöcke unter der tieferen bis 30 über der höheren.
2. Hineinstellen, `/bases admin create <Name>`. Dort kommen später Besucher an.
3. Lagerkiste hinstellen, dazu, was sonst gebraucht wird.

- **Immer dabei:** Name, Menü, Schutz genau im Bereich (samt Wachen) und ein Lager. **Auf Wunsch:** Warp und alle Items des [Admin-Modus](#admin-modus).
- **Name:** 2 bis 24 Zeichen, für Befehle klein und ohne Umlaute (`Große Werft` heißt `grosse_werft`). Die Kennung `own_<name>` bleibt beim Umbenennen, an ihr hängen Warp und Lager.
- **Bereiche** dürfen keine Station, Nebenbasis oder andere eigene Basis berühren. Neue Nebenbasen halten Abstand.
- **Luft** wie überall: dichte Räume mit Lufterzeuger.
- **Löschen** fragt nach. Blöcke, Figuren und Landeplätze bleiben stehen, der Schutz endet. Lagerkisten öffnen weiter das alte Lager.
- **Gespeichert** in der Welt selbst (`cyberente:own_bases`, `placed_…`, `npc_places` im `PersistentDataContainer`): Mit der Welt sind auch ihre Basen weg.

### Kaputte Basen

Derselbe Bau mit Löchern, dunklen Lampen und Spinnweben, nicht geschützt, jeder darf sie abbauen. Ein oder zwei Kisten mit Beute, manchmal steht noch der Lufterzeuger (nur mit `airGenerator`). In einer Kiste
liegt dazu ein **Space Coin** als Item über 30 bis 120, wenn Coin-Items in Core an sind; er entsteht beim ersten Öffnen oder Abbauen, für jede Kiste einmal.

### Wo sie entstehen

In neuen Chunks; erkundetes Land bleibt, wie es ist. Die ersten drei Nebenbasen einer Welt sucht das Plugin selbst (höchstens zwölf Plätze je Start), damit es ein Ziel für Missionen gibt.

- **Abstand:** mindestens 512 Blöcke zum Welt-Spawn, 300 zur Hauptstation und 80 zwischen zwei Basen. Je Feld von 384×384 Blöcken höchstens eine: in einem von vier Feldern eine Nebenbasis, in drei Vierteln
  der anderen eine kaputte.
- **Boden:** höchstens 10 Blöcke Höhenunterschied, sonst bis zu 24 Blöcke daneben oder gar nicht. Gebaut wird eine nach der anderen, jede dauert etwa 3 Sekunden.
- **Vier Grundrisse** (`BaseLayout`), gedreht und gespiegelt: ein Raum, Kuppel, Kuppel mit Arbeitsraum, Raum mit Gewächshaus, im Umkreis von 16 Blöcken.

### Menü einer Basis

`/bases` listet alle bekannten Basen, `/bases <base>` öffnet das Menü einer einzelnen (`bases/BaseMenu`), auf Bedrock als Formular, in der Konsole als Text. Die Space Station (`spaceStation`, immer
zuerst) und Quakenburg (`duckTown`) gehören dazu, auch ohne `bases`; nur `/bases` kennt sie als Basis, für alles andere sind sie keine. Namen: `space_station` oder `lobby`, `moon_station` oder `moon`,
Nebenbasen mit Kurznamen (`aurora`) oder Warp (`base_aurora`), `quakenburg`.

- **Einführung:** ein Text je Hauptstation, je Planet für alle Nebenbasen, für die Space Station und für Quakenburg (`base.about.*` in `messages.json`). Neue Nebenbasen brauchen keinen eigenen.
- **Hier gibt es:** kommt aus den Blöcken, aus denen die Basis gebaut ist, und aus den Schaltern (`BaseFacilities`): Shop, Lager, Stationskiste, Betten, Landeplätze, Startbahn, Luft, dazu, wer dort Missionen
  hat. Eine Nebenbasis hat einen Shop, sobald `shop.json` eine Warengruppe für sie nennt und `stationShops` an ist, oder wenn dort eine Händlerin steht; eine eigene Basis nur mit Händlerin.
- **Zum Spielen:** nur in der Space Station, mit den Spielen, die offen sind, und wer hinführt (`GamesModule.waiting`).
- **Warp:** der Knopf erscheint nur, wenn der Warp offen ist, sonst steht dort, was fehlt.
- **Angebot:** zeigt die Waren zum Ansehen wie `/shop base <basis>`.
- **Mehr für eine Basis** meldet ein `BaseExtra` an: eigene Knöpfe und Wörter hinter dem Namen. Quakenburg hat so Fridolins Führung, das Teichrennen und die Begrüßung.
- **Nicht entdeckte Nebenbasen** bleiben geheim: keine Vorschläge, dieselbe Antwort wie bei einem erfundenen Namen.

## Zeichen über dem Kopf

Über jeder Figur der Stationen schwebt, was sie tut, wie bei den [Enten von Quakenburg](duck-town.md#rollen):

| Zeichen (`town/marker/<name>`) | Wer | Ab Pack |
|---|---|---|
| Aushang `missions` | Luna, Ares, Gaia, Silva, Orion und Anführer anderer Plugins | 6.7.0 |
| Marktstand `shop` | Nova | 6.7.0 |
| Geldsack `sell` | Vega | 7.1.0 |
| zwei Flaggen `flags` | Iris | 7.1.0 |
| Lucky Block `lucky` | Felix | 7.1.0 |
| bunte Werkbank `recipes` | Tilda | 7.1.0 |
| Zielflagge `races` | Turbo | 7.1.0 |
| Münze `bank` | Bank-NPC von Core (`/npc create bank`), solange die Bank an ist | 6.7.0 |
| Hammer `auction` | Auktionator (`/npc create auction`), solange Auktionshaus oder Abholaufträge an sind | 7.1.0 |
| Wimpel `guide` | „Basen“ in der Space Station (`/npc create bases`) | 6.7.0 |

- **Auch aufgestellte** (`/npc create missions`, `shop`, `sell`, `flags`, `lucky`, `recipes`, `race`) haben es, aber nur, solange ihre Funktion an ist. Gefangene der Missionen haben keins.
- **Java** mit Pack sieht ein `ItemDisplay`, das zum Spieler schaut. **Bedrock** mit Pack sieht einen unsichtbaren Rüstungsständer mit dem Zeichen; es dreht sich langsam, denn das Pack weiß
  nicht, wo der Spieler ist.
- **Ohne Pack** oder mit einem älteren, das ein Zeichen nicht kennt, ist über dem Kopf nichts. Auf Java zählt die Version, die Core beim Start kennt: Ein neues Pack zeigt seine Zeichen nach dem
  nächsten Neustart.
- **Platz:** Die Mitte ist 2,8 Blöcke über den Füßen, über Name und Beschreibung. Ein Raum muss dafür 3 Blöcke hoch sein.
- **Nichts bleibt übrig:** Es gibt ein Zeichen nur, solange jemand in der Welt es sieht, und es geht mit der Figur. Gespeichert wird keins; was die Kennung eines anderen Starts trägt
  (`cyberente:npc_marker`), verschwindet beim Laden.

Code: `npc/NpcMarker` (welche es gibt), `MarkerEntities` (auch für die Enten), `NpcMarkers` und `MarkerPost`. Eine neue Figur nennt ihr Zeichen in `NpcPerson`. Für NPCs ohne eigene Figur im Pack,
auch die von Core, reicht ein `KindMarker` mit ihrer Art (`/npc create <art>`).

## Mülleimer

Mit `trashCans` steht in jeder Hauptstation und in der Space Station einer, auch in denen, die schon stehen. Ein Rechtsklick öffnet `/trash` von CyberEnte (Recht `cyberente.trash`), egal was man in der
Hand hat; wer schleicht, baut daneben.

- **Wo:** neben der Upgrade-Bank, einmal je Welt und nur auf einem freien Platz, in der Space Station an der Wand bei Vega. Nebenbasen und Quakenburg haben keinen.
- **Von Hand:** `/give <spieler> cyberente:trash_can`. Abgebaut kommt das Item zurück. In Stationen nur mit `/build`.
- **Aussehen:** ein Kessel, mit Pack 7.2.0 auf Java das Modell `town/trash_can`, mit dem Rücken zur Wand. Darüber schwebt für alle „Mülleimer“, auch auf Bedrock.
- **Ausgeschaltet** sind es normale Kessel, die leer bleiben.

Code: `trash/`, `moon/station/StationTrash`, `lobby/LobbyTrash`.

## Zeichen über Kisten und Upgrade-Bank

Was mehr kann als ein Block aus Minecraft, sagt es selbst: Darüber schwebt für alle ein Text, auch ohne Pack und auf Bedrock, mit Pack 7.2.0 dazu ein Zeichen. Dasselbe Zeichen steht im Fenster
neben dem Satz, der es erklärt, und im Titel (Bedrock zeigt dort nur den Text).

| Zeichen (`town/marker/<name>`) | Worüber | Solange |
|---|---|---|
| Vorhängeschloss `storage` | Kisten und Endertruhen, die das eigene [Lager](#lager) öffnen | `storage` |
| zwei Leute `station_chest` | [Stationskiste](#stationskiste) | `stationChest` |
| Kiste mit Pfeil `crate` | [Verladekiste](trade.md#abholaufträge), mit dem Namen des Besitzers | `pickupOrders` |
| Pfeil nach oben `bench` | [Upgrade-Bank](suit.md#upgrade-bank), statt des Schilds | `suitModules` |

- **Auch in Stationen, die schon stehen.** Das alte Schild der Upgrade-Bank verschwindet, sobald der Text da ist; ein Schild mit anderem Text bleibt.
- **Große Kisten** haben eines in der Mitte. Zu sehen ist es aus etwa 25 Blöcken.
- **Von Admins zugeordnete Kisten** und aufgestellte Bänke bekommen es nach dem ersten Klick oder wenn ihr Chunk neu lädt.
- **Nichts bleibt übrig:** gespeichert wird nichts, es geht mit dem Block und mit dem Schalter.

Code: `labels/BlockLabels` (hält sie aktuell), ein `LabelSource` je Art von Block, `npc/PackPictures` für das Zeichen im Fenster.

## Ziel und Kompass

Es gilt immer das zuletzt gewählte Ziel (`compass/WayCompass`), im Fahrzeug an der Nadel, zu Fuß am Kompass. Der Kompass im Menü der Basis und `/bases <base> compass` führen zur Basis, `/mission` zum Ziel oder zur Abgabe der verfolgten Mission, auch
zum Missionsleiter.

- **Ohne Ziel** zeigen die Nadel im Fahrzeug und jeder gewöhnliche Kompass zur Hauptbasis der Welt (User, 2027-01-01). Die Nadel folgt nie der Fahrtrichtung: Jede neue Stelle wäre ein
  neues Item für den Client, und der Kompass spränge bei jeder Kurve.
- **In einer anderen Welt** ruht das Ziel, bis man dort ist: Wer ein Raumschiff fliegt, wird gefragt, ob er hinfliegen will, alle anderen lesen, wie sie hinkommen.
- **Der Kompass** zeigt die Meter in der Actionbar, bleibt im eigenen Inventar und lässt sich nirgends ablegen. Weg ist er 30 Blöcke vor der Mitte der Basis, 10 Blöcke vor dem Ort der Mission, wenn die
  Mission dort nichts mehr will, beim Wegwerfen, beim Tod, beim Verlassen und mit einem neuen. Bedrock sieht einen Leitstein-Kompass.

## Lager

Jeder Spieler hat in jeder fertigen Station und Nebenbasis ein eigenes Lager (`storage`). Es beginnt mit 27 Plätzen, für Space Coins kommen Reihen bis 54 dazu, danach eine zweite Seite
([Preise](../configuration/storage.md#lager)). Wer schon mehr hat, behält es; ist das Geld in Core aus, wächst es nicht.

- **Lagerkisten:** Nur zugeordnete Kisten öffnen das Lager ihrer Basis, zugeordnete Endertruhen die aller Stationen und gefundenen Nebenbasen. Alle anderen sind normale Kisten, auch auf dem
  Gelände.
- **Zuordnung:** Was eine Station oder Nebenbasis beim Bau bekommt, ordnet sich selbst zu, auch in Stationen von früher. Weitere ordnen Admins mit `/bases admin chest assign <base>` zu, die leere
  Kiste im Blick, auch außerhalb der Basis, oder mit dem Item aus `/build`. Abbauen, sprengen oder per Trichter füllen geht nicht, nur Admins mit `/build` bauen sie ab.
- **Lagerraum:** Neue Stationen haben einen am Eingang. Ältere bekommen einmal zwei Kisten und eine Endertruhe dazu, nur auf freie Plätze; sind alle verbaut, steht es im Log. Eine Kiste mit Inhalt öffnet
  sich normal, bis sie leer ist.
- **Belohnungen** aus Missionen kommen [direkt hinein](missions.md#belohnung-ins-lager).
- **Sicherheit:** Jede Änderung steht mit dem Inventar in derselben Spielerdatei und geht dann in die [Datenbank](../configuration/database.md#gut-zu-wissen), ein Absturz wird nachgetragen. Ohne
  Datenbank bleibt das Lager zu. Solange es auf einem Server offen ist, öffnet es kein anderer.

## Stationskiste

Mit `stationChest` gehört die Redstone-Truhe im Lagerraum neuer Stationen und Nebenbasen allen Spielern.

- **Benutzen:** Ein Klick auf ein Item legt den Stapel hinein oder nimmt ihn heraus, Rechtsklick die Hälfte oder eines. Mehrere sehen gleichzeitig hinein, Änderungen von anderen Servern erscheinen nach etwa
  einer Sekunde. Geliehenes für Missionen und sehr große Items kommen nicht hinein.
- **Schnelle Klicks:** Das Fenster zeigt das erwartete Ergebnis sofort (`ShownPage`), ein genommenes Item kommt aber erst nach der Antwort der Datenbank ins Inventar. Weitere Klicks warten und laufen
  der Reihe nach, höchstens 10 (`ClickQueue`). Bis dahin liegen ihre Items, wo sie waren. Schließen, Blättern, Tod, eine volle Seite oder eine Störung der Datenbank verwirft die wartenden.
- **Menü:** Der erste Klick auf die Truhe zeigt eine Erklärung und die Seiten.
- **Verlauf:** wer hat wann was hineingelegt oder genommen, mit Suche. Nur für OPs und Spieler mit `cyberente.storage.history`.
- **Platz:** 324 Plätze (6 Seiten zu 54), kostenlos und fest. Dazukaufen kann man nichts (User, 2026-12-29).
- **Sicherheit:** Jeder Klick ist ein Auftrag mit eigener Nummer. Er steht mit dem Inventar in der Spielerdatei, bevor die Datenbank ihn ausführt, und die führt jede Nummer nur einmal aus.
- **Ältere Stationen** haben keine. Liegt in der Truhe etwas, bleibt sie eine normale Kiste, bis sie leer ist.
