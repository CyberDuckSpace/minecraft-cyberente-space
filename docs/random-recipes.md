# Zufallsrezepte-Welt, Technik

Für Spieler: [Welten](features/worlds.md#zufallsrezepte-welt), einrichten: [Konfiguration](configuration/worlds.md#zufallsrezepte). Paket `recipes/`. **Offen:** Prüfung mit echten Clients.

## Wie es geht

- **Pool:** alle Ergebnisse aller Rezepte (beim Start über `Bukkit.recipeIterator()`, auch eigene). Weil nur Items daraus vorkommen, entstehen keine OP-Items.
- **Feste Vertauschung je Welt** (`RandomRecipeMapping`, `Map<Material, Material>`): jedes Ergebnis gehört zu genau einem anderen, Seed ist `recipeSeed` oder der der Welt. Fest statt bei jedem Craften neu, damit man sich
  Rezepte merken kann und nicht craftet, bis Diamanten kommen.
- **Anzahl** wie im Original, höchstens ein Stapel.
- **Werkbank und 2×2-Feld:** `PrepareItemCraftEvent` tauscht das Ergebnis im Feld. Minecraft gibt heraus, was dort liegt, und fragt nach jeder Runde neu. Deshalb laufen Shift-Klick, Strg+Q, Zifferntasten
  und Ziehen ganz über das Spiel: Reihenfolge, Platz im Inventar, leere Eimer und Flaschen, Statistik und Fortschritte sind wie bei normalen Rezepten.
- **Crafter:** `CrafterCraftEvent`.
- **Entdeckt** ist ein Rezept, wenn man das Item wirklich bekommen hat (`ItemCraftedEvent`), nicht schon beim Klick mit vollem Inventar.
- **Bedrock:** Geyser schickt für alles Klicks wie ein Java-Client, beim Craften aus dem Rezeptbuch einen Shift-Klick. Die Vorschau kann das Original zeigen, man bekommt das getauschte Item.
- **Sonderrezepte** (`ComplexRecipe`) bleiben normal: Ihr Ergebnis übernimmt Daten der Zutaten (Shulkerkiste färben, Werkzeug reparieren, Karten kopieren, Feuerwerk, Trankpfeile).
- **Rezeptbuch:** Der Client zeigt die Original-Ergebnisse, das lässt sich je Welt nicht ändern. Dafür merkt sich der Spieler seine Entdeckungen (`/recipes`).

## Eigene Welt-Gruppe

Ohne sie könnte man billige Items in wertvolle verwandeln und mitnehmen; `/recipes reshuffle` warnt dann. Endertruhe und Portale umgehen die Trennung und sind deshalb gesperrt, auch für Items, Loren und Mobs. Auf Folia muss
die Welt in der `bukkit.yml` stehen.

## Entscheidungen

- Eigene Welt (`chaos`) mit eigener Gruppe, die Zuordnung bleibt fest, OPs mischen neu.
- **Zurückgestellt:** Ofen, Räucherofen und Schmelzofen (`FurnaceSmeltEvent#setResult`), Steinsäge (Ergebnis-Slot), Schmiedetisch (`PrepareSmithingEvent#setResult`). Lagerfeuer, Brauen und Amboss bleiben normal.
