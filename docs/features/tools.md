# Werkzeug, Stufen und Akku

[Alle Funktionen](../features.md) · [Waffen](combat.md) · [Raumanzug](suit.md)

## Bohrer und Mining-Laser

Mit `miningTools`, aus dem Shop oder von der [Werkbank](../recipes.md). Beide zerbrechen nie, mit `battery` haben sie [Akku und Abnutzung](#akku-und-abnutzung).

| | Java | Bedrock |
|---|---|---|
| Bohrer | Linksklick halten, wie eine Spitzhacke | wie eine Spitzhacke |
| Mining-Laser | Rechtsklick halten | Tippen oder Klicken schaltet ihn an, noch einmal aus. Findet er 2 Sekunden nichts, geht er von selbst aus |
| Nur ein Block | Schleichen | Schleichen |

- **Wie eine Spitzhacke:** Der Bohrer gräbt so schnell und so hartes Gestein wie eine aus Eisen, der Laser wie eine aus Diamant. Erde, Sand und Schnee gehen genauso schnell, Holz und
  anderes dauert wie mit der Hand.
- **Laser:** Der Block bekommt Risse, die Beute fällt beim Block. Zwischen zwei Blöcken macht er eine Viertelsekunde Pause. Tiere und Monster sind ihm nicht im Weg und nehmen keinen
  Schaden. Auf Java gräbt er mit Linksklick auch wie eine Spitzhacke.
- **Fläche:** liegt in der Ebene der getroffenen Seite. Mit weg kommen nur Gestein und Erde, die nicht härter sind als der getroffene Block und etwas fallen lassen; Erze der Planeten
  zählen als so hart wie Eisenerz in Tiefenschiefer.
- **Glück** wirkt auch bei Mondkristall, Marserz und Leuchtharz, anders als die Verzauberung auf Spitzhacken.
- **Schutz:** Jeder einzelne Block läuft durch ein eigenes `BlockBreakEvent` des Spielers. Geschützte Zonen, Space Station, Rennwelt, Ziele von Missionen, Schutz-Plugins, Spawn-Schutz und Weltgrenze
  gelten wie von Hand.
- **Nie:** Bedrock und anderes Unzerstörbares, Kisten und alle Blöcke mit eigenen Daten (Öfen, Schilder, Banner …), Luftleitungen, Ladepads, Upgrade-Bank, Verladekisten, Frachtboxen,
  Fahrzeuge.
- **Folia:** Der Laser reicht nur bis zum Rand der eigenen Region.
- **Ohne Resource Pack** sieht der Bohrer aus wie eine Eisenspitzhacke, der Laser wie eine Böenrute.
- **Bewegung (mit Resource Pack):** Der Bohrkopf dreht sich, solange die Taste gedrückt ist, der Laser glüht. Andere sehen es auch, siehe [Waffen](combat.md#waffen).

## Aufrüsten

Mit `upgrades` an der [Upgrade-Bank](suit.md#upgrade-bank). Jeder Wert hat seine eigene Stufe ([Preise](../economy.md#stufen), [`upgrades.json`](../configuration/equipment.md#stufen-für-waffen-mining-und-strahlen)).

| Gerät | Wert | ohne | je Stufe, von 1 an |
|---|---|---|---|
| Laser Gun | Schaden (Herzen) | 3 | 3,65 · 4,3 · 4,95 · 5,6 · 6,25 · 6,9 · 7,55 · 8,2 · 8,85 · 9,5 |
| | Reichweite (Blöcke) | 32 | 38 · 44 · 50 · 57 · 64 · 72 · 80 |
| | Feuertempo (Pause) | 0,75 s | 0,7 · 0,65 · 0,6 · 0,55 · 0,5 s |
| Laser-SMG | Schaden (Herzen) | 0,8 | 0,9 · 1,05 · 1,15 · 1,3 · 1,4 · 1,5 · 1,65 · 1,75 · 1,9 · 2 |
| | Reichweite (Blöcke) | 24 | 27 · 30 · 33 · 37 · 40 · 44 · 48 |
| | Feuertempo (Pause) | 0,2 s | 0,15 · 0,1 s |
| Lasergewehr | Schaden (Herzen) | 7 | 7,8 · 8,6 · 9,4 · 10,2 · 11 · 11,8 · 12,6 · 13,4 · 14,2 · 15 |
| | Reichweite (Blöcke) | 64 | 72 · 80 · 90 · 100 · 110 · 120 · 128 |
| | Feuertempo (Pause) | 2,5 s | 2,35 · 2,2 · 2,05 · 1,9 · 1,75 · 1,6 · 1,5 · 1,35 · 1,2 · 1 s |
| | Durchschuss (Ziele dahinter) | 0 | 1 · 2 |
| Energieklinge | Schaden (Herzen) | 3,5 | 4 · 4,5 · 5 · 5,5 · 6 · 6,5 · 7 · 7,5 · 8 · 8,5 |
| Gravitationslaser | Reichweite (Blöcke) | 12 | 14 · 16 · 19 · 22 · 25 · 28 · 32 |
| | Tempo | 100 % | 120 · 140 · 160 · 170 · 180 · 190 · 200 % |
| | Kraft (Breite der Monster, zählt bei Fracht als) | 1,5 · 1 | 1,7 · 1,5 – 2 · 2 – 2,5 · 3 |
| Traktorstrahl | Reichweite (Blöcke) | 32 | 40 · 48 · 56 · 62 · 68 · 74 · 80 |
| | Tempo (Blöcke/s) | 5 | 6,5 · 8 · 10 · 11 · 12 · 13 · 14 |
| | Anzahl (mehr auf einmal) | 0 | 2 · 4 · 8 · 10 · 12 · 14 · 16 |
| Bohrer, Mining-Laser | Tempo | 100 % | 120 · 140 · 170 · 200 · 230 · 260 · 300 % |
| | Fläche (Blöcke) | 1 | 5 (Kreuz) · 9 (3×3) |
| | Glück | 0 | 1 · 2 · 3 |
| Mining-Laser | Reichweite (Blöcke) | 8 | 10 · 12 · 14 · 16 · 18 · 21 · 24 |
| [Quakophon](duck-town.md#erfindungen) | Pause, dazu tiefer und lauter | 8 s | 5 · 3 · 1 s |

- **Schiffe** (UFO, Rettungsschiff, Frachter, Frachtflugzeug) rüstet man eingepackt auf, auch beladen; gestapelte UFOs vorher einzeln nehmen. Alle außer dem UFO brauchen dafür
  `tractorBeam`. Wie viel hineinpasst, bleibt gleich.
- **Die Stufen stehen im Item oder im Schiff** und bleiben beim Aufstellen, Einpacken, Färben, Absturz und Serverwechsel.
- **Energieklinge** (mit `combatGear`): Der Schaden steht fest im Item. Schaltet man `upgrades` aus, behält sie ihn; die anderen haben dann ihre üblichen Werte.
- **Bezahlen und Einbauen** ist ein Schritt und geht auch mit vollem Inventar. Ist das Item bis dahin weg, liegt die bezahlte Stufe als Item im Inventar und passt auf jedes gleiche
  Gerät.
- **Eine Stufe für alles** (Geräte aus älteren Versionen) zählt bei jedem Wert.
- **Schutz:** Geschützte Zonen, Party und Laserschutz gelten auf jeder Stufe gleich. Bosse und Wärter packt der Gravitationslaser nie.
- **Geliehene Waffen** aus Missionen bekommen keine Stufen. Wer den Gravitationslaser wechselt, hat sofort die Werte des neuen.

## Akku und Abnutzung

Mit `battery` hat jedes Gerät einen Akku und eine Abnutzung ([`battery.json`](../configuration/equipment.md#akku-und-abnutzung)).

| Gerät | Verbraucht bei | Mit einem Akku | Abgenutzt nach |
|---|---|---|---|
| Laser Gun | Schuss | 300 Schüsse | 3000 Schüssen |
| Laser-SMG | Schuss | 900 Schüsse | 9000 Schüssen |
| Lasergewehr | Schuss | 120 Schüsse | 1200 Schüssen |
| Bohrer | Hieb, egal wie viele Blöcke | 1600 | 16000 |
| Mining-Laser | wie beim Bohrer | 2000 | 20000 |
| Gravitationslaser | Sekunde, in der er etwas hält | 10 Minuten | 100 Minuten |
| Energieklinge | Treffer | 600 Treffer | normale Haltbarkeit des Schwerts |
| Jetpack | Sekunde Flug | 4 Minuten | normale Haltbarkeit des Oberteils, 1 Punkt je 2 Sekunden |

- **Leer oder ganz abgenutzt:** Das Gerät tut nichts mehr und sagt warum, bleibt aber mit allen Stufen da. Die Klinge trifft dann nur noch wie eine leere Hand, das Oberteil schützt weiter.
- **Anzeige:** beide Werte in der Beschreibung, der Akku beim Benutzen in der Actionbar, unter 20 % rot und mit einer Meldung. Der Balken am Item zeigt den Akku; bei Klinge und Oberteil
  bleibt er die Haltbarkeit.
- **Ladepad:** eine leuchtende Bodenplatte. Wer darauf steht, lädt alles auf, was er dabeihat und trägt, in 60 Sekunden von leer auf voll. Unsichtbare laden ohne Funken.
  - **Kostenlos** eins in jeder Hauptstation, jeder Nebenbasis, in Quakenburg und in der Space Station: auf dem Mond vor der Upgrade-Bank, auf dem Mars in der Kuppel, auf den anderen Planeten neben
    Nova, in Nebenbasen hinter der Tür, in Quakenburg vor der Werkstatt. Es ersetzt einen Bodenblock, auch wo schon alles steht, einmal und nur, wo der Boden noch wie gebaut ist.
    Kaputte Basen haben keins.
  - **Ein eigenes** gibt es bei Nova oder von der [Werkbank](../recipes.md). Geschützt ist es wie jeder Block, beim Abbauen kommt es zurück; Explosionen, Kolben und Mining-Laser lassen es
    in Ruhe. Es steht nur in der Welt, nicht in der Datenbank.
- **Energiezelle:** lädt unterwegs das leerste Gerät ganz auf und ist dann verbraucht. Rechtsklick, auf Bedrock antippen.
- **Reparieren:** an der Upgrade-Bank oder bei [Professor Zahnrad](duck-town.md#werkstatt) für Coins oder Mondkristalle; man zahlt nur, was abgenutzt ist ([Preise](../economy.md#alle-preise)). Ist das Gerät beim Bezahlen weg, liegt die bezahlte
  Reparatur als Item im Inventar. Klinge und Oberteil gehen auch auf dem Amboss.
- **Tank des Jetpacks:** begrenzt einen einzelnen Flug und füllt sich am Boden. Der Akku begrenzt alle Flüge zusammen.
- **Nichts verbrauchen:** geliehene Geräte aus Missionen, der Kreativmodus, Fahrzeuge und Wachen.
- **Werte im Item,** in Prozent: `cyberente:battery_used` und `cyberente:device_worn`. Fehlen sie, ist das Gerät voll und neu. Weniger als ein Prozent merkt sich der Server nur bis zum
  Verlassen, damit sich das Item nicht bei jedem Schuss ändert.
- **Ausschalten:** Balken und Zeilen verschwinden von allem, was Spieler dabeihaben, von anderem beim nächsten Anmelden. Die Werte bleiben gespeichert.
