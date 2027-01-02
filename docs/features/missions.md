# Missionen

[Alle Funktionen](../features.md) · Schalter: `missions` · Einstellen: [`missions.json`](../configuration/missions.md) · Für Plugins: [API](../missions-api.md)

**Missionsleiter:** Luna (Mondstation), Gaia (Erdstation), Ares (Marsstation), Silva ([Verdania](worlds.md#verdania)), Orion (Space Station, neben dem Spawn), Mathilde (vor dem Rathaus von
[Quakenburg](duck-town.md#missionen)). Rechtsklick öffnet ihre Missionen, `/mission` die angenommenen.

Eine Mission hat drei Stufen, die letzte geht beliebig oft („Die Stadt der Enten“ gibt es nur einmal). Belohnung sind Items, Erfahrung und Space Coins ([Auszahlung](#belohnung-ins-lager)). Fortschritt gilt
[je Server](../configuration/database.md#daten-je-server) oder Gruppe von `missions`.

## Alle Missionen

| Mission | Bei | Typ | Stufen | Coins | Ab |
|---|---|---|---|---|---|
| Mondkristalle | Luna | Abbau | 8, 16, 32 | 25, 50, 100 | sofort |
| Mondkühe retten | Luna | Rettung | 2, 3, 4 | 20, 35, 60 | sofort |
| Sonde bergen | Luna | Bergung | 1, 2, 3 | 15, 35, 60 | sofort |
| Funkmasten reparieren | Luna | Bergung | 1, 2, 3 | 25, 50, 85 | Bergung Level 2 |
| Piraten vertreiben | Luna | Kampf | 3, 5, 7 | 30, 55, 90 | 3 Stufen Mondkühe retten |
| Marserz | Ares | Abbau | 8, 16, 32 | 35, 65, 120 | sofort |
| Rover reparieren | Ares | Bergung | 1, 2, 3 | 20, 45, 80 | sofort |
| Gefangene befreien | Ares | Rettung | 1, 2, 3 | 40, 75, 120 | Rettung Level 2 |
| Wächter ausschalten | Ares | Kampf | 4, 6, 8 | 35, 65, 100 | Kampf Level 2 |
| Fracht liefern | Orion | Transport | 1, 2, 3 | 30, 60, 100 | sofort |
| Proben zweier Planeten | Orion | Abbau | 16, 32, 64 | 60, 120, 230 | Abbau Level 3 |
| Signalkette | Orion | Transport | 2, 3, 4 | 35, 65, 110 | Transport Level 2 |
| Nebenbasis versorgen | Luna | Transport | 1, 2, 3 | 35, 70, 110 | Transport Level 2, mit `bases` |
| Außenposten versorgen | Ares | Transport | 1, 2, 3 | 35, 70, 110 | Transport Level 2, mit `bases` |
| Container bergen | Luna | Transport | 1, 2, 3 | 25, 50, 85 | sofort, mit [`gravityLaser`](#schwere-fracht) |
| Triebwerk holen | Ares | Transport | 1, 2, 3 | 35, 70, 115 | Transport Level 2, mit `gravityLaser` |
| Satellit zum Mars | Orion | Transport | 1, 2, 3 | 50, 100, 160 | Transport Level 3, mit `gravityLaser` |
| Wettersonde suchen | Gaia | Bergung | 1, 2, 3 | 15, 30, 55 | sofort |
| Wettermasten reparieren | Gaia | Bergung | 1, 2, 3 | 25, 50, 85 | Bergung Level 2 |
| Banditen vertreiben | Gaia | Kampf | 3, 5, 7 | 30, 55, 90 | Kampf Level 2 |
| Hilfsgüter holen | Gaia | Transport | 1, 2, 3 | 30, 55, 95 | Transport Level 2, mit `gravityLaser` |
| Leuchtharz sammeln | Silva | Abbau | 6, 10, 16 | 45, 80, 130 | sofort |
| Wilderer vertreiben | Silva | Kampf | 3, 5, 7 | 40, 75, 120 | Kampf Level 2 |
| Seltene Tiere retten | Silva | Rettung | 1, 2, 3 | 40, 70, 110 | Rettung Level 2 |
| Die letzten ihrer Art | Silva | Rettung | 3, 3, 4 | 80, 130, 180 | Rettung Level 3 |
| Teekränzchen | Mathilde | Abbau | 8, 16, 24 | 26, 50, 70 | sofort, alle von Mathilde mit `duckTown` |
| Gästehaus | Mathilde | Transport | 6, 12, 18 | 38, 72, 104 | Transport Level 2 |
| Pakete für Quakenburg | Mathilde | Transport | 1, 2, 3 | 8, 16, 25 | sofort |
| Briefe austragen | Mathilde | Transport | 3, 6, 10 | 12, 24, 40 | sofort |
| Glitzerfedern suchen | Mathilde | Bergung | 3, 5, 8 | 10, 25, 40 | sofort |
| Teichrennen | Mathilde | Transport | 1, 2, 3 | 15, 28, 40 | Transport Level 2 |
| Es klemmt und klappert | Mathilde | Bergung | 1, 2, 3 | 40, 72, 100 | Bergung Level 2 |
| Die Stadt der Enten | Gaia | Transport | 1 | 25 | sofort, diese und die nächsten drei mit [`baseDiscovery`](stations.md#basen-entdecken) |
| Weiße Flecken auf der Karte | Luna | Transport | 1, 1, 2 | 25, 40, 70 | sofort |
| Spuren im Sand | Ares | Transport | 1, 1, 2 | 25, 40, 70 | sofort |
| Das Versteck der Piraten | Luna | Kampf | 3, 5, 7 | 35, 60, 95 | 1 Stufe Piraten vertreiben |

### Regeln

- **Level:** Jede geschaffte Stufe zählt für ihren Typ (Abbau, Rettung, Bergung, Transport, Kampf). Level 2 bis 10 kommen mit 3, 7, 12, 18, 25, 33, 42, 52 und 63 Stufen. Gesperrte
  Missionen stehen grau im Menü, mit dem, was fehlt.
- **Mehrere annehmen:** bis zu 5 gleichzeitig, aber nur bei der verfolgten geht es voran, und nur für sie kann man abgeben. Wechseln geht jederzeit kostenlos mit `/mission` oder beim
  Missionsleiter. Die anderen ruhen: Stand und ausgegebene Items bleiben, Bauten, Kühe, Gefangene und Gegner verschwinden und kommen beim Verfolgen wieder (Gefangene muss man dann neu
  befreien).
- **Abbrechen** kostet nichts. Weg sind nur der Stand in dieser Stufe und die ausgegebenen Items; Abgegebenes gibt es nicht zurück. Eine abgebrochene Tagesmission bleibt für heute offen.
- **Pause:** Nach einer Stufe macht nur diese Mission 5 Minuten Pause.
- **Tagesmission:** Jeder Missionsleiter hat für jeden Spieler eine am Tag, ausgewählt beim ersten Besuch aus dem, was freigeschaltet ist. Eine Stufe davon bringt doppelte Coins und braucht
  keine Pause. Um Mitternacht (Zeit des Servers) kommt die nächste.
- **Weiter weg:** Die erste Stufe liegt nah an der Station, spätere bei vielen Missionen 300 bis 1000 Blöcke weit draußen; das steht im Menü. Abgegeben wird weiter an der Station.
- **Freier Platz:** Ein Ziel liegt nie in einer geschützten Zone oder hinter der Weltgrenze. Hat dort jemand gebaut, zieht es etwa 50 bis 100 Blöcke weiter, sobald der Spieler näher kommt; er
  liest es, und sein Kompass zeigt dorthin.
- **Coin-Item:** Die letzte Stufe gibt zusätzlich Space Coins als Item. Sind Coin-Items in Core aus, geht das Geld aufs Konto. **Sternpunkte** aus älteren Versionen werden 1:1 zu Space Coins.
- **Absturz oder Datenbank weg:** Belohnung und Abgabe zählen genau einmal. Was fehlt, kommt beim nächsten Betreten dieses Servers; nicht gezählte Items kommen zurück
  ([Tabellen](../configuration/database.md)).

### Belohnung ins Lager

Mit `storage` gibt es die Belohnung sofort, ohne Rückweg:

- **Items** liegen im eigenen [Lager](stations.md#lager): bei einer Abgabe in der Basis, in der man abgibt, sonst dort, wo man angenommen hat. Orion und Mathilde haben kein Lager, für sie gilt die Mondstation. Der Chat nennt die Basis.
- **Coins und Erfahrung** kommen direkt, das Coin-Item der letzten Stufe wie immer ins Inventar.
- **Lager voll:** Der Rest wartet dort und rückt nach, sobald Platz ist.
- **Party:** Jeder findet seinen Anteil im eigenen Lager. Wer offline ist, bekommt ihn beim nächsten Betreten.
- **Ohne Lager** zahlt jeder Missionsleiter aus: wenn `storage` aus oder die Datenbank weg ist, ohne Mondstation bei Orion und Mathilde, bei Missionen von Admins und bei vor dem Update angenommenen.

### Scheitern

Dann ist die Mission vorbei: keine Belohnung, die ausgegebenen Items sind weg, 5 Minuten Pause, danach geht sie von vorn. Level bleiben. Eine gescheiterte Tagesmission ist für heute vorbei. Was
bei welcher zählt, steht im Menü und ist [einstellbar](../configuration/missions.md#scheitern). Mitgeliefert:

| Mission | Scheitert |
|---|---|
| Mondkühe retten | nach 20 Minuten |
| Gefangene befreien, Seltene Tiere retten | nach 30 Minuten, oder wenn ein befreiter Gefangener oder ein Tier stirbt |
| Die letzten ihrer Art | nach 45 Minuten, oder wenn ein Tier stirbt |
| Piraten vertreiben, Wächter ausschalten, Banditen vertreiben, Das Versteck der Piraten | wenn der Spieler im Umkreis von 64 Blöcken um das Ziel stirbt |
| Container, Triebwerk, Satellit, Hilfsgüter | wenn der Frachter mit dem Objekt zerstört oder eingepackt wird |

Die Restzeit steht in der Seitenleiste und läuft nur, solange jemand die Mission verfolgt; einen Neustart übersteht sie. Für weite Ziele gibt es mehr Zeit.

### Ziele und Aufgaben

Jeder hat sein eigenes Ziel, es hängt an Spieler und Stufe. Bauten am Ziel ersetzen nur Luft, lassen sich nicht abbauen und verschwinden wieder.

- **Mondkühe retten:** Etwa 100 Blöcke vor der Station (Stufe 3: 300 bis 450) steht eine Herde, sobald der Spieler näher als 40 Blöcke ist. Sie folgt Weizen (einen gibt Luna mit) oder einer
  eigenen Leine, unterwegs fallen alle 10 s Meteoroiden ohne Krater. Jede Kuh, die in der Station ankommt, zählt; für tote kommen neue nach. Spieler können sie nicht schlagen, und sie
  hinterlassen nichts. Wer die Mission verfolgt, sieht sie leuchten, auf Bedrock als Funken.
- **Sonde bergen:** in Stufe 1 180 bis 320 Blöcke vor der Station, mit Lichtstrahl. Ein Klick gibt den Datenspeicher. Geht er verloren, steht die Sonde wieder da.
- **Reparieren:** am Ziel (ebenso weit weg) mit einem Klick und dem Material im Inventar: Mast 6 Eisenbarren, 8 Redstone und 4 Kupferbarren, Rover 6 Eisenbarren, 4 Redstone und 8 Kohle.
- **Kampf:** in Stufe 1 ein Lager 100 bis 150 Blöcke vor der Station. Ab 40 Blöcken erscheinen die Gegner, höchstens 4 gleichzeitig. Sie greifen nur Spieler an, ändern keine Blöcke und
  hinterlassen nur Erfahrung. Geht der Spieler weg, verschwinden sie. In einer friedlichen Welt gibt es diese Missionen nicht.
- **Gefangene befreien:** Drei Wächter bewachen das Lager. Sind sie besiegt, macht ein Rechtsklick auf einen Gefangenen alle frei. Sie folgen dem Spieler und zählen auf dem Gelände der
  Marsstation. Spieler können sie nicht verletzen, alles andere schon, solange die Mission daran scheitern kann. Das Rettungsschiff nimmt sie mit.
- **Seltene Tiere retten:** genauso mit drei Wilderern und der Station auf Verdania. Die Tiere sind nur für die Mission da: nicht füttern, zähmen oder behalten. Bei „Die letzten ihrer Art“ sind
  es bis zu 1000 Blöcke.
- **Basen entdecken:** Der Kompass zeigt zu einer Basis, die der Spieler nicht kennt. Dort zählt es von selbst, mitgebrachte Items gehen dabei weg (Quakenburg: 8 Brote). In der Party richtet sich das
  Ziel nach dem, der zuerst nachschaut.
- **Das Versteck der Piraten:** ein Lager 70 bis 95 Blöcke neben einer unbekannten Nebenbasis. Sind alle besiegt, kennt der Spieler die Basis.
- **Fracht liefern:** abwechselnd von Luna zu Ares und zurück. Geht das Paket verloren, gibt der Absender ein neues.
- **Signalkette:** Leuchtfeuer anklicken, abwechselnd auf Mond und Mars.

### Items und Erze

- **Ausgegebene Items** (Weizen, Datenspeicher, Fracht, Laser Gun, geliehener Gravitationslaser …) sind markiert. Sie verschwinden, sobald ihre Stufe vorbei oder abgebrochen ist, auch aus
  Endertruhe, Bündeln, Shulkerkisten und Kisten. Wegwerfen, Verarbeiten, Verfüttern und Aufhängen geht nicht, beim Tod und bei anderen Spielern verschwinden sie. Wer sie verliert oder
  keinen Platz hatte, bekommt sie dort neu, wo es sie gab. Eigene Items bleiben immer, auch gleiche.
- **Erze der Planeten:** Mondkristall-Erz zwischen Höhe -40 und 80, Marserz zwischen -50 und 40, beides nur in neuen Chunks, [Leuchtharz](worlds.md#verdania) auf Verdania. So schnell
  abgebaut wie Eisenerz, ab der Steinspitzhacke ein Stück (die Verzauberungen Glück und Behutsamkeit ändern nichts). Ohne Resource Pack ein Pilzblock.

## Schwere Fracht

Mit `gravityLaser`. Container, Triebwerk und Satellit bewegt nur der Gravitationslaser. Der Missionsleiter leiht ihn (nicht mit `ownGear`), einen eigenen gibt es im Shop; er geht auch nur für
Objekte der eigenen Mission oder der Party.

| | Java | Bedrock |
|---|---|---|
| Anheben, loslassen | Rechtsklick, bis 12 Blöcke weit | Tippen oder Linksklick |
| Näher, weiter weg (bis 8 Blöcke) | Schleichen und Mausrad | Schleichen und tippen: 2 Blöcke weiter, am Ende wieder nah; oder schleichen und den Platz wechseln |

- **Bewegen:** Das Objekt folgt dem Blick. Es geht nicht durch Wände, aber in geschützte Zonen, ändert keine Blöcke, schwebt über niedrige Hindernisse und lässt sich weder einstecken noch
  schieben. Ohne Laser sinkt es zu Boden.
- **Gewicht:** Ein Laser reicht immer, mehrere sind schneller. Volles Tempo (10 Blöcke pro Sekunde) hat der Container mit einem, das Triebwerk mit zwei, der Satellit mit drei Lasern.
- **Start und Ziel:** Das Objekt erscheint, sobald jemand mit der Mission näher als 64 Blöcke am Start ist. Es zählt, wenn es losgelassen in der Markierung (3 Blöcke um die Mitte) auf dem
  Boden liegt.
- **Frachter und Frachtflugzeug:** eine Sekunde ruhig hinten daran halten lädt es ein; in jeden passt eins. Ein Klick auf den Frachter mit dem Laser in der Hand holt es heraus, auch auf
  Landeplätzen. Nach 30 Minuten an Bord liegt es wieder am Start.
- **Nichts geht verloren:** Wer den Laser weglegt, stirbt, geht, einsteigt oder die Welt wechselt, lässt es los. Sind alle weg, der Chunk entladen oder der Server neu gestartet, liegt es beim
  nächsten Mal wieder am Start.

## Missionen in der Party

Mit `party` in [Core](https://github.com/CyberDuckSpace/minecraft-cyberente-core/blob/master/docs/party.md) haben alle in der Party dieselbe Mission mit demselben Ziel, auch wer auf einem anderen
Planeten oder offline ist.

- **Annehmen:** Einer nimmt für alle an, ab zwei Mitgliedern. Wer das darf, sagt die Einstellung `missions` der Party (Standard: alle). Es zählen Level, Stufe und Pause dessen, der annimmt.
- **Gemeinsam:** Was einer abgibt oder schafft, zählt für alle. Die Belohnung wird geteilt; was nicht aufgeht, bekommt, wer die Mission beendet hat.
- **Jeder für sich:** dasselbe Ziel, aber jeder zählt allein und bekommt die ganze Belohnung, einmal. Die Mission endet, wenn alle fertig sind.
- **Laufende teilen:** „Mit Party teilen“ oder `/mission share` macht die eigene zu der der Party, ohne Prüfung von Level und Pause. Ziel, Zeit, Items und Objekte bleiben. Der Stand zählt
  gemeinsam für alle, bei „jeder für sich“ nur für den, der teilt. Verlässt er die Party, machen die anderen mit Stand und Ziel weiter; zählt ihr gemeinsam, müsst ihr Fracht und Objekte von
  unterwegs neu holen.
- **Eine zur Zeit:** Nimmt die Party eine neue an oder bricht sie ab, endet die laufende für alle, nach einer Rückfrage. Das darf nur, wer annehmen darf.
- **Scheitern:** Scheitert sie bei einem, dann bei allen. Wer noch daran arbeitete, hat danach die Pause.
- **Beitreten** beendet die eigene laufende Mission, vorher kommt eine Warnung. Andere eigene ruhen, solange die Party eine hat.
- **Verlassen:** Wer geht, hinausgeworfen wird oder zu lange offline ist, hat die Mission nicht mehr. Die anderen machen weiter, auch ohne den Leiter. Löst sich die Party auf, endet sie.
- **Belohnung:** Jeder bekommt seinen Anteil [ins eigene Lager](#belohnung-ins-lager), auch wenn er beim Abschluss offline war. Ohne Lager kommen Coins beim nächsten Missionsleiter oder beim
  nächsten Betreten, Items und Erfahrung bei jedem Missionsleiter. Für die Level
  zählt die Stufe bei allen, die die Mission freigeschaltet haben. Doppelte Coins bekommt nur, wessen Tagesmission es ist, auf den eigenen Anteil.
- **Unterwegs:** Gegner, Kühe und Gefangene bleiben, solange einer der Party in der Nähe ist. Gefangene folgen dem, der sie zuletzt angeklickt hat. Fracht und Datenspeicher kann jeder abgeben,
  wenn ihr gemeinsam zählt.
