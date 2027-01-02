# Weitere Funktionen

[Alle Funktionen](../features.md)

## Huhn beschwören

Rohes oder gebratenes Hähnchen auf Ackerboden setzen (`chicken`): Ein Küken steigt aus dem Boden, dreht sich in einer Partikel-Spirale und wird nach 10 Sekunden zum Huhn. Der Stil ist
zufällig (Magie, Feuer, Natur, Frost, Party, Seelen), nie zweimal derselbe hintereinander. Je Ackerboden geht nur eine Beschwörung gleichzeitig, sonst wird kein Hähnchen verbraucht. Mit
`chickenReward` kommt danach zufällig ein Hase, ein Blitz, Partikel oder eine kleine Struktur mit Beute.

## Seitenleiste

Rechts am Rand (`scoreboard`): Logo, Servername, Versionen von Space und Core, Welt, Space Coins und die aktive Mission mit Stand und Weg, dazu eigene Position und Abstand, wenn der Weg in dieser
Welt Koordinaten hat. Geld und Mission sind höchstens 5 Sekunden alt. Jeder blendet sie mit `/sidebar` aus.

- **Zeilen wählen:** In den `/settings` schaltet jeder Server und Versionen, Welt und Position, Geld sowie Mission und Ziel einzeln. Ohne „Namen vor den Werten“ stehen nur die Werte da, bei einer
  Mission der Abstand statt der Koordinaten. Für alle, die nichts gewählt haben, gilt der Abschnitt [`sidebar`](../configuration/switches.md#sidebar) der Schalter.
- **Ziel oder Abgabe:** Unterwegs zum Ziel steht nur das Ziel da, auf dem Rückweg (Fracht oder Datenspeicher dabei, Kühe oder Befreite folgen, Objekt bewegt oder an Bord) nur die Abgabe. Beides steht da,
  solange die einen zurückgebracht werden und andere noch draußen sind, auch in der Party.
- **Name und Logo:** Der Servername ist `network.server` in der `config.json` von Core, ohne ihn steht dort „CyberEnte“. Das Logo sehen Java-Spieler mit Resource Pack.
- **Andere Plugins:** Zeigt ein anderes Plugin oder `/scoreboard` dort schon etwas an, bleibt sie weg. Anzeigen in der Tabliste und unter den Namen bleiben. Nicht auf Folia.

## Schwebender Text

Mit `floatingText` ein Item zum Hinstellen: Dort steht ein Text, den der Besitzer schreibt.

- **Aufstellen:** wie einen Block, also nur, wo man bauen darf. Danach fragt ein Fenster nach Text, Farbe und Größe. Wer es schließt, findet „Dein Text“ und ändert ihn später.
- **Am Boden** schwebt er und dreht sich zu jedem. **An der Seite eines Blocks** liegt er flach an, mit dunklem Hintergrund wie in der Space Station, und bleibt, wenn der Block verschwindet.
  Bedrock zeigt beide als schwebenden Text.
- **Größe:** klein, mittel (wie bisher) oder groß, in beiden Fällen. Die Stelle zum Anklicken ist so hoch wie der Text, aber höchstens 1,5 Blöcke breit: auf die Mitte klicken.
- **Ändern und abbauen:** Rechtsklick auf den Text (Bedrock: antippen), nur der Besitzer und wer `cyberente.floating-text.others` hat. Abgebaut kommt das Item zurück.
- **Text:** bis 120 Zeichen, `|` beginnt eine neue Zeile, höchstens vier, eine von acht Farben. Formate und Klick-Befehle bleiben Buchstaben.
- **Grenze:** 10 Texte je Chunk.
- **Bekommen:** [Rezept](../recipes.md) aus Feder und Eichenschild oder `/give <spieler> cyberente:floating_text`.
- **Gespeichert** ist er in der Welt, an einer unsichtbaren Interaction (`cyberente:floating_text…`), nicht in der Datenbank. Ältere Versionen lassen auch Texte an Wänden schweben. Ausgeschaltet ist er unsichtbar und kommt wieder.

Code: `texts/`.

## Töne

In `/settings` unter „Töne“ stellt jeder für sich ein: an, leiser oder aus. Gilt auf allen Servern. Es steht nur da, was eingeschaltet ist.

| Gruppe | Was dazugehört |
|---|---|
| Quaken von anderen | fremde [Quakophone](duck-town.md#erfindungen); das eigene hört man immer |
| Enten in Quakenburg | Enten, Küken und der Quak-Klicker |
| Missionen | angenommen, gefunden, geschafft |
| Waffen | Laser und Raketen, auch von Fahrzeugen und Gegnern |
| Strahlen | Traktorstrahl, Mining-Laser, Gravitationslaser |
| Jetpack | – |
| Warnungen | leerer Akku, Meteorschauer, Gegner in der Nähe |
| Motorgeräusche | wie bisher, steht auch bei der Bedienung der Fahrzeuge (nur an und aus) |

Neue Gruppe: eine Zeile in `sounds/SoundGroup`; abgespielt wird mit `play` oder `around`. Die Töne von Core und CyberEnte gehören nicht dazu.
