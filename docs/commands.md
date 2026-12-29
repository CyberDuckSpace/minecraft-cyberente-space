# Befehle

| Befehl | Alias | Beschreibung | Permission | Standard |
|---|---|---|---|---|
| `/space` | – | Listet `features` und `version` | `cyberente.space.features` | OP |
| `/space features` | – | Fenster mit den Funktionen von Space, in Gruppen und mit Suche; anklicken schaltet um, das Fenster bleibt offen (Konsole: Liste). Oben wechselt man zu den Schaltern von Core und CyberEnte | `cyberente.space.features` | OP |
| `/space version` | – | Versionen von Core, CyberEnte, Space und des Servers | `cyberente.space.features` | OP |
| `/space features enable\|disable <funktion>` | – | Schaltet `vehicle`, `cars`, `boats`, `ufo`, `ships`, `rockets`, `moon`, `station`, `zone_border`, `air_generator`, `bases`, `cows`, `meteoroids`, `lasers`, `missions`, `gravity_laser`, `guns`, `mars`, `lobby`, `lobby_home`, `suit`, `suit_modules`, `chicken`, `chicken_reward`, `recipes`, `flags`, `flag_wind`, `worlds`, `scoreboard`, `shop`, `storage`, `auction`, `pickup_orders` oder `world_warps` sofort an oder aus und speichert es in `config.json`. Was dabei passiert: [Konfiguration](configuration.md#funktionen) | `cyberente.space.features` | OP |
| `/vehicle` | `/vh` | Menü für dein Fahrzeug: Modell, Farbe und Hupe wählen, Admins haben dort auch „Fahrzeug holen“ (Recht `cyberente.vehicle.get`). Sie geben Fahrzeuge mit `/give <spieler> cyberente:vehicle [modell] [farbe] [hupe] [km/h]`; ohne Angabe gilt das Übliche, 5–100 km/h. Raumschiffe geben sie mit `/give <spieler> cyberente:ship_scout [farbe]` (`ufo`, `ship_rescue`, `ship_freighter`, `ship_fighter`), Raketen mit `/give <spieler> cyberente:ship_rocket` | `cyberente.vehicle`, `cyberente.vehicle.get` | alle |
| `/vehicle model [category] [model]` | – | Wählt dein Modell, `category` (`car`, `boat`, `spaceship`) kann fehlen. Autos: `classic` (43 km/h, 4 Plätze), `sports` (72/2), `sedan` (54/4), `compact` (36/2), `van` (32/6), `rover` (36/2, in Weltraumwelten 50 km/h), `battle` (54/2). Boote: `speedboat` (72/2), `motorboat` (54/4), `fishingboat` (32/6). Geschwindigkeiten in `vehicle.json`. Gilt für das nächste Fahrzeug und das Item in deiner Hand. Ohne Modell: Java bekommt die Liste im Chat (aktuelles markiert, Klick wählt), Bedrock das Formular „Fahrzeug – Modell“. Darunter stehen die Raumschiffe mit dem Hinweis „Shop oder Werkbank“, hergeben tut sie der Befehl nicht | `cyberente.vehicle` | alle |
| `/vehicle color [color]` | – | Fliegst du ein Raumschiff oder UFO oder hältst du eins in der Hand, bekommt es die Farbe. Sonst mit Farbe: wählt deine Farbe (im Spieler gespeichert, das Fahrzeug, das du fährst, und das Item in deiner Hand werden sofort umlackiert; red, blue, light_blue, green, yellow, orange, purple, pink, black, white, gray, cyan; im Chat und Menü deutsch angezeigt). Ohne Farbe: Java bekommt die Farben anklickbar im Chat (aktuelle markiert), Bedrock das Formular „Fahrzeug – Farbe“ | `cyberente.vehicle` | alle |
| `/vehicle horn [classic\|melody\|siren\|truck\|bell\|boat\|ufo]` | – | Wählt deine Hupe und spielt sie dir einmal vor (in jedem Fahrzeug in der Leiste, in Auto und Boot auch mit der Leertaste). Ohne Art: Java bekommt die Liste im Chat (aktuelle markiert, Klick wählt), Bedrock das Formular „Fahrzeug – Hupe“. Gilt sofort im Fahrzeug, das du fährst, im Item in deiner Hand und für alle Fahrzeuge danach (im Spieler gespeichert). Auch im `/menu` unter Fahrzeuge („Hupe wählen“) | `cyberente.vehicle` | alle |
| `/vehicle` im Raumschiff | `/vh` | Der Pilot bekommt statt eines Autos das Menü seines Schiffs: alles, was es kann, Tiere an Bord und Reiseziel. Nach Strahl, Waffe, Absetzen und Hupe bleibt es offen | `cyberente.vehicle` | alle |
| `/vehicle beam\|flash\|rocket\|laser\|animals\|bite\|honk` | – | Wie die Taste oder das Werkzeug im Fahrzeug, das du fährst: Strahl weiterschalten (hochziehen, festhalten, loslassen), Blitz des UFOs, Rakete (mit `rockets`) und Laser des Jägers, ein Tier absetzen (UFO) oder die Boxen (Rettungsschiff), Zubeißen des Kampfautos, Hupe jedes Fahrzeugs. Im Fahrzeug schlägt die Vervollständigung nur vor, was es kann | `cyberente.vehicle` | alle |
| `/vehicle fly [earth\|lobby\|moon\|mars]` | – | Reiseziel wählen oder direkt hinfliegen; vor dem Abflug bricht `/vehicle fly` den Start ab | `cyberente.vehicle` | alle |
| `/vehicle cargo` | – | Öffnet den Laderaum des Frachters, in dem du sitzt | `cyberente.vehicle` | alle |
| `/mission` | `/miss` | Fenster mit deinen angenommenen Missionen: Stand, Ziel und Abgabe, Kompass dorthin, verfolgen, abbrechen, Level | `cyberente.missions` | alle |
| `/mission track <Mission>` | `/miss track` | Diese angenommene Mission verfolgen, z. B. `rescue_cows`; die bisherige ruht und behält ihren Stand | `cyberente.missions` | alle |
| `/mission cancel [Mission]` | `/miss cancel` | Eine Mission kostenlos abbrechen, ohne Angabe die aktive; vorher kommt eine Rückfrage. Die Mission der Party endet damit für alle | `cyberente.missions` | alle |
| `/mission level` | `/miss level` | Fenster mit deinem Level in jedem Missionstyp und dem Weg zum nächsten; ein Klick zeigt die Missionen des Typs | `cyberente.missions` | alle |
| `/mission admin show <Spieler>` | `/miss admin` | Level, angenommene Missionen, Pausen und Freischaltungen. Alles unter `admin` geht auch von der Konsole, für sich selbst (`@s`) und für Spieler, die offline sind; jede Änderung steht mit dem Namen des Admins im Log | `cyberente.missions.admin` | OP |
| `/mission admin give\|finish <Spieler> <Mission>` | – | Mission geben, egal ob Level, Freischaltung und Pause passen, oder die Stufe abschließen. Die Belohnung gibt es wie immer beim Missionsleiter | `cyberente.missions.admin` | OP |
| `/mission admin cancel\|fail <Spieler> <Mission> [confirm]` | – | Abbrechen (ohne Pause) oder scheitern lassen (mit Pause), bei der Mission der Party für alle. Ohne `confirm` steht nur da, was verloren geht | `cyberente.missions.admin` | OP |
| `/mission admin unlock\|lock <Spieler> <Mission>` | – | Mission ohne ihre Bedingungen freischalten oder das zurücknehmen | `cyberente.missions.admin` | OP |
| `/mission admin pause <Spieler> <Mission> <Minuten>` | – | Pause der Mission ändern, 0 bis 5; 0 beendet sie | `cyberente.missions.admin` | OP |
| `/mission admin level <Spieler> <Typ> <Level> [confirm]` | – | Level in einem Typ setzen, 1 bis 10; weniger als bisher nur mit `confirm`. Geschaffte Stufen bleiben | `cyberente.missions.admin` | OP |
| `/shop` | – | Öffnet den Shop: Raumschiffe, Ausrüstung und Sachen für Missionen für Space Coins | `cyberente.shop` | alle |
| `/suit` | – | Dein Raumanzug: Rucksack öffnen, Erze suchen, Module an- und ausschalten. Nur mit dem Schalter `suit_modules` | `cyberente.suit` | alle |
| `/suit backpack` | – | Öffnet den Rucksack, den du trägst. Auf Java auch mit Schleichen und F (Handwechsel) | `cyberente.suit` | alle |
| `/suit scan` | – | Zeigt mit dem Scanner im Helm die Erze um dich herum | `cyberente.suit` | alle |
| `/suit toggle <modul>` | – | Schaltet ein getragenes Modul aus oder wieder an | `cyberente.suit` | alle |
| `/npc create shop` | – | Aus [Core](https://github.com/keksgauner/minecraft-cyberente-core/blob/master/docs/npc.md): stellt dort, wo du stehst, eine weitere Nova auf, `/npc remove` entfernt sie. Die Nova in den Stationen steht von selbst da. `/shop npc` sagt nur noch, wie es jetzt geht | `cyberente.npc` | OP |
| `/auction` | – | Öffnet das Auktionshaus: alle Angebote, nach Sorte, suchen, verkaufen, eigene Angebote, Abholaufträge. Ist nur `pickup_orders` an, öffnet es die Aufträge | `cyberente.auction` | alle |
| `/auction sell [preis]` | – | Bietet den Stapel in deiner Hand an, vorher kommt eine Rückfrage. Nur in der Lobby und auf Welten mit einer Station | `cyberente.auction` | alle |
| `/auction search [name]` | – | Sucht im englischen Namen (`diamond`) und im eigenen Namen vom Amboss | `cyberente.auction` | alle |
| `/auction own` | – | Deine Angebote, dort nimmst du sie zurück | `cyberente.auction` | alle |
| `/auction orders` | – | Abholaufträge: ansehen, annehmen, abgeben, dazu deine Verladekisten | `cyberente.auction` | alle |
| `/npc create auction` | – | Aus Core (dort muss `npc` an sein): stellt dort, wo du stehst, einen Auktionator auf. Ein Klick auf ihn ist wie `/auction` | – | OP |
| `/build` | – | Schaltet für dich das Bauen in geschützten Zonen an und aus (Lobby, Stationen, Landeplätze, Gang); endet, wenn du den Server verlässt | `cyberente.build` | OP |
| `/return` | – | Aus der Lobby an die Position zurück, an der du vor dem Serverwechsel warst; war das in der Luft, auf den Boden darunter | `cyberente.return` | alle |
| `/bases [base]` | – | Offizielle Basen auf Mond und Mars mit Koordinaten: die Stationen und die entdeckten Nebenbasen, von den anderen nur die Anzahl. Mit Name gibt es einen Kompass dorthin, in einer anderen Welt den Weg. Auf Bedrock als Menü. Nur mit dem Schalter `bases` | `cyberente.bases` | alle |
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
| `cyberente.auction.admin` | Angebote und Abholaufträge anderer im Menü entfernen, ihre Verladekisten abbauen; Items und Lohn gehen an die Besitzer zurück | OP |
| `cyberente.worlds.forcedelete` | `/worlds forcedelete` – auch nicht registrierte Welten löschen; Hauptwelt samt Nether/End bleibt geschützt | OP |
