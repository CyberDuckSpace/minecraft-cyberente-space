# Befehle

| Befehl | Alias | Beschreibung | Permission | Standard |
|---|---|---|---|---|
| `/space` | – | Fenster mit den Funktionen von Space und ihrem Zustand; anklicken schaltet um, das Fenster bleibt offen (Konsole: Liste). Unten ein Knopf zu den Schaltern von CyberEnte (`/cyberente features`) | `cyberente.space.features` | OP |
| `/space enable\|disable <funktion>` | – | Schaltet `vehicle`, `ufo`, `moon`, `station`, `cows`, `meteoroids`, `lasers`, `missions`, `mars`, `lobby`, `suit`, `chicken`, `chicken_reward`, `recipes`, `worlds` oder `scoreboard` sofort an oder aus und speichert es in `config.json`. Was dabei passiert: [Konfiguration](configuration.md#funktionen) | `cyberente.space.features` | OP |
| `/vehicle` | `/fahrzeug` | Gibt dir ein Fahrzeug (Auto oder Boot) als Item (gespeichertes Modell, Farbe und Hupe; anfangs klassisches Auto in Rot). Hast du schon eins dabei, bekommt es stattdessen deine Auswahl | `cyberente.vehicle` und `cyberente.vehicle.get` | alle |
| `/vehicle model [model]` | `/fahrzeug model …` | Wählt dein Modell. Autos: `classic` (43 km/h, 4 Plätze), `sports` (72/2), `sedan` (54/4), `compact` (36/2), `van` (32/6), `rover` (43/2, in Weltraumwelten 100 km/h), `battle` (54/2). Boote: `speedboat` (72/2), `motorboat` (54/4), `fishingboat` (32/6). Geschwindigkeiten in `vehicle.json`. Gilt für das nächste Fahrzeug und das Item in deiner Hand. Ohne Modell: Java bekommt die Liste im Chat (aktuelles markiert, Klick wählt), Bedrock das Formular „Fahrzeug – Modell“ | `cyberente.vehicle` | alle |
| `/vehicle color [color]` | `/fahrzeug color …` | Mit Farbe: wählt deine Farbe (im Spieler gespeichert, das Fahrzeug, das du fährst, und das Item in deiner Hand werden sofort umlackiert; red, blue, light_blue, green, yellow, orange, purple, pink, black, white, gray, cyan; im Chat und Menü deutsch angezeigt). Ohne Farbe: Java bekommt die Farben anklickbar im Chat (aktuelle markiert), Bedrock das Formular „Fahrzeug – Farbe“ | `cyberente.vehicle` | alle |
| `/vehicle horn [classic\|melody\|siren\|truck\|bell\|boat]` | `/fahrzeug horn …` | Wählt deine Hupe und spielt sie dir einmal vor. Ohne Art: Java bekommt die Liste im Chat (aktuelle markiert, Klick wählt), Bedrock das Formular „Fahrzeug – Hupe“. Gilt sofort im Fahrzeug, das du fährst, im Item in deiner Hand und für alle Fahrzeuge danach (im Spieler gespeichert). Auch im `/menu` unter Fahrzeuge („Hupe wählen“) | `cyberente.vehicle` | alle |
| `/mission` | `/miss` | Fenster mit deinen angenommenen Missionen: Stand, Ziel und Abgabe, verfolgen, abbrechen, Level | `cyberente.missions` | alle |
| `/mission track <Mission>` | `/miss track` | Diese angenommene Mission verfolgen, z. B. `rescue_cows`; die bisherige ruht und behält ihren Stand | `cyberente.missions` | alle |
| `/mission cancel [Mission]` | `/miss cancel` | Eine Mission kostenlos abbrechen, ohne Angabe die aktive; vorher kommt eine Rückfrage | `cyberente.missions` | alle |
| `/mission level` | `/miss level` | Fenster mit deinem Level in jedem Missionstyp und dem Weg zum nächsten; ein Klick zeigt die Missionen des Typs | `cyberente.missions` | alle |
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
