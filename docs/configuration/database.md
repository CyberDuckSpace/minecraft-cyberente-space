# Datenbank

[Konfiguration](../configuration.md)

Space nutzt die Datenbank aus der `database.json` von Core, legt seine Tabellen selbst an und ergänzt neue Spalten.

## Daten je Server

Jeder Server liest und schreibt nur unter seinem Schlüssel (Spalte `scope`): seiner ID oder einer Gruppe aus `network.server.sync` in der `config.json` von Core. Haben zwei
Server dieselbe Datenart in derselben Gruppe, teilen sie diese Daten. Standard ist nur `bank` geteilt.

Kommt eine Datenart in eine andere Gruppe, kopiert Core beim Start, was der neuen fehlt; die alten Zeilen bleiben als Sicherung. Tabellen mit – unter „Kopiert“ bleiben
unter dem alten Schlüssel.

| Tabelle | Datenart | Kopiert | Inhalt |
|---|---|---|---|
| `space_missions` | `missions` | ja | Fortschritt, in `base` die Basis, deren Lager die Belohnung bekommt |
| `space_daily_missions` | `missions` | ja | Tagesmissionen |
| `space_points` | `missions` | ja | verdiente Punkte und was davon als Space Coins ausgezahlt ist |
| `space_coin_rewards` | `missions` | ja | Coin-Items, die noch ausstehen |
| `space_party_missions`, `space_party_workers` | `missions` | – | Mission jeder Party |
| `space_party_rewards` | `missions` | – | noch nicht ausgezahlte Anteile |
| `space_reward_grants` | `missions` | – | herausgegebene Belohnungen, bis sie in der Spielerdatei dieses Servers stehen. Mit `base` liegen die Items schon in `space_storage_deliveries` |
| `space_hand_ins` | `missions` | – | gezählte Abgaben, bis die Spielerdatei nicht mehr danach fragt |
| `space_sales`, `space_sale_days` | `missions` | ja | Ankauf |
| `flags` | `space` | ja | gesetzte Flaggen |
| `space_storage` | `space` | ja | Lager: eine Zeile je Seite mit Inhalt, Plätzen und Sperre |
| `space_storage_deliveries` | `space` | ja | Items, die ins Lager kommen: Belohnungen und was auf Platz wartet |
| `space_station_chest` | `space` | ja | Stationskisten: eine Zeile je Seite, sobald sie jemand öffnet |
| `space_station_chest_log` | `space` | – | ihr Verlauf. Er wird nie gelöscht, im Spiel stehen die letzten 200 Einträge |
| `space_crates` | `space` | ja | Verladekisten und Frachtboxen |
| `space_cargo_boxes` | `space` | ja | wo eine Frachtbox ist |
| `space_orders` | `space` | ja | Abholaufträge mit hinterlegtem Lohn; er steht auf keinem Konto. Sie gelten nur auf dem Server, auf dem die Kiste steht; er lässt die Fracht auch von selbst ankommen. `unheardBy` ist der Kunde, solange er das noch nicht gelesen hat |
| `space_vehicle_controls` | `space` | ja | [Steuerung](../features/vehicles.md) je Spieler |
| `space_vehicle_backups` | `space` | – | Sicherungen eben hingestellter Fahrzeuge |
| `space_race_times` | `space` | ja | Bestzeiten |
| `space_auction` | `bank` | – | eine Zeile je Angebot, sie bleibt nach dem Ende ohne die Items. Abgelaufene gibt der Server zurück, auf dem sie eingestellt wurden. Pakete und geänderte Angebote stehen als `LISTED` und `HELD` statt `OPEN` und `RESERVED`: Ältere Versionen an derselben Datenbank zeigen und verkaufen sie nicht |
| `space_auction_changes` | `bank` | – | was Verkäufer an Angeboten geändert haben, damit jede Änderung nur einmal zählt |
| `space_race_stakes` | `bank` | ja | Einsätze von Rennen und Runden; `kind` sagt, wovon, leer heißt Rennen |
| `space_payouts` | `bank` | ja | Geld, das Spieler noch bekommen |

`space_station_chest_payments` hat keinen Schlüssel: Einzahlungen aus älteren Versionen. Was dort noch `OPEN` ist, gibt der Server beim Start zurück und setzt es auf `REFUSED`.

## Gut zu wissen

- **Datenbank weg:** Der Missionsleiter meldet es nach etwa 30 Sekunden, abgegebene Items kommen zurück, sobald sie wieder da ist. Ein offenes Lager schließt sich; die
  Änderung bleibt am Spieler und wird alle 30 Sekunden und beim nächsten Start nachgetragen. Bis dahin ist es gesperrt, auch auf anderen Servern derselben Gruppe.
- **Welt neu erstellt:** Ein Lager gehört zum Namen der Welt. Heißt sie wieder so, sind die Sachen noch da.
- **Verladekisten:** Der Inhalt ist ein Fach in `space_storage` mit der Basis `crate:<id>`. Die Sperre `sealed!` heißt, dass sie einen Auftrag hat, `removed!`, dass sie
  abgebaut ist.
