# Schalter

[Konfiguration](../configuration.md)

`config.json` legt fest, welche Funktionen an sind. **Neu installiert ist alles aus**, auch ein neuer Schalter in einer vorhandenen Datei.

- **Im Spiel:** `/space features` oder `/space features enable|disable <schalter>`, sofort und ohne Neustart. Im Befehl steht der Name in `snake_case`: `armored_car` für `armoredCar`.
- **In der Datei:** Die Abschnitte heißen wie die Überschriften unten, die Schlüssel wie der Schalter. Wo der Schlüssel anders heißt, steht er in Klammern. Gilt ab dem nächsten Start.
- **Braucht:** Ist dieser Schalter aus, ruht die Funktion mit, egal was bei ihr selbst steht.
- **Ausschalten löscht nichts:** Items, Welten, Gebäude und Spielstände bleiben, beim Einschalten geht es dort weiter. Befehl, Menüknopf und Hilfe verschwinden solange.

```json
{
  "configVersion": 5,
  "missions": true,
  "worlds": { "moon": true, "warps": false },
  "vehicles": { "enabled": true, "cars": true, "owner": { "unusedMinutes": 30, "awayMinutes": 30 } }
}
```

## Oberste Ebene

| Schalter | Braucht | An | Aus |
|---|---|---|---|
| `missions` | `moon` | [Missionsleiter](../features/missions.md) und `/mission` | Kühe in Not, Gefangene und Gegner verschwinden. Kristalle und Erze lassen sich weiter abbauen |
| `recipes` | – | [Zufallsrezepte](../features/worlds.md#zufallsrezepte-welt), `/game recipes` und Tilda in der Space Station. Die Welt legt ein [Admin](worlds.md#zufallsrezepte) an | überall normale Rezepte, Befehl und Tilda sind weg. Wer dort ist, kommt mit `/spawn` heraus; die Trennung bleibt |
| `snacks` | – | [Brote und Cola](../recipes.md) an der Werkbank. Hat ein älteres CyberEnte sie noch selbst, entscheidet dessen Schalter `recipes` | keine Rezepte, vorhandene Items bleiben |
| `floatingText` | – | [Schwebender Text](../features/more.md#schwebender-text): Rezept, aufstellen, ändern | kein Rezept, aufgestellte sind unsichtbar, bleiben aber gespeichert |
| `scoreboard` | – | [Seitenleiste](../features/more.md#seitenleiste) und `/sidebar` | wer sie ausgeblendet hat, bei dem bleibt sie es |

## `worlds`

| Schalter | Braucht | An | Aus |
|---|---|---|---|
| `spaceStation` | – | neue Welten mit der [Space Station](../features/worlds.md#space-station) und Schutz in vorhandenen, Flug dorthin. Wer den Server wechselt, kommt dort an | Schutz ruht (Schaden, Hunger, Bauen, Mobs, Zurückschleudern) |
| `spaceStationHome` | `spaceStation` | Beitritt, Tod und `/spawn` führen in die [Space Station](../features/worlds.md#heimat-und-krankenstation), sobald eine geladen ist | sie führen wie in Minecraft in die Hauptwelt oder zum Bett |
| `tutorial` | `spaceStation` | [Tutorial](../features/worlds.md#tutorial) beim ersten Beitritt und mit `/tutorial`, einmal mit Startpaket | laufende enden sofort, alle sind wieder wie vorher |
| `moon` | – | [Mond](../features/worlds.md#mond) mit Schwerkraft und Flug dorthin | keine neuen Mondwelten; zurückfliegen geht |
| `mars` | – | [Mars](../features/worlds.md#mars) mit Station, hohen Sprüngen, Flug und Missionen | wer dort ist, wechselt in den Survival-Modus |
| `earth`, `end` | – | legt die [Welt](../features/worlds.md#erde-nether-und-end) dieses Namens einmal an und baut ihre Station | die Station bleibt geschützt, ohne Warp, Reiseziel und Missionen |
| `nether` | `earth` | ebenso | ebenso |
| `verdania` | – | ebenso für [Verdania](../features/worlds.md#verdania) | ebenso |
| `luckyIslands` | – | [Lucky-Block-Inseln](../features/worlds.md#lucky-block-inseln), `/game lucky` und Felix in der Space Station. Die Welt legt ein [Admin](worlds.md#lucky-block-inseln) an | die Blöcke bleiben zu, Befehl und Felix sind weg. Wer dort ist, kommt mit `/spawn` heraus; die Trennung bleibt |
| `rounds` | – | [Runden mit Einsatz](../features/worlds.md#runden-mit-einsatz) in den Spielen, die an sind, und ihre Tafel in der Space Station | laufende Runden enden, alle bekommen ihren Einsatz zurück |
| `worldWarps` (`warps`) | – | jede geladene Welt bekommt einen Warp mit ihrem Namen zu ihrem Spawn. Ausgenommen sind die Hauptwelt mit Nether und End und Welten, in die schon ein Warp zu einer Station führt. Ein gleichnamiger Warp aus `/setwarp` ist solange verdeckt. Warps selbst schaltet CyberEnte (`warps`) | nur Warps zu Stationen |
| `worlds` (`command`) | – | `/worlds` | CyberEnte lädt vorhandene Welten trotzdem |

Gibt es schon eine andere Welt namens `earth`, `nether`, `end` oder `verdania`, passiert nichts, und im Log steht eine Warnung. Auf Folia geht das Anlegen nicht.

## `stations`

| Schalter | Braucht | An | Aus |
|---|---|---|---|
| `station` (`moon`) | `moon` | Mondwelten bekommen Station, Landebahn und Gang, auch nachträglich | keine neuen |
| `stationShops` (`shops`) | `shop` | jede Station hat ihr [eigenes Angebot](shop.md), auch beim Ankauf. Gekauft wird nur bei Nova, `/shop` zeigt, was es wo gibt | Nova und `/shop` verkaufen überall alles |
| `stationChest` (`chest`) | `storage` | Redstone-Truhen öffnen die [Stationskiste](../features/stations.md#stationskiste) | sie sind normale Kisten, offene schließen sich |
| `trashCans` | – | [Mülleimer](../features/stations.md#mülleimer) in Hauptstationen und Space Station, auch in vorhandenen | es sind normale Kessel |
| `bases` | – | Flügel und Startbahn für die Stationen auf Mond und Mars, auch vorhandene; [Nebenbasen und kaputte Basen](../features/stations.md#basen) in neuen Chunks | Nebenbasen behalten Schutz und Lager, ohne Warp und Missionen. Land, das jetzt erkundet wird, bekommt nie welche |
| `duckTown` | `earth` | [Quakenburg](../features/duck-town.md) entsteht einmal nahe der Erdstation, mit `/bases quakenburg` und Warp. Missionen brauchen `missions`, der Markt und die [Erfindungen](../features/duck-town.md#erfindungen) `shop` | die Stadt bleibt geschützt, ohne Enten |
| `safeZones` | – | in den geschützten Zonen nehmen nur [Monster Schaden](../features/stations.md#wachen) | Schaden wie überall |
| `guards` | – | [Wachen](../features/stations.md#wachen) halten die Zonen frei | sie verschwinden sofort |
| `zoneBorder` | – | blaue Wand und Meldung an der [Grenze der Zonen](../features/stations.md#schutz) | am Schutz ändert sich nichts |
| `airGenerator` | – | auf Mond und Mars brauchen Räume einen [Lufterzeuger](../features/stations.md#lufterzeuger-und-luftleitungen), auch schon gebaute. Fertige Stationen bekommen ihn nach wenigen Sekunden | jeder dichte Raum mit Tür hat Luft; Geräte bleiben stehen, craften geht nicht |

## `outerRing`

| Schlüssel | Standard | Was er schaltet | Was beim Ausschalten bleibt |
|---|---|---|---|
| `enabled` | `false` | ein [zweiter Ring](../features/stations.md#schutz) um alle geschützten Zonen: nicht bauen, aber Schaden | dort geht Bauen wieder |
| `width` | `15` | seine Breite in Blöcken (1 bis 60) | – |

## `vacuum`

| Schlüssel | Standard | Was er schaltet | Was beim Ausschalten bleibt |
|---|---|---|---|
| `enabled` | `false` | draußen auf Mond und Mars [keine Luft ohne Helm](../features/stations.md#ohne-anzug) | Leihhelme verschwinden |
| `airSeconds` | `30` | so lange reicht die Luft (5 bis 600) | – |
| `graceSeconds` | `60` | so lange nach jeder Ankunft läuft sie nicht ab (20 bis 600) | – |

## `defense`

| Schlüssel | Standard | Was er schaltet | Was beim Ausschalten bleibt |
|---|---|---|---|
| `enabled` | `false` | [Abwehr-Laser](../features/stations.md#abwehr-laser) schießen auch auf Monster und Raketen, eigene haben ein Menü. Braucht `lasers` | sie schießen nur noch Meteoroiden ab, Besitzer und Ziele bleiben gespeichert |
| `perPlayer` | `3` | so viele Laser darf jeder auf diesem Server haben (0 bis 50) | – |

## `life`

Werte dazu in der [`life.json`](worlds.md#lifejson).

| Schalter | Braucht | An | Aus |
|---|---|---|---|
| `cows` | `moon` | neue Mondkühe | auch „Mondkühe retten“ fehlt |
| `moonMonsters` | `moon` | Monster nur auf der Nachtseite, wenige auf einmal, weit draußen selten Plünderer | die üblichen Monster |
| `marsMonsters` | `mars` | [Plünderer, Staubläufer, Felsbrocken](../features/worlds.md#leben-auf-dem-mars) | vorhandene verschwinden |
| `marsAnimals` | `mars` | neue Rostschafe und Panzerlinge | – |
| `verdaniaAnimals` | `verdania` | neue Tiere auf Verdania | – |
| `meteoroids` | `moon` | etwa alle 10 Minuten ein leichter Meteoroid | keine, auch nicht beim Retten der Kühe |
| `meteorShowers` | `meteoroids` | öfter, größer, mehr Schaden, dazu Schauer | nur leichte |
| `chicken` | – | [Huhn beschwören](../features/more.md#huhn-beschwören) | laufende Beschwörungen enden normal |
| `chickenReward` | `chicken` | Überraschung danach | – |

## `vehicles`

| Schalter | Braucht | An | Aus |
|---|---|---|---|
| `vehicle` (`enabled`) | – | alle Fahrzeuge | keine Art, egal was unten steht |
| `cars`, `boats` | `vehicle` | [Autos und Boote](../features/vehicles.md#autos-und-boote) | siehe unten |
| `armoredCar` | `cars` | [Panzerwagen](../features/vehicles.md#panzerwagen); sein Laser trifft auch Spieler. Raketen nur mit `rockets` | auch aus Shop und `/give` weg |
| `bedrockCars` | `cars` | Bedrock sieht das Kampfauto als eigene Entity, [mit Erweiterung](vehicles.md#kampfauto-auf-bedrock) | Modell am Rüstungsständer |
| `ufo`, `ships`, `planes` | `vehicle` | [UFO](../features/ships.md#ufo), [Raumschiffe](../features/ships.md#raumschiffe), [Flugzeuge](../features/ships.md#flugzeuge) | siehe unten |
| `rockets` | `vehicle` | Jäger, Kampfflugzeug und Panzerwagen schießen [Raketen](../features/combat.md#bordwaffen), auch auf Spieler | nur Laser; Raketen bleiben im Inventar |
| `tractorBeam` | `vehicle` | [Strahl](../features/ships.md#frachtboxen-und-traktorstrahl) auch für Rettungsschiff, Frachter und Frachtflugzeug | Rettungsschiff nimmt Tiere per Klick mit, Frachter keine. Das UFO hat seinen immer |
| `races` | `cars` | [Autorennen](../features/races.md), `/game race` und Turbo in der Space Station; braucht einen Server, der Welten erzeugen kann (nicht Folia) | laufende fallen aus, Einsätze kommen zurück, alle stehen wieder an ihrem Platz. Bestzeiten bleiben |

**Ausgeschaltete Fahrzeuge** verschwinden aus der Welt, wer drin sitzt, steigt aus (aus der Luft sinkt er langsam). Ihr Platz bleibt mit Ladung und Tieren gespeichert, beim Einschalten
stehen sie wieder da. Items bleiben, lassen sich aber weder hinstellen noch craften.

## `gear`

| Schalter | Braucht | An | Aus |
|---|---|---|---|
| `suit` | – | [Raumanzug](../features/suit.md) craften | fertige wirken weiter |
| `suitModules` | `suit` | Anzüge auch aus Leder, Eisen und Diamant, [Module](../features/suit.md#module), `/suit`, einmal eine Upgrade-Bank je Hauptstation | Module wirken nicht, offene Rucksäcke schließen sich |
| `combatSuit` | `suitModules` | alle Anzüge werden [Kampfanzüge](../features/suit.md#kampfanzug). Braucht ein Resource Pack mit dem Kampfanzug | jedes Material wirkt voll, Verbesserungen ruhen |
| `upgrades` | `suitModules` | [Stufen](../features/tools.md#aufrüsten) für Waffen, Mining-Geräte, Gravitationslaser und Traktorstrahl | übliche Werte, gekaufte Stufen ruhen |
| `battery` | `suitModules` | [Akku und Abnutzung](../features/tools.md#akku-und-abnutzung) | Geräte halten unbegrenzt, Klinge und Anzug haben ihre normale Haltbarkeit |
| `guns` | – | [Laser Gun, Laser-SMG und Lasergewehr](../features/combat.md#waffen), treffen auch Spieler, wenn PvP in der Welt an ist. Mit `gravityLaser` packt der auch Monster | sie schießen nicht, fehlen in Shop, Rezepten und Kampfmissionen |
| `lasers` | `moon` | [Abwehr-Laser](../features/worlds.md#abwehr-laser) | schießen nicht, lassen sich abbauen |
| `gravityLaser` | `missions` | Gravitationslaser und Missionen mit [schwerer Fracht](../features/missions.md#schwere-fracht) | Objekte verschwinden, danach liegen sie wieder am Start |
| `combatGear` | – | [Klinge, Schild, Ration, Med-Kit](../features/combat.md#kampf-sachen); Laser gehen durch normale Schilde | Sachen aus Minecraft in Shop und Missionen. Die Klinge stößt nicht mehr, das Med-Kit heilt nicht |
| `miningTools` | – | [Bohrer und Mining-Laser](../features/tools.md#bohrer-und-mining-laser) | bauen nichts ab |
| `ownGear` | `shop` | Werkzeug für Missionen kauft man selbst; was es auf dem Server nicht gibt, leiht der Leiter weiter | Leiter leihen es |

## `trade`

| Schalter | Braucht | An | Aus |
|---|---|---|---|
| `shop` | – | [`/shop`](../features/trade.md#shop) und Nova in den Stationen | aufgestellte NPCs bleiben und sagen, dass geschlossen ist. Bezahltes wird noch geliefert |
| `selling` | `shop` | Vega [kauft an](shop.md#ankauf) | offene Fenster schließen sich, die Sachen gehen zurück, ein laufender Verkauf wird bezahlt |
| `auction` | `storage` | [`/auction`](../features/trade.md#auktionshaus) | Angebote laufen ab und kommen ins Lager zurück, angefangene Käufe werden fertig |
| `pickupOrders` | `storage` | [Abholaufträge](../features/trade.md#abholaufträge) | Besitzer öffnen ihre Kisten, ziehen Aufträge zurück und bauen leere ab. Wer unterwegs ist, verliert den Auftrag nach seiner Frist |
| `cargoBoxes` | `storage` | [Frachtboxen](../features/ships.md#frachtboxen-und-traktorstrahl) statt Verladekisten und losem Laderaum | vorhandene kann man öffnen, bewegen, ausladen und einpacken |

## `flags`

| Schalter | Braucht | An | Aus |
|---|---|---|---|
| `flags` (`enabled`) | – | [Flaggen](../features/flags.md) und `/flag` | gesetzte sind nicht zu sehen |
| `flagWind` (`wind`) | `flags` | [Wind](../features/flags.md#wind) mit wechselnder Richtung | Flaggen drehen sich langsam zurück |
| `flagShop` (`shop`) | `flags`, Geld in Core | Iris verkauft Flaggen in der Space Station | nur `/flag item` |

## `storage`

| Schalter | Braucht | An | Aus |
|---|---|---|---|
| `storage` (`enabled`) | – | Kisten und Endertruhen der Stationen öffnen das [Lager](../features/stations.md#lager), fertige Stationen bekommen einmal zwei Kisten und eine Endertruhe dazu | normale Kisten, offene Lager schließen sich, der Inhalt bleibt gespeichert |

## `creative`

Was im Kreativmodus nichts kostet, jeder Schalter für sich. Preise stehen trotzdem da. Was ein anderer Spieler bekommt (Auktion, Abholauftrag, Einsatz), kostet immer.

| Schalter | Braucht | An | Aus |
|---|---|---|---|
| `freeCoins` (`coins`) | – | Shop, Flaggen-Shop, Upgrade-Bank, Lackieren und größeres Lager kosten keine Coins | sie kosten wie sonst; Nova und Iris verkaufen nichts |
| `freeItems` (`items`) | – | Upgrade-Bank und die Erfindungen bei Zahnrad brauchen kein Material | Material wie sonst |
| `freeMissions` (`missions`) | – | will eine Mission Items oder Material, genügt der Rechtsklick. Geliehenes und Fracht gibt man trotzdem ab | Items wie sonst |
