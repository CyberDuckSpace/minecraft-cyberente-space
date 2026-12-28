# Befehle

| Befehl | Alias | Beschreibung | Permission | Standard |
|---|---|---|---|---|
| `/space` | – | Fenster mit den Funktionen von Space und ihrem Zustand; anklicken schaltet um, das Fenster bleibt offen (Konsole: Liste). Unten ein Knopf zu den Schaltern von CyberEnte (`/cyberente features`) | `cyberente.space.features` | OP |
| `/space enable\|disable <funktion>` | – | Schaltet `vehicle`, `ufo`, `ships`, `moon`, `station`, `cows`, `meteoroids`, `lasers`, `missions`, `mars`, `lobby`, `suit`, `chicken`, `chicken_reward`, `recipes`, `worlds` oder `scoreboard` sofort an oder aus und speichert es in `config.json`. Was dabei passiert: [Konfiguration](configuration.md#funktionen) | `cyberente.space.features` | OP |
| `/vehicle` | `/fahrzeug` | Gibt dir ein Fahrzeug (Auto oder Boot) als Item (gespeichertes Modell, Farbe und Hupe; anfangs klassisches Auto in Rot). Hast du schon eins dabei, bekommt es stattdessen deine Auswahl | `cyberente.vehicle` und `cyberente.vehicle.get` | alle |
| `/vehicle give [car\|boat\|spaceship] [model] [amount] [player]` | `/fahrzeug give …` | Ohne alles: Auswahl von Art, Modell und (OPs) Anzahl als Menü. Autos und Boote bekommt jeder einzeln, nach den Regeln von `/vehicle`. Raumschiffe (`ufo`, `scout`, `rescue`, `freighter`, `fighter`), mehrere auf einmal (bis 64) und für andere Spieler nur mit `cyberente.give`, sonst kommt bei Raumschiffen der Hinweis „Shop oder Werkbank“. Mit Spieler auch in der Konsole. Minecrafts `/give` bleibt, wie es ist | `cyberente.vehicle`, dazu `cyberente.vehicle.get` bzw. `cyberente.give` | alle bzw. OP |
| `/vehicle model [category] [model]` | `/fahrzeug model …` | Wählt dein Modell, `category` (`car`, `boat`, `spaceship`) kann fehlen. Autos: `classic` (43 km/h, 4 Plätze), `sports` (72/2), `sedan` (54/4), `compact` (36/2), `van` (32/6), `rover` (43/2, in Weltraumwelten 100 km/h), `battle` (54/2). Boote: `speedboat` (72/2), `motorboat` (54/4), `fishingboat` (32/6). Geschwindigkeiten in `vehicle.json`. Gilt für das nächste Fahrzeug und das Item in deiner Hand. Ohne Modell: Java bekommt die Liste im Chat (aktuelles markiert, Klick wählt), Bedrock das Formular „Fahrzeug – Modell“. Darunter stehen die Raumschiffe mit dem Hinweis „Shop oder Werkbank“, hergeben tut sie der Befehl nicht | `cyberente.vehicle` | alle |
| `/vehicle color [color]` | `/fahrzeug color …` | Fliegst du ein Raumschiff oder UFO oder hältst du eins in der Hand, bekommt es die Farbe. Sonst mit Farbe: wählt deine Farbe (im Spieler gespeichert, das Fahrzeug, das du fährst, und das Item in deiner Hand werden sofort umlackiert; red, blue, light_blue, green, yellow, orange, purple, pink, black, white, gray, cyan; im Chat und Menü deutsch angezeigt). Ohne Farbe: Java bekommt die Farben anklickbar im Chat (aktuelle markiert), Bedrock das Formular „Fahrzeug – Farbe“ | `cyberente.vehicle` | alle |
| `/vehicle horn [classic\|melody\|siren\|truck\|bell\|boat\|ufo]` | `/fahrzeug horn …` | Wählt deine Hupe und spielt sie dir einmal vor (Leertaste im Auto, Mausrad oder Zahlentaste im Raumschiff). Ohne Art: Java bekommt die Liste im Chat (aktuelle markiert, Klick wählt), Bedrock das Formular „Fahrzeug – Hupe“. Gilt sofort im Fahrzeug, das du fährst, im Item in deiner Hand und für alle Fahrzeuge danach (im Spieler gespeichert). Auch im `/menu` unter Fahrzeuge („Hupe wählen“) | `cyberente.vehicle` | alle |
| `/vehicle cargo` | `/fahrzeug cargo` | Öffnet den Laderaum des Frachters, in dem du sitzt | `cyberente.vehicle` | alle |
| `/mission` | `/miss` | Dein Fortschritt in den Missionen, dein Ziel und die Abgabe | `cyberente.missions` | alle |
| `/build` | – | Schaltet für dich das Bauen in geschützten Zonen an und aus (Lobby, Stationen, Landeplätze, Gang); endet, wenn du den Server verlässt | `cyberente.build` | OP |
| `/return` | `/zurueck` | Aus der Lobby an die Position zurück, an der du vor dem Serverwechsel warst; war das in der Luft, auf den Boden darunter | `cyberente.return` | alle |
| `/sidebar` | `/seitenleiste` | Blendet die Seitenleiste aus und wieder ein, bleibt nach einem Neustart so | `cyberente.sidebar` | alle |
| `/recipes [seite]` | `/rezepte` | In einer Zufallsrezepte-Welt: was du dort schon entdeckt hast (Rezept → Ergebnis), 10 je Seite | `cyberente.recipes` | alle |
| `/recipes reshuffle <welt> [seed]` | `/rezepte` | Schaltet Zufallsrezepte in der Welt ein und mischt sie neu, ohne Seed zufällig (Welt aus `worlds.json`); warnt ohne eigene Welt-Gruppe | `cyberente.recipes.admin` | OP |
| `/recipes disable <welt>` | `/rezepte` | In der Welt gelten wieder die normalen Rezepte | `cyberente.recipes.admin` | OP |
| `/worlds …` | `/w` | Welten verwalten: `list`, `groups`, `tp <welt>`, `generate <welt> <environment> <generator>`, `remove <welt>`, `delete <welt>` (nur registrierte Welten), `forcedelete <welt>` (beliebige Welt, eigene Permission), `groups <add\|remove> <gruppe>`, `group <gruppe> <add\|remove> <welt>` | `cyberente.worlds` | OP |

## Weitere Berechtigungen

| Permission | Beschreibung | Standard |
|---|---|---|
| `cyberente.worlds.forcedelete` | `/worlds forcedelete` – auch nicht registrierte Welten löschen; Hauptwelt samt Nether/End bleibt geschützt | OP |
