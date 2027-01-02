# UFO, Raumschiffe und Flugzeuge

[Alle Funktionen](../features.md) · [Bedienung, Besitzer, Färben](vehicles.md) wie bei allen Fahrzeugen · [Bordwaffen](combat.md#bordwaffen)

Aus dem Shop oder von der [Werkbank](../recipes.md), Admins geben sie mit `/give <spieler> cyberente:<id>`.

| | Schalter | `<id>` | Plätze | Tempo | Dazu |
|---|---|---|---|---|---|
| UFO | `ufo` | `ufo` | 4 | 65 km/h | Strahl, Blitz, 6 Tiere |
| Späher | `ships` | `ship_scout` | 1 | 117 km/h | – |
| Rettungsschiff | `ships` | `ship_rescue` | 6 | 58 km/h | 4 Plätze für Tiere und Gerettete, schwacher Laser |
| Frachter | `ships` | `ship_freighter` | 2 | 39 km/h | Laderaum mit 54 Plätzen, schwacher Laser |
| Jäger | `ships` | `ship_fighter` | 2 | 84 km/h | Laser, Raketen |
| Sportflugzeug | `planes` | `plane_sport` | 1 | 130 km/h | – |
| Reiseflugzeug | `planes` | `plane_travel` | 7 | 84 km/h | – |
| Frachtflugzeug | `planes` | `plane_cargo` | 3 | 65 km/h | wie der Frachter, ohne Laser |
| Kampfflugzeug | `planes` | `plane_combat` | 2 | 104 km/h | Laser, Raketen |

**Aussehen:** mit Resource Pack eigene Modelle, sonst Block-Displays gleicher Form, auf Bedrock über Geyser. Ein leuchtender blauer Streifen zeigt dem Piloten des UFOs, wo
vorne ist.

## Fliegen und reisen

- **Fliegen:** W/S, A/D, Leertaste hoch, Sprinten runter; Bedrock lenkt mit dem Blick.
- **Aussteigen in der Luft:** Spieler und leeres Schiff fallen schnell und werden kurz vor dem Boden abgefangen. Über dem Spieler öffnet sich dort bis zur Landung ein
  Fallschirm aus Wolle, auf Bedrock nur ein Block Wolle. Über dem Leeren steht ein leeres Schiff nach fünf Sekunden am
  Spawn. Es sinkt nie auf Fahrzeuge oder Spieler, sondern fliegt auf freien Boden daneben.
- **Reisen** (nicht mit Flugzeugen): „Reiseziel“ in der Leiste oder ein Flug an den Rand des Himmels öffnet die Auswahl der Welten. Das Schiff wechselt mit allen an Bord die Welt
  und landet von selbst auf einem freien Landeplatz, auf der Erde am Spawn oder daneben. Noch einmal „Reiseziel“ bricht den Start ab.
- **Kurz blind:** Über dem Himmel wird es erst eine halbe Sekunde dunkel, für alle an Bord, die das in `/settings` nicht ausgeschaltet haben. Bricht der Pilot vorher ab oder
  steigt aus, bleibt das Schiff mit den anderen hier. Das Dunkel gehört zu CyberEnte.
- **Landeplatz belegt:** Das Schiff nimmt einen freien daneben. Ist keiner frei, bleibt es 5 Blöcke darüber, mehrere mit Abstand übereinander, und landet, sobald frei ist; jede
  Flugtaste gibt dem Piloten die Steuerung.
- **Parkhilfe** (nicht für Flugzeuge): Fliegt der Pilot bis 48 Blöcke neben einem freien Landeplatz, steht es unten neben Tempo und Höhe. **Taste 8** (Bedrock: Bild 8 in der
  Leiste antippen) landet dort von selbst, ohne diese Taste passiert nichts. Ist das letzte Fach der Leiste belegt, steht „Landen“ nur im Bordmenü.
  - **Wohin:** Landeplätze der Stationen, Nebenbasen und Space Station, der nächste freie zuerst. Gibt es keinen, der ebene, freie Boden unter dem Schiff oder direkt daneben,
    wenn es langsam und höchstens 40 Blöcke hoch fliegt. Nie Boden in geschützten Gebieten (Stationen, Stadt, Space Station, Spawn) oder hinter der Weltgrenze.
  - **Reserviert:** Ab der Bestätigung nimmt kein anderes Schiff diesen Platz. Kam jemand zuvor, fliegt es zum nächsten.
  - **Abbrechen:** Jede neu gedrückte Flugtaste gibt sofort die Steuerung zurück. Wer beim Bestätigen noch eine hält, bricht damit nicht ab. Steigt der Pilot unterwegs aus, landet
    das Schiff trotzdem dort.

## UFO

- **Blitz:** Linksklick des Piloten, höchstens zweimal pro Sekunde. Nimmt allen direkt darunter (32 Blöcke tief, Radius 3,5) drei Herzen; Spielern nur, wenn PvP erlaubt ist, und
  niemandem in der Space Station.
- **Strahl halten** zieht alle darunter hoch (Radius 2, 5 Blöcke pro Sekunde; der Name in der Leiste zeigt, wie viele): Spieler auf einen freien Platz, bis zu sechs Tiere und
  andere Mobs (`maxAnimalsInUfo`) in den Platz für Tiere, zahme nur vom Besitzer und nicht in der Space Station. Ohne freien Platz hängen Spieler direkt darunter, von den Tieren nur noch eins. Mit `tractorBeam` sind es [weniger](#frachtboxen-und-traktorstrahl).
- **Loslassen** hält alle auf ihrer Höhe fest, sie fliegen mit. **Kurz klicken** lässt sie los, sie sinken ohne Schaden. **Bedrock:** jedes Tippen zieht hoch, hält fest, lässt los.
- **Schieben:** Solange jemand festhängt, stehen „Strahl: höher“ (statt der Hupe) und „Strahl: tiefer“ in der Leiste, im Bordmenü und als `/vehicle up` und `down`. Ein Klick ist 1 Block, ein Tippen
  2, gehaltene Taste immer weiter; nie ins UFO oder in den Boden. Spieler nur mit `beamMovesPlayers` ([`vehicle.json`](../configuration/vehicles.md#vehiclejson)).
- **Tiere absetzen:** in der Leiste das letzte, im Bordmenü jedes einzeln, dort auch als Item. Nicht aus mehr als 32 Blöcken Höhe, in Wände, Lava, Feuer oder die Leere und nicht in
  der Space Station. Ein Tier behält Name, Farbe, Alter, Besitzer und Leben; das Item setzt es genau einmal wieder ab.
- **Verschont** von Blitz und Strahl: Mitflieger, Zuschauer, Unsichtbare (`/vanish`), fliegende Spieler, Unverwundbare, Missionsleiter und Bosse.

## Raumschiffe

- **Rettungsschiff:** Rechtsklick des Piloten nimmt Tiere unter dem Schiff mit (aus der Luft 3,5 Blöcke um die Mitte und bis 10 Blöcke tief, am Boden 6 Blöcke rundum), zahme nur vom
  Besitzer, dazu Gerettete aus Missionen. Ist das Schiff mehr als 16 Blöcke weiter gelandet, lässt der nächste Rechtsklick alle heraus, das Bordmenü auch einzeln oder als Item
  (Gerettete nicht). In der Space Station steigen keine Tiere ein.
- **Frachter:** Den Laderaum öffnen Rechtsklick des Piloten, `/vehicle cargo` auf jedem Platz und von außen das Menü.
- **Ladung** steht im Schiff oder im eingepackten Item, nie in beiden, und übersteht Neustart, Reise und Einpacken. Ein beladenes Schiff als Item verschwindet, verbrennt und
  explodiert nicht. Über 32 KB (viele volle Shulkerkisten) muss vor dem Einpacken etwas heraus, und beladene Schiffe passen nicht in einen Laderaum.

## Flugzeuge

- **Wo:** in jeder Welt, auch auf Mond und Mars, nie von einer Welt in die andere. Ganz oben steigen sie nicht weiter.
- **Einfach wie das UFO** (Standard): senkrecht hoch und runter, ohne Taste schweben.
- **Mit Anlauf** (`/settings`, Fahrzeug-Steuerung, „Flugzeug starten“, gilt je Server oder Gruppe von `settings`): Vorwärts beschleunigt, ab 43 km/h hebt Springen ab; dafür reichen 9
  bis 18 Blöcke. Ohne Gas gleitet es, unter 43 km/h sinkt es, höchstens 7 Blöcke je Sekunde. Sprinten sinkt, Rückwärts bremst, am Boden rollt es damit zurück. Die Actionbar sagt,
  was gerade geht, und zeigt ab 300 Blöcken Pfeil und Entfernung zur Startbahn der Hauptstation. Zu allen Basen führt `/bases`.
- **Sicher:** An einer Wand bleibt es stehen und sinkt, vor der Weltgrenze hält es an, vor ungeladenen Chunks wartet es. Es geht nie kaputt, niemand wird verletzt. Steigt der Pilot
  aus oder verlässt er den Server, landet es von selbst.

## Frachtboxen und Traktorstrahl

Kisten mit eigenem Inhalt: aufstellen, öffnen, mit dem Gravitationslaser bewegen, leer wieder einpacken; nur für den Besitzer und seine Party. Zwei Schalter: `cargoBoxes` und
`tractorBeam`. Beide Größen gibt es bei Nova in der Space Station, klein mit 27, groß mit 54 Plätzen.

| | UFO | Rettungsschiff | Frachter | Frachtflugzeug |
|---|---|---|---|---|
| Boxen | 1 kleine | 2 kleine | 4, auch große | 4, auch große |
| Spieler und Tiere zusammen, mit `tractorBeam` | 4 | 8 | 12 | 8 |
| Beladen | Strahl | hinten oder Strahl | hinten oder Strahl | hinten oder Strahl |

- **Aufstellen** auf Welten mit Station, auch in der Station, höchstens 12 je Spieler ([`auction.json`](../configuration/storage.md)). Hinein kommt nichts mit eigenem Inhalt:
  keine Boxen, Shulkerkisten, Bündel, beladenen Schiffe oder Rucksäcke.
- **Einladen:** eine Sekunde ruhig hinten an die Öffnung halten, dann das Ziel wählen. Steht das Schiff an der Zielstation, kommt der Inhalt in das Lager des Besitzers, die leere Box
  bleibt an Bord. Packt man das Schiff ein, bleiben die Boxen darin.
- **[Auftrag](trade.md#abholaufträge):** ein Knopf in der Box. Sie ist dann zu, nur der Fahrer bewegt sie. Abgeliefert ist sie, wenn er mit ihr in der Station steht oder landet: Inhalt
  und leere Box liegen im Lager des Kunden, der Fahrer bekommt den Lohn. Gibt er auf, steht die Box am alten Platz und wartet versiegelt auf den nächsten. Ist die Zeit um, kommen Inhalt
  und leere Box von selbst ins Lager, wo auch immer sie gerade ist: am Platz, im Laser, in einem eingepackten oder zerstörten Schiff.
- **Verladekisten** werden zu großen Boxen, mit Inhalt und Auftrag, sobald niemand damit unterwegs ist.
- **Verloren:** Ist die Welt weg oder die Box 24 Stunden in einem Schiff, holt der Besitzer Box und Inhalt in ein Lager (`/auction orders`, Meine Frachtboxen).
- **Strahl** der anderen Schiffe: wie beim UFO. Spieler bekommen freie Sitze und dürfen jederzeit aussteigen, Monster und fremde zahme Tiere bleiben unten. Reichweite, Tempo und Anzahl
  kann man [aufrüsten](tools.md#aufrüsten).
