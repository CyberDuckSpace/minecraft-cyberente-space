# Zufallsrezepte-Welt, Technik

Für Spieler: [Welten](features/worlds.md#zufallsrezepte-welt), einrichten: [Konfiguration](configuration/worlds.md#zufallsrezepte). Paket `recipes/`. **Offen:** Shift-Klick (Phase 2), Prüfung mit echten Clients.

## Wie es geht

- **Pool:** alle Ergebnisse aller Rezepte (beim Start über `Bukkit.recipeIterator()`, auch eigene). Weil nur Items daraus vorkommen, entstehen keine OP-Items.
- **Feste Vertauschung je Welt** (`RandomRecipeMapping`, `Map<Material, Material>`): jedes Ergebnis gehört zu genau einem anderen, Seed ist `recipeSeed` oder der der Welt. Fest statt bei jedem Craften neu, damit man sich
  Rezepte merken kann und nicht craftet, bis Diamanten kommen.
- **Anzahl** wie im Original, höchstens ein Stapel.
- **Werkbank, 2×2-Feld, Crafter:** `PrepareItemCraftEvent`, `CraftItemEvent`, `CrafterCraftEvent`.
- **Shift-Klick** ist abgelehnt: Minecraft rechnet das Rezept dabei neu und würde das Original liefern.
- **Sonderrezepte** (`ComplexRecipe`) bleiben normal: Ihr Ergebnis übernimmt Daten der Zutaten (Shulkerkiste färben, Werkzeug reparieren, Karten kopieren, Feuerwerk, Trankpfeile).
- **Rezeptbuch:** Der Client zeigt die Original-Ergebnisse, das lässt sich je Welt nicht ändern. Dafür merkt sich der Spieler seine Entdeckungen (`/recipes`).

## Eigene Welt-Gruppe

Ohne sie könnte man billige Items in wertvolle verwandeln und mitnehmen; `/recipes reshuffle` warnt dann. Endertruhe und Portale umgehen die Trennung und sind deshalb gesperrt, auch für Items, Loren und Mobs. Auf Folia muss
die Welt in der `bukkit.yml` stehen.

## Entscheidungen

- Eigene Welt (`chaos`) mit eigener Gruppe, die Zuordnung bleibt fest, OPs mischen neu.
- **Zurückgestellt:** Ofen, Räucherofen und Schmelzofen (`FurnaceSmeltEvent#setResult`), Steinsäge (Ergebnis-Slot), Schmiedetisch (`PrepareSmithingEvent#setResult`). Lagerfeuer, Brauen und Amboss bleiben normal.
