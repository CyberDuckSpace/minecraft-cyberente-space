# Befehle

| Befehl | Alias | Beschreibung | Permission | Standard |
|---|---|---|---|---|
| `/space` | – | Liste der Funktionen von Space mit ihrem Zustand; anklicken schaltet um und zeigt die Liste wieder (Java). Unten ein Knopf zu den Schaltern von CyberEnte (`/cyberente features`) | `cyberente.space.features` | OP |
| `/space enable\|disable <funktion>` | – | Schaltet `car`, `ufo`, `moon`, `station`, `cows`, `meteoroids`, `lasers`, `missions`, `mars`, `lobby`, `suit`, `chicken`, `chicken_reward`, `recipes`, `worlds` oder `scoreboard` sofort an oder aus und speichert es in `config.json`. Was dabei passiert: [Konfiguration](configuration.md#funktionen) | `cyberente.space.features` | OP |
| `/vehicle` | `/av`, `/auto`, `/car`, `/a` | Gibt dir ein Auto als Item (gespeichertes Modell, Farbe und Hupe; anfangs klassisch und rot). Hast du schon eins dabei, bekommt es stattdessen deine Auswahl | `cyberente.vehicle` und `cyberente.vehicle.get` | alle |
| `/vehicle model [classic\|sports\|sedan\|compact\|van\|rover\|battle]` | `/car model …` | Wählt dein Automodell (Klassisch 43 km/h und 4 Plätze, Sportwagen 72/2, Limousine 54/4, Kleinwagen 36/2, Bus 32/6, Raumauto 43/2 und in Weltraumwelten 100 km/h, Kampfauto 54/2; Geschwindigkeiten in `vehicle.json`). Gilt für das nächste Auto und das Auto-Item in deiner Hand. Ohne Modell: Java bekommt die Liste im Chat (aktuelles markiert, Klick wählt), Bedrock das Formular „Auto – Modell“ | `cyberente.vehicle` | alle |
| `/vehicle color [color]` | `/car color …` | Mit Farbe: wählt deine Autofarbe (im Spieler gespeichert, das Auto, das du fährst, und das Item in deiner Hand werden sofort umlackiert; red, blue, light_blue, green, yellow, orange, purple, pink, black, white, gray, cyan; im Chat und Menü deutsch angezeigt). Ohne Farbe: Java bekommt die Farben anklickbar im Chat (aktuelle markiert), Bedrock das Formular „Auto – Farbe“ | `cyberente.vehicle` | alle |
| `/vehicle horn [classic\|melody\|siren\|truck\|bell\|boat]` | `/car horn …` | Wählt deine Hupe und spielt sie dir einmal vor. Ohne Art: Java bekommt die Liste im Chat (aktuelle markiert, Klick wählt), Bedrock das Formular „Auto – Hupe“. Gilt sofort im Auto, das du fährst, im Item in deiner Hand und für alle Autos danach (im Spieler gespeichert). Auch im `/menu` unter Auto („Hupe wählen“) | `cyberente.vehicle` | alle |
| `/missions` | `/mission`, `/missionen` | Dein Fortschritt in der Mission | `cyberente.missions` | alle |
| `/sidebar` | `/seitenleiste` | Blendet die Seitenleiste aus und wieder ein, bleibt nach einem Neustart so | `cyberente.sidebar` | alle |
| `/recipes [seite]` | `/rezepte` | In einer Zufallsrezepte-Welt: was du dort schon entdeckt hast (Rezept → Ergebnis), 10 je Seite | `cyberente.recipes` | alle |
| `/recipes reshuffle <welt> [seed]` | `/rezepte` | Schaltet Zufallsrezepte in der Welt ein und mischt sie neu, ohne Seed zufällig (Welt aus `worlds.json`); warnt ohne eigene Welt-Gruppe | `cyberente.recipes.admin` | OP |
| `/recipes disable <welt>` | `/rezepte` | In der Welt gelten wieder die normalen Rezepte | `cyberente.recipes.admin` | OP |
| `/worlds …` | `/w` | Welten verwalten: `list`, `groups`, `tp <welt>`, `generate <welt> <environment> <generator>`, `remove <welt>`, `delete <welt>` (nur registrierte Welten), `forcedelete <welt>` (beliebige Welt, eigene Permission), `groups <add\|remove> <gruppe>`, `group <gruppe> <add\|remove> <welt>` | `cyberente.worlds` | OP |

## Weitere Berechtigungen

| Permission | Beschreibung | Standard |
|---|---|---|
| `cyberente.lobby.build` | In einer Lobby-Welt bauen und abbauen; alle anderen können dort nichts verändern | OP |
| `cyberente.worlds.forcedelete` | `/worlds forcedelete` – auch nicht registrierte Welten löschen; Hauptwelt samt Nether/End bleibt geschützt | OP |
