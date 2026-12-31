# Kampf

Waffen und Ausrüstung zu Fuß. Bordwaffen: [Jäger](vehicles.md#raketen-und-laser-des-jägers), [Panzerwagen](vehicles.md#panzerwagen); Rüstung: [Kampfanzug](suit-and-tools.md#kampfanzug).

[Alle Funktionen](../features.md)

[Waffen](#waffen) · [Waffen und Strahlen aufrüsten](#waffen-und-strahlen-aufrüsten) · [Kampf-Sachen](#kampf-sachen)

## Waffen

Mit eingeschaltetem `guns`; ein Item im Shop kostet 200 (Laser Gun), 1200 (Lasergewehr, dazu ein [Rezept](../recipes.md)) und 150 Coins (Gravitationslaser).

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
- **Geschosse:** Ein Schuss fliegt als leuchtender Bolzen zum Ziel, auch bei Bordlasern und Monstern. Getroffen wird sofort beim Schießen, der Bolzen ist nur
  die Anzeige. Bedrock-Spieler sehen Partikel.
- **Gravitationslaser:** packt zusätzlich Monster bis 1,5 Blöcke Breite und 3 Blöcke Höhe, dafür muss auch `gravityLaser` an sein. Keine Bosse, Wärter,
  Shulker, Reiter, angeleinte oder von anderen stillgelegte Monster. Nach 10 Sekunden lässt er los. Im Strahl greift das Monster nicht an.
- **Schleudern:** Der Schaden kommt vom Tempo beim Aufprall, höchstens 12 (6 Herzen), und zählt für den Spieler. In oder aus geschützten Zonen kommt kein
  Monster. Schwere Fracht schiebt ein Linksklick nur einen Block weiter weg.
- **Niemand bleibt hängen:** Nach Tod, Verlassen, Weltwechsel, entladenem Chunk oder Neustart verhält sich das Monster wieder normal.

## Waffen und Strahlen aufrüsten

Mit eingeschaltetem `upgrades` an der Upgrade-Bank. Jeder Wert hat seine eigene Stufe und wird einzeln verbessert ([Preise](../economy.md)).

| Gerät | Wert | ohne | je Stufe, von 1 an |
|---|---|---|---|
| Laser Gun | Schaden (Herzen) | 3 | 3,65 · 4,3 · 4,95 · 5,6 · 6,25 · 6,9 · 7,55 · 8,2 · 8,85 · 9,5 |
| | Reichweite (Blöcke) | 32 | 38 · 44 · 50 · 57 · 64 · 72 · 80 |
| | Feuertempo (Pause) | 0,75 s | 0,7 · 0,65 · 0,6 · 0,55 · 0,5 s |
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

Bohrer und Mining-Laser: [eigene Tabelle](suit-and-tools.md#bohrer-und-mining-laser), sonst gilt dasselbe.

- **Schiffe** (UFO, Rettungsschiff, Frachter, Frachtflugzeug) rüstet man eingepackt auf, auch beladen; gestapelte UFOs vorher einzeln nehmen. Rettungsschiff und Frachter brauchen
  dafür `tractorBeam`. Wie viel hineinpasst, bleibt gleich.
- **Die Stufen stehen im Item oder im Schiff** und in der Beschreibung des Items, beim Schiff auch im Bordmenü. Sie bleiben beim Aufstellen, Einpacken, Färben, Absturz und
  Serverwechsel. Fällt ein Schiff aus der Welt, kommt dasselbe Schiff mit seinen Stufen zurück.
- **Energieklinge** (mit `combatGear`): Der Schaden steht fest im Item. Schaltet man `upgrades` aus, behält sie ihn; die anderen Geräte haben dann ihre üblichen Werte.
- **Geräte von früher** mit einer Stufe für alles haben diese Stufe bei jedem Wert. Eine bezahlte, noch nicht eingebaute Stufe von früher verbessert alle Werte zusammen.
- **Schutz:** Geschützte Zonen, Party und Laserschutz gelten auf jeder Stufe gleich, Blöcke bleiben ganz. Bosse und Wärter packt der Gravitationslaser nie.
- **Folia:** Laser Gun, Lasergewehr und Gravitationslaser reichen nur bis zum Rand der eigenen Region.
- **Geliehene Waffen** aus Missionen bekommen keine Stufen. Wer den Gravitationslaser wechselt, hat sofort die Werte des neuen.
- **Bezahlen und Einbauen** ist ein Schritt und geht auch mit vollem Inventar. Ist das Item bis dahin weg, liegt die bezahlte Stufe als Item im Inventar und passt auf jedes gleiche
  Gerät.

## Kampf-Sachen

Mit eingeschaltetem `combatGear`, aus dem Shop auf dem Mars oder von der [Werkbank](../recipes.md). Ohne Resource-Pack sehen sie aus wie das Item, aus dem sie sind.

| Item | Aus | Fähigkeit |
|---|---|---|
| Energieklinge | Eisenschwert | 7 Schaden statt 6 und stößt weit weg, wen sie trifft |
| Energieschild | Schild | hält auch Laser auf und hält fast doppelt so lange |
| Weltraum-Ration | Steak | 10 Hunger statt 8 und mehr Sättigung |
| Med-Kit | goldener Apfel | Rechtsklick heilt sofort 5 Herzen, dann 30 Sekunden Pause; wer nicht verletzt ist, verbraucht keins |

Laser (Laser Gun, Fahrzeuge, Monster) gehen dann durch normale Schilde. Für Kampfmissionen leiht der Leiter Klinge und Schild zur Laser Gun dazu, mit
`ownGear` kauft man sie. Werte: [`combat.json`](../configuration.md#kampf-sachen).
