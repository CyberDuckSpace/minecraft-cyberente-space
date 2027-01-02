# Zufallsrezepte-Welt, Technik

Für Spieler: [Welten](features/worlds.md#zufallsrezepte-welt), einrichten: [Konfiguration](configuration/worlds.md#zufallsrezepte). Pakete `recipes/`, `modes/` und `games/`. **Offen:** Prüfung mit echten Clients.

## Wie es geht

- **Pool:** alle Ergebnisse aller Rezepte (beim Start über `Bukkit.recipeIterator()`, auch eigene). Weil nur Items daraus vorkommen, entstehen keine OP-Items.
- **Eine Vertauschung je Welt und Woche** (`RandomRecipeMapping`, `Map<Material, Material>`): jedes Ergebnis gehört zu genau einem anderen. Fest für die Woche statt bei jedem Craften neu, damit man sich
  Rezepte merken kann und nicht craftet, bis Diamanten kommen.
- **Anzahl** wie im Original, höchstens ein Stapel.
- **Werkbank und 2×2-Feld:** `PrepareItemCraftEvent` tauscht das Ergebnis im Feld. Minecraft gibt heraus, was dort liegt, und fragt nach jeder Runde neu. Deshalb laufen Shift-Klick, Strg+Q, Zifferntasten
  und Ziehen ganz über das Spiel: Reihenfolge, Platz im Inventar, leere Eimer und Flaschen, Statistik und Fortschritte sind wie bei normalen Rezepten.
- **Crafter:** `CrafterCraftEvent`.
- **Entdeckt** ist ein Rezept, wenn man das Item wirklich bekommen hat (`ItemCraftedEvent`), nicht schon beim Klick mit vollem Inventar.
- **Bedrock:** Geyser schickt für alles Klicks wie ein Java-Client, beim Craften aus dem Rezeptbuch einen Shift-Klick. Die Vorschau kann das Original zeigen, man bekommt das getauschte Item.
- **Sonderrezepte** (`ComplexRecipe`) bleiben normal: Ihr Ergebnis übernimmt Daten der Zutaten (Shulkerkiste färben, Werkzeug reparieren, Karten kopieren, Feuerwerk, Trankpfeile).
- **Rezeptbuch:** Der Client zeigt die Original-Ergebnisse, das lässt sich je Welt nicht ändern. Dafür merkt sich der Spieler seine Entdeckungen (`/game recipes list`).

## Jede Woche neu

- **Nichts wird gespeichert:** Der Seed einer Woche folgt aus `recipeSeed` (sonst dem Seed der Welt) und dem Montag, an dem sie begann (`RandomRecipes`, `RecipeCalendar`; Wechsel Montag 4 Uhr, Zeitzone des Servers). Ein
  Server, der da aus war, hat nach dem Start von selbst die richtigen Rezepte, dieselbe Woche ergibt nie andere, und mehrere Welten wechseln zusammen. Die Datenbank ist nicht beteiligt.
- **Im Betrieb** sieht ein Timer jede Sekunde nach (`RecipeShuffle`). Erst er schaltet die Woche weiter, damit alle denselben Moment erleben.
- **Beim Craften:** Der Wechsel legt den Inhalt des offenen Feldes noch einmal hinein. Das Spiel fragt neu, was herauskommt; Zutaten verschwinden oder verdoppeln sich nicht. Liegt ein Ergebnis schon auf dem Mauszeiger, bleibt es.
- **Nachricht:** Am Spieler steht je Welt, welche Mischung er kennt (`recipe_shuffles`). Passt sie nicht mehr, fallen seine Entdeckungen dieser Welt weg und er hört davon: beim Wechsel, beim Betreten oder beim Beitritt,
  je Mischung einmal. Wer noch nie dort war, hört nichts.
- **`reshuffle`** setzt einen neuen `recipeSeed` und geht denselben Weg.

## Eigener Modus

Ohne ihn könnte man billige Items in wertvolle verwandeln und mitnehmen. Random sind die Rezepte deshalb nur, solange die Welt im Modus `random_recipes` ist (`RecipeMode`), sonst bleiben sie normal.

- **Gemeinsam mit Lucky Block** (`modes/`): Anmelden bei Core (`MinigameMode`), Grenzen und gesperrte Space-Sachen (`MinigameBorder`), Hin- und Rückweg (`MinigameJourney`). `games/` stellt daraus `/game`, die Übersicht und die
  [Spielecke](features/worlds.md#spielecke) zusammen. Ein weiteres Spiel braucht ein `Game`, eine Figur und einen Platz.
- **Platz und Bett** (`RecipeStay`): Der letzte Platz wird gespeichert, wenn der Spieler die Welt verlässt, egal wie. Das Spiel kennt nur ein Bett für alle Welten, und das gehört Space: Hier wird das Setzen abgefangen und der
  Platz am Spieler gespeichert. Seelenanker und `/spawnpoint` setzen hier nichts.

## Entscheidungen

- **Eigener Spielmodus, jede Woche neu, Tilda** (User, 2027-01-01). Mit Einsatz spielt man in [Runden](features/worlds.md#runden-mit-einsatz).
- **Zurückgestellt:** Ofen, Räucherofen und Schmelzofen (`FurnaceSmeltEvent#setResult`), Steinsäge (Ergebnis-Slot), Schmiedetisch (`PrepareSmithingEvent#setResult`). Lagerfeuer, Brauen und Amboss bleiben normal.
