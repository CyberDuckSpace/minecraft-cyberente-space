# Autos und Mods

Jeder sieht dasselbe Auto so gut, wie sein Spiel es kann. Der Server entscheidet pro Spieler
(`vehicles/CarViewers#viewOf`):

| Spieler | sieht | Entity |
|---|---|---|
| Java ohne Pack | Blöcke | `BlockDisplay` |
| Java mit Pack | Modell aus dem Pack | `ItemDisplay` mit Item-Modell `cyberente:car_<…>` |
| Java mit Mod | was die Mod daraus macht | dasselbe `ItemDisplay` |
| Bedrock (Geyser) | Modell aus dem Pack | unsichtbarer Rüstungsständer mit dem Item auf dem Kopf |

`<…>` ist die Farbe beim klassischen Auto, sonst `<modell>_<farbe>`. Fahren, Schaden und Speichern macht immer der Server; keine Mod ist nötig.

## Java-Mod

Fertig ist die Erkennung auf dem Server. Die Mod muss:

1. **Sich melden:** den Kanal `cyberente:cars` registrieren (in Fabric reicht `PayloadTypeRegistry` mit einem Empfänger in
   `ClientPlayNetworking`). Der Server schickt darüber nichts, er liest nur, dass es ihn gibt, und zeigt dann das `ItemDisplay` statt der Blöcke, auch ohne Pack.
2. **Modelle mitbringen:** die Item-Modelle `cyberente:car_<…>`, sonst sieht man ohne Pack ein kaputtes Modell.
3. **Das Auto erkennen:** ein `ItemDisplay`, dessen Item (`minecraft:paper`) ein Item-Modell mit `cyberente:car_` hat. Statt des Items zeichnet die Mod ihr eigenes Modell. Die Drehung steht in der
   Transformation (`left_rotation`), nicht in der Drehung der Entity. Der Ursprung der Transformation ist der Fahrerplatz.
4. **Bewegung ableiten:** Raddrehung aus dem Weg pro Tick, Lenkung aus der Änderung der Drehung. Das Maul des Kampfautos steht
   in `custom_model_data.floats[0]` (0 bis 1, siehe unten).

Die Autos des [Java-Addons](https://github.com/keksgauner/minecraft-cyberente-java-addon) sind eigene Entities und
funktionieren nur mit der Mod auf dem Server. Auf Paper gibt es sie nicht; die Mod müsste die Schritte oben zusätzlich können.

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
