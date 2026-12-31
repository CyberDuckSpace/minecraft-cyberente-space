# Fahrzeuge

Autos, Boote, UFO, Raumschiffe und Flugzeuge. Für Entwickler: [vehicles.md](../vehicles.md), Autos und Mods: [Konzept](../concepts/cars.md).

[Alle Funktionen](../features.md)

[Autos und Boote](#autos-und-boote) · [Bedienung der Fahrzeuge](#bedienung-der-fahrzeuge) · [Besitzer der Fahrzeuge](#besitzer-der-fahrzeuge) · [UFO](#ufo) · [Raumschiffe](#raumschiffe) · [Raketen und Laser des Jägers](#raketen-und-laser-des-jägers) · [Flugzeuge](#flugzeuge) · [Panzerwagen](#panzerwagen) · [Frachtboxen und Traktorstrahl](#frachtboxen-und-traktorstrahl) · [Autorennen](#autorennen)

## Autos und Boote

Autos und Boote als Item: hinstellen, einsteigen, fahren, stehen lassen, wieder einpacken. Steht dort schon ein Fahrzeug (egal welcher Art), kommt es auf den
nächsten freien Platz daneben, höchstens zehn Blöcke weiter und nie hinter eine Wand; sonst bleibt es im Inventar. Ein Fahrzeug bleibt in der Welt, auch nach
einem Neustart. Stürzt der Server kurz nach dem Hinstellen ab, steht es danach wieder da oder ist noch im Inventar, nie beides
([Sicherung](../vehicles.md)). Fällt es ins Leere, steht es danach am Spawn der Welt, ein leeres UFO nach fünf Sekunden über dem Leeren auch. Admins geben es mit `/give`.

**Aufruf:** `/vehicle` (kurz `/vh`), `/vehicle horn [kind]`; `/menu` unter Fahrzeuge · **Einstellen:** `vehicle.json`

- **Bedienung:** Rechtsklick mit dem Item auf einen Block stellt es hin, Boote auch direkt aufs Wasser (höchstens `maxCarsPerChunk` je Chunk), Rechtsklick auf
  das Fahrzeug steigt ein (der Erste fährt), Schleichen und Rechtsklick öffnet das Menü mit „Einpacken“, zwei Schläge bauen es ab, dann liegt es als Item da.
  Wer es hingestellt hat, dem gehört es, siehe [Besitzer](#besitzer-der-fahrzeuge).
- **Modelle:** Klassisch und Limousine (4 Plätze), Sportwagen, Kleinwagen, Raumauto und Kampfauto (2), Bus (6), dazu die Boote Rennboot (2), Motorboot (4) und
  Fischerboot (6), je 16 Farben und eine eigene Höchstgeschwindigkeit; das Raumauto fährt auf Mond und Mars 50 km/h. Das **Kampfauto** rammt ab 14 km/h Mobs,
  mit der Leertaste beißt es zu, die Hupe liegt dort nur in der Leiste: 5 Herzen Schaden bis etwa 2 Blöcke vor dem Auto, einmal pro Sekunde; gezähmte Tiere,
  Dorfbewohner und Spieler sind sicher.
- **Fahren:** W Gas, S Bremse und rückwärts, A/D lenken (Bedrock: Blickrichtung), Leertaste hupt (nicht im Kampfauto; eigene Hupen für Autos, Bus und Boote,
  sechs davon mit Pack als eigene Sounds), Shift steigt aus. Fährt Stufen von einem Block hoch, Tacho in der Actionbar, bremst an Wänden.
- **Leiste und Bordmenü:** wie bei allen Fahrzeugen, siehe [Bedienung](#bedienung-der-fahrzeuge). **Boote** schwimmen an der Oberfläche, fahren auf Wasser
  schnell und kriechen an Land; am Ufer bleiben sie stehen.
- **Aussehen:** ohne Pack aus Blöcken (Maße in `vehicle-models.json`), mit dem [Resource
  Pack](https://github.com/CyberDuckSpace/minecraft-cyberente-resource-pack) als genaues Modell, auch auf Bedrock (die [Lichter](../concepts/cars.md#lichter) sind
  dort seit Pack 4.1.1 aus); für Mods siehe [Autos und Mods](../concepts/cars.md).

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
Chat öffnet, dazu die Belegung je Fahrzeugart (gilt je Server oder Gruppe von `space`). Dasselbe steht im Bordmenü unter „Einstellen“.

**Bordmenü:** nur, was das Fahrzeug kann und was auf keiner Taste liegt: Reiseziel, Laderaum, Tiere, Mitfahrer (ein Klick lässt sie aussteigen), Einpacken. Von
außen mit Schleichen und Rechtsklick: Laderaum und Einpacken. Zweimal schlagen packt weiter ein.

**Reiseziel:** Die Nadel zeigt zum Ziel, wenn es in dieser Welt liegt, sonst in Fahrtrichtung. Autos, Boote und Flugzeuge haben sie nur mit einem Ziel. Darunter stehen die Welten
(nur Raumschiffe), die Basen und das Ziel in Worten, etwa „230 m nach Nordosten“.

**Kurz blind beim Reisen:** Über dem Himmel wird es erst eine halbe Sekunde dunkel, für alle an Bord, die das in `/settings` nicht ausgeschaltet haben. Solange fliegt das
Schiff weiter und wechselt dann mit allen zusammen die Welt. Bricht der Pilot vorher ab oder steigt aus, bleibt es mit den anderen hier. Dasselbe Dunkel kommt vor der Ankunft
in der Hauptstation, bei `/return` und `/worlds tp`; es gehört zu CyberEnte.

**Färben:** Rechtsklick mit Farbstoff, für alle, die es fahren dürfen. Verbraucht einen Farbstoff, nicht im Kreativmodus. Alle 16 Farben gehen.

**Hupen:** je Fahrzeugart eigene ([Befehle](../commands.md)). Sie bewegen sich mit dem Fahrzeug mit. Wer schon eine gewählt hatte, behält sie überall, bis er eine andere nimmt.

**Motoren:** Autos, Boote, Flugzeuge und Raumschiffe brummen leise, solange jemand fährt, mit der Geschwindigkeit etwas lauter und höher. Nach
fünf Sekunden im Stand ist Ruhe. Zu hören bis 16 Blöcke, immer nur die drei nächsten, viel leiser als jede Hupe. Jeder schaltet sie für sich ab:
`/settings`, Fahrzeug-Steuerung, „Motorgeräusche“. Ohne Resource-Pack haben Raumschiffe und Flugzeuge leise Minecraft-Geräusche, Autos und
Boote bleiben still. Mit einem Pack ohne diese Sounds bleibt es still; der Client schreibt je Sound einmal eine Warnung in sein Log.

## Besitzer der Fahrzeuge

Gilt für Autos, Boote, UFO, Raumschiffe und Flugzeuge. Ein Fahrzeug gehört dem, der es hinstellt. Nur er und seine Party fahren und färben es, packen es ein und öffnen den Laderaum. Übergeben heißt
einpacken und das Item weitergeben.

- **Frei für alle** ist es, wenn der Besitzer 30 Minuten nicht darin saß (egal auf welchem Platz) oder seit 30 Minuten nicht mehr auf dem Server ist, einstellbar in der
  [`config.json`](../configuration.md#besitzer-der-fahrzeuge). Es gehört dann dem Nächsten, der es fährt. Bis dahin bleibt es das des alten Besitzers, sobald er wieder da ist und die
  30 Minuten noch nicht um sind.
- Die Zeit läuft nach der Uhr weiter, auch in nicht geladenen Chunks und bei gestopptem Server.
- **Mitfahren** darf jeder, wenn jemand fährt oder der Besitzer drin sitzt. Fährt jemand aus der Party, bleibt es das Fahrzeug des Besitzers.
- **Party nur als Mitfahrer:** Mit `/party settings passengers on` fährt die Party bei den anderen nur noch mit: selbst fahren, färben, einpacken und öffnen darf dann nur der Besitzer.
- **Fremde** lesen beim Klick, wem es gehört und wann es frei wird.
- **Missionen:** Schwere Fracht nimmt der Frachter des Besitzers für ihn und seine Party mit.
- Mit `cyberente.vehicle.admin` darf man immer alles, das Fahrzeug behält dabei seinen Besitzer.
- Fahrzeuge aus der Zeit davor haben keinen Besitzer und sind frei. Hatte eins schon einen, beginnen seine 30 Minuten, wenn es das erste Mal wieder geladen wird.

## UFO

Craftbare fliegende Untertasse für vier Spieler ([Rezept](../recipes.md)), die wie ein Auto in der Welt bleibt, auch nach einem Neustart. Rechtsklick mit dem
Item auf einen Block stellt sie hin, Rechtsklick auf das UFO steigt ein (der Erste fliegt), Schleichen und Rechtsklick öffnet das Menü mit „Einpacken“, nach
zwei Schlägen liegt es als Item da.

**Aufruf:** Item craften, `/give <spieler> cyberente:ufo` · **Einstellen:** `config.json` (`ufo`)

- **Fliegen:** W/S, A/D, Leertaste hoch, Sprinten runter; Bedrock lenkt mit dem Blick. Shift steigt aus; in der Luft fallen Spieler und leeres UFO schnell und
  werden kurz vor dem Boden abgefangen, von Hand sinkt das UFO genauso. Über dem Leeren steht ein leeres UFO nach fünf Sekunden wieder am Spawn.
- **Reisen:** „Reiseziel“ in der Leiste oder ein Flug an den Rand des Himmels öffnet die Auswahl: Erde (Hauptwelt), Hauptstation (Lobby), Mond, Mars, je nach
  eingeschalteten Funktionen und vorhandenen Welten. Das UFO schießt mit allen Mitfliegern in den Himmel, wechselt die Welt und landet von selbst auf einem
  freien Landeplatz, auf der Erde am Spawn oder daneben; dort wird nichts gebaut. Noch einmal „Reiseziel“ bricht den Start ab.
- **Belegter Landeplatz:** Stehen dort ein Fahrzeug oder Spieler oder ist ein anderes Schiff dorthin unterwegs, nimmt das UFO einen freien Platz daneben. Ist
  keiner frei, bleibt es 5 Blöcke über dem, was dort steht, mehrere mit Abstand übereinander, und landet von selbst, sobald frei ist; jede Flugtaste gibt dem
  Piloten die Steuerung. Ein leeres Schiff sinkt nie auf Fahrzeuge oder Spieler, sondern fliegt auf freien Boden daneben.
- **Blitz und Traktorstrahl:** Linksklick des Piloten schießt höchstens zweimal pro Sekunde einen Blitz nach unten, der allen direkt darunter (bis 32 Blöcke
  tief, Radius 3,5) drei Herzen nimmt; Spielern nur, wenn PvP erlaubt ist. Alles andere liegt in der [Leiste](#bedienung-der-fahrzeuge).
- **Strahl halten** zieht alle unter dem UFO hoch (32 Blöcke tief, 3,5 Blöcke um die Mitte, 5 Blöcke pro Sekunde; der Name in der Leiste zeigt, wie viele
  erfasst sind), bis sie ganz drin sind: Spieler auf einen freien Platz, bis zu sechs Tiere und andere Mobs (`maxAnimalsInUfo`) in den Platz für Tiere, zahme
  nur vom Besitzer und nicht in der Lobby. Ohne freien Platz hängen sie direkt darunter.
- **Tiere absetzen:** in der Leiste das letzte, im Bordmenü jedes einzeln, dort auch ins Inventar; nicht aus mehr als 32 Blöcken Höhe, in Wände, Lava, Feuer
  oder die Leere und nicht in der Lobby. Ein Tier ist an Bord oder als Item ein vollständiges Abbild (Name, Farbe, Alter, Besitzer, Leben); das Item setzt es
  mit Rechtsklick auf den Boden genau einmal wieder ab.
- **Loslassen** hält alle auf ihrer Höhe fest, sie fliegen mit. **Kurz klicken** lässt sie los. **Bedrock**: der Strahl zieht mit jedem Tippen hoch, hält
  fest, lässt los.
- **Befehle:** Alles geht auch mit `/vehicle` (Menü des Schiffs) und einzelnen [Befehlen](../commands.md).
- **Speichern:** Tiere im UFO sind im `Marker` gespeichert und überstehen Neustart, Reise, Ausschalten und Einpacken.
- **Hupe:** eine der Raumschiffe, gewählt im Bordmenü oder mit `/vehicle horn`.
- **Sinken:** Losgelassene sinken ohne Schaden, der langsame Fall endet bei Spielern höchstens drei Sekunden nach der Landung.
- **Verschont:** Nicht getroffen und gezogen werden Mitflieger, Zuschauer, Unsichtbare (`/vanish`), fliegende Spieler, Unverwundbare, Missionsleiter und
  Bosse. In der Lobby zieht der Strahl, der Blitz trifft dort niemanden.
- **Aussehen:** Ein leuchtender blauer Streifen zeigt dem Piloten, wo vorne ist. Mit Resource Pack eigenes Modell, sonst Block-Displays, auf Bedrock über
  Geyser; im Inventar ohne Pack ein Netherstern.

## Raumschiffe

Vier weitere Schiffe neben dem UFO, aus dem Shop oder von der Werkbank ([Rezepte](../recipes.md)); OPs geben sie mit `/give`. [Leiste und
Bordmenü](#bedienung-der-fahrzeuge) wie beim UFO, je nach Schiff mit Plätzen für Tiere, Laderaum oder Raketen. Hinstellen, Einsteigen, Steuerung,
Reiseauswahl, Landen, Aussteigen und Sinken wie beim UFO.

**Aufruf:** Item craften, `/give <spieler> cyberente:ship_scout`, `ship_rescue`, `ship_freighter`, `ship_fighter` · **Einstellen:** `config.json` (`ships`)

- **Späher:** 1 Platz, 117 km/h.
- **Rettungsschiff:** 6 Plätze, 58 km/h, vier Plätze für Tiere: Rechtsklick des Piloten nimmt Tiere unter dem Schiff mit (aus der Luft 3,5 Blöcke um die Mitte
  und bis 10 Blöcke tief, am Boden 6 Blöcke rundum), zahme nur vom Besitzer, dazu Gerettete aus Missionen. Ist das Schiff mehr als 16 Blöcke weiter gelandet,
  lässt der nächste Rechtsklick alle heraus, das Bordmenü auch einzeln oder als Item (Gerettete nicht). In der Lobby steigen keine Tiere ein.
- **Frachter:** 2 Plätze, 39 km/h, Laderaum mit 54 Plätzen: Rechtsklick des Piloten, `/vehicle cargo` auf jedem Platz, von außen im Menü (Schleichen und
  Rechtsklick). Eingepackt behält er seine Ladung; über 32 KB Daten (viele volle Shulkerkisten) muss erst etwas heraus, und Schiffe mit Ladung passen nicht in
  den Laderaum.
- **Jäger:** 2 Plätze, 84 km/h, Linksklick schießt bis 40 Blöcke weit nach vorne (vier Herzen, 2,5 Schüsse pro Sekunde), dorthin, wohin der Pilot schaut,
  höchstens 60 Grad zur Seite. Mit `rockets` schießt er dazu Raketen. Beides trifft auch Spieler, wen und wo: [Raketen und
  Laser](#raketen-und-laser-des-jägers).
- **Ladung:** Tiere und Items stehen im Schiff in der Welt oder im eingepackten Item, nie in beiden; sie überstehen Neustart, Reise und Einpacken. Ein Schiff
  mit Ladung, das als Item herumliegt, verschwindet, verbrennt und explodiert nicht.
- **Aussehen:** Farbstoff färbt jedes Raumschiff, auch das UFO. Mit Resource Pack eigene Modelle, sonst Block-Displays gleicher Form, auf Bedrock über Geyser.

## Raketen und Laser des Jägers

Raketen gibt es mit eingeschaltetem `rockets`. Der Pilot wählt sie in der Leiste (überall auch `/vehicle rocket`) schießt eine dorthin,
wohin er schaut, höchstens 60 Grad zur Seite, alle zwei Sekunden. Jede kostet eine Rakete aus seinem Inventar ([Rezept](../recipes.md), Shop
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

Mit dem Schalter `planes`. Vier Modelle in 16 Farben, vom Shop auf dem Mond oder der [Werkbank](../recipes.md). Alles, was hier nicht steht, ist wie bei den Raumschiffen:
Hinstellen, Einpacken, Besitzer, Färben, Bordmenü.

| | Plätze | Tempo | Dazu |
|---|---|---|---|
| Sportflugzeug | 1 | 130 km/h | – |
| Reiseflugzeug | 7 | 84 km/h | – |
| Frachtflugzeug | 3 | 65 km/h | Laderaum, Boxen, schwere Fracht und Traktorstrahl wie der Frachter, mit 8 statt 12 Plätzen für Tiere und Spieler, ohne Laser |
| Kampfflugzeug | 2 | 104 km/h | Laser und Raketen wie der [Jäger](#raketen-und-laser-des-jägers) |

- **Wo:** in jeder Welt, auch auf Mond und Mars, nie von einer Welt in die andere. Ganz oben steigen sie nicht weiter.
- **Einfach wie das UFO** (Standard): senkrecht hoch und runter, ohne Taste schweben.
- **Mit Anlauf** (`/settings`, Fahrzeug-Steuerung, „Flugzeug starten“, gilt je Server oder Gruppe von `settings`): Vorwärts beschleunigt, ab 43 km/h hebt Springen ab; dafür reichen 9 bis 18 Blöcke.
  Ohne Gas gleitet es, unter 43 km/h sinkt es, höchstens 7 Blöcke je Sekunde. Sprinten sinkt, Rückwärts bremst, am Boden rollt es damit zurück. Die Actionbar sagt, was gerade geht.
- **Startbahn:** Mit Anlauf zeigt die Actionbar ab 300 Blöcken Pfeil und Entfernung zum nächsten Ende der Startbahn der Hauptstation. Zu allen Basen führt `/bases`.
- **Sicher:** An einer Wand bleibt es stehen und sinkt. Vor der Weltgrenze hält es an, vor ungeladenen Chunks wartet es und fliegt dann weiter. Es geht nie kaputt, und niemand
  wird verletzt. Steigt der Pilot aus oder verlässt er den Server, landet es von selbst, über dem Leeren kommt es an den Spawn.

## Panzerwagen

Mit eingeschaltetem `armoredCar`: ein Auto mit zwei Plätzen, langsamer als alle anderen (29 km/h), aus dem Shop auf dem Mars oder von der [Werkbank](../recipes.md). Farben, Hupe, Bordmenü und Besitzer wie
bei jedem Auto.

- **Linksklick** schießt einen Laser aus dem Turm: 60 Blöcke weit, zweieinhalb Herzen, alle 0,7 Sekunden, also schwächer als beim Jäger. **Rechtsklick** schießt eine Rakete aus dem
  Inventar, nur mit `rockets`. Gehupt wird mit der Leertaste. Auf Bedrock tippt man in der Leiste.
- **Turm:** Er folgt dem Blick des Fahrers rundum, höchstens 180 Grad pro Sekunde, die Kanone dazu je 45 Grad hoch und runter. Laser und Raketen gehen dorthin, wohin der Turm
  gerade zeigt, auch wenn er sich noch dreht. Ohne Fahrer bleibt er stehen. Alle auf Java sehen ihn sich drehen, auch ohne Resource Pack; auf Bedrock zeigt das Modell immer nach
  vorne, nur der Schuss folgt.
- Getroffen wird nach denselben Regeln wie beim [Jäger](#raketen-und-laser-des-jägers), nie in geschützten Gebieten.
- **Schutz:** Bei allen, die drin sitzen, kommt nur die Hälfte des Schadens an. Hunger, Ertrinken, Gift und der Sturz ins Leere wirken ganz.
- **Abbauen** braucht fünf Schläge hintereinander statt zwei.

Werte in der [`combat.json`](../configuration.md#kampf-sachen), das Tempo in der [`vehicle.json`](../configuration.md#vehiclejson).

## Frachtboxen und Traktorstrahl

Zwei Größen mit eigenem Inhalt statt Verladekisten und losem Laderaum: aufstellen, öffnen, mit dem Gravitationslaser bewegen, leer wieder einpacken; nur der
Besitzer und seine Party.

Zwei Schalter, die man einzeln einschaltet: `cargoBoxes` (braucht `storage`) und `tractorBeam`.

| | UFO | Rettungsschiff | Frachter |
|---|---|---|---|
| Boxen | 1 kleine | 2 kleine | 4, auch große (ebenso das Frachtflugzeug) |
| Tiere und Spieler zusammen | 4 Plätze und 6 Tiere wie bisher, mit `tractorBeam` zusammen begrenzt | 8 | 12 |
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
  sind Werte des Schiffs (`BeamPower`) und [steigen mit seiner Stufe](combat.md#waffen-und-strahlen-aufrüsten).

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
- **Bestzeiten:** beste Runde je Spieler und fertigem Kurs, Tabelle `space_race_times`, je Server oder Gruppe von `space` (siehe [Daten je Server](../configuration.md#daten-je-server)). In der Lobby hängen sie in der Rennecke im
  Südosten, die nur entsteht, wo niemand etwas gebaut hat.
