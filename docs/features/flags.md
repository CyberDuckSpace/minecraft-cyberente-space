# Flaggen

[Alle Funktionen](../features.md) · Schalter: `flags`, `flagWind`, `flagShop` · Grenzen und eigene Entwürfe: [Einstellen](../configuration/flags.md)

Die 27 EU-Staaten, Schweiz, Regenbogen und eigene Entwürfe wehen an selbst gebauten Masten, Säulen und Wänden, stärker bei Regen und Gewitter.

**Aufruf:** Rechtsklick mit dem Flaggen-Item, [`/flag`](../commands.md). Das Item gibt es frei mit `/flag item` oder mit `flagShop` bei Iris in der Space Station; ein Rezept gibt es nicht.
Weitere Verkäufer: `/npc create flags`.

## Setzen und entfernen

| Halt | Was zählt |
|---|---|
| Mast | ein Block aus Zäunen, Mauern, Eisengittern, Ketten, Endstäben oder Blitzableitern, an der Spitze oder weiter unten |
| Säule | Oberseite von mindestens 3 vollen Blöcken übereinander; kein Glas, keine Stufen, Treppen oder Laub |
| Wand | Seite eines vollen Blocks in einer mindestens 3 Blöcke hohen Wand; die Flagge ragt heraus |

- **Seite:** An Mast und Säule hängt sie rechts vom Spieler, mit Shift links.
- **Platz:** Das Tuch hängt nur durch Luft, Pflanzen, Fackeln und Ähnliches. Je Block eine Flagge, höchstens `maxPerChunk` je Chunk, kein Limit je Spieler (User).
- **Größe:** `klein`, `mittel`, `groß` (0,13, 0,2, 0,3 Blöcke je Pixel), eine Länge ab 1 Block (`4`, die Höhe folgt dem Bild) oder Länge × Höhe (`4x2`, Höhe ab 0,5), dann wird das Bild
  gestreckt. Üblich ist 3 × 1,8 Blöcke.
- **Abbauen:** Linksklick genügt, das Item fällt herunter (nicht im Kreativmodus). Jeder darf jede Flagge entfernen (User), auch mit `/flag remove`. Fehlt der Block, an dem sie hängt, fällt sie
  ab, bei einer Säule auch, wenn einer der zwei darunter fehlt. Kolben schieben einen Mast mit Flagge nicht. `/worlds delete` löscht alle ohne Item.
- **Rechtsklick** auf die Flagge zeigt Land, Größe und wer sie gesetzt hat.

## Wind

Mit `flagWind` hat jede Welt einen Wind, der langsam die Richtung wechselt, höchstens 0,9° pro Sekunde. Wie stark es weht, bestimmt das Wetter.

| Flagge | Verhalten |
|---|---|
| an einem frei stehenden Mast, auch weiter unten oder gestreckt | dreht sich mit dem Wind |
| an einem Mast mit Blöcken in Reichweite des Tuchs | bleibt, wie sie gesetzt wurde |
| auf einer Säule, an einer Wand | bleibt |

- **Frei stehend** heißt: Im ganzen Kreis, den das Tuch überstreicht, sind nur durchlässige Blöcke; der eigene Mast zählt nicht, ein zweiter schon. Nicht geladene Chunks und fremde Regionen (Folia)
  gelten als frei. Baut jemand etwas in den Kreis, dreht sich die Flagge zurück.
- Flaggen, die sich nicht drehen, wehen bis zur Hälfte schwächer, je mehr der Wind von vorne kommt.

## Bedrock

Bedrock kennt keine Displays. Es sieht ein wehendes Modell aus dem [Resource Pack](https://github.com/CyberDuckSpace/minecraft-cyberente-resource-pack), **noch auf keinem echten Gerät geprüft**.

- **Nur mitgelieferte Entwürfe** sind im Pack, eigene sind auf Bedrock nicht zu sehen.
- Gestreckte Flaggen werden dort gleichmäßig nach der Länge skaliert. Die Welle bleibt immer gleich.
- Ob ein Linksklick zum Abbauen ankommt, ist offen; sonst helfen `/flag remove` und der Abbau des Masts.

## Technik

Paket `flags/`. Entscheidungen: [ADR-017, ADR-069](https://github.com/CyberDuckSpace/minecraft-cyberente/blob/master/docs/decisions.md).

- **Bild:** Eine Flagge ist ein Pixelraster. Jede Spalte besteht aus Block-Displays, gleiche Farben übereinander sind eins (Deutschland 45, Frankreich 15, Schweiz etwa 26).
  `FlagDesigns` lädt, `FlagGrid` zerlegt.
- **Welle** (`WaveAnimation`): je Spalte ein Winkel, die Spalten hängen aneinander, darum entstehen keine Lücken. Der Client interpoliert. Sieht niemand zu, rechnet der Server nichts.
- **Wind** (`WindDirection`): folgt allein aus Weltname und Spielzeit, gespeichert wird nichts. `FlagRoom` prüft alle 2 Sekunden den Kreis, `FlagTurn` dreht mit höchstens 20° pro Sekunde.
- **Item** (`FlagItem`, die einzige Stelle mit den Schlüsseln): ein Banner mit `cyberente:flag_design`, `flag_scale` (Blöcke je Pixel), `flag_scale_y` nur bei gestreckten, `flag_version`.
  Umbenannt gilt es weiter, ein Banner ohne die Daten ist nie eine Flagge. Werfer, Webstuhl und Werkbank nehmen es nicht an.
- **Speicher:** Tabelle `flags`, beim Start ganz im Speicher (`FlagRegistry`, `FlagIndex`). `scaleY` und `mount` leer heißt: wie `scale`, am Mast. Displays sind nicht persistent, `FlagSpawner` stellt sie
  beim Laden des Chunks auf. Ist der Mast dann weg, fällt das Item herunter.
- **Datenbank weg:** Eine eben gesetzte Flagge wird abgebaut, das Item kommt zurück. Vor dem ersten Laden lässt sich keine setzen, neuer Versuch alle 30 Sekunden.
- **Klickfläche:** `Interaction`-Entities nebeneinander, je höchstens 0,6 Blöcke breit, weil sie so tief wie breit sind.
- **Bedrock** (`BedrockFlagModel`): ein unsichtbarer Rüstungsständer mit `cyberente:flag_<id>` auf dem Kopf, nur für Bedrock sichtbar. Das Pack ist für 0,2 Blöcke je Pixel gebaut
  (`scripts/generate_flags.py`), andere Größen macht `SCALE`. Ein Banner per `sendBlockChange` geht nicht: Geyser liest die Daten aus der echten Welt, es bliebe schwarz.
