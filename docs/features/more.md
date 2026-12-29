# Weitere Funktionen

[Alle Funktionen](../features.md)

[Flaggen](#flaggen) · [Chicken anbauen](#chicken-anbauen) · [Seitenleiste](#seitenleiste) · [Schalter](#schalter)

## Flaggen

Länderflaggen (alle 27 EU-Staaten, Schweiz, Regenbogen, eigene in `flags.json`) wehen an einem selbst gebauten Fahnenmast (an der Spitze oder weiter unten),
oben auf einer Säule oder seitlich an einer Wand (je mind. 3 Blöcke hoch) im Wind – stärker bei Regen und Gewitter.

**Aufruf:** `/flag`, Rechtsklick mit Flaggen-Item · **Einstellen:** `flags`, `flag_wind`, `flag_shop`

- **Setzen:** Flaggen-Item per Rechtsklick setzen (am Mast und auf der Säule hängt die Flagge rechts, mit Shift links; an der Wand ragt sie heraus), mit der
  Hand abschlagen, Rechtsklick zeigt Infos.
- **Größe:** Größe auch als Länge × Höhe (`4x2`).
- **Bedrock:** Bedrock-Spieler sehen ein wehendes Modell aus dem Resource Pack.
- **Wind:** Mit `flag_wind` hat jede Welt einen Wind, der langsam die Richtung wechselt: Flaggen an frei stehenden Masten drehen sich mit.
- **Kaufen:** Mit `flag_shop` steht Iris in der Hauptstation und verkauft alle Flaggen für Space Coins: Flagge wählen (mit Suche), Größe, kaufen. Preise in
  `flag-settings.json`, ein Rezept gibt es nicht. Weitere Verkäufer stellt `/npc create flags` auf.

## Chicken anbauen

Rohes oder gebratenes Hähnchen auf Ackerboden pflanzen und ein Huhn beschwören: ein Küken steigt aus dem Boden, dreht sich immer schneller in einer
Partikel-Spirale und wird nach 10 Sekunden mit einem Effekt zum Huhn; jede Beschwörung hat einen zufälligen anderen Stil (Magie, Feuer, Natur, Frost, Party,
Seelen: eigene Partikel, Klänge, Drehrichtung, Steigen gerade/kreisend/hüpfend, Schluss-Effekt; nie zweimal derselbe hintereinander) (pro Ackerboden nur eine
Beschwörung gleichzeitig, sonst kein Hähnchen verbraucht); optional mit Zufalls-Belohnung (Hase, Blitz, Partikel oder kleine Loot-Struktur daneben).

**Aufruf:** Hähnchen auf Ackerboden setzen · **Einstellen:** `config.json` (`chicken`, `chicken_reward`)

## Seitenleiste

Rechts am Rand: Logo, Servername, Versionen von Space und Core, Welt, Space Coins und die aktive Mission mit Stand und dem Weg, der gerade
zählt, dazu die eigene Position und der Abstand in Klammern, wenn sie in dieser Welt
Koordinaten hat (Geld und Mission höchstens 5 Sekunden alt).

**Aufruf:** automatisch, `/sidebar` · **Einstellen:** `config.json` (`scoreboard`)

- **Ziel oder Abgabe:** Unterwegs zum Ziel steht nur das Ziel da, auf dem Rückweg (Fracht oder Datenspeicher dabei, Kühe oder Befreite folgen, Objekt
  bewegt oder an Bord) nur die Abgabe. Beides steht da, solange die einen zurückgebracht werden und andere noch draußen sind, auch in der Party.
- **Name und Logo:** Der Servername ist `network.server` in der `config.json` von Core, ohne ihn steht dort „CyberEnte“. Das Logo sehen Java-Spieler mit
  Resource Pack.
- **Andere Plugins:** Zeigt ein anderes Plugin oder `/scoreboard` dort schon etwas an, bleibt sie weg. Anzeigen in der Tabliste und unter den Namen (Tode,
  Leben) bleiben. Nicht auf Folia.

## Schalter

Funktionen im laufenden Betrieb an- und ausschalten, ohne Neustart, im gemeinsamen Fenster mit Core und CyberEnte.

**Aufruf:** `/space features` · **Einstellen:** `config.json`
