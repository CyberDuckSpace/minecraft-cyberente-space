# Flaggen einstellen

[Konfiguration](../configuration.md) · Schalter: [`flags`](switches.md#flags) · [Flaggen im Spiel](../features/flags.md)

## `flag-settings.json`

| Schlüssel | Standard | Bereich | Bedeutung |
|---|---|---|---|
| `maxPerChunk` | `8` | 1–256 | Flaggen je Chunk; ein Limit je Spieler gibt es nicht |
| `maxDisplays` | `128` | 1–1024 | Entwürfe, die mehr Block-Displays brauchen, werden beim Laden übersprungen |
| `updatePeriod` | `4` | 1–20 | alle wie viele Ticks die Welle neu berechnet wird; der Client interpoliert dazwischen |
| `maxDesignSize` | `64` | 8–256 | größte Breite und Höhe eines Entwurfs in `flags.json` (Pixel) |
| `maxLength` | `8.0` | 1–32 | größte Länge in Blöcken |
| `maxHeight` | `6.0` | 0,5–32 | größte Höhe einer gestreckten Flagge in Blöcken |
| `priceSmall`, `priceMedium`, `priceLarge` | `150`, `300`, `600` | 1–1000000 | Preise bei Iris (`flagShop`) |

**Fehlt die Datei,** übernimmt Space beim Start einmal Schalter, Grenzen und `flags.json` aus `plugins/CyberEnte/` und überschreibt damit den eigenen Schalter `flags`: an, wenn dort `features.flags` auf `true`
steht oder nur der Abschnitt `flags` da ist, sonst aus. Wer die Einstellungen von Space löscht, schaltet die Flaggen danach also meist mit `/space features enable flags` wieder ein.

## `flags.json`

Eigene Entwürfe. Sie ergänzen die 29 mitgelieferten oder ersetzen einen mit derselben ID: die 27 EU-Staaten (`be`, `bg`, `cy`, `cz`, `de`, `dk`, `ee`, `es`, `fi`, `fr`,
`gr`, `hr`, `hu`, `ie`, `it`, `lt`, `lu`, `lv`, `mt`, `nl`, `at`, `pl`, `pt`, `ro`, `se`, `si`, `sk`), `ch` und `regenbogen`. Im Spiel: `/flag designs`.

```json
{
  "fr": {
    "name": "Frankreich",
    "stripes": { "direction": "vertical", "colors": ["blue_concrete", "white_concrete", "red_concrete"] },
    "width": 15, "height": 10,
    "banner": { "base": "white", "patterns": [["stripe_left", "blue"], ["stripe_right", "red"]] }
  },
  "ch": {
    "name": "Schweiz",
    "palette": { "R": "red_concrete", "W": "white_concrete" },
    "rows": ["RRRRRRRRRR", "RRRRWWRRRR", "…"],
    "banner": { "base": "red", "patterns": [["straight_cross", "white"], ["border", "red"]] }
  }
}
```

- `stripes` (`horizontal` oder `vertical`) für Streifen, `palette` und `rows` (eine Zeile je Pixelreihe, oben zuerst) für alles andere.
- Farben sind Block-Materialien (Beton, Wolle, Terrakotta …).
- `banner` ist Pflicht: So sieht das Item aus, und Bedrock sieht dieses Banner statt der Flagge. Muster als `[muster, farbe]`, unterste Ebene zuerst.
- Wird ein Entwurf entfernt, bleiben gesetzte Flaggen in der Datenbank, sind aber nicht zu sehen.
