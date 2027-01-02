# Shop einstellen

[Konfiguration](../configuration.md) · Schalter: [`trade`](switches.md#trade) · Alle Preise: [Preise und Verdienst](../economy.md)

`shop.json` enthält das Angebot von [`/shop`](../features/trade.md#shop) in Gruppen und unter `purchases`, was Vega kauft.

```json
{
  "groups": [
    { "name": "Werkzeug", "icon": "symbol:tools", "stations": ["moon"], "items": [
      { "item": "iron_pickaxe", "price": 15 },
      { "item": "moon_laser", "price": 250 } ] }
  ],
  "purchases": {
    "name": "Vega", "dailyLimitPercent": 30,
    "groups": [
      { "name": "Ernte und Brennstoff", "stations": ["lobby"], "items": [{ "item": "wheat", "amount": 8, "price": 1 }] }
    ]
  }
}
```

| Schlüssel | Bedeutung |
|---|---|
| `name`, `icon` | Knopf der Gruppe. `symbol:…` ist ein eigenes Symbol, das nur für die Art steht: `basics`, `space_suit`, `vehicles`, `cargo`, `spaceships`, `planes`, `tools`, `mining`, `combat`, `power`, `duck_market` (Resource Pack ab 7.2.0, sonst ein Item, das es dort nicht gibt). Sonst ein Item wie bei `item`, auch eins von uns (`suit_helmet`). Ohne Resource Pack und auf Bedrock im Formular sieht man das eigene Bild nicht |
| `stations` | wo es die Gruppe mit `stationShops` gibt: `lobby` (die Space Station, `space_station` geht auch), `moon`, `mars`, `earth`, `nether`, `end`, `verdania`, `quakenburg` (Markt der Enten) oder eine Nebenbasis mit ihrem Namen (`Aurora`, `Tycho 2`). Ohne Angabe überall |
| `item` | ein Item wie bei `/give <spieler> cyberente:…` (`ufo`, `suit_helmet` …), eine Variante davon (`vehicle:rover`, Modelle wie bei [`/vehicle model`](../commands.md)) oder ein Minecraft-Item. Was es nicht gibt oder ausgeschaltet ist, fehlt im Shop; unbekannte Namen nennt das Log |
| `amount` | wie viele auf einmal, 1 bis 2304, ohne Angabe 1. Bei stapelbaren Items gibt es auch die doppelte, vierfache und achtfache Menge |
| `price` | Preis dafür in Space Coins, 1 bis 1.000.000 |
| `without` | nur im Shop, solange es dieses andere Item nicht gibt, etwa weil sein Schalter aus ist: `{ "item": "iron_sword", "price": 12, "without": "energy_blade" }` |

- **Nebenbasen:** Nennt eine Gruppe eine Nebenbasis, hat diese nur noch solche Gruppen und die ohne Angabe. Sonst hat sie das Angebot ihres Planeten. Angebot und Ankauf
  zählen getrennt.
- **Nicht verkaufen, was Missionen suchen** (`moon_crystal`, `mars_ore`, `glow_resin`): Sonst verdient man mit Kaufen und Abgeben Geld. Ausnahme ist der Entenmarkt, seine
  Preise passen zum Lohn. Wer sie senkt oder in `purchases` aufnimmt, macht daraus ein Geschäft.

## Ankauf

`purchases` ist, was Vega kauft (Schalter `selling`). Fehlt es, gilt das mitgelieferte.

- `name`: wie sie heißt. `groups`: wie oben, ohne `icon`. `price` bekommt der Spieler für `amount` Stück, gekauft werden nur ganze Packen.
- `dailyLimitPercent` (1 bis 1000, mitgeliefert 30): so viel kann jeder Spieler am Tag damit verdienen, in Prozent vom teuersten Angebot, das es gerade zu kaufen gibt. Es
  gilt auf allen Servern derselben Gruppe von `missions` zusammen, der Tag wechselt um Mitternacht der Serverzeit. `dailyLimit` statt dessen ist eine feste Zahl.
- Sie kauft nur, was genau so aussieht wie neu: nichts Verzaubertes, Benanntes, Beschädigtes, Gefülltes oder Geliehenes.
- Der Preis muss unter dem liegen, was das Item oder alle Zutaten dafür im Shop kosten. Sonst kauft sie es nicht, und das Log nennt es beim Start.

## Updates

Updates ändern in einer vorhandenen Datei keine Preise.

- **Neues** kommt einmal dazu, wenn es in `news` steht (`Gruppe`, `Gruppe: Station` oder `Gruppe: Item`). Eine Gruppe, die nicht mehr genau so ist wie mitgeliefert, bleibt
  unverändert, und was ein Admin löscht, kommt nicht wieder. Alles andere trägt man selbst ein.
- **Alles neu:** `/shop admin reset confirm` (auch in der Konsole) kopiert die Datei nach `shop-<Datum>_<Zeit>.json` und nimmt sofort die mitgelieferte. Eigenes trägt man danach
  wieder ein. Ist der Shop aus: Datei umbenennen und neu starten.

## Angebot eines NPCs

`/npc create shop <angebot>` stellt Nova auf, `sell` statt `shop` Vega. Das Angebot ist `all`, eine Station wie oben oder der Name einer Nebenbasis. Ohne Angabe gilt die
Station oder Nebenbasis, in der sie stehen, woanders alles. Ändern: NPC ansehen und `/npc set shop <angebot>`, oder schleichen und ihn anklicken.

Es steht in der `npcs.json` von Core und wirkt nur mit `stationShops`. Gibt es die Nebenbasis nicht mehr, bleibt ihr Angebot; einen Namen, den niemand kennt, behandelt der
Shop wie keine Angabe.
