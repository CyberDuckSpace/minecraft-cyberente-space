# Autos und Mods

Jeder sieht dasselbe Auto so gut, wie sein Spiel es kann. Der Server entscheidet pro Spieler
(`vehicles/CarViewers#viewOf`):

| Spieler | sieht | Entity |
|---|---|---|
| Java ohne Pack | Blöcke | `BlockDisplay` |
| Java mit Pack | Modell aus dem Pack | `ItemDisplay` mit Item-Modell `cyberente:car_<…>` |
| Java mit Mod | dasselbe Modell mit drehenden und lenkenden Rädern, auch ohne Pack | dasselbe `ItemDisplay` |
| Bedrock (Geyser) | Modell aus dem Pack | unsichtbarer Rüstungsständer mit dem Item auf dem Kopf |

`<…>` ist die Farbe beim klassischen Auto, sonst `<modell>_<farbe>`. Fahren, Schaden und Speichern macht immer der Server; keine Mod ist nötig.

## Java-Mod

Das [Java-Addon](https://github.com/keksgauner/minecraft-cyberente-java-addon) kann das (`docs/server-cars.md` dort).
Es registriert den Kanal `cyberente:cars`. Der Server schickt darüber nichts und zeigt dann das `ItemDisplay` auch ohne
Pack. Die Mod bringt eine Kopie der Modelle mit, mit Pack gelten die des Packs. Räder, Lenkung und Neigung leitet sie aus
Weg und Drehung (`left_rotation`) ab, das Maul zeichnet sie nach den Stufen des Packs.

Damit das so bleibt:

- Item-Modelle heißen `cyberente:car_…`, Reifen haben die Textur `cyberente:item/car/tire`, vorne ist -Z.
- Item-Definitionen bestehen nur aus `model`, `composite` und `range_dispatch`.
- Nach Änderungen an den Autos im Pack in der Mod `scripts/copy_car_assets.py` ausführen.

Die eigenen Autos des Java-Addons (`cyberente_addon:battle_car`) gibt es weiter nur mit der Mod auf einem Fabric-Server.

### Maul des Kampfautos

Das Zubeißen läuft wie in den Addons (`vehicles/BiteAnimation`): 16 Ticks lang, der Schaden kommt im 5. Tick, wenn das Maul
zuschnappt. Der Server schickt nur eine Zahl, das Pack hat für jede ein Modell:

| Zahl | Tick | Maul |
|---|---|---|
| 0 (oder keine) | sonst | zu, am Auto |
| 0,05 / 0,1 | 1–2 / 3 | reißt auf |
| 0,2 | 4 | weit offen, schießt vor |
| 1 | 5, 8, 9 | zu, ganz draußen (0,7 Blöcke) |
| 0,95 | 6–7 | draußen, halb offen (kaut) |
| 0,86 bis 0,29 | 10–14 | zu, zieht sich zurück; die Zahl ist, wie weit es draußen ist |

Eine Mod kann auch ihre eigene Animation starten, sobald die Zahl von 0 auf mehr springt.

## Bedrock

Bedrock-Spieler kommen über Geyser. Was geht und was nicht:

- **Resource Pack vom Server:** geht, Geyser liefert es aus. Darüber laufen die Modelle, auch Animationen und bewegte Knochen.
- **Behavior Pack und Skripte des Bedrock-Addons:** gehen nicht. Sie laufen nur auf einem Bedrock-Server, und Geyser ist keiner.
- **Addon beim Spieler erkennen:** geht nicht, der Client sagt es dem Server nicht.
- **Eigene Bedrock-Entity statt Rüstungsständer:** mit einer Geyser-Erweiterung möglich. Sie meldet in
  `GeyserDefineEntitiesEvent` eine Entity `cyberente:car` an, ersetzt in `ServerSpawnEntityEvent` den Rüstungsständer und
  gibt Modell, Farbe, Lenkung und Maul als Entity-Eigenschaften weiter. Client-Entity, Geometrie und Animationen des Addons (nur dessen Resource-Teil)
  kämen ins Pack. Das ist nicht gebaut und nicht ausprobiert.

Deshalb sehen heute alle Bedrock-Spieler dasselbe Modell; Räder und Maul bewegen sich dort nicht.

### Lichter

Das Modell am Rüstungsständer weiß nicht, ob jemand fährt, bremst oder wie dunkel es ist. `vehicles/BedrockSignal` sagt es ihm mit
dem linken Bein des Ständers, das niemand sieht. Geyser macht aus dessen Winkel `q.skin_id`, das Pack liest sie dort
(`docs/development.md` im Pack).

- Winkel um Z = Zustand × 10 + 5 Grad, bei 0 kein Winkel. Zustand = Summe aus 1 (Fahrer), 2 (dunkel), 4 (bremst).
- Autos und Boote (`vehicles/CarLights`): dunkel ab Lichtstufe 7, wieder hell ab 10, gefragt zweimal je Sekunde. Bremslichter bleiben
  mindestens 6 Ticks an. Raumschiffe melden nur den Piloten.
- Ohne Fahrer ist der Zustand ab dem nächsten Tick 0. Ein Paket gibt es nur beim Wechsel und nur für Bedrock-Spieler.
- Ein altes Pack beachtet das Bein nicht. Ein neues Pack lässt ohne diese Angabe alles aus, was einen Fahrer braucht.
