# Stationen

Stationen und Basen auf den Planeten: Luft, Schutz, Wachen und Lager.

[Alle Funktionen](../features.md)

[Luft](#luft) · [Schutz](#schutz) · [Lufterzeuger und Luftleitungen](#lufterzeuger-und-luftleitungen) · [Wachen](#wachen) · [Basen](#basen) · [Lager](#lager) · [Stationskiste](#stationskiste)

## Luft

Ein Raum hat Luft, wenn er rundum dicht ist und eine Tür oder Falltür hat (offen oder zu), höchstens 20.000 Blöcke groß; das gilt für die Station und für
alles, was Spieler bauen, auf Mond und Mars. Durch ein Loch entweicht die Luft mit Wolken, nach 10 Sekunden gilt drinnen die Schwerkraft des Planeten; ist es
zu, ist die Luft zurück. Zäune, Gitter, Mauern und Blätter sind nicht dicht. Die Garage ist offen und hat keine Luft. Mit dem Schalter `airGenerator` braucht
jeder Raum dazu einen [Lufterzeuger](#lufterzeuger-und-luftleitungen).

## Schutz

In Station, Landebahn und Gang und 30 Blöcke darum, auch nach oben und unten, kann niemand etwas abbauen, hinstellen, sprengen oder verschieben, auch keine
Bilder, Rahmen, Rüstungsständer und Schilder. Türen, Knöpfe, Druckplatten, Kisten, Öfen, Komposter, Kessel und Betten lassen sich benutzen, Fahrzeuge
hinstellen. Die Felder im Gewächshaus kann man ernten, wenn sie reif sind, sie pflanzen sich von selbst neu. Admins schalten das Bauen mit `/build` frei.

**Grenze:** Mit dem Schalter `zoneBorder` zeigt eine blaue Wand aus Partikeln, auch hoch in der Luft, wo der Schutz aufhört (jeder kann sie in den
`/settings` für sich ausblenden), dazu kommt eine Meldung beim Betreten und Verlassen (nicht in Fahrzeugen, im Zuschauermodus und mit `/build`).

## Lufterzeuger und Luftleitungen

Mit dem Schalter `airGenerator`, für Mond und Mars gleich. Ein Raum hat Luft, wenn er dicht ist, eine Tür hat und einen Lufterzeuger erreicht:

- **Lufterzeuger** (Block „Crafter“): steht wie der Abwehr-Laser auf 3×3 Metallblöcken, braucht aber keinen freien Himmel. Er versorgt den Raum,
  den er berührt. Rechtsklick zeigt, ob er läuft.
- **Luftleitung** (gewachstes oxidiertes Kupfergitter): dicht, leitet zu jedem Nachbarblock. Sie beginnt am Gerät, an dessen Metallblöcken oder
  in einem Raum mit Luft und versorgt jeden dichten Raum, den sie berührt. Ein einzelner Block in der Wand verbindet zwei Räume, auch
  neben einer Tür. Hat der Raum dazwischen ein Loch, gibt er nichts weiter.
- **Sofort:** Nach dem Setzen und Abbauen gilt es spätestens nach einer Sekunde, eine Wartezeit gibt es nicht. Löcher verhalten sich wie bisher.
- **Nur die eigenen Items zählen,** normale Crafter und Kupfergitter nicht. Beim Abbauen kommt das Item zurück. Explosionen und Kolben ändern
  nichts daran, Abkratzen mit der Axt auch nicht. Trichter, Werfer und Redstone wirken auf den Lufterzeuger nicht, er nimmt keine Items an.
- **Stationen:** Gerät und Leitungen kommen einmal in jede fertige Station, auch in vorhandene: auf dem Mond vom Zentrum in Gewächshaus, Labor,
  Quartier, alle Flure und den Gang zur Landebahn, auf dem Mars nur das Gerät, dort gibt es einen Raum. Die Flügel und Nebenbasen (Schalter `bases`) haben ihre Leitungen von Anfang an. Sie liegen im Boden und ersetzen
  nur, was noch wie gebaut ist. Für das Gerät gibt es mehrere Plätze; sind alle verändert, steht es im Log.

**Grenzen einer Suche:** 512 Leitungen (`AirSupply.MAX_DUCTS`) und 30.000 Blöcke Luft in anderen Räumen (`MAX_BLOCKS`), ein Raum wie bisher
höchstens 20.000. Gesucht wird nur für Räume, in denen jemand ist, höchstens alle 2 Sekunden, nach mehr als 5.000 Blöcken alle 8, und
sofort nach jeder Änderung an Gerät oder Leitung. Teile in nicht geladenen Chunks sind unbekannt, dann gilt das letzte Ergebnis.

## Wachen

**Aufruf:** automatisch, wenn ein Spieler in der Nähe ist

Mit den Schaltern `safeZones` (kein Schaden) und `guards` (Wachen, keine neuen Monster), für alle geschützten Zonen auf allen Planeten: Stationen, Landeplätze, Gang, Startbahn und Nebenbasen. Andere Welten betrifft er nicht.

- **Kein Schaden:** Spieler, Tiere, Dorfbewohner und alles andere außer Monstern nehmen in der Zone keinen Schaden: nicht durch Monster, Spieler, Stürze,
  Meteoroiden, Explosionen, Feuer oder Hunger. Das gilt immer, auch ohne Wache und für Admins mit `/build`. `/kill` und der Sturz ins Leere wirken weiter, Fahrzeuge lassen
  sich weiter durch Schläge einpacken.
- **Ablauf:** Ist ein Monster in der Zone und ein Spieler höchstens 40 Blöcke entfernt, gräbt sich in seiner Nähe eine Wache in 2 Sekunden aus dem Boden, mit den
  Geräuschen des Wärters, und schießt mit demselben Laser wie die Laser Gun (6 Schaden, alle 0,8 Sekunden), auch wenn `guns` aus ist. Durch Wände schießt sie nicht. Ist sie fertig, nimmt sie das nächste
  Monster, nach 4 ruhigen Sekunden versinkt sie. Geht der letzte Spieler, versinkt sie sofort. Zuschauer zählen nicht.
- **Höchstens 4 Wachen** je Hauptstation (mit allem, was dazugehört) und je Nebenbasis, für jedes Monster eine.
- **Verschont** werden Spieler, Tiere, Dorfbewohner, Gegner und Gerettete aus Missionen, Monster mit Namen oder Leine, gezähmte und stillgelegte (auch im
  Gravitationslaser), unverwundbare und der Enderdrache. Auf Wither und Wärter schießen sie.
- **Keine Beute:** Was eine Wache tötet, lässt weder Items noch Erfahrung fallen; ebenso, was sie nur getroffen hat, wenn danach kein Spieler es tötet. Aufgehobene
  Items kommen zurück, sie können einem Spieler gehören.
- **In der Zone entstehen keine Monster,** weder von selbst noch aus Spawnern. Missionen, Spawn-Eier, Befehle und andere Plugins dürfen es weiter.
- **Wachen** sind unverwundbar, ändern keine Blöcke und werden nie gespeichert. Sie sehen aus wie Eisengolems, auch ohne Resource Pack und auf Bedrock, und
  brauchen 3 Blöcke Höhe. In engeren Räumen kommt keine.

## Basen

**Aufruf:** Hingehen, `/bases`, `/warp base_<name>`

Mit dem Schalter `bases`, für Mond und Mars. Gebaut wird nur auf natürlichem Boden: Blöcke von Spielern ersetzt nichts davon.

### Hauptstation

Eine fertige Station mit Landeplatz bekommt einmal zwei **Flügel**, auch in vorhandenen Welten. Jeder hat hinter einer Eisentür eine
Kuppel (Radius 10) mit Garten und drei Räume (innen 13×13), ist dicht und hängt mit Leitungen im Boden am Lufterzeuger der Station.

| Welt | Flügel | Räume | Wo |
|---|---|---|---|
| Mond | Versorgung | Küche, Werkstatt, Lager | Westen, sonst Osten oder Norden |
| Mond | Wissenschaft | Krankenzimmer, Kontrollraum, Schlafraum | Norden, sonst Osten oder Westen |
| Mars | Wohnen | Gewächshaus, Schlafraum, Küche | südlich der Kuppel |
| Mars | Betrieb | Werkstatt, Kontrollraum, Lager | vom Wohnflügel nach Westen, sonst Osten |

Auf dem Mond liegt nie ein Flügel auf der Seite des Landeplatzes oder vor der Garage im Süden. Hat jemand auf allen Plätzen eines
Flügels gebaut oder dort die Station verändert, bleibt sie ohne ihn (das Log nennt den Block, der im Weg ist); beim nächsten Start wird wieder nachgesehen.
Auf dem Mars stehen die Bücherregale an der Südwand der Kuppel im Weg der Tür und kommen weg.

Danach kommt neben den Landeplatz eine **Start- und Landebahn** (61×9, schwarz mit weißen Streifen, Lampen am Rand und orangem Licht an den Enden) mit
einem kurzen Weg dorthin, auf der Höhe des Landeplatzes. Auf dem Mond liegt sie südlich davon, auf dem Mars nördlich; ist dort gebaut, kommen
die anderen Seiten dran, sonst keine (steht im Log, nächster Versuch beim nächsten Start). Geschützt ist sie wie die Station. Abstellen
darf man Fahrzeuge weiterhin überall. Andere Teile fragen Landeplätze und Bahn einer Basis mit `BaseDirectory.airfield` ab.

### Nebenbasen und kaputte Basen

Sie entstehen in neuen Chunks; erkundetes Land bleibt, wie es ist. Die ersten drei Nebenbasen einer Welt sucht das Plugin selbst (höchstens
zwölf Plätze je Start), damit es ein Ziel für Missionen gibt.

- **Abstand:** mindestens 512 Blöcke zum Welt-Spawn und 300 zur Hauptstation. Je Feld von 384×384 Blöcken gibt es höchstens eine Basis, in einem
  von vier Feldern eine Nebenbasis, in drei Vierteln der anderen eine kaputte. Zwei Basen sind mindestens 80 Blöcke auseinander.
- **Boden:** höchstens 10 Blöcke Höhenunterschied, sonst bis zu 24 Blöcke daneben oder gar nicht (auf dem Mond stand an 13 von 16 geprüften Plätzen eine). Eine nach der
  anderen wird gebaut, jede dauert etwa 3 Sekunden.
- **Vier Grundrisse** (`BaseLayout`), jeder gedreht und gespiegelt: ein Raum, Kuppel, Kuppel mit Arbeitsraum, Raum mit Gewächshaus. Alles
  liegt im Umkreis von 16 Blöcken, nur der kleine Landeplatz der Nebenbasen (Radius 6) vor der Tür nicht.
- **Ladepad:** Mit `battery` bekommt jede Nebenbasis [eins](suit-and-tools.md#akku-und-abnutzung) (`BasePads`), auch eine von früher.

**Ein Ziel für alles** (`compass/WayCompass`): Es gilt immer das zuletzt gewählte. Wer fährt, sieht es an der Nadel in Leiste und Menü, zu Fuß am Kompass im
Inventar; beim Ein- und Aussteigen wechselt das von selbst. In einer anderen Welt ruht das Ziel, bis man dort ist: Wer ein Raumschiff fliegt, wird gefragt, ob er
hinfliegen will, alle anderen lesen, wie sie hinkommen. Das gilt für Basen und Missionen.

**Kompass:** `/bases <base>` gibt einen Kompass zur Basis, `/mission` einen zum Ziel oder zur Abgabe der verfolgten Mission (auch zum Missionsleiter,
am liebsten in derselben Welt). Die Meter stehen in der Actionbar, solange man ihn hält und nicht in einem Fahrzeug sitzt. Er bleibt im eigenen
Inventar und lässt sich nirgends ablegen. Weg ist er 30 Blöcke vor der Mitte der Basis, 10 Blöcke vor dem Ort der
Mission, sobald die Mission dort nichts mehr will, beim Wegwerfen, beim Tod, beim Verlassen
und mit einem neuen Kompass. Bedrock-Spieler sehen einen Leitstein-Kompass, den Geyser übersetzt.

**Nebenbasis:** geschützt wie die Hauptstation (auch 30 Blöcke darum), sobald der erste Block steht. Mit Betten, Werkbank, Ofen, Lufterzeuger, zwei
Lagerkisten, einer [Stationskiste](#stationskiste), Endertruhe und einem Fass mit einmaliger Beute. Jede hat einen Namen (z. B. Aurora auf dem Mond, Olympus auf dem Mars). Wer als
Erster hinkommt, entdeckt sie: Ab dann führt `/warp base_<name>` alle hin (mit `warps` in CyberEnte), und ihr Lager steht an jeder Endertruhe. Das
[Lager](#lager) gehört zu Welt und Name; in einer neu erzeugten Welt mit demselben Namen ist es wieder da.

**Kaputte Basis:** derselbe Bau mit Löchern, dunklen Lampen und Spinnweben, nicht geschützt, jeder darf sie abbauen. Ein oder zwei Kisten mit
Beute, manchmal steht noch der Lufterzeuger (nur mit dem Schalter `airGenerator`). In einer Kiste liegt dazu ein **Space Coin** als Item über 30 bis
120, wenn Items für Geld in Core eingeschaltet sind. Er entsteht erst, wenn jemand die Kiste zum ersten Mal öffnet oder abbaut, und
für jede Kiste nur einmal.

## Lager

Jeder Spieler hat in jeder fertigen Station (Mond und Mars) ein eigenes Lager. Es beginnt mit 27 Plätzen, für **Space Coins** kommen Reihen zu 9 Plätzen bis
54 dazu, danach eine zweite Seite. Wer schon mehr hat, behält es; ist das Geld in Core aus, bleibt es, wie es ist.

**Aufruf:** Kisten und Endertruhe in den Stationen · **Einstellen:** `config.json` (`storage`), [Preise](../configuration.md#lager)

- **Zugriff:** Die Kisten der Station öffnen das Lager dort, jede Endertruhe im geschützten Bereich die aller Stationen. Nebenbasen haben je ein eigenes,
  gefundene stehen mit an der Endertruhe.
- **Lagerraum:** Neue Stationen haben am Eingang einen Lagerraum mit Kisten und [Stationskiste](#stationskiste), die Endertruhe steht am anderen Ende. Fertige
  Stationen von früher bekommen einmal zwei Kisten und eine Endertruhe dazu, nur auf freie Plätze; hat jemand alle Plätze für die Endertruhe verbaut, steht es
  im Log. Eine Kiste mit Inhalt von früher öffnet sich normal, bis sie leer ist; Kisten von Spielern bleiben Kisten.
- In anderen Welten ändert sich nichts.
- **Sicherheit:** Jede Änderung steht mit dem Inventar in derselben Spielerdatei und geht dann in die Datenbank, nach einem Absturz oder Ausfall wird sie
  nachgetragen. Ohne Datenbank bleibt das Lager zu. Solange es auf einem Server offen ist, öffnet es kein anderer. Lager und Stationskisten gelten je Server
  oder Gruppe von `space` ([Daten je Server](../configuration.md#daten-je-server)).

## Stationskiste

Mit `stationChest`: Die Redstone-Truhe im Lagerraum neuer Stationen und Nebenbasen gehört allen Spielern der Station.

- **Benutzen:** Ein Klick auf ein Item legt den Stapel hinein oder nimmt ihn heraus, Rechtsklick nimmt die Hälfte oder legt eines hinein.
  Mehrere sehen gleichzeitig hinein, auch von zwei Servern: Änderungen erscheinen sofort, von anderen Servern nach etwa einer Sekunde.
  Geliehenes für Missionen und sehr große Items kommen nicht hinein.
- **Erkennen:** Über der Truhe steht „Stationskiste – Gehört allen“. Der erste Klick öffnet ein Menü mit Erklärung, den Seiten (wie voll sie sind) und dem
  Verlauf, der nächste eine Seite.
- **Platz:** 324 Plätze (6 Seiten zu 54), kostenlos und fest. Dazukaufen kann man nichts (User, 2026-12-29). Kisten von früher haben den Platz auch, ihr Inhalt bleibt, wo er
  liegt; wer mehr Seiten hat, behält sie. Früher Eingezahltes bleibt nur vermerkt. Eine Einzahlung, die beim Update noch offen war, kommt zurück.
- **Verlauf:** Wer hat wann was hineingelegt oder genommen, mit Suche.
- **Sicherheit:** Jeder Klick ist ein Auftrag mit eigener Nummer. Er steht mit dem Inventar in der Spielerdatei, bevor die Datenbank
  ihn ausführt, und die führt jede Nummer nur einmal aus. Nach Absturz oder Ausfall fragt der Server mit derselben Nummer noch einmal.
- **Alte Stationen** haben keine. Liegt in der Truhe etwas von früher, bleibt sie eine normale Kiste, bis sie leer ist.
