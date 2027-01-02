# Fahrzeuge

[Alle Funktionen](../features.md) · Einstellen: [Fahrzeuge](../configuration/vehicles.md) · Für Entwickler: [Technik](../vehicles.md)

Was für alle gilt, dazu Autos, Boote und Panzerwagen. Eigene Seiten: [UFO, Raumschiffe und Flugzeuge](ships.md), [Autorennen](races.md), [Bordwaffen](combat.md#bordwaffen).

## Hinstellen und einpacken

| | |
|---|---|
| Hinstellen | Rechtsklick mit dem Item auf einen Block, Boote auch aufs Wasser |
| Einsteigen | Rechtsklick; der Erste fährt. Shift steigt aus |
| Menü mit „Einpacken“ | Schleichen und Rechtsklick |
| Abbauen | zwei Schläge, es liegt dann als Item da (Panzerwagen fünf) |
| Färben | Rechtsklick mit einem von 16 Farbstoffen, für alle, die es fahren dürfen; eingepackt bei [Professor Zahnrad](duck-town.md#werkstatt) |

- Ein Fahrzeug bleibt in der Welt, auch nach einem Neustart. Nach einem Absturz steht es da oder ist noch im Inventar, nie beides.
- **Platz belegt?** Es kommt auf den nächsten freien daneben, höchstens zehn Blöcke weiter und nie hinter eine Wand; sonst bleibt es im Inventar.
- **Fällt es ins Leere,** steht es danach am Spawn der Welt.

## Autos und Boote

**Aufruf:** `/vehicle` (kurz `/vh`), `/vehicle horn [kind]`, `/menu` unter Fahrzeuge. Items aus dem Shop, von der [Werkbank](../recipes.md) oder mit `/give`.

- **Modelle:** Klassisch und Limousine (4 Plätze), Sportwagen, Kleinwagen, Raumauto und Kampfauto (2), Bus (6), Rennboot (2), Motorboot (4), Fischerboot (6). Das Entenboot gibt es nur [auf dem Teich von Quakenburg](duck-town.md#teichrennen). Jedes hat seine
  eigene [Höchstgeschwindigkeit](../configuration/vehicles.md#vehiclejson), das Raumauto ist auf Mond und Mars schneller.
- **Fahren:** W Gas, S Bremse und rückwärts, A/D lenken (Bedrock: Blickrichtung), Leertaste hupt. Es fährt Stufen von einem Block hoch und bremst an Wänden.
- **Boote** schwimmen an der Oberfläche, sind auf Wasser schnell und kriechen an Land; am Ufer bleiben sie stehen.
- **Kampfauto:** rammt ab 14 km/h Mobs. Die Leertaste beißt zu, einmal pro Sekunde 5 Herzen bis etwa 2 Blöcke vor dem Auto; die Hupe liegt nur in der Leiste. Gezähmte Tiere,
  Dorfbewohner und Spieler sind sicher.
- **Aussehen:** ohne Pack aus Blöcken, mit [Resource Pack](https://github.com/CyberDuckSpace/minecraft-cyberente-resource-pack) als genaues Modell, auch auf Bedrock. Was wer sieht:
  [Autos und Mods](../vehicles.md#wer-was-sieht).

## Panzerwagen

Mit `armoredCar`: ein Auto mit zwei Plätzen, langsamer als alle anderen, aus dem Shop oder von der [Werkbank](../recipes.md).

- **Linksklick** schießt einen Laser aus dem Turm, **Rechtsklick** eine Rakete ([Werte und Regeln](combat.md#bordwaffen)). Auf Bedrock tippt man in der Leiste.
- **Turm:** folgt dem Blick des Fahrers rundum, höchstens 180 Grad pro Sekunde, die Kanone je 45 Grad hoch und runter. Geschossen wird dorthin, wohin er gerade zeigt. Ohne
  Fahrer bleibt er stehen. Auf Java dreht er sich auch ohne Resource Pack, auf Bedrock mit einem aktuellen; ein älteres zeigt ihn dort
  immer nach vorne, nur der Schuss folgt.
- **Schutz:** Bei allen, die drin sitzen, kommt nur die Hälfte des Schadens an. Hunger, Ertrinken, Gift und der Sturz ins Leere wirken ganz.
- Schutz, Schläge zum Abbauen und Schaden des Lasers: [`combat.json`](../configuration/equipment.md#kampf-sachen).

## Bedienung

Wer fährt, sieht in der Leiste Bilder von dem, was das Fahrzeug kann:

| | Java | Bedrock |
|---|---|---|
| Wählen | Mausrad, Zahlentaste | – |
| Benutzen | Rechtsklick | Bild antippen, wirkt sofort |
| Bordmenü | F oder Bild | Bild |
| Eigenes Item, zum Beispiel Essen | Platz 9 | Platz 9 |

Die Bilder sind nur Anzeige, das Inventar ändert sich nie. Solange ein anderes Fenster offen ist, sieht man seine echten Items. In der Actionbar steht das Tempo, beim
Fliegen auch die Höhe.

- **Einstellen:** In `/settings` unter Fahrzeug-Steuerung wählt jeder die Leiste (Standard) oder ein einziges Bild, das das Bordmenü als Inventar, Formular oder im Chat öffnet,
  dazu die Belegung je Fahrzeugart. Dasselbe steht im Bordmenü unter „Einstellen“. Es gilt je Server oder Gruppe von `space`.
- **Bordmenü:** nur, was auf keiner Taste liegt: Reiseziel, Laderaum, Tiere, Mitfahrer (ein Klick lässt sie aussteigen), Einpacken. Von außen: Laderaum und Einpacken.
- **Reiseziel:** Die Nadel zeigt zum Ziel, wenn es in dieser Welt liegt, sonst zur Hauptbasis. Autos, Boote und Flugzeuge haben sie nur, wo es eins von beiden gibt. Zur Wahl stehen
  Welten (nur Raumschiffe) und Basen, das Ziel steht auch in Worten da, etwa „230 m nach Nordosten“.
- **Hupen:** je Fahrzeugart eigene ([Befehle](../commands.md)). Eine gewählte gilt überall, bis man eine andere nimmt.
- **Motoren** brummen leise, solange jemand fährt, und nach fünf Sekunden im Stand nicht mehr. Zu hören bis 16 Blöcke, nur die drei nächsten. Jeder schaltet sie für sich ab:
  `/settings`, Fahrzeug-Steuerung, „Motorgeräusche“. Ohne Resource Pack haben Raumschiffe und Flugzeuge Minecraft-Geräusche, Autos und Boote bleiben still. Mit einem Pack
  ohne diese Sounds bleibt es still; der Client schreibt je Sound einmal eine Warnung in sein Log.

## Besitzer

Ein Fahrzeug gehört dem, der es hinstellt. Nur er und seine Party fahren und färben es, packen es ein und öffnen den Laderaum. Übergeben heißt einpacken und das Item
weitergeben.

- **Frei für alle** ist es, wenn der Besitzer 30 Minuten nicht darin saß (egal auf welchem Platz) oder seit 30 Minuten nicht mehr auf dem Server ist
  ([einstellbar](../configuration/vehicles.md#besitzer)). Es gehört dann dem Nächsten, der es fährt. Die Zeit läuft nach der Uhr, auch in nicht geladenen Chunks und bei
  gestopptem Server.
- **Mitfahren** darf jeder, wenn jemand fährt oder der Besitzer drin sitzt. Fährt jemand aus der Party, bleibt es das Fahrzeug des Besitzers.
- **Party nur als Mitfahrer:** Mit `/party settings passengers on` fährt die Party bei den anderen nur noch mit.
- **Fremde** lesen beim Klick, wem es gehört und wann es frei wird.
- **Missionen:** Schwere Fracht nimmt der Frachter des Besitzers für ihn und seine Party mit.
- Mit `cyberente.vehicle.admin` darf man immer alles, das Fahrzeug behält dabei seinen Besitzer. Fahrzeuge ohne Besitzer sind frei.
