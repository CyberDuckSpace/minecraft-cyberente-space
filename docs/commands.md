# Befehle

| Befehl | Alias | Beschreibung | Permission | Standard |
|---|---|---|---|---|
| `/space` | – | Listet `features` und `version` | `cyberente.space.features` | OP |
| `/space features` | – | Fenster mit den Funktionen von Space, in Gruppen und mit Suche; anklicken schaltet um, das Fenster bleibt offen (Konsole: Liste). Oben wechselt man zu den Schaltern von Core und CyberEnte | `cyberente.space.features` | OP |
| `/space version` | – | Versionen von Core, CyberEnte, Space und des Servers | `cyberente.space.features` | OP |
| `/space features enable\|disable <schalter>` | – | Schaltet sofort und speichert in `config.json`. Der Name steht in `snake_case` (`armored_car` für `armoredCar`), [alle Schalter](configuration/switches.md) | `cyberente.space.features` | OP |
| `/vehicle` | `/vh` | Im Fahrzeug das [Bordmenü](features/vehicles.md#bedienung), zu Fuß Hupen und Steuerung. Fahrzeuge kommen aus dem Shop, von der Werkbank oder mit [`/give`](#items-mit-give) | `cyberente.vehicle` | alle |
| `/vehicle horn [kind]` | – | Wählt eine Hupe und spielt sie dir vor; ohne Art kommt das Menü. Autos: `classic`, `melody`, `bell`, `siren`. Bus: `truck`, `bus`, `door_chime`. Boote: `boat`, `foghorn`, `ship_bell`. Raumschiffe: `ufo`, `pulse`, `red_alert`. Flugzeuge: `air_horn`, `cabin_chime`, `propeller`. Gilt je Server oder Gruppe von `settings`, auch in Fahrzeugen mit eigener Hupe | `cyberente.vehicle` | alle |
| `/vehicle beam\|up\|down\|flash\|rocket\|laser\|animals\|bite\|honk` | – | Wie die Taste im Fahrzeug, das du fährst: Strahl weiterschalten, wer darin hängt höher oder tiefer schieben, Blitz des UFOs, Rakete, Laser, Tier absetzen (UFO) oder aufnehmen (Rettungsschiff), Zubeißen des Kampfautos, Hupe. Vorgeschlagen wird nur, was es kann | `cyberente.vehicle` | alle |
| `/vehicle fly [earth\|space_station\|moon\|mars\|end\|verdania]` | – | Reiseziel wählen oder direkt hinfliegen; vor dem Abflug bricht `/vehicle fly` den Start ab | `cyberente.vehicle` | alle |
| `/vehicle cargo` | – | Öffnet den Laderaum deines Frachters oder Frachtflugzeugs, mit `cargoBoxes` auch die Boxen in UFO und Rettungsschiff, egal auf welchem Platz du sitzt | `cyberente.vehicle` | alle |
| `/mission` | `/mis` | Fenster mit deinen angenommenen Missionen: Stand, Ziel und Abgabe, Kompass dorthin, verfolgen, abbrechen, Level | `cyberente.missions` | alle |
| `/mission track <Mission>` | `/mis track` | Diese angenommene Mission verfolgen, z. B. `rescue_cows`; die bisherige ruht und behält ihren Stand | `cyberente.missions` | alle |
| `/mission cancel [Mission]` | `/mis cancel` | Eine Mission kostenlos abbrechen, ohne Angabe die aktive; vorher kommt eine Rückfrage. Die Mission der Party endet damit für alle | `cyberente.missions` | alle |
| `/mission share [Mission]` | `/mis share` | Eine eigene laufende Mission mit der Party teilen, ohne Angabe die aktive; gemeinsam oder jeder für sich. Der Stand bleibt ([Regeln](features/missions.md#missionen-in-der-party)) | `cyberente.missions` | alle |
| `/mission level` | `/mis level` | Fenster mit deinem Level in jedem Missionstyp und dem Weg zum nächsten; ein Klick zeigt die Missionen des Typs | `cyberente.missions` | alle |
| `/mission admin` | `/mis admin` | Fenster: Spieler wählen oder suchen, auch offline, dann seine Missionen, Pausen und Level ändern. Was verloren geht, fragt es vorher | `cyberente.missions.admin` | OP |
| `/mission admin show <Spieler>` | `/mis admin` | Level, angenommene Missionen, Pausen und Freischaltungen. Alles unter `admin` geht auch von der Konsole, für sich selbst (`@s`) und für Spieler, die offline sind; jede Änderung steht mit dem Namen des Admins im Log | `cyberente.missions.admin` | OP |
| `/mission admin give\|finish <Spieler> <Mission>` | – | Mission geben, egal ob Level, Freischaltung und Pause passen, oder die Stufe abschließen. Die Belohnung gibt es [wie immer](features/missions.md#belohnung-ins-lager), nach `give` beim Missionsleiter | `cyberente.missions.admin` | OP |
| `/mission admin cancel\|fail <Spieler> <Mission> [confirm]` | – | Abbrechen (ohne Pause) oder scheitern lassen (mit Pause), bei der Mission der Party für alle. Ohne `confirm` steht nur da, was verloren geht | `cyberente.missions.admin` | OP |
| `/mission admin unlock\|lock <Spieler> <Mission>` | – | Mission ohne ihre Bedingungen freischalten oder das zurücknehmen | `cyberente.missions.admin` | OP |
| `/mission admin pause <Spieler> <Mission> <Minuten>` | – | Pause der Mission ändern, 0 bis 5; 0 beendet sie | `cyberente.missions.admin` | OP |
| `/mission admin level <Spieler> <Typ> <Level> [confirm]` | – | Level in einem Typ setzen, 1 bis 10; weniger als bisher nur mit `confirm`. Geschaffte Stufen bleiben | `cyberente.missions.admin` | OP |
| `/shop` | – | Öffnet den Shop: Fahrzeuge, Ausrüstung und Sachen für Missionen für Space Coins. Mit `stationShops` zeigt er abseits von Nova nur, was es wo gibt | `cyberente.shop` | alle |
| `/shop base <basis>` | – | Zeigt von überall das Angebot einer Station oder Nebenbasis, nur zum Ansehen. Ohne `stationShops` haben alle dasselbe, dann ist es der normale Shop | `cyberente.shop` | alle |
| `/shop admin reset confirm` | – | Nimmt sofort die mitgelieferte `shop.json`, die alte bleibt als Kopie ([mehr](configuration/shop.md#updates)). Auch in der Konsole | `cyberente.shop.admin` | OP |
| `/suit` | – | Dein Raumanzug: Rucksack öffnen, Erze suchen, Module an- und ausschalten. Nur mit dem Schalter `suitModules` | `cyberente.suit` | alle |
| `/suit backpack` | – | Öffnet den Rucksack, den du trägst. Auf Java auch mit Schleichen und F (Handwechsel) | `cyberente.suit` | alle |
| `/suit scan` | – | Zeigt mit dem Scanner im Helm die Erze um dich herum | `cyberente.suit` | alle |
| `/suit toggle <modul>` | – | Schaltet ein getragenes Modul aus oder wieder an | `cyberente.suit` | alle |
| `/npc create shop\|sell [angebot]` | – | Aus [Core](https://github.com/CyberDuckSpace/minecraft-cyberente-core/blob/master/docs/npc.md): stellt dort, wo du stehst, eine weitere Nova auf, mit `sell` Vega (Schalter `selling`). `/npc remove` entfernt sie. Die in den Stationen stehen von selbst da | `cyberente.npc` | OP |
| `/npc set shop\|sell [angebot]` | – | Ändert das [Angebot](configuration/shop.md#angebot-eines-npcs) des NPCs, den du ansiehst: `all`, eine Station (`space_station`, `moon`, `mars`, `earth`, `nether`, `end`, `verdania`, `quakenburg`) oder eine Nebenbasis. Schleichen und Anklicken öffnet ein Menü dafür | `cyberente.npc` | OP |
| `/game` | – | Übersicht aller offenen [Spiele](features/worlds.md#spielecke), ein Klick führt hin | `cyberente.game` | alle |
| `/game leave` | – | Aus dem Spiel, in dem man ist: von den Inseln und aus der Welt der Zufallsrezepte zum Spawn, aus Warteraum oder Rennen heraus | `cyberente.game` | alle |
| `/game lucky` | – | Zu den [Lucky-Block-Inseln](features/worlds.md#lucky-block-inseln), mit dem Inventar von dort. Nur mit `luckyIslands` | `cyberente.lucky` | alle |
| `/game lucky round`, `/game recipes round` | – | [Runden mit Einsatz](features/worlds.md#runden-mit-einsatz): öffnen, mitspielen, starten, aufgeben. Nur mit `rounds` | wie das Spiel | alle |
| `/game recipes` | – | In die Welt der [Zufallsrezepte](features/worlds.md#zufallsrezepte-welt), an den Platz vom letzten Mal. Nur mit `recipes` | `cyberente.recipes` | alle |
| `/game recipes list [seite]` | – | In dieser Welt: was du diese Woche schon entdeckt hast (Rezept → Ergebnis), 10 je Seite | `cyberente.recipes` | alle |
| `/game recipes admin reshuffle <welt> [seed]` | – | Macht eine normale Welt zur Welt der Zufallsrezepte oder mischt sie neu, ohne Seed zufällig | `cyberente.recipes.admin` | OP |
| `/game recipes admin disable <welt>` | – | In der Welt gelten wieder die normalen Rezepte | `cyberente.recipes.admin` | OP |
| `/game race` | – | Öffnet die Rennen: offene Rennen, eigenes erstellen, allein auf Zeit, Bestzeiten; im Warteraum und im Rennen das passende Menü | `cyberente.race` | alle |
| `/game race join [spieler]` | – | Kommt zum Rennen, auf das dieser Spieler wartet | `cyberente.race` | alle |
| `/game race reset` | – | Bringt dich mit dem Auto zum letzten Tor | `cyberente.race` | alle |
| `/npc create <lucky\|recipes\|race>` | – | Stellt einen weiteren Felix, eine Tilda oder einen Turbo auf; ein Klick führt zum Spiel | `cyberente.npc` | OP |
| `/auction` | – | Öffnet das Auktionshaus: alle Angebote, nach Sorte, suchen, verkaufen, eigene Angebote, Abholaufträge. Ist nur `pickupOrders` an, öffnet es die Aufträge | `cyberente.auction` | alle |
| `/auction sell [preis]` | – | Mit Preis: bietet den Stapel in deiner Hand an, vorher kommt eine Rückfrage. Ohne Preis: öffnet das Fenster zum Verkaufen. Nur in der Space Station und auf Welten mit einer Station | `cyberente.auction` | alle |
| `/auction search [name]` | – | Sucht im englischen Namen (`diamond`) und im eigenen Namen vom Amboss | `cyberente.auction` | alle |
| `/auction own` | – | Deine Angebote, dort änderst du sie oder nimmst sie zurück | `cyberente.auction` | alle |
| `/auction orders` | – | Abholaufträge: ansehen, annehmen, abgeben, dazu deine Verladekisten oder Frachtboxen | `cyberente.auction` | alle |
| `/npc create auction\|flags\|bases` | – | Stellt einen Auktionator (wie `/auction`), Iris mit dem Flaggen-Shop oder jemanden auf, der die Liste von `/bases` zeigt | `cyberente.npc` | OP |
| `/build [admin]` | – | [Admin-Modus](features/stations.md#admin-modus) an und aus, eine gelbe Leiste oben zeigt ihn: bauen in geschützten Zonen, die eigenen Sachen sind solange weggelegt. Mit `admin` dasselbe. Er endet auch beim Verlassen, beim Tod und beim Weltwechsel | `cyberente.build` | OP |
| `/return` | – | Aus der Space Station an die Position zurück, an der du vor dem Serverwechsel warst; war das in der Luft, auf den Boden darunter | `cyberente.return` | alle |
| `/tutorial` | – | Startet das [Tutorial](features/worlds.md#tutorial) der Space Station, macht am letzten Halt weiter oder zeigt alle zur Auswahl | `cyberente.tutorial` | alle |
| `/tutorial cancel` | – | Bricht es sofort ab, du stehst wieder dort, wo du vorher warst | `cyberente.tutorial` | alle |
| `/bases` | `/base` | Space Station, Stationen, Quakenburg und entdeckte Nebenbasen mit Koordinaten, von den anderen Nebenbasen nur die Anzahl; ein Klick öffnet das [Menü der Basis](features/stations.md#menü-einer-basis). Mit `bases`, `spaceStation` oder `duckTown`, jeder Schalter zeigt seine eigenen | `cyberente.bases` | alle |
| `/bases <base>` | `/base <base>` | Menü der Basis, z. B. `space_station`, `moon_station`, `aurora` oder `quakenburg`: was sie ist, Kompass, Warp und was es dort gibt. Die Konsole liest es als Text | `cyberente.bases` | alle |
| `/bases <base> compass` | `/base <base> compass` | Macht die Basis ohne Menü zu deinem [Ziel](features/stations.md#ziel-und-kompass) | `cyberente.bases` | alle |
| `/bases admin chest assign <base>` | `/base admin chest` | Die Kiste oder Endertruhe im Blick wird zur [Lagerkiste](features/stations.md#lager) dieser Basis. Sie muss leer sein | `cyberente.bases.admin` | OP |
| `/bases admin chest release` | `/base admin chest` | Macht sie wieder zur normalen Kiste | `cyberente.bases.admin` | OP |
| `/bases admin setup` | `/base admin build` | Wie `/build`, dazu die [Admin-Items](features/stations.md#admin-modus) für Basen in der Leiste; noch einmal beendet den Modus. Wer schon baut, bekommt sie dazu | `cyberente.bases.admin` und `cyberente.build` | OP |
| `/bases admin create <name>` | `/base admin create` | [Eigene Basis](features/stations.md#eigene-basen) im gewählten Bereich | `cyberente.bases.admin` | OP |
| `/bases admin rename <base> <name>` | `/base admin rename` | Anderer Name, die Kennung bleibt | `cyberente.bases.admin` | OP |
| `/bases admin area <base>` | `/base admin area` | Nimmt den neu gewählten Bereich | `cyberente.bases.admin` | OP |
| `/bases admin warp <base> [off]` | `/base admin warp` | Warp an deine Stelle, oder keiner | `cyberente.bases.admin` | OP |
| `/bases admin delete <base> [confirm]` | `/base admin delete` | Löscht die Basis, nicht ihre Blöcke | `cyberente.bases.admin` | OP |
| `/bases quakenburg tour` | `/base quakenburg tour` | Startet Fridolins Führung, nur in der Stadt. Nur mit `duckTown` | `cyberente.bases`, `cyberente.town` | alle |
| `/bases quakenburg race` | `/base quakenburg race` | Öffnet das Teichrennen: allein auf Zeit, Rennen erstellen, offene Rennen, Bestzeiten. Nur mit `duckTown` | `cyberente.bases`, `cyberente.town` | alle |
| `/bases quakenburg race join <player>\|leave\|reset` | – | Kommt in den Warteraum eines Rennens, verlässt Warteraum oder Rennen, oder setzt dich zurück zum letzten Tor | `cyberente.bases`, `cyberente.town` | alle |
| `/bases quakenburg guide on\|off` | `/base quakenburg guide` | Ob Fridolin dich grüßt, wenn du in die Stadt kommst. Nur mit `duckTown` | `cyberente.bases`, `cyberente.town` | alle |
| `/sidebar` | – | Blendet die Seitenleiste aus und wieder ein, bleibt nach einem Neustart so. Einzelne Zeilen in den `/settings` | `cyberente.sidebar` | alle |
| `/flag item <design> [größe] [anzahl]` | `/flags` | Gibt dir Flaggen-Items. Größe: `klein`, `mittel` (Standard), `gross`, eine Länge in Blöcken (`4`, `2,5`) oder Länge × Höhe (`4x2`), siehe [Flaggen](features/flags.md#setzen-und-entfernen) | `cyberente.flag` | alle |
| `/flag remove\|list\|designs` | `/flags` | Angeschaute Flagge entfernen, Flaggen in der Welt, verfügbare Flaggen | `cyberente.flag` | alle |
| `/flag give <spieler> <design> [größe] [anzahl]` | `/flags` | Gibt einem anderen Spieler Flaggen-Items | `cyberente.flag.give` | OP |
| `/worlds …` | `/w` | Welten verwalten: `list`, `groups`, `tp <welt>`, `generate <welt> <environment> <generator>`, `remove <welt>`, `delete <welt>` (nur registrierte Welten), `forcedelete <welt>` (beliebige Welt, eigene Permission), `groups <add\|remove> <gruppe>`, `group <gruppe> <add\|remove> <welt>` | `cyberente.worlds` | OP |

## Weitere Berechtigungen

| Permission | Beschreibung | Standard |
|---|---|---|
| `cyberente.auction.admin` | Angebote und Abholaufträge anderer im Menü entfernen, ihre Verladekisten abbauen; Items und Lohn gehen an die Besitzer zurück | OP |
| `cyberente.creative.free` | im Kreativmodus [nichts bezahlen](configuration/switches.md#creative): kaufen, aufrüsten, reparieren, Missionen | OP |
| `cyberente.floating-text.others` | [schwebende Texte](features/more.md#schwebender-text) anderer ändern und abbauen | OP |
| `cyberente.storage.history` | den Verlauf der [Stationskiste](features/stations.md#stationskiste) sehen: wer hat was hineingelegt oder genommen | OP |
| `cyberente.vehicle.admin` | Fahrzeuge anderer fahren, färben, einpacken und ihren Laderaum öffnen, ohne dass sie den Besitzer wechseln | OP |
| `cyberente.worlds.forcedelete` | `/worlds forcedelete` – auch nicht registrierte Welten löschen; Hauptwelt samt Nether/End bleibt geschützt | OP |

## Items mit `/give`

`/give <spieler> cyberente:<item>`, für OPs:

| Item | Angaben |
|---|---|
| `vehicle` | `[modell] [farbe] [hupe] [km/h]`, ohne Angabe das Übliche, 5–100 km/h |
| `ufo`, `ship_scout`, `ship_rescue`, `ship_freighter`, `ship_fighter`, `plane_sport`, `plane_travel`, `plane_cargo`, `plane_combat` | `[farbe]` |
| `suit_helmet`, `suit_chestplate`, `suit_leggings`, `suit_boots` | Netherit; mit Material: `suit_leather_helmet`, `suit_chain_…`, `suit_copper_…`, `suit_iron_…`, `suit_diamond_…` |
| `suit_module` | `<modul> <stufe>` |
| `suit_bench`, `charging_pad`, `trash_can`, `floating_text`, `energy_cell`, `air_generator`, `air_duct`, `moon_laser`, `loading_crate`, `cargo_box_small`, `cargo_box_large` | |
| `ship_rocket`, `energy_blade`, `energy_shield`, `space_ration`, `med_kit`, `laser_gun`, `laser_smg`, `laser_rifle`, `gravity_laser`, `mining_drill`, `mining_laser` | |
| `feather_umbrella`, `pond_boots`, `wind_up_duckling`, `quackophone` | |
| `moon_crystal`, `mars_ore`, `glow_resin`, `pillow`, `reed_basket`, `water_lily_tea`, `pond_biscuits`, `brass_gear`, `copper_spring`, `clockwork` | |
| `half_bread`, `quarter_bread`, `rett_bread`, `drill_bread`, `bire_bread`, `cola_potion`, `lucky_block` | |

Farben heißen wie die 16 Farbstoffe (`red`, `light_blue`, `brown` …), Modelle wie in der [`vehicle.json`](configuration/vehicles.md#vehiclejson).

`/summon cyberente:moon_cow`, `meteoroid` und `meteor_shower` rufen Mondkuh, Meteoroid und Schauer, solange ihr Schalter an ist.
