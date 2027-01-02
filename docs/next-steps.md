# Offene Prüfungen

**Stand:** Space 3.1.0 ist fertig. Der Space-Server wurde am 2026-12-31 zurückgesetzt, dort ist alles eingeschaltet. Hier steht nur, was offen ist; was wie geprüft wurde, steht im
[Archiv](../archive/2026-12-29/notes/next-steps.md), Reihenfolge und Entscheidungen im Hauptrepo unter
[concepts/space.md](https://github.com/CyberDuckSpace/minecraft-cyberente/blob/master/docs/concepts/space.md).

## Gilt für alles

- **Echte Clients:** Aussehen, Klang und Gefühl prüft der User beim Spielen, Java und Bedrock, mit und ohne Pack. Unten stehen nur die besonderen Stellen.
- **Folia:** Die Servertests laufen dort auch mit simulierten Spielern ([was fehlt](folia.md#servertests)). Offen ist alles mit echten Clients.
- **Zwei Server** mit derselben Datenbank und ein Wechsel zwischen ihnen: offen bei Missionen, Party, schwerer Fracht, Lager, Auktionshaus, Ankauf und Aufrüsten.
  Dazu [Daten je Server](configuration/database.md#daten-je-server) (ADR-074): getrennt und in einer Gruppe, Wechsel der Gruppe mit Kopie, ein abgelaufenes Angebot aus einer geteilten Bank kommt ins Lager seines Servers.
- Preise, Stärken und Zeitlimits (20 und 30 Minuten) sind Vorschläge.

## Fahrzeuge

- **UFO und Raumschiffe:** Flug von Hand, Neigung, Höhe auf Bedrock (`BEDROCK_Y_OFFSET` in `scripts/generate_ufo.py` und `scripts/generate_ships.py` im Pack), Laderaum und Werkzeuge
  auf Bedrock, Plätze 2 bis 6 mehrmals antippen, Welten mit eigenem Inventar. Folia: Reise, Traktorstrahl, Laderaum.
- **Flugzeuge** (`planes`): beide Steuerungen, Stufen und Startbahn, Wände, Weltgrenze, 130 km/h in neuem Gelände, Aussteigen in der Luft, Fracht und Boxen, Treffer in geschützten Gebieten.
- **Raketen:** Neigung auf Bedrock, Treffer aus schneller Fahrt und mit Verzögerung, geschützte Gebiete auf Mond und Mars, Schutz-Plugins, Kauf im Shop, `/vanish`.
- **Panzerwagen** (`armoredCar`): Blick, Drehen des Turms (mit Pack, ohne, mit Mod), Zielen und Raketen während der Fahrt.
- **Turm auf Bedrock** ([Technik](vehicles.md#turm-auf-bedrock)), am Gerät mit neuem Pack:
  1. Im Stand einmal rundum schauen: Turm folgt in die richtige Richtung, auch hinten herum, ohne Ruckeln oder Flackern.
  2. Hoch und runter schauen: Nur die Kanone hebt und senkt sich. Der Laser kommt aus der Mündung.
  3. Beim Fahren durch Kurven: Turm bleibt auf dem Ziel, zittert nicht gegen das Auto.
  4. Ein zweiter Bedrock-Spieler sieht dasselbe, auch wenn er erst später dazukommt. Nach dem Aussteigen bleibt der Turm stehen.
  5. Mit dem alten Pack zeigt er nach vorne.
- **Frachtboxen und Strahl** (`cargoBoxes`, `tractorBeam`): tragen, einladen, Strahl aller drei Schiffe, ausladen am Boden und in der Luft, Auftrag bis zum Lohn, aufgegeben und mit abgelaufener Zeit (Box im Laser, an Bord, Schiff eingepackt),
  alte Verladekisten mit Inhalt und Auftrag, zwei Spieler an einer Box, Schiff mit Boxen auf dem anderen Server, `kill -9` beim Einladen, Ausschalten mit stehenden Boxen.
- **Autos und Boote:** Klickflächen, Sitz des Fahrers und schräge Teile auf Bedrock, Maul des Kampfautos, Fahren und Zubeißen auf Folia; Boote in Kurven, Wasserfällen und Strömung;
  Raumauto bei 100 km/h auf unebenem Gelände.
- **Lichter auf Bedrock:** ob das Modell den Zustand liest (`q.skin_id`, [Lichter](vehicles.md#lichter-auf-bedrock)), Lichtkegel, Schein, Bremslichter am Tag, Auspuff, Flamme, Felgen von außen.
- **Kampfauto als eigene Entity** (`bedrockCars`, [Anleitung](configuration/vehicles.md#kampfauto-auf-bedrock)): nur am Gerät: Höhe, Sitz, Lenkung, Räder, Lichter, Auspuff, Antippen, Ruckeln. Danach
  entscheiden, ob die anderen Fahrzeuge folgen.
- **Autorennen** (`races`), nichts davon mit Fahrern geprüft: Einschalten im Betrieb und nach Neustart (Rennwelt, Turbo und die Rennecke), allein und zu zweit, Countdown, Tore, rückwärts, Aussteigen,
  `/game race reset`, Rückweg, alle vier Strecken; Einsatz mit Absage, Verlassen und Serverstopp mitten im Rennen; nach Trennen, `/kill` und Teleport sind Platz, Items und Fahrzeug wie vorher.

## Welten und Stationen

- **Mond:** Zugänge der Station, Gelände und Biome, Flug, Krater und Schaden der Meteoroiden, Laser setzen und schießen, Höhe von Kuhhelm und Laser-Kopf auf Bedrock
  (`generate_cow_helmet.py`, `generate_laser_head.py` im Pack). Strukturen: `/locate structure cyberente:moon_*`, Höhe, Drehung, Beute, keine an der Station.
- **Erde, Nether, End:** wie lange das Anlegen den Server anhält, Lage der Stationen, Drache an der Kuppel, Portale.
- **Quakenburg** (`duckTown`): Aussehen im Spiel, Lage auf der Erde der Live-Server, Straße bei steilem Gelände und Wasser, wie stark das Suchen und Bauen den Server
  bremst, Neustart mitten im Bau, Folia.
- **Enten in Quakenburg:** Sitz von Körper, Kleidung und Zeichen, Gang, Ecken, Einstieg ins Wasser und Treppen der Brücken, Höhe von Name und Zeichen, Lautstärke des Quakens, Huhn
  ohne Pack, Tempo der Führung. Auf Bedrock mit neuem Pack: Antippen, Höhe über dem Boden, Ruckeln beim Laufen und Drehen, Farben, Helligkeit und Drehen der Zeichen, Höhe des Namens. Klicks, Menüs und Führung spielt der Servertest mit Spielern ohne Client durch.
- **Küken in Quakenburg** (Java und Bedrock, mit Pack 7.0.0 und ohne): ob die Reihe ruhig läuft, um Ecken, über Brückenstufen, vom Steg ins Wasser und heraus; wie es aussieht, wenn die Mutter umkehrt und
  sie Platz machen; Abstand und Größe; ob sie nachts gut um sie herum sitzen; Auftauchen am Rand der Sicht; Treffen beim Klicken und Antippen; Höhe und Lautstärke des Piepsens; auf Bedrock
  Ruckeln und Höhe über Boden und Wasser; ohne Pack, ob die Küken des Spiels mitkommen.
- **Teichbahn, Bestzeiten, Bank-Ente:** Aussehen und Ruckeln der Gondel, Sitzhöhe, Loren und Antippen auf Bedrock, Platz und Lesbarkeit der Tafel am Steg, Nachrüsten auf dem Live-Server.
  Der Servertest fährt mit Spielern ohne Client.
- **Missionen in Quakenburg:** Zeitlimit im Teichrennen auf Java und Bedrock (Boot, Brücken, Seerosen), mehrere Boote am Steg, Glitzerfedern und Rauch auf Bedrock, Waren, Klick auf die Enten. Der Servertest spielt Pakete, Federn, Reparatur und eine Runde ohne Client durch.
- **Werkstatt und Erfindungen:** Schirm und Entchen in der Hand und in der Welt auf Java und Bedrock, Stiefel am Körper (auf Java gefärbtes Leder), Entchen auf Treppen und im Wasser, Antippen auf
  Bedrock, Tempo der Stiefel auf Bedrock, Bank zwischen Werkbank und Kessel. Der Servertest spielt die Erfindungen ohne Client durch.
- **Leben auf Mond und Mars:** Laser der Plünderer (ausweichen, Deckung), Schwierigkeit allein und zu mehreren, Schauer, Zucht, Tiere und Kühe im Rettungsschiff,
  Rettungsmission mit `meteorShowers` und `moonMonsters`.
- **Verdania:** Dauer des Anlegens, Sitz der leuchtenden Teile auf Bedrock (Hirsch, liegende Tiere), Laser der Wilderer, Tiere zu Fuß und im Rettungsschiff, Lager im dichten Dschungel.
- **Lucky-Block-Inseln** (`luckyIslands`): Aussehen und Abstand der Inseln, Aussehen und Licht des Lucky Blocks auf Java und Bedrock (Pack 7.0.0), Symbol und Setzen auf Bedrock, Felix in der Spielecke
  (Platz, Skin), jedes Ergebnis einmal auf seine Stärke, ob man mit dem Material wirklich zur nächsten Insel kommt, Fallen mit echtem Client, Bett, Endertruhe und Portal, mehrere
  Spieler auf einer Insel. Folia: Tod und Rückkehr.
- **Space Station:** als Hauptwelt auf dem Live-Server, Schutz und Zurückschleudern mit echten Clients, Folia, Welt aus der `bukkit.yml`.
- **Hallen und äußerer Ring:** Aussehen, Licht und Schrift an den Wänden auf Java und Bedrock (Größe, Lesbarkeit, alte Schilder weg), Wege zu Fuß mit echten Clients, Ruckeln beim Bauen auf dem Live-Server, Anflug auf die äußeren Landeplätze, wenn innen alles besetzt ist.
- **Luft:** Craften des Lufterzeugers; auf Folia ist nur ohne Spieler geprüft.
- **Basen:** Betten, Welten der Live-Server, viele neue Chunks auf einmal, zwei Spieler an einer Kiste, Nadel des Kompasses auf Mond und Mars.
- **Admin-Modus und eigene Basen** (`/build`, `/bases admin`): auf Folia, mit echten Clients (Kreativ-Inventar, Partikel der Ecken), Weltwechsel zwischen den Live-Servern, Figuren nach einem Neustart.
- **Menü der Basen** (`/bases <base>`, Java als Dialog, Kiste und Chat, Bedrock als Formular): ob die Texte umbrechen und passen, Knopf für Kompass, Warp und Angebot, Zurück zur Liste, Vorschläge beim Tippen von `/bases quakenburg …` und `/base`.
- **Wachen** (`guards`, `safeZones`): Drehung beim Zielen, enge Räume, viele Monster zugleich, Chunk entladen, Neustart.
- **Lager und Stationskiste:** Ziehen und Doppelklick, Kicken; Lagerräume, Reihen, Seiten und Stationskiste (`stationChest`) sind nicht mit Spielern geprüft.

## Missionen und Kampf

- **Missionen:** wie schwer die Kämpfe sind, Gefangene auf steilem Gelände, über Gräben und im echten Rettungsschiff, zwei Spieler am selben Lager, zwei Herden zugleich, Tageswechsel, Menüs als Chat,
  Abbau mit hohem Ping, Kühe an der Leine, ob das unsichtbare Leucht-Tier auf Bedrock wirklich fehlt.
- **Party:** Mondkühe und Signalkette zu mehreren, Ausfall der Datenbank mittendrin, Wechsel des Servers während der Mission.
- **Schwere Fracht:** Höhe des Modells auf Bedrock, wie flüssig es sich bewegt, drei Laser am Satelliten, zerstörter Frachter, Grenze von 30 Minuten, feste Plätze in `missions.json`, Kauf im Shop.
- **Waffen:** Haltung und Strahl, wie flüssig das Monster folgt, Schutz-Plugins, Kauf im Shop.
- **Kampf-Sachen** (`combatGear`): Schild, Med-Kit und Ration auf Bedrock.

## Anzug, Werkzeug und Handel

- **Akku und Abnutzung** (`battery`): Verbrauch und Preise im Spielgefühl, Balken und Wippen in der Hand, Ladepad und Energiezelle auf Bedrock (Aussehen, Antippen), Reparieren an der Bank mit echten
  Coins im Fenster und als Liste, Funken des Pads, Pad im Boden schon stehender Stationen (CyberEnte-Server, wenn der User `battery` dort freigibt).
- **Raumanzug:** Tempo beim Abbauen (auch Mondkristall-Erz und Bedrock), Craften an Werkbank und Crafter, Rezeptbuch, Aussehen beim Laden des Packs.
- **Module und Kampfanzug:** Jetpack und Sprungdüsen, Scanner auf Bedrock, Fenster der Bank, eingebaute Module verbessern (volles Inventar, voller Rucksack, Doppelklick), Absturz und
  Datenbank-Ausfall beim Kauf, zwei Spieler an einer Bank.
- **Upgrade-Bank in jeder Hauptstation:** Aussehen der sechs Bänke auf Java und Bedrock, ob sie auf dem Live-Server mit Pack 6.3.0 umgestellt sind (`BenchPack`).
- **Aufrüsten** (`upgrades`): Fenster und Liste, beladenes Schiff, Strahl mit 80 Blöcken, großes Monster halten und schleudern (32 Blöcke, Grenze einer Region), Fracht mit Kraft 3, Absturz und
  Datenbank-Ausfall beim Kauf.
- **Bohrer und Mining-Laser** (`miningTools`): in und am Rand geschützter Zonen, Tempo auf Bedrock, Halten und Tippen, Fläche an Wand, Boden und Decke, Erze der Planeten mit Glück,
  Verbessern an der Bank.
- **Shop:** `/npc create` und `/npc set` mit Vorschlägen, Menü beim Schleichen, Nova und Vega dicht nebeneinander, Nebenbasis mit eigenem Angebot, wie lange Missionen wirklich dauern.
- **Ankauf, `stationShops`, `ownGear`**, nichts davon mit Spielern geprüft: Fenster schließen, Tod (mit und ohne `keepInventory`, Kopf), Weltwechsel, Verlassen, Absturz und Stopp mit Sachen
  im Fenster und an der Maus, volles Inventar, Datenbank-Ausfall.
- **Auktionshaus und Aufträge:** Fenster mit vielen Knöpfen, Eingabe von Preis, Zeit und Lohn, Fliegen mit Fracht.

## Weiteres

- **Flaggen:** Modell auf Bedrock, Abbauen per Tippen, ob es sich mit `flagWind` weich dreht.
- **Seitenleiste:** Bedrock.
- **Schalter:** Menüknopf beim Umschalten.
- **Brote und Cola** (`snacks`): alte Items aus der Zeit von CyberEnte stapeln mit neuen und lassen sich weiter verarbeiten.
- **Zeichen über den NPCs** (Pack 7.1.0): auch über Bank und Auktionator: Höhe über Name und Beschreibung, Helligkeit und Größe auf Java und Bedrock, Abstand zum Dach der Pavillons auf der Erde.
- **Spielecke:** Aussehen, Abstand der drei Figuren und Schrift auf Java und Bedrock, Skins von Tilda und Turbo (Pack 7.0.0), `/game` als Fenster auf Bedrock, Nachrüsten in der Station des Live-Servers.
- **Zufallsrezepte:** Anzeige im Rezeptbuch und im Ergebnisfeld auf Bedrock, Craften daraus, Shift-Klick mit hohem Ping; ein offenes Fenster am Montag um 4 Uhr; Bett von Hand setzen und darin schlafen, auch auf
  Folia; erster Spawn in neuem Gelände. Alles andere spielt der Servertest mit Spielern ohne Client durch.

## Bekannte Grenzen

- **`/player` im Admin-Modus:** Ein anderer Admin sieht und ändert damit das Admin-Inventar, nicht die weggelegten Sachen.
- Stürzt der Server genau beim Weltwechsel ab, kann ein Raumschiff samt Ladung doppelt sein oder fehlen, wie bei Vanilla-Portalen: Beide Welten werden einzeln gespeichert.
- `/warp` meldet „kein freier Platz“, wenn die Chunks am Ziel genau dann entladen werden (10 Sekunden, nachdem der Letzte weg ist); beim nächsten Versuch geht es. Das liegt an `Arrival` in
  CyberEnte und gilt für alle Warps.
- Eine fertige Station oder Stadt baut Space nicht um, nur einzelne Teile kommen dazu, wo noch alles wie gebaut ist. Früher Gebautes in geschützten Zonen baut nur ein Admin mit `/build` ab.
- Items für einen Spieler legen andere Teile mit `StorageService.put` in sein Lager, auch wenn er offline ist.
