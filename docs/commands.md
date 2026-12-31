# Befehle

| Befehl | Alias | Beschreibung | Permission | Standard |
|---|---|---|---|---|
| `/space` | – | Listet `features` und `version` | `cyberente.space.features` | OP |
| `/space features` | – | Fenster mit den Funktionen von Space, in Gruppen und mit Suche; anklicken schaltet um, das Fenster bleibt offen (Konsole: Liste). Oben wechselt man zu den Schaltern von Core und CyberEnte | `cyberente.space.features` | OP |
| `/space version` | – | Versionen von Core, CyberEnte, Space und des Servers | `cyberente.space.features` | OP |
| `/space features enable\|disable <funktion>` | – | Schaltet `vehicle`, `cars`, `armored_car`, `bedrock_cars`, `boats`, `races`, `ufo`, `ships`, `planes`, `rockets`, `moon`, `station`, `zone_border`, `air_generator`, `bases`, `safe_zones`, `guards`, `cows`, `meteoroids`, `meteor_showers`, `moon_monsters`, `lasers`, `missions`, `gravity_laser`, `guns`, `combat_gear`, `mining_tools`, `mars`, `mars_monsters`, `mars_animals`, `earth`, `nether`, `end`, `verdania`, `verdania_animals`, `lobby`, `lobby_home`, `suit`, `suit_modules`, `combat_suit`, `upgrades`, `battery`, `chicken`, `chicken_reward`, `recipes`, `flags`, `flag_wind`, `worlds`, `scoreboard`, `shop`, `selling`, `station_shops`, `own_gear`, `storage`, `station_chest`, `auction`, `pickup_orders`, `cargo_boxes`, `tractor_beam` oder `world_warps` sofort an oder aus und speichert es in `config.json` (wo: [Konfiguration](configuration.md#funktionen)). Im Befehl in `snake_case` wie bei Minecraft, in der Datei `camelCase` (`armored_car` für `armoredCar`) | `cyberente.space.features` | OP |
| `/vehicle` | `/vh` | Im Fahrzeug das Bordmenü: was auf keiner Taste liegt, Reiseziel, Laderaum, Tiere, Mitfahrer, Einpacken, unter „Einstellen“ Hupe und Steuerung. Zu Fuß nur Hupen und Steuerung. Fahrzeuge gibt es an der Werkbank und im Shop, Admins geben sie mit `/give <spieler> cyberente:vehicle [modell] [farbe] [hupe] [km/h]`; ohne Angabe gilt das Übliche, 5–100 km/h. Farben heißen wie die 16 Farbstoffe (`red`, `light_blue`, `brown` …), Spieler färben mit [Farbstoff](features/vehicles.md#bedienung-der-fahrzeuge). Raumschiffe geben sie mit `/give <spieler> cyberente:ship_scout [farbe]` (`ufo`, `ship_rescue`, `ship_freighter`, `ship_fighter`), Flugzeuge ebenso (`plane_sport`, `plane_travel`, `plane_cargo`, `plane_combat`), Raketen mit `/give <spieler> cyberente:ship_rocket` | `cyberente.vehicle` | alle |
| `/vehicle horn [kind]` | – | Wählt eine Hupe für die Fahrzeuge, zu denen sie gehört, und spielt sie dir vor; ohne Art kommt das Menü. Autos: `classic`, `melody`, `bell`, `siren`. Bus: `truck`, `bus`, `door_chime`. Boote: `boat`, `foghorn`, `ship_bell`. Raumschiffe: `ufo`, `pulse`, `red_alert`. Flugzeuge: `air_horn`, `cabin_chime`, `propeller`. Gilt wie alle Einstellungen je Server oder Gruppe von `settings`; hatte das Fahrzeug, das du fährst, eine eigene Hupe, gilt auch dort deine | `cyberente.vehicle` | alle |
| `/vehicle beam\|flash\|rocket\|laser\|animals\|bite\|honk` | – | Wie die Taste oder das Werkzeug im Fahrzeug, das du fährst: Strahl weiterschalten (hochziehen, festhalten, loslassen), Blitz des UFOs, Rakete (mit `rockets`) und Laser von Jäger, Kampfflugzeug und Panzerwagen, ein Tier absetzen (UFO) oder Tiere aufnehmen (Rettungsschiff), Zubeißen des Kampfautos, Hupe jedes Fahrzeugs. Im Fahrzeug schlägt die Vervollständigung nur vor, was es kann | `cyberente.vehicle` | alle |
| `/vehicle fly [earth\|lobby\|moon\|mars\|end\|verdania]` | – | Reiseziel wählen oder direkt hinfliegen; vor dem Abflug bricht `/vehicle fly` den Start ab | `cyberente.vehicle` | alle |
| `/vehicle cargo` | – | Öffnet den Laderaum deines Frachters oder Frachtflugzeugs, mit `cargoBoxes` auch die Boxen in UFO und Rettungsschiff, egal auf welchem Platz du sitzt | `cyberente.vehicle` | alle |
| `/mission` | `/miss` | Fenster mit deinen angenommenen Missionen: Stand, Ziel und Abgabe, Kompass dorthin, verfolgen, abbrechen, Level | `cyberente.missions` | alle |
| `/mission track <Mission>` | `/miss track` | Diese angenommene Mission verfolgen, z. B. `rescue_cows`; die bisherige ruht und behält ihren Stand | `cyberente.missions` | alle |
| `/mission cancel [Mission]` | `/miss cancel` | Eine Mission kostenlos abbrechen, ohne Angabe die aktive; vorher kommt eine Rückfrage. Die Mission der Party endet damit für alle | `cyberente.missions` | alle |
| `/mission share [Mission]` | `/miss share` | Eine eigene laufende Mission mit der Party teilen, ohne Angabe die aktive; gemeinsam oder jeder für sich. Der Stand bleibt ([Regeln](features/missions.md#missionen-in-der-party)) | `cyberente.missions` | alle |
| `/mission level` | `/miss level` | Fenster mit deinem Level in jedem Missionstyp und dem Weg zum nächsten; ein Klick zeigt die Missionen des Typs | `cyberente.missions` | alle |
| `/mission admin show <Spieler>` | `/miss admin` | Level, angenommene Missionen, Pausen und Freischaltungen. Alles unter `admin` geht auch von der Konsole, für sich selbst (`@s`) und für Spieler, die offline sind; jede Änderung steht mit dem Namen des Admins im Log | `cyberente.missions.admin` | OP |
| `/mission admin give\|finish <Spieler> <Mission>` | – | Mission geben, egal ob Level, Freischaltung und Pause passen, oder die Stufe abschließen. Die Belohnung gibt es wie immer beim Missionsleiter | `cyberente.missions.admin` | OP |
| `/mission admin cancel\|fail <Spieler> <Mission> [confirm]` | – | Abbrechen (ohne Pause) oder scheitern lassen (mit Pause), bei der Mission der Party für alle. Ohne `confirm` steht nur da, was verloren geht | `cyberente.missions.admin` | OP |
| `/mission admin unlock\|lock <Spieler> <Mission>` | – | Mission ohne ihre Bedingungen freischalten oder das zurücknehmen | `cyberente.missions.admin` | OP |
| `/mission admin pause <Spieler> <Mission> <Minuten>` | – | Pause der Mission ändern, 0 bis 5; 0 beendet sie | `cyberente.missions.admin` | OP |
| `/mission admin level <Spieler> <Typ> <Level> [confirm]` | – | Level in einem Typ setzen, 1 bis 10; weniger als bisher nur mit `confirm`. Geschaffte Stufen bleiben | `cyberente.missions.admin` | OP |
| `/shop` | – | Öffnet den Shop: Fahrzeuge, Ausrüstung und Sachen für Missionen für Space Coins. Mit `stationShops` zeigt er abseits von Nova nur, was es wo gibt | `cyberente.shop` | alle |
| `/shop base <basis>` | – | Zeigt von überall das Angebot einer Station oder Nebenbasis (`lobby`, `moon`, `mars` …, Name der Nebenbasis). Nur zum Ansehen, gekauft wird dort bei Nova. Ohne `stationShops` haben alle dasselbe, dann ist es der normale Shop | `cyberente.shop` | alle |
| `/shop admin reset confirm` | – | Nimmt sofort die mitgelieferte `shop.json`, die alte bleibt als Kopie daneben ([mehr](configuration.md#shop)). Auch in der Konsole | `cyberente.shop.admin` | OP |
| `/suit` | – | Dein Raumanzug: Rucksack öffnen, Erze suchen, Module an- und ausschalten. Nur mit dem Schalter `suitModules` | `cyberente.suit` | alle |
| `/suit backpack` | – | Öffnet den Rucksack, den du trägst. Auf Java auch mit Schleichen und F (Handwechsel) | `cyberente.suit` | alle |
| `/suit scan` | – | Zeigt mit dem Scanner im Helm die Erze um dich herum | `cyberente.suit` | alle |
| `/suit toggle <modul>` | – | Schaltet ein getragenes Modul aus oder wieder an | `cyberente.suit` | alle |
| `/npc create shop [angebot]` | – | Aus [Core](https://github.com/CyberDuckSpace/minecraft-cyberente-core/blob/master/docs/npc.md): stellt dort, wo du stehst, eine weitere Nova auf, `/npc remove` entfernt sie. Die Nova in den Stationen steht von selbst da. `/shop admin npc` sagt nur noch, wie es jetzt geht | `cyberente.npc` | OP |
| `/npc create sell [angebot]` | – | Dasselbe mit Vega, die Sachen ankauft (Schalter `selling`) |
| `/npc set shop\|sell [angebot]` | – | Ändert das [Angebot](configuration.md#angebot-eines-npcs) des NPCs, den du ansiehst: `all`, `lobby`, `moon`, `mars` oder eine Nebenbasis. Schleichen und Anklicken öffnet ein Menü dafür | `cyberente.npc` | OP | `cyberente.npc` | OP |
| `/race` | – | Öffnet die Rennen: offene Rennen, eigenes erstellen, allein auf Zeit, Bestzeiten; im Warteraum und im Rennen das passende Menü | `cyberente.race` | alle |
| `/race join [spieler]` | – | Kommt zum Rennen, auf das dieser Spieler wartet | `cyberente.race` | alle |
| `/race leave` | – | Verlässt den Warteraum oder das Rennen | `cyberente.race` | alle |
| `/race reset` | – | Bringt dich mit dem Auto zum letzten Tor | `cyberente.race` | alle |
| `/auction` | – | Öffnet das Auktionshaus: alle Angebote, nach Sorte, suchen, verkaufen, eigene Angebote, Abholaufträge. Ist nur `pickupOrders` an, öffnet es die Aufträge | `cyberente.auction` | alle |
| `/auction sell [preis]` | – | Bietet den Stapel in deiner Hand an, vorher kommt eine Rückfrage. Nur in der Lobby und auf Welten mit einer Station | `cyberente.auction` | alle |
| `/auction search [name]` | – | Sucht im englischen Namen (`diamond`) und im eigenen Namen vom Amboss | `cyberente.auction` | alle |
| `/auction own` | – | Deine Angebote, dort nimmst du sie zurück | `cyberente.auction` | alle |
| `/auction orders` | – | Abholaufträge: ansehen, annehmen, abgeben, dazu deine Verladekisten oder Frachtboxen | `cyberente.auction` | alle |
| `/npc create auction` | – | Aus Core (dort muss `npc` an sein): stellt dort, wo du stehst, einen Auktionator auf. Ein Klick auf ihn ist wie `/auction` | – | OP |
| `/build` | – | Schaltet für dich das Bauen in geschützten Zonen an und aus (Lobby, Stationen, Landeplätze, Gang); endet, wenn du den Server verlässt | `cyberente.build` | OP |
| `/return` | – | Aus der Lobby an die Position zurück, an der du vor dem Serverwechsel warst; war das in der Luft, auf den Boden darunter | `cyberente.return` | alle |
| `/bases [base]` | – | Offizielle Basen auf Mond und Mars mit Koordinaten: die Stationen und die entdeckten Nebenbasen, von den anderen nur die Anzahl. Spieler wählen im Menü oder mit Name ihr Ziel: Der Kompass zeigt dorthin, im Fahrzeug die Nadel. In einer anderen Welt bietet ein Raumschiff den Flug an, sonst steht da, wie man hinkommt. Nur mit dem Schalter `bases` | `cyberente.bases` | alle |
| `/sidebar` | – | Blendet die Seitenleiste aus und wieder ein, bleibt nach einem Neustart so | `cyberente.sidebar` | alle |
| `/town` | – | Fridolins Menü in Quakenburg: Führung starten oder beenden, ob er dich grüßt. Nur mit dem Schalter `duckTown` | `cyberente.town` | alle |
| `/town tour` | – | Startet die Führung durch Quakenburg, nur dort | `cyberente.town` | alle |
| `/town guide on\|off` | – | Ob Fridolin dich grüßt, wenn du in die Stadt kommst | `cyberente.town` | alle |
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
| `cyberente.vehicle.admin` | Fahrzeuge anderer fahren, färben, einpacken und ihren Laderaum öffnen, ohne dass sie den Besitzer wechseln | OP |
| `cyberente.worlds.forcedelete` | `/worlds forcedelete` – auch nicht registrierte Welten löschen; Hauptwelt samt Nether/End bleibt geschützt | OP |
