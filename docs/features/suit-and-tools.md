# Raumanzug und Werkzeug

[Alle Funktionen](../features.md)

[Raumanzug](#raumanzug) · [Module für den Raumanzug](#module-für-den-raumanzug) · [Kampfanzug](#kampfanzug) · [Bohrer und Mining-Laser](#bohrer-und-mining-laser)

## Raumanzug

Helm mit Visier, Oberteil, Hose und Stiefel, gecraftet aus dem jeweiligen Netherit-Teil ([Rezept](../recipes.md)). Schutz und Haltbarkeit wie Netherit;
Verzauberungen, Schaden, Rüstungsbesatz und Amboss-Name bleiben beim Craften erhalten, auch im Crafter.

**Aufruf:** Item craften, `/give <spieler> cyberente:suit_helmet` (`suit_chestplate`, `suit_leggings`, `suit_boots`) · **Einstellen:** `config.json` (`suit`)

- **Schneller abbauen:** jedes Teil +12,5 %, der ganze Anzug +50 %, in jeder Welt, mit jedem Werkzeug und auch beim Mondkristall-Erz (das ohne Anzug so lange
  dauert wie Eisenerz). Man braucht ihn nirgends, ohne ihn gibt es keinen Nachteil.
- **Aussehen:** Ohne Resource Pack sieht er aus wie Netherit; wer das Pack hat, bekommt eigene Icons und eine eigene Textur, auch auf Bedrock. Spieler ohne
  Pack sehen am Körper eines Trägers mit Pack keine Rüstung. Das Plugin rechnet mit einem Pack, das den Anzug enthält: erst das Pack aktualisieren.

## Module für den Raumanzug

Anzüge gibt es auch aus Leder, Eisen und Diamant (Schutz und Verzauberungen der Rüstung bleiben). Plätze für Module: Leder und Eisen 1, Diamant 2, Netherit 3;
Anzüge von früher zählen als Netherit. Jedes Modul hat drei Stufen.

**Aufruf:** Upgrade-Bank in der Station anklicken, `/suit`, `/give <spieler> cyberente:suit_module <modul> <stufe>` · **Einstellen:** `config.json`
(`suitModules`), `suit.json`

- **Helm:** Nachtsicht (Mond und Mars / überall / auch gegen Dunkelheit), Scanner (Erze in 8/12/16 Blöcken leuchten 6/9/12 s nur für dich, auf Bedrock führen
  Partikel hin; alle 30/20/12 s), mehr Luft unter Wasser (2×/4×/8×).
- **Oberteil:** Rucksack (9/18/27 Plätze, auf dem Rücken zu sehen), Jetpack (in der Luft Springen halten, 2/3,5/5 s, füllt sich am Boden), Schutzschild (2/4/6
  Herzen, lädt nach 15/12/10 s ohne Treffer).
- **Hose:** schneller laufen (10/20/30 %), schneller abbauen (15/30/50 %).
- **Stiefel:** Sprungdüsen (2/2,7/3,5 Blöcke), weiche Landung (−50/−80/−100 % Fallschaden), Magnet (4/7/10 Blöcke, nicht beim Schleichen).
- **Upgrade-Bank** in jeder Hauptstation: kauft und baut ein in einem Schritt, baut Module als Item wieder aus. Im Kreativmodus kostet
  nichts etwas, der Preis steht trotzdem da. Lobby, Quakenburg und Nebenbasen haben keine.
  - **Wo:** Mond im Labor, Mars in der Kuppel, Erde, Nether und End hinter Nova und Vega an der Wand, Verdania im Norden der Kuppel. Auch schon fertige Stationen bekommen sie, einmal je Welt und nur,
    wo noch Luft ist (`StationBench`, `PlanetBase.benches`).
  - **Aussehen** (`BenchLook`): je Station ein eigenes, jedes ein eigener Zustand des braunen Pilzblocks. Ein Pack vor 6.3.0 kennt nur das normale; deshalb fragt `BenchPack` beim Start Core nach dem
    installierten Pack, und alle Bänke bleiben normal, bis es neu genug ist, für Java und Bedrock. Danach stellt der nächste Start sie um. Ohne Updater von Core bleiben sie normal.
- **Verbessern:** Ein eingebautes Modul wird im Anzug besser, für den Preis der nächsten Stufe und auch mit vollem Inventar. Der Inhalt des Rucksacks bleibt
  drin, Ausgeschaltetes bleibt aus. Ist das Teil beim Bezahlen weg, liegt die bezahlte Stufe als Item im Inventar.
- **Rucksack:** Der Inhalt steckt im Anzug und geht überall mit ihm mit; keine Shulkerkisten, gefüllten Bündel und Rucksäcke darin, höchstens 32 KB. Am Boden
  verschwindet und verbrennt ein voller nicht.
- **Haltbarkeit:** Ein Teil mit Modulen geht nicht kaputt, am letzten Haltbarkeitspunkt ruhen sie bis zur Reparatur.

## Kampfanzug

Aus Raumanzügen werden Kampfanzüge mit wuchtigen Platten und schmalem Visier.

**Aufruf:** Upgrade-Bank in der Station anklicken, `/give <spieler> cyberente:suit_chain_helmet` (auch `copper`, `leather`, `iron`, `diamond`) · **Einstellen:**
`config.json` (`combatSuit`), `suit.json`

- **Farbe** für Akzente und Visier: 16 Farbstoffe, kostenlos an der Upgrade-Bank; ohne Resource Pack gefärbtes Leder oder ein passender Rüstungsbesatz, ein
  eigener Besatz bleibt.
- **Materialien** (Wirkung von Modulen und Verbesserungen, Plätze): Leder 15 %, 1 · Kette 30 %, 1 · Kupfer 45 %, 1 · Eisen 60 %, 2 · Diamant 80 %, 2 ·
  Netherit 100 %, 3. Rucksack und Nachtsicht wirken überall voll. Alte Anzüge behalten alles, auch mehr Module als Plätze.
- **Verbesserungen:** Leder, Kette und Kupfer bis Stufe 3, Eisen 4, Diamant 5, Netherit 7; wer schon mehr hat, behält es. Stufe 1 bis 7 in Netherit: Panzerung
  0,7 · 1,4 · 2,1 · 2,5 · 2,9 · 3,2 · 3,5 und Laserschutz 4 · 8 · 12 · 13,5 · 15 · 16 · 17 % (jedes Teil; mehr als 10 Punkte Panzerung zusammen zählen doppelt
  als Härte, weil Minecraft Rüstung nur bis 30 rechnet), Standfestigkeit 8 · 16 · 24 · 30 · 36 · 42 · 48 % (Oberteil), Tempo (Hose) und Sprungkraft (Stiefel)
  4 · 8 · 12 · 15 · 18 · 21 · 24 %.
- **Laser:** machen immer mindestens 20 % Schaden, bevor Schild und Rüstung zählen.
- **Schmieden:** Verbesserungen gehören zum Teil; beim Schmieden von Diamant zu Netherit gehen sie mit, danach geht es weiter bis 7. Verzauberungen wirken
  zusätzlich.
- **Fenster auf Java:** getragene Teile, ein Platz für ein weiteres Teil, blasse Bilder für leere Modulplätze; Klick baut aus, Umschalt-Klick auf ein Modul im
  Inventar baut ein. Das Fenster kommt, wenn in `/settings` „Inventar“ gewählt ist, in jedem Spielmodus gleich. Alle anderen und Bedrock
  bekommen eine einfache Liste.

## Bohrer und Mining-Laser

Mit eingeschaltetem `miningTools`, aus dem Shop auf der Erde (300 und 2500 Coins) oder von der [Werkbank](../recipes.md). Beide zerbrechen nie, mit `battery` haben sie [Akku und Abnutzung](#akku-und-abnutzung).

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
- **Nie:** Bedrock und anderes Unzerstörbares, Kisten und alle Blöcke mit eigenen Daten (Öfen, Schilder, Banner …), Luftleitungen, Ladepads, Upgrade-Bank, Verladekisten, Frachtboxen, Fahrzeuge.
- **Folia:** Der Laser reicht nur bis zum Rand der eigenen Region.
- **Ohne Resource-Pack** sieht der Bohrer aus wie eine Eisenspitzhacke, der Laser wie eine Böenrute.

## Akku und Abnutzung

Mit eingeschaltetem `battery` (braucht `suitModules`) hat jedes Gerät zwei Werte: einen Akku und seine Abnutzung. Ohne den Schalter ist alles wie bisher.

| Gerät | Verbraucht bei | Mit einem Akku | Abgenutzt nach |
|---|---|---|---|
| Laser Gun | Schuss | 300 Schüsse | 3000 Schüssen |
| Lasergewehr | Schuss | 120 Schüsse | 1200 Schüssen |
| Bohrer | Hieb, egal wie viele Blöcke | 1600 | 16000 |
| Mining-Laser | wie beim Bohrer | 2000 | 20000 |
| Gravitationslaser | Sekunde, in der er etwas hält | 10 Minuten | 100 Minuten |
| Energieklinge | Treffer | 600 Treffer | normale Haltbarkeit des Schwerts |
| Jetpack | Sekunde Flug | 4 Minuten | normale Haltbarkeit des Oberteils, 1 Punkt je 2 Sekunden |

- **Leer oder ganz abgenutzt:** Das Gerät tut nichts mehr und sagt warum. Es bleibt mit allen Stufen da. Die Klinge trifft dann nur noch wie eine leere Hand, das Oberteil schützt weiter.
- **Anzeige:** beide Werte in der Beschreibung, der Akku beim Benutzen in der Actionbar, unter 20 % rot und mit einer Meldung. Der Balken am Item zeigt den Akku; bei Klinge und Oberteil bleibt er die
  Haltbarkeit, weil ein Item nur einen Balken hat. Bedrock zeigt Beschreibung und Actionbar.
- **Ladepad:** eine leuchtende Bodenplatte. Wer darauf steht, lädt alles auf, was er dabeihat und trägt, in 60 Sekunden von leer auf voll, mit Funken und Anzeige. Unsichtbare laden ohne Funken.
  - In jeder Hauptstation, jeder Nebenbasis, in Quakenburg und in der Lobby liegt eins, kostenlos. Es ersetzt einen Bodenblock: auf dem Mond vor der Upgrade-Bank, auf dem Mars in der Kuppel, auf den
    anderen Planeten neben Nova, in Nebenbasen hinter der Tür, in Quakenburg vor der Werkstatt. Auch was schon steht, bekommt es beim Start oder beim Einschalten, einmal und nur, wo der Boden noch
    wie gebaut ist (`PadBuilder`, `PadPlaces`). Kaputte Basen haben keins.
  - Ein eigenes gibt es bei Nova für 400 Coins oder von der [Werkbank](../recipes.md). Es gilt derselbe Schutz wie für jeden Block, beim Abbauen kommt es zurück. Explosionen, Kolben und Mining-Laser
    lassen es in Ruhe. Es steht nur in der Welt, nicht in der Datenbank, und gilt so je Server.
- **Energiezelle:** lädt unterwegs das leerste Gerät ganz auf und ist dann verbraucht. Rechtsklick, auf Bedrock antippen. 20 Coins bei Nova, oder zwei von der Werkbank.
- **Reparieren:** an der Upgrade-Bank, wahlweise für Coins oder Mondkristalle. Man zahlt nur, was abgenutzt ist ([Preise](../economy.md#alle-preise)). Ist das Gerät beim Bezahlen weg, liegt die bezahlte
  Reparatur als Item im Inventar und gilt beim nächsten Mal. Klinge und Oberteil gehen auch auf dem Amboss.
- **Tank des Jetpacks:** begrenzt weiter einen einzelnen Flug und füllt sich am Boden. Der Akku begrenzt alle Flüge zusammen.
- **Nichts verbrauchen:** geliehene Geräte aus Missionen, der Kreativmodus, Fahrzeuge und Wachen.
- **Werte im Item,** in Prozent: `cyberente:battery_used` und `cyberente:device_worn`. Fehlen sie, ist das Gerät voll und neu, also auch jedes von früher. Weniger als ein Prozent merkt sich der
  Server nur bis zum Verlassen. So ändert sich das Item nicht bei jedem Schuss.
- **Ausschalten:** Balken und Zeilen verschwinden von allem, was Spieler dabeihaben, von anderem beim nächsten Anmelden. Die Werte bleiben gespeichert.
