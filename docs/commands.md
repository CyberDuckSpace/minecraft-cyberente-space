# Befehle

| Befehl | Alias | Beschreibung | Permission | Standard |
|---|---|---|---|---|
| `/space` | – | Fenster mit den Funktionen von Space und ihrem Zustand; anklicken schaltet um, das Fenster bleibt offen (Konsole: Liste). Unten ein Knopf zu den Schaltern von CyberEnte (`/cyberente features`) | `cyberente.space.features` | OP |
| `/space enable\|disable <funktion>` | – | Schaltet `vehicle`, `cars`, `boats`, `ufo`, `ships`, `moon`, `station`, `zone_border`, `air_generator`, `bases`, `cows`, `meteoroids`, `lasers`, `missions`, `mars`, `lobby`, `lobby_home`, `suit`, `suit_modules`, `chicken`, `chicken_reward`, `recipes`, `flags`, `flag_wind`, `worlds`, `scoreboard`, `shop`, `storage` oder `world_warps` sofort an oder aus und speichert es in `config.json`. Was dabei passiert: [Konfiguration](configuration.md#funktionen) | `cyberente.space.features` | OP |
| `/vehicle` | `/vh` | Menü für dein Fahrzeug: Modell, Farbe und Hupe wählen, Admins haben dort auch „Fahrzeug holen“ (Recht `cyberente.vehicle.get`). Sie geben Fahrzeuge mit `/item cyberente:vehicle [modell] [farbe] [hupe] [km/h] [spieler]`; ohne Angabe gilt das Übliche, 5–100 km/h. Raumschiffe geben sie mit `/item cyberente:ship_scout [farbe]` (`ufo`, `ship_rescue`, `ship_freighter`, `ship_fighter`) | `cyberente.vehicle`, `cyberente.vehicle.get` | alle |
| `/vehicle model [category] [model]` | – | Wählt dein Modell, `category` (`car`, `boat`, `spaceship`) kann fehlen. Autos: `classic` (43 km/h, 4 Plätze), `sports` (72/2), `sedan` (54/4), `compact` (36/2), `van` (32/6), `rover` (36/2, in Weltraumwelten 50 km/h), `battle` (54/2). Boote: `speedboat` (72/2), `motorboat` (54/4), `fishingboat` (32/6). Geschwindigkeiten in `vehicle.json`. Gilt für das nächste Fahrzeug und das Item in deiner Hand. Ohne Modell: Java bekommt die Liste im Chat (aktuelles markiert, Klick wählt), Bedrock das Formular „Fahrzeug – Modell“. Darunter stehen die Raumschiffe mit dem Hinweis „Shop oder Werkbank“, hergeben tut sie der Befehl nicht | `cyberente.vehicle` | alle |
| `/vehicle color [color]` | – | Fliegst du ein Raumschiff oder UFO oder hältst du eins in der Hand, bekommt es die Farbe. Sonst mit Farbe: wählt deine Farbe (im Spieler gespeichert, das Fahrzeug, das du fährst, und das Item in deiner Hand werden sofort umlackiert; red, blue, light_blue, green, yellow, orange, purple, pink, black, white, gray, cyan; im Chat und Menü deutsch angezeigt). Ohne Farbe: Java bekommt die Farben anklickbar im Chat (aktuelle markiert), Bedrock das Formular „Fahrzeug – Farbe“ | `cyberente.vehicle` | alle |
| `/vehicle horn [classic\|melody\|siren\|truck\|bell\|boat\|ufo]` | – | Wählt deine Hupe und spielt sie dir einmal vor (Leertaste im Auto, im Raumschiff Rechtsklick mit dem Werkzeug „Hupe“, auf Bedrock Platz 5). Ohne Art: Java bekommt die Liste im Chat (aktuelle markiert, Klick wählt), Bedrock das Formular „Fahrzeug – Hupe“. Gilt sofort im Fahrzeug, das du fährst, im Item in deiner Hand und für alle Fahrzeuge danach (im Spieler gespeichert). Auch im `/menu` unter Fahrzeuge („Hupe wählen“) | `cyberente.vehicle` | alle |
| `/vehicle` im Raumschiff | `/vh` | Der Pilot bekommt statt eines Autos das Menü seines Schiffs: alles, was es kann, Tiere an Bord und Reiseziel. Nach Strahl, Waffe, Absetzen und Hupe bleibt es offen | `cyberente.vehicle` | alle |
| `/vehicle beam\|flash\|laser\|animals\|honk` | – | Wie das Werkzeug im Raumschiff: Strahl weiterschalten (hochziehen, festhalten, loslassen), Blitz des UFOs, Laser des Jägers, ein Tier absetzen (UFO) oder die Boxen (Rettungsschiff), Hupe. Im Schiff schlägt die Vervollständigung nur vor, was es kann | `cyberente.vehicle` | alle |
| `/vehicle fly [earth\|lobby\|moon\|mars]` | – | Reiseziel wählen oder direkt hinfliegen; vor dem Abflug bricht `/vehicle fly` den Start ab | `cyberente.vehicle` | alle |
| `/vehicle cargo` | – | Öffnet den Laderaum des Frachters, in dem du sitzt | `cyberente.vehicle` | alle |
| `/mission` | `/miss` | Fenster mit deinen angenommenen Missionen: Stand, Ziel und Abgabe, verfolgen, abbrechen, Level | `cyberente.missions` | alle |
| `/mission track <Mission>` | `/miss track` | Diese angenommene Mission verfolgen, z. B. `rescue_cows`; die bisherige ruht und behält ihren Stand | `cyberente.missions` | alle |
| `/mission cancel [Mission]` | `/miss cancel` | Eine Mission kostenlos abbrechen, ohne Angabe die aktive; vorher kommt eine Rückfrage. Die Mission der Party endet damit für alle | `cyberente.missions` | alle |
| `/mission level` | `/miss level` | Fenster mit deinem Level in jedem Missionstyp und dem Weg zum nächsten; ein Klick zeigt die Missionen des Typs | `cyberente.missions` | alle |
| `/shop` | – | Öffnet den Shop: Raumschiffe, Ausrüstung und Sachen für Missionen für Space Coins | `cyberente.shop` | alle |
| `/suit` | – | Dein Raumanzug: Rucksack öffnen, Erze suchen, Module an- und ausschalten. Nur mit dem Schalter `suit_modules` | `cyberente.suit` | alle |
| `/suit backpack` | – | Öffnet den Rucksack, den du trägst. Auf Java auch mit Schleichen und F (Handwechsel) | `cyberente.suit` | alle |
| `/suit scan` | – | Zeigt mit dem Scanner im Helm die Erze um dich herum | `cyberente.suit` | alle |
| `/suit toggle <modul>` | – | Schaltet ein getragenes Modul aus oder wieder an | `cyberente.suit` | alle |
| `/npc create shop` | – | Aus [Core](https://github.com/keksgauner/minecraft-cyberente-core/blob/master/docs/npc.md): stellt dort, wo du stehst, eine weitere Nova auf, `/npc remove` entfernt sie. Die Nova in den Stationen steht von selbst da. `/shop npc` sagt nur noch, wie es jetzt geht | `cyberente.npc` | OP |
| `/build` | – | Schaltet für dich das Bauen in geschützten Zonen an und aus (Lobby, Stationen, Landeplätze, Gang); endet, wenn du den Server verlässt | `cyberente.build` | OP |
| `/return` | – | Aus der Lobby an die Position zurück, an der du vor dem Serverwechsel warst; war das in der Luft, auf den Boden darunter | `cyberente.return` | alle |
| `/sidebar` | – | Blendet die Seitenleiste aus und wieder ein, bleibt nach einem Neustart so | `cyberente.sidebar` | alle |
| `/recipes [seite]` | – | In einer Zufallsrezepte-Welt: was du dort schon entdeckt hast (Rezept → Ergebnis), 10 je Seite | `cyberente.recipes` | alle |
| `/recipes reshuffle <welt> [seed]` | – | Schaltet Zufallsrezepte in der Welt ein und mischt sie neu, ohne Seed zufällig (Welt aus `worlds.json`); warnt ohne eigene Welt-Gruppe | `cyberente.recipes.admin` | OP |
| `/recipes disable <welt>` | – | In der Welt gelten wieder die normalen Rezepte | `cyberente.recipes.admin` | OP |
| `/flag item <design> [größe] [anzahl]` | `/flags` | Gibt dir Flaggen-Items. Größe: `klein`, `mittel` (Standard), `gross`, die Länge in Blöcken (1–8, größer mit `maxLength`, z. B. `4` oder `2,5`, die Höhe folgt dem Seitenverhältnis) oder Länge × Höhe in Blöcken (z. B. `4x2`, Höhe 0,5–6, `maxHeight`, das Bild wird gestreckt). Weitere Unterbefehle: `remove` (angeschaute Flagge entfernen, Item droppt), `list` (Flaggen in der Welt), `designs` (verfügbare Flaggen) | `cyberente.flag` | alle |
| `/flag give <spieler> <design> [größe] [anzahl]` | `/flags` | Gibt einem anderen Spieler Flaggen-Items | `cyberente.flag.give` | OP |
| `/worlds …` | `/w` | Welten verwalten: `list`, `groups`, `tp <welt>`, `generate <welt> <environment> <generator>`, `remove <welt>`, `delete <welt>` (nur registrierte Welten), `forcedelete <welt>` (beliebige Welt, eigene Permission), `groups <add\|remove> <gruppe>`, `group <gruppe> <add\|remove> <welt>` | `cyberente.worlds` | OP |

## Weitere Berechtigungen

| Permission | Beschreibung | Standard |
|---|---|---|
| `cyberente.worlds.forcedelete` | `/worlds forcedelete` – auch nicht registrierte Welten löschen; Hauptwelt samt Nether/End bleibt geschützt | OP |
