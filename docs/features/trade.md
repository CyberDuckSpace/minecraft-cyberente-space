# Handel

[Alle Funktionen](../features.md) · [Preise und Verdienst](../economy.md) · Was [je Server](../configuration/database.md#daten-je-server) gilt und was geteilt ist

## Shop

Gruppe wählen, Item, Menge: `/shop`, Klick auf Nova oder `/menu`. Einstellen: [`shop.json`](../configuration/shop.md).

- **Nova** steht in der Space Station und in den fertigen Stationen; Admins stellen mit `/npc create shop` weitere auf
  ([NPCs](https://github.com/CyberDuckSpace/minecraft-cyberente-core/blob/master/docs/npc.md)). Sie grüßt höchstens alle fünf Minuten. Java mit Pack sieht ihren eigenen Skin, alle anderen eine
  Figur aus dem Spiel in grüner Kleidung.
- **Je Station:** Mit `stationShops` hat jede Station ihr eigenes Angebot, mit `ownGear` kauft man das Werkzeug für Missionen selbst. Was ausgeschaltet ist, steht nicht da. Raumanzüge sind nach
  Material sortiert, mit Modulplätzen, Wirkung und Preis des ganzen Anzugs.
- **Menü-Item:** liegt überall kostenlos dabei, wo man kaufen kann, eins pro Spieler. Es kommt aus CyberEnte und steht nicht in `shop.json`.
- **Ankauf** (`selling`): Man legt Sachen in das Fenster von **Vega** neben Nova, sieht den Preis an jedem Item und die Summe auf dem Knopf; der Goldbarren unten links zeigt die ganze
  Ankaufsliste. Was man nicht verkauft, kommt beim Schließen zurück, bei vollem Inventar fällt es vor den Spieler. Stirbt er dabei, gehört es zu dem, was er verliert; geht er oder stürzt der
  Server ab, bekommt er es beim nächsten Mal.
- **Sicherheit:** Reicht das Geld nicht oder ist das Inventar voll, wird nichts abgebucht. Bezahlt und geliefert wird genau einmal, ein unterbrochener Kauf wird nachgeholt (nach 30 Sekunden, beim
  nächsten Betreten, nach dem Respawn oder beim Öffnen des Shops).
- Im Kreativmodus kann man sich den Shop nur ansehen; mit [`freeCoins`](../configuration/switches.md#creative) ist alles kostenlos. Ist das Geld in Core aus, sagt er das.

## Auktionshaus

Spieler verkaufen sich gegenseitig Items und Pakete zum festen Preis, ohne Gebote: `/auction` oder an einem Auktionator (`/npc create auction`). Grenzen und Gebühr:
[`auction.json`](../configuration/storage.md#auktionshaus-abholaufträge-und-frachtboxen).

- **Tafel:** In der [Handelshalle](worlds.md#hallen-und-äußerer-ring) stehen die sechs neuesten Angebote, ein Klick öffnet das Auktionshaus.
- **Pakete:** Bis zu 9 Stapel für einen Preis, zum Beispiel 3 Brote und 2 Äpfel für 200 Coins. Man kauft immer das ganze Paket.
- **Kaufen:** sortiert nach neu, billig, Stückpreis oder teuer, nach Sorte oder mit Suche; ein Paket findet man über jedes seiner Items. Beim Stückpreis stehen gemischte Pakete hinter allen
  anderen, nach dem Durchschnitt ihrer Items. Vor dem Bezahlen steht alles da: echter Typ neben einem eigenen Namen, Verzauberungen, Haltbarkeit, Inhalt von Shulkerkisten. Gekauftes liegt im
  Lager der Station oder Nebenbasis, die man auswählt; was dort nicht hineinpasst, wartet, bis Platz ist.
- **Verkaufen:** Im Fenster unten Items anklicken oder antippen, Preis eingeben, anbieten. Gebühr und Erlös stehen dabei. Jeder Klick nimmt den ganzen Stapel dazu, die Knöpfe unter den Plätzen
  ändern die Menge des gelb markierten oder nehmen ihn heraus. Alles bleibt im Inventar, bis man die letzte Frage bestätigt. `/auction sell <preis>` nimmt den Stapel in der Hand.
- **Ändern:** Solange niemand gekauft hat, legt man unter „Meine Angebote“ Items dazu, nimmt welche heraus oder ändert den Preis. Herausgenommenes kommt in das Lager, in das auch das Angebot
  zurückkäme; dazulegen geht nur dort oder in der Space Station. Die Laufzeit bleibt. Wer gerade kaufen will, bezahlt nie für etwas anderes, als er gesehen hat: Er sieht erst das neue Angebot.
- **Wo man verkaufen kann:** in der Space Station und auf Welten mit Station, denn dorthin kommt zurück, was niemand kauft. Space Coins und Sachen aus Missionen gehen nicht, auch
  nicht, was sehr viel enthält (mehr als 64 KB je Stapel oder 128 KB je Angebot).
- **Sicherheit:** Jedes Item ist immer an genau einer Stelle: am Spieler, im Angebot oder im Lager. Nach Absturz oder Ausfall geht ein Kauf dort weiter, wo er war.

## Abholaufträge

Eine **Verladekiste** (54 Plätze) steht dort, wo jemand abbaut: auf Welten mit Station, außerhalb des geschützten Bereichs. Mit `cargoBoxes` übernehmen das [Frachtboxen](ships.md#frachtboxen-und-traktorstrahl).

- **Auftrag:** Nur der Besitzer öffnet sie; Explosionen und Trichter können ihr nichts. Er wählt Station oder gefundene Nebenbasis und die Zeit (1 bis 24 Stunden) und hinterlegt den Lohn: Je mehr
  Zeit, desto niedriger der Mindestlohn. Dann ist die Kiste für alle versiegelt, auch für ihn und den Fahrer.
- **Zeit:** Sie läuft ab dem Aufgeben. Ist sie um, liegt die Fracht von selbst im Lager des Kunden, egal ob niemand angenommen hat oder der Fahrer zu langsam war. Der Kunde bekommt dann die
  Hälfte des Lohns zurück, bei Express (1 und 2 Stunden) ein Drittel; der Rest ist die Gebühr und verschwindet. War er nicht da, liest er es beim nächsten Betreten.
- **Fahren:** Ein anderer nimmt ihn an (höchstens einen, er hat den Rest der Zeit), landet mit einem Frachter höchstens 12 Blöcke daneben, lädt ein und landet mit demselben Frachter in der Station: Die
  Fracht liegt dann im Lager des Kunden, der Lohn auf dem Konto des Fahrers.
- **Unterwegs** bleibt die Fracht in der Datenbank, niemand kann sie stehlen. Geht der Frachter kaputt oder wird er eingepackt, liegt sie wieder in der Kiste. Gibt der
  Fahrer auf, können andere den Auftrag in der restlichen Zeit annehmen. Kommt er zu spät, bekommt er nichts.
- **Zurückziehen** geht, solange niemand angenommen hat und die Zeit läuft; der ganze Lohn kommt zurück. Ist die Kiste ohne Abbauen verschwunden (Welt neu), holt der Besitzer den Inhalt über „Meine Verladekisten“ ins Lager.
