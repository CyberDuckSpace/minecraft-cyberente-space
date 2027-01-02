# Kampf

[Alle Funktionen](../features.md) · Rüstung: [Kampfanzug](suit.md#kampfanzug) · Stufen: [Aufrüsten](tools.md#aufrüsten) · Strom: [Akku](tools.md#akku-und-abnutzung)

## Waffen

Mit `guns`, aus dem Shop oder dem Missionsleiter, Laser-SMG und Lasergewehr auch von der [Werkbank](../recipes.md).

| | Java | Bedrock |
|---|---|---|
| Laser Gun, Laser-SMG, Lasergewehr: schießen | Rechtsklick, halten schießt weiter | Tippen oder Linksklick |
| Gravitationslaser: Monster packen | Rechtsklick, bis 12 Blöcke weit | Tippen oder Linksklick |
| Monster wegschleudern | Linksklick | Tippen oder Linksklick |
| Monster loslassen | Rechtsklick | Schleichen und tippen |
| Abstand (bis 8 Blöcke) | Schleichen und Mausrad | Schleichen und den Platz wechseln |

- **Laser Gun:** 3 Herzen, 32 Blöcke weit, alle 0,75 Sekunden ein Schuss, ohne Munition. Blöcke bleiben ganz.
- **Laser-SMG:** 0,8 Herzen, 24 Blöcke weit, fünf Schüsse in der Sekunde, mit allen Stufen zehn. Sie schießt, solange die Taste unten ist (`guns/AutoFire`), auf Bedrock je Tippen einen kurzen
  Feuerstoß. Jeder Schuss zählt, auch wenn das Ziel gerade erst getroffen wurde, und stößt niemanden weg. Andere Angriffe treffen dadurch nicht öfter.
- **Lasergewehr:** 7 Herzen, 64 Blöcke weit, alle 2,5 Sekunden ein Schuss. Mit Durchschuss trifft es auch Ziele dahinter, bis zum ersten Block oder Ziel, das keinen Schaden nimmt.
- **Wen beide treffen:** Monster, wilde Tiere und Spieler, keine Dorfbewohner und keine gezähmten Tiere. Nicht in geschützten Zonen und in der Space Station, und niemanden aus der eigenen
  Party, solange dort „Mitglieder können sich verletzen“ aus ist; durch sie geht der Strahl hindurch. Wer selbst in einer geschützten Zone steht, trifft draußen nur Monster. Der Schaden ist
  ein normaler Angriff des Schützen: PvP der Welt und Schutz-Plugins gelten.
- **Geschosse:** Getroffen wird sofort beim Schießen, der leuchtende Bolzen ist nur die Anzeige. Auf Bedrock fliegt er mit dem Resource Pack ab 6.5.0 genauso,
  getragen von einem unsichtbaren Rüstungsständer (`moon/laser/BedrockBolt`), sonst ist es eine Linie aus Partikeln. Gilt auch für Fahrzeuge, Wachen und Monster.
- **Bewegung (mit Resource Pack):** Beim Schuss stoßen die Waffen zurück und blitzen auf, danach füllen sich ihre Leuchtstreifen bis zum nächsten Schuss. In Ruhe pulsieren die Lichter.
  Den eigenen Schuss zeigt das Pack allein. Für andere Java-Spieler in Sichtweite schickt `tools/HandMotion` ein Bild des Items mit einer Zahl
  ([Vertrag](https://github.com/CyberDuckSpace/minecraft-cyberente-resource-pack/blob/master/docs/development.md#bewegung-der-geräte)), am Item selbst ändert sich nichts.
  Auf Bedrock braucht das Pack ab 6.5.0 auch für den eigenen Schuss Hilfe: `BedrockSignals` startet Pausen, die zu keinem Item gehören. Von anderen sieht Bedrock nur Blitz und Rückstoß, nicht das Aufladen.
- **Haltung (mit Resource Pack ab 7.2.0):** Waffen hält man mit beiden Armen nach vorne wie eine geladene Armbrust. Java kann das nur mit einer echten: In der Hand eines Java-Spielers
  wird die Waffe zur Armbrust, die aussieht wie vorher (`guns/GunHold`, `GunBody`). Bedrock-Spieler behalten die Böenrute, dort hebt das Pack die Arme. Einen Pfeil schießt sie nie,
  auch nicht aus der linken Hand, sie nimmt keine Verzauberungen einer Armbrust an und brennt nicht im Ofen (`CrossbowGuard`).
- **Gravitationslaser:** packt mit `gravityLaser` auch Monster bis 1,5 Blöcke Breite und 3 Blöcke Höhe. Keine Bosse, Wärter, Shulker, Reiter, angeleinte oder von anderen
  stillgelegte. Nach 10 Sekunden lässt er los. Im Strahl greift das Monster nicht an.
- **Schleudern:** Der Schaden kommt vom Tempo beim Aufprall, höchstens 6 Herzen, und zählt für den Spieler. In oder aus geschützten Zonen kommt kein Monster. Schwere Fracht schiebt ein
  Linksklick nur einen Block weiter weg.
- **Niemand bleibt hängen:** Nach Tod, Verlassen, Weltwechsel, entladenem Chunk oder Neustart verhält sich das Monster wieder normal.
- **Folia:** Alle drei reichen nur bis zum Rand der eigenen Region.

## Kampf-Sachen

Mit `combatGear`, aus dem Shop oder von der [Werkbank](../recipes.md). Ohne Resource Pack sehen sie aus wie das Item, aus dem sie sind.

| Item | Aus | Fähigkeit |
|---|---|---|
| Energieklinge | Eisenschwert | 7 Schaden statt 6 und stößt weit weg, wen sie trifft |
| Energieschild | Schild | hält auch Laser auf und hält fast doppelt so lange |
| Weltraum-Ration | Steak | 10 Hunger statt 8 und mehr Sättigung |
| Med-Kit | goldener Apfel | Rechtsklick (auf Bedrock auch Tippen in die Luft) heilt sofort 5 Herzen, dann 30 Sekunden Pause; wer nicht verletzt ist, verbraucht keins |

Laser (Laser Gun, Fahrzeuge, Monster) gehen dann durch normale Schilde. Für Kampfmissionen leiht der Leiter Laser Gun, Klinge und Schild, mit `ownGear` kauft man sie.
Werte: [`combat.json`](../configuration/equipment.md#kampf-sachen).

## Bordwaffen

Der Pilot schießt dorthin, wohin er schaut, höchstens 60 Grad zur Seite; beim [Panzerwagen](vehicles.md#panzerwagen) rundum.

| Laser, Linksklick | Schaden | Pause | Reichweite |
|---|---|---|---|
| Jäger, Kampfflugzeug | 4 Herzen | 0,4 s | 80 Blöcke |
| Panzerwagen | 2,5 Herzen | 0,7 s | 60 Blöcke |
| Rettungsschiff, Frachter | 1,5 Herzen | 0,6 s | 50 Blöcke |

**Raketen** (`rockets`) haben Jäger, Kampfflugzeug und Panzerwagen: in der Leiste oder `/vehicle rocket`, alle zwei Sekunden eine aus dem Inventar ([Rezept](../recipes.md), Shop oder
`/give <spieler> cyberente:ship_rocket`), im Kreativmodus ohne.

- **Flug:** 50 Blöcke pro Sekunde, 120 Blöcke weit, nicht durch Wände und nicht in ungeladene Chunks. Geht der Pilot offline, stirbt er oder wechselt er die Welt, verschwindet sie.
- **Schaden:** acht Herzen für den Getroffenen, im Umkreis von 3,5 Blöcken nach außen weniger, bis zwei. Wer hinter einem Block steht, bekommt nichts. Blöcke und Fahrzeuge bleiben
  heil.
- **Startet keine,** bleibt sie im Inventar: Es klickt, ein rotes X erscheint, nach einer halben Sekunde geht der nächste Versuch.

**Wen Laser und Raketen treffen:** alle, auch Spieler, Tiere und Dorfbewohner. Sicher sind:

- der Pilot, seine Mitflieger und eigenen Tiere, die Party und ihre Tiere, solange die Party Schaden nicht erlaubt,
- Spieler im Kreativ- und Zuschauermodus, Unsichtbare (`/vanish`) und Unverwundbare wie Missionsleiter,
- alle in der Space Station, in geschützten Gebieten und im Umkreis `spawn-protection` (`server.properties`) um den Spawn der Hauptwelt. Schießen geht auch dort, nach draußen trifft es aber
  nur Monster. Bei Raketen zählt, wo sie gestartet sind.

Der Treffer zählt als Angriff des Piloten: Ist PvP in der Welt aus oder bricht ein Plugin den Schaden ab, passiert nichts.
