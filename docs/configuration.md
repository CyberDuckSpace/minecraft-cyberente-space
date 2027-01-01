# Konfiguration

Alle Dateien liegen in `plugins/CyberEnte-Space/`.

| Datei | Wofür | Seite |
|---|---|---|
| `config.json` | Funktionen an und aus | [Schalter](configuration/switches.md) |
| `config.json` (`vehicles.owner`), `vehicle.json` | wann ein Fahrzeug frei wird, Tempo, Grenzen, Rezepte, Hupen | [Fahrzeuge](configuration/vehicles.md) |
| Geyser-Erweiterung | Kampfauto als eigene Entity auf Bedrock | [Fahrzeuge](configuration/vehicles.md#kampfauto-auf-bedrock) |
| `life.json`, `bukkit.yml`, `worlds.json` von **Core** | Monster, Tiere, Meteoroiden, Welten anlegen, Generatoren (`MOON`, `MARS`, `SPACE_STATION`), Welt-Gruppen, Zufallsrezepte | [Welten](configuration/worlds.md) |
| `missions.json` | Missionen, Belohnung, Scheitern | [Missionen](configuration/missions.md) |
| `combat.json`, `upgrades.json`, `battery.json`, `suit.json` | Kampf-Sachen, Stufen, Akku, Raumanzug | [Ausrüstung](configuration/equipment.md) |
| `shop.json` | Angebot, Preise, Ankauf | [Shop](configuration/shop.md) |
| `config.json` (`storage`), `auction.json` | Lager, Auktionshaus, Abholaufträge, Frachtboxen | [Lager und Auktionshaus](configuration/storage.md) |
| `flag-settings.json`, `flags.json` | Grenzen, Preise und eigene Flaggen | [Flaggen](configuration/flags.md) |
| `messages.json`, `help.json` | Texte und Hilfe | – |
| `database.json`, `config.json` von **Core** | Datenbank, Daten je Server | [Datenbank](configuration/database.md) |

## Gilt für alle Dateien

- **Neustart:** Dateien liest das Plugin beim Start. Sofort wirken nur `/space features` und `/shop admin reset confirm`.
- **Fehler:** Für fehlende und falsche Werte gilt der mitgelieferte, falsche Listeneinträge fallen weg. Beides steht im Log. In `vehicle.json`,
  `flag-settings.json` und bei `vehicles.owner` wird ein Wert außerhalb seines Bereichs auf die Grenze gesetzt.
- **Updates** lassen eigene Werte stehen. Neue Schalter und Schlüssel kommen dazu, neue Missionen und Geräte einmal; beim Shop nur, was in
  [`news`](configuration/shop.md#updates) steht.
- **Dateien aus älteren Versionen** baut das Plugin beim Start selbst um. Vorher legt es bei `suit.json` und `upgrades.json` eine Kopie daneben (`suit-old.json`,
  `upgrades-old.json`), `storage.json` heißt danach `storage.json.old`. `configVersion` nicht von Hand ändern.
- **Preise:** Alle mitgelieferten und warum sie so sind, stehen in [Preise und Verdienst](economy.md).

**Einstellungen gelöscht?** Ohne `flag-settings.json` holt Space den Schalter der Flaggen noch einmal von CyberEnte, meist sind sie danach [aus](configuration/flags.md#flag-settingsjson).
