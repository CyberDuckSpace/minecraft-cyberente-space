# Handel

Space Coins ausgeben und verdienen. Preise: [economy.md](../economy.md). Auktionshaus, Renneinsätze und Auszahlungen gelten je Server oder Gruppe von `bank`
(Standard: alle Server zusammen), die Tagesgrenze des Ankaufs je Server oder Gruppe von `missions`, Lager und Abholaufträge je Server oder Gruppe von
`space` ([Daten je Server](../configuration.md#daten-je-server)).

[Alle Funktionen](../features.md)

[Shop](#shop) · [Auktionshaus](#auktionshaus) · [Abholaufträge](#abholaufträge)

## Shop

Autos, Boote, Raumschiffe, Sachen für Missionen, Waffen und der Raumanzug für **Space Coins**: Gruppe wählen, dann das Item, dann die Menge; Raumanzüge sind
nach Material sortiert, mit Modulplätzen, Wirkung und Preis des ganzen Anzugs; das eigene Geld steht darüber.

**Aufruf:** `/shop`, Klick auf Nova, `/menu` unter Shop · **Einstellen:** `config.json` (`shop`), [`shop.json`](../configuration.md#shop)

- **Ankauf:** Mit [`selling`](../configuration.md#ankauf) kauft **Vega** neben Nova Sachen an: Man legt sie in ihr Fenster, sieht den Preis an jedem Item und die
  Summe auf dem Knopf, der Goldbarren unten links zeigt die ganze Ankaufsliste; was man nicht verkauft, kommt beim Schließen zurück, bei vollem Inventar fällt es vor den Spieler. Stirbt er dabei, gehört es zu dem,
  was er verliert; geht er oder stürzt der Server ab, bekommt er es beim nächsten Mal.
- **Grenzen:** Im Kreativmodus kann man sich den Shop nur ansehen.
- **Je Station:** Mit `stationShops` hat jede Station ihr eigenes Angebot, mit `ownGear` kauft man das Werkzeug für Missionen selbst. Was es gerade nicht
  gibt, weil die Funktion aus ist, steht nicht da.
- **Sicherheit:** Reicht das Geld nicht oder ist das Inventar voll, wird nichts abgebucht. Bezahlt und geliefert wird genau einmal: Fällt die Datenbank mitten
  im Kauf aus, geht der Spieler oder stürzt der Server ab, bleibt der Kauf am Spieler gespeichert und wird nachgeholt (nach 30 Sekunden, beim nächsten
  Betreten, nach dem Respawn oder beim Öffnen des Shops). Ist das Geld in Core aus, sagt der Shop das.
- **Nova**, die Verkäuferin, steht in jeder Lobby, in der fertigen Mondstation und in der Marsstation; Admins stellen mit `/npc create shop` weitere auf
  ([NPCs](https://github.com/CyberDuckSpace/minecraft-cyberente-core/blob/master/docs/npc.md)). Sie schaut Spieler an und grüßt höchstens alle fünf Minuten.
  Java-Spieler mit dem Pack sehen ihren eigenen Skin, alle anderen eine Figur aus dem Spiel in grüner Kleidung.

## Auktionshaus

Spieler verkaufen sich gegenseitig ganze Stapel zum festen Preis, ohne Gebote: mit `/auction` oder an einem Auktionator (`/npc create auction`).

- **Kaufen:** Liste mit Seiten, sortiert nach neu, billig, Stückpreis oder teuer, nach Sorte oder mit Suche. Vor dem Bezahlen steht alles da, was sonst am
  Item steht: echter Typ neben einem eigenen Namen, Verzauberungen, Haltbarkeit, Inhalt von Shulkerkisten. Gekauftes liegt im Lager der Station oder
  Nebenbasis, die man auswählt. **Verkaufen** geht in der Lobby und auf Welten mit Station, denn dorthin kommt zurück, was niemand kauft. Space Coins und
  Sachen aus Missionen gehen nicht.
- **Sicherheit:** Jedes Item ist immer an genau einer Stelle: am Spieler, im Angebot oder im Lager. Ein Kauf wird erst reserviert, dann bezahlt, dann
  übergeben, nach Absturz oder Ausfall geht es dort weiter. Grenzen und Gebühr: [Konfiguration](../configuration.md#auktionshaus-und-abholaufträge).

## Abholaufträge

Eine **Verladekiste** steht dort, wo jemand abbaut: auf Welten mit Station, außerhalb des geschützten Bereichs, 54 Plätze.

- **Auftrag:** Nur der Besitzer öffnet sie; sie hält Explosionen und Trichtern stand. Für einen Auftrag wählt er die Station oder eine gefundene Nebenbasis
  und die Zeit (1 bis 24 Stunden) und hinterlegt den Lohn: Je mehr Zeit, desto niedriger der Mindestlohn, mehr bieten geht immer. Dann ist die Kiste
  versiegelt.
- **Fahren:** Ein anderer nimmt ihn an (höchstens einen, ab da läuft die Zeit), landet mit einem Frachter höchstens 12 Blöcke daneben, lädt ein und landet mit
  demselben Frachter in der Station: Die Fracht liegt dann im Lager des Kunden, der Lohn auf dem Konto des Fahrers. **Unterwegs** bleibt die Fracht in der
  Datenbank, am Frachter hängt nur der Auftrag. So kann sie niemand stehlen oder mit dem Laderaum mischen, und wenn der Frachter kaputtgeht, eingepackt wird
  oder die Zeit um ist, liegt sie wieder in der Kiste.
- **Zurückziehen:** Zurückziehen geht, solange niemand angenommen hat. Ist die Kiste ohne Abbauen verschwunden (Welt neu), holt der Besitzer den Inhalt über
  „Meine Verladekisten“ ins Lager.
