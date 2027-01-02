# Raumanzug

[Alle Funktionen](../features.md) · Preise und Werte: [`suit.json`](../configuration/equipment.md#raumanzug-und-kampfanzug)

Helm mit Visier, Oberteil, Hose und Stiefel, gecraftet aus dem jeweiligen Netherit-Teil ([Rezept](../recipes.md)), Admins nehmen `/give <spieler> cyberente:suit_helmet`
(`suit_chestplate`, `suit_leggings`, `suit_boots`). Schutz und Haltbarkeit wie Netherit; Verzauberungen, Schaden, Rüstungsbesatz und Amboss-Name bleiben, auch im Crafter.

- **Schneller abbauen:** jedes Teil +12,5 %, der ganze Anzug +50 %, in jeder Welt, mit jedem Werkzeug und auch beim Mondkristall-Erz. Man braucht ihn nirgends.
- **Aussehen:** ohne Resource Pack wie Netherit, mit Pack eigene Icons und Textur, auch auf Bedrock. Spieler ohne Pack sehen am Körper eines Trägers mit Pack keine Rüstung. Das
  Plugin rechnet mit einem Pack, das den Anzug enthält: erst das Pack aktualisieren.

## Module

Mit `suitModules` gibt es Anzüge auch aus Leder, Eisen und Diamant (Schutz und Verzauberungen der Rüstung bleiben). Plätze: Leder und Eisen 1, Diamant 2, Netherit 3. Jedes Modul hat
drei Stufen.

**Aufruf:** [Upgrade-Bank](#upgrade-bank), `/suit`, `/give <spieler> cyberente:suit_module <modul> <stufe>`

| Teil | Modul | Stufe 1 / 2 / 3 |
|---|---|---|
| Helm | Nachtsicht | Mond und Mars / überall / hebt auch die Dunkelheit auf, die der Wärter (Warden) macht |
| | Scanner | Erze in 8/12/16 Blöcken leuchten 6/9/12 s nur für dich, auf Bedrock führen Partikel hin; alle 30/20/12 s |
| | mehr Luft unter Wasser | 2× / 4× / 8× |
| Oberteil | Rucksack | 9/18/27 Plätze, auf dem Rücken zu sehen |
| | Jetpack | in der Luft Springen halten, 2/3,5/5 s, füllt sich am Boden |
| | Schutzschild | 2/4/6 Herzen, lädt nach 15/12/10 s ohne Treffer |
| Hose | schneller laufen | 10/20/30 % |
| | schneller abbauen | 15/30/50 % |
| | schneller schwimmen | wie Wasserläufer I/II/III; auf Bedrock schiebt das Plugin dich in Blickrichtung (`effects/Swimming`) |
| Stiefel | Sprungdüsen | 2/2,7/3,5 Blöcke |
| | weiche Landung | −50/−80/−100 % Fallschaden |
| | Magnet | 4/7/10 Blöcke, nicht beim Schleichen |

- **Verbessern:** Ein eingebautes Modul wird im Anzug besser, für den Preis der nächsten Stufe und auch mit vollem Inventar. Der Inhalt des Rucksacks bleibt drin, Ausgeschaltetes bleibt
  aus. Ist das Teil beim Bezahlen weg, liegt die bezahlte Stufe als Item im Inventar.
- **Rucksack:** Der Inhalt steckt im Anzug und geht überall mit; keine Shulkerkisten, gefüllten Bündel und Rucksäcke darin, höchstens 32 KB. Am Boden verschwindet und verbrennt ein voller
  nicht.
- **Haltbarkeit:** Ein Teil mit Modulen geht nicht kaputt, am letzten Haltbarkeitspunkt ruhen sie bis zur Reparatur.

## Upgrade-Bank

Kauft und baut ein in einem Schritt, baut Module als Item wieder aus, [rüstet Geräte auf](tools.md#aufrüsten) und repariert sie. Was im Kreativmodus kostenlos ist: [Schalter](../configuration/switches.md#creative).

- **Wo:** in jeder Hauptstation: Mond im Labor, Mars in der Kuppel, Erde, Nether und End hinter Nova und Vega an der Wand, Verdania im Norden der Kuppel. Dazu eine in der
  [Werkstatt von Quakenburg](duck-town.md#werkstatt). Space Station und Nebenbasen haben keine. Fertige Stationen und Städte bekommen sie einmal je Welt und nur, wo noch Luft ist, sonst [von Hand](../configuration/equipment.md#upgrade-bank-von-hand).
- **Darüber** schweben Name und [Zeichen](stations.md#zeichen-über-kisten-und-upgrade-bank), ein Schild hat sie nicht mehr.
- **Fenster auf Java:** getragene Teile, ein Platz für ein weiteres Teil, blasse Bilder für leere Modulplätze; Klick baut aus, Umschalt-Klick auf ein Modul im Inventar baut ein. Es
  kommt, wenn in `/settings` „Inventar“ gewählt ist. Alle anderen und Bedrock bekommen eine Liste.
- **Aussehen** (`BenchLook`): je Station ein eigenes, jedes ein eigener Zustand des braunen Pilzblocks. Ein Pack vor 6.3.0 kennt nur das normale, das von Quakenburg kam mit 6.4.0. `BenchPack` fragt deshalb beim Start Core
  nach dem installierten Pack; ist es zu alt oder fehlt der Updater, bleiben alle normal. Der erste Start danach stellt sie um.

## Kampfanzug

Mit `combatSuit` werden Raumanzüge zu Kampfanzügen mit wuchtigen Platten und schmalem Visier. `/give <spieler> cyberente:suit_chain_helmet` (auch `copper`, `leather`, `iron`,
`diamond`).

| Material | Wirkung von Modulen und Verbesserungen | Plätze | Verbesserungen bis |
|---|---|---|---|
| Leder | 15 % | 1 | 3 |
| Kette | 30 % | 1 | 3 |
| Kupfer | 45 % | 1 | 3 |
| Eisen | 60 % | 2 | 4 |
| Diamant | 80 % | 2 | 5 |
| Netherit | 100 % | 3 | 7 |

Rucksack und Nachtsicht wirken überall voll. Vorhandene Anzüge behalten alles, auch mehr Module als Plätze und höhere Stufen.

| Verbesserung | Teil | Stufe 1 bis 7 in Netherit |
|---|---|---|
| Panzerung | jedes | 0,7 · 1,4 · 2,1 · 2,5 · 2,9 · 3,2 · 3,5 Punkte; mehr als 10 zusammen zählen doppelt als Härte, weil Minecraft Rüstung nur bis 30 rechnet |
| Laserschutz | jedes | 4 · 8 · 12 · 13,5 · 15 · 16 · 17 % |
| Standfestigkeit | Oberteil | 8 · 16 · 24 · 30 · 36 · 42 · 48 % |
| Tempo, Sprungkraft | Hose, Stiefel | 4 · 8 · 12 · 15 · 18 · 21 · 24 % |

- **Laser** machen immer mindestens 20 % Schaden, bevor Schild und Rüstung zählen.
- **Schmieden:** Von Diamant zu Netherit gehen Verbesserungen mit. Verzauberungen wirken zusätzlich.
- **Farbe** für Akzente und Visier: 16 Farbstoffe, kostenlos an der Upgrade-Bank; ohne Resource Pack gefärbtes Leder oder ein passender Rüstungsbesatz, ein eigener Besatz bleibt.
