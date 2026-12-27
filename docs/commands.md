# Befehle

| Befehl | Alias | Beschreibung | Permission | Standard |
|---|---|---|---|---|
| `/space` | – | Liste der Funktionen mit ihrem Zustand; anklicken schaltet um (Java) | `cyberente.space.features` | OP |
| `/space enable\|disable <funktion>` | – | Schaltet `car`, `ufo`, `moon`, `station`, `cows`, `meteoroids`, `lasers`, `missions`, `mars`, `chicken`, `chicken_reward`, `recipes` oder `worlds` sofort an oder aus und speichert es in `config.json`. Was dabei passiert: [Konfiguration](configuration.md#funktionen) | `cyberente.space.features` | OP |
| `/vehicle` | `/av`, `/auto`, `/car`, `/a` | Spawnt dein Auto (gespeichertes Modell, Farbe und Hupe; anfangs klassisch und rot) und setzt dich hinein | `cyberente.vehicle` | alle |
| `/vehicle model [classic\|sports\|sedan\|compact\|van\|rover]` | `/car model …` | Wählt dein Automodell (Klassisch 43 km/h und 4 Plätze, Sportwagen 72/2, Limousine 54/4, Kleinwagen 36/2, Bus 32/6, Raumauto 43/2 und in Weltraumwelten 100 km/h; Geschwindigkeiten in `vehicle.json`; im Spieler gespeichert, gilt ab dem nächsten Auto). Andere steigen per Rechtsklick auf das Auto ein. Ohne Modell: Java bekommt die Liste im Chat (aktuelles markiert, Klick wählt), Bedrock das Formular „Auto – Modell“ | `cyberente.vehicle` | alle |
| `/vehicle color [color]` | `/car color …` | Mit Farbe: wählt deine Autofarbe (im Spieler gespeichert, das Auto, in dem du sitzt, wird sofort umlackiert; red, blue, light_blue, green, yellow, orange, purple, pink, black, white, gray, cyan; im Chat und Menü deutsch angezeigt). Ohne Farbe: Java bekommt die Farben anklickbar im Chat (aktuelle markiert), Bedrock das Formular „Auto – Farbe“ | `cyberente.vehicle` | alle |
| `/vehicle horn [classic\|melody\|siren\|truck\|bell\|boat]` | `/car horn …` | Wählt deine Hupe und spielt sie dir einmal vor. Ohne Art: Java bekommt die Liste im Chat (aktuelle markiert, Klick wählt), Bedrock das Formular „Auto – Hupe“. Gilt sofort im Auto, in dem du sitzt, und für alle Autos danach (im Spieler gespeichert). Auch im `/menu` unter Auto („Hupe wählen“) | `cyberente.vehicle` | alle |
| `/missions` | `/mission`, `/missionen` | Dein Fortschritt in der Mission und deine Sternpunkte | `cyberente.missions` | alle |
| `/recipes [seite]` | `/rezepte` | In einer Zufallsrezepte-Welt: was du dort schon entdeckt hast (Rezept → Ergebnis), 10 je Seite | `cyberente.recipes` | alle |
| `/recipes reshuffle <welt> [seed]` | `/rezepte` | Schaltet Zufallsrezepte in der Welt ein und mischt sie neu, ohne Seed zufällig (Welt aus `worlds.json`); warnt ohne eigene Welt-Gruppe | `cyberente.recipes.admin` | OP |
| `/recipes disable <welt>` | `/rezepte` | In der Welt gelten wieder die normalen Rezepte | `cyberente.recipes.admin` | OP |
| `/worlds …` | `/w` | Welten verwalten: `list`, `groups`, `tp <welt>`, `generate <welt> <environment> <generator>`, `remove <welt>`, `delete <welt>` (nur registrierte Welten), `forcedelete <welt>` (beliebige Welt, eigene Permission), `groups <add\|remove> <gruppe>`, `group <gruppe> <add\|remove> <welt>` | `cyberente.worlds` | OP |

## Weitere Berechtigungen

| Permission | Beschreibung | Standard |
|---|---|---|
| `cyberente.worlds.forcedelete` | `/worlds forcedelete` – auch nicht registrierte Welten löschen; Hauptwelt samt Nether/End bleibt geschützt | OP |
