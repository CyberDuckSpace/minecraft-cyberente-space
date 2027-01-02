# Lager und Auktionshaus einstellen

[Konfiguration](../configuration.md) · Schalter: [`storage`](switches.md#storage), [`trade`](switches.md#trade)

## Lager

In der `config.json`, was mehr Platz kostet:

```json
"storage": { "enabled": true, "maxPages": 2, "own": { "rowPrices": [50, 100, 150], "pagePrices": [500] } }
```

- `maxPages`: Seiten je Lager, 1 bis 36. Wer mehr hat, behält sie.
- `own.rowPrices`: die Reihen der ersten Seite nach den ersten drei, je 9 Plätze. `own.pagePrices`: Seite 2, 3, 4 …, gleich mit 54 Plätzen.
- Preise in Space Coins, 1 bis 1.000.000. Fehlt einer, gibt es ab da nichts mehr zu kaufen; nach einem Fehler in der Liste zählen nur die Preise davor.
- Die Stationskiste hat fest 324 Plätze.
- **Server kopiert?** Laufen Original und Kopie mit derselben Datenbank, braucht die Kopie eine neue `network.server.id` in Core. Die Sperren der Lager tragen diese ID.

## Auktionshaus, Abholaufträge und Frachtboxen

`auction.json`:

| Schlüssel | Standard | Bereich | Bedeutung |
|---|---|---|---|
| `offers.maxPerPlayer` | 10 | 1–100 | Angebote je Spieler |
| `offers.hours` | 72 | 1–8760 | wie lange sie stehen |
| `offers.minPrice`, `maxPrice` | 1, 1000000 | 1–1000000000 | Preis für das ganze Angebot |
| `offers.feePercent` | 0 | 0–50 | Gebühr, abgerundet. Sie geht vom Preis ab, den der Verkäufer bekommt, und verschwindet |
| `pickupOrders.maxCrates` | 3 | 1–100 | Verladekisten je Spieler |
| `pickupOrders.minWage`, `maxWage` | 1, 1000000 | 1–1000000000 | kleinster und größter Lohn |
| `pickupOrders.times` | 1, 2, 6, 12, 24 h | `hours` 1–8760, `factor` 0–100, `express` | Zeiten zur Auswahl für den, der zahlt, mit Faktor 3, 2, 1.5, 1.2 und 1. Die Zeit läuft ab dem Aufgeben, danach kommt die Fracht von selbst. Ohne `express` sind Zeiten bis 2 Stunden Express |
| `pickupOrders.refund` | `normal` 1/2, `express` 1/3 | 0/1–1/1 | welchen Teil vom Lohn der Kunde zurückbekommt, wenn die Fracht von selbst kommt. Bruch als Text, abgerundet |
| `pickupOrders.hours` | 2 | 1–8760 | die einzige Zeit, wenn `times` leer ist, und für Aufträge ohne eigene |
| `cargoBoxes.maxPerPlayer` | 12 | 1–100 | Frachtboxen je Spieler, zusammen mit Verladekisten |

- **Laufende Angebote** behalten Dauer und Gebühr vom Aufgeben. Ändert der Verkäufer etwas, gilt die Gebühr von heute, die Dauer bleibt.
- **Laufende Aufträge** behalten Zeit und Rückzahlung vom Aufgeben. Auch wenn `pickupOrders` aus ist, kommt ihre Fracht noch an.
- **Mindestlohn:** `minWage` plus ein Coin je 100 Blöcke, mal Faktor, aufgerundet, nie über `maxWage`. In eine andere Welt zählen immer 2000 Blöcke.
