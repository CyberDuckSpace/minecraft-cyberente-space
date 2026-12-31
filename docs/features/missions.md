# Missionen

Sechs Missionsleiter: **Luna** in jeder Mondstation, **Gaia** in der Erdstation, **Ares** in jeder Marsstation, **Silva** in der Station auf
[Verdania](worlds.md#verdania), **Orion** neben dem Spawn der Lobby, **Mathilde** vor dem Rathaus von
[Quakenburg](duck-town.md#missionen). Rechtsklick öffnet die Missionen, jeder hat seine eigenen. Eine Mission hat drei Stufen, die
letzte geht beliebig oft; Belohnung sind Items, Erfahrung und **Space Coins**, auszahlen kann sie jeder Missionsleiter. Es gibt fünf Typen (Abbau, Rettung,
Bergung, Transport, Kampf) mit eigenem Level, neue Missionen schaltet man damit frei. Alle Missionen: [unten](#alle-missionen), auch [zusammen in der
Party](#missionen-in-der-party).

**Aufruf:** Rechtsklick auf einen Missionsleiter, `/mission` · **Einstellen:** `config.json` (`missions`), [`missions.json`](../configuration.md#missionen);
`mysql.json` von Core · **Je Server:** Fortschritt, Punkte und Partymissionen gelten je Server oder Gruppe von `missions`
([Daten je Server](../configuration.md#daten-je-server))

[Alle Funktionen](../features.md)

[Alle Missionen](#alle-missionen) · [Schwere Fracht](#schwere-fracht) · [Missionen in der Party](#missionen-in-der-party) · [Missionen aus anderen Plugins](#missionen-aus-anderen-plugins)

## Alle Missionen

| Mission | Bei | Typ | Stufen | Coins | Ab |
|---|---|---|---|---|---|
| Mondkristalle | Luna | Abbau | 8, 16, 32 | 10, 25, 60 | sofort |
| Mondkühe retten | Luna | Rettung | 2, 3, 4 | 20, 35, 60 | sofort |
| Sonde bergen | Luna | Bergung | 1, 2, 3 | 15, 35, 60 | sofort |
| Funkmasten reparieren | Luna | Bergung | 1, 2, 3 | 25, 50, 85 | Bergung Level 2 |
| Piraten vertreiben | Luna | Kampf | 3, 5, 7 | 30, 55, 90 | 3 Stufen Mondkühe retten |
| Marserz | Ares | Abbau | 8, 16, 32 | 15, 35, 80 | sofort |
| Rover reparieren | Ares | Bergung | 1, 2, 3 | 20, 45, 80 | sofort |
| Gefangene befreien | Ares | Rettung | 1, 2, 3 | 40, 75, 120 | Rettung Level 2 |
| Wächter ausschalten | Ares | Kampf | 4, 6, 8 | 35, 65, 100 | Kampf Level 2 |
| Fracht liefern | Orion | Transport | 1, 2, 3 | 30, 60, 100 | sofort |
| Proben zweier Planeten | Orion | Abbau | 16, 32, 64 | 30, 60, 110 | Abbau Level 3 |
| Signalkette | Orion | Transport | 2, 3, 4 | 35, 65, 110 | Transport Level 2 |
| Nebenbasis versorgen | Luna | Transport | 1, 2, 3 | 35, 70, 110 | Transport Level 2, Schalter `bases` |
| Außenposten versorgen | Ares | Transport | 1, 2, 3 | 35, 70, 110 | Transport Level 2, Schalter `bases` |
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
| Glitzerfedern suchen | Mathilde | Bergung | 3, 5, 8 | 10, 25, 40 | sofort |
| Teichrennen | Mathilde | Transport | 1, 2, 3 | 15, 28, 40 | Transport Level 2 |
| Es klemmt und klappert | Mathilde | Bergung | 1, 2, 3 | 40, 72, 100 | Bergung Level 2 |

### Regeln

- **Level:** Jede geschaffte Stufe zählt für ihren Typ, auch alle von früher. Level 2 bis 10 kommen mit 3, 7, 12, 18, 25, 33,
  42, 52 und 63 Stufen. Gesperrte Missionen stehen grau im Menü, mit dem, was fehlt.
- **Mehrere annehmen:** Bis zu 5 Missionen gleichzeitig, aber nur bei der aktiven geht es voran, und nur sie steht in der
  Seitenleiste. Beim Annehmen wählt man „Jetzt verfolgen“ oder „Für später merken“, wechseln geht jederzeit kostenlos mit
  `/mission` oder bei jedem Missionsleiter. Die anderen ruhen: Sie behalten Stand und ausgegebene Items, aber Bauten, Kühe,
  Gefangene und Gegner verschwinden und kommen beim Verfolgen wieder (Gefangene muss man dann neu befreien). Abgeben kann man
  nur für die aktive. Ist sie geschafft oder abgebrochen, geht es mit der nächsten weiter.
- **Abbrechen** kostet nichts: keine Coins, keine Pause, kein Level. Weg sind nur der Stand in dieser Stufe und die Items, die
  diese Mission ausgegeben hat; Abgegebenes gibt es nicht zurück. Eine abgebrochene Tagesmission bleibt für heute offen.
- **Scheitern:** Manche Missionen können scheitern; was bei welcher zählt, steht im Menü und ist [einstellbar](../configuration.md#missionen).
  Dann ist sie vorbei: keine Belohnung, die ausgegebenen Items sind weg, 5 Minuten Pause, danach geht sie von vorn. Level bleiben. Eine
  gescheiterte Tagesmission ist für heute vorbei. Mitgeliefert:

  | Mission | Scheitert |
  |---|---|
  | Mondkühe retten | nach 20 Minuten |
  | Gefangene befreien | nach 30 Minuten, oder wenn ein befreiter Gefangener stirbt |
  | Piraten vertreiben, Wächter ausschalten | wenn der Spieler im Umkreis von 64 Blöcken um das Ziel stirbt |
  | Container, Triebwerk, Satellit | wenn der Frachter mit dem Objekt zerstört oder eingepackt wird |

  Die Restzeit steht in der Seitenleiste und läuft nur, solange jemand die Mission verfolgt; einen Neustart übersteht sie.
- **Pause:** Nach einer Stufe macht nur diese Mission 5 Minuten Pause. Das Menü zeigt die Restzeit.
- **Tagesmission:** Jeder Missionsleiter hat für jeden Spieler eine am Tag, ausgewählt beim ersten Besuch aus dem, was
  freigeschaltet ist. Eine Stufe davon bringt doppelte Coins und braucht keine Pause. Um Mitternacht (Zeit des Servers) kommt
  die nächste.
- **Weiter weg:** Die erste Stufe liegt immer nah an der Station, spätere bei vielen Missionen 300 bis 1000 Blöcke weit draußen. Das
  steht im Menü, ein Raumschiff lohnt sich dann. Ein Zeitlimit wächst mit: 2 Minuten je 100 Blöcke über 150. Abgegeben wird weiter an der Station.
- **Freier Platz:** Ein Ziel liegt nie in einer geschützten Zone oder hinter der Weltgrenze. Hat dort jemand gebaut, merkt das Plugin es erst,
  wenn der Spieler näher kommt: Dann zieht das Ziel etwa 50 bis 100 Blöcke weiter, der Spieler liest es und sein Kompass zeigt dorthin.
- **Item mit Space Coins:** Die letzte Stufe gibt zusätzlich ein Coin-Item, im Menü steht wie viel. Jedes gibt es genau einmal, auch nach
  einem Absturz; geht es gerade nicht, kommt es beim nächsten Betreten. Sind die Coin-Items in Core aus, geht das Geld aufs Konto.
- **Abholen und Absturz:** Gibt die Datenbank eine Belohnung heraus, steht sie dort als offen für diesen Server (`space_reward_grants`), bis
  Items und Erfahrung zusammen mit ihrer Nummer in der Spielerdatei stehen. Geht der Spieler in diesem Moment oder stürzt der Server ab,
  kommt sie beim nächsten Betreten dieses Servers, genau einmal.
- **Abgeben und Absturz:** Abgegebene Items liegen in der Spielerdatei beiseite, bis die Datenbank geantwortet hat. Sie schreibt die Nummer der Abgabe
  zusammen mit dem Fortschritt (`space_hand_ins`). Nach einem Absturz, beim Verlassen oder ohne Datenbank fragt der Server mit dieser Nummer nach: Gezählte
  Items sind weg, alle anderen kommen zurück, beides genau einmal.

### Ziele und Aufgaben

- **Ziele:** Sie hängen an Spieler und Stufe, jeder hat also ein eigenes. Ziel und Abgabe stehen im Menü, bei `/mission` und in
  der Seitenleiste. Bauten am Ziel ersetzen nur Luft, lassen sich nicht abbauen und verschwinden wieder. Das funktioniert auch
  in längst erkundeten Welten.
- **Mondkühe retten:** Etwa 100 Blöcke vor der Station (Stufe 3: 300 bis 450) steht eine Herde, sobald der Spieler näher als 40 Blöcke ist. Sie folgt
  Weizen (einen gibt Luna mit) oder einer eigenen Leine, unterwegs fallen alle 10 s Meteoroiden ohne Krater und Erz. Jede Kuh,
  die in der Station ankommt, wird gezählt und abgeholt; für tote kommen neue nach. Spieler können sie nicht schlagen, und sie
  hinterlassen nichts. Nur wer die Mission verfolgt, sieht die Kühe leuchten, in der Party alle; auf Bedrock sind es Funken über der Kuh.
- **Sonde bergen:** In Stufe 1 180 bis 320 Blöcke vor der Station steht eine Sonde mit Lichtstrahl. Ein Klick gibt den Datenspeicher, dann
  verschwindet sie. Er gilt nur für den Spieler und diese Sonde; geht er verloren, steht sie wieder da.
- **Reparieren:** Am Ziel (ebenso weit weg) steht ein Funkmast oder Rover mit dunkler Lampe. Ein Klick mit dem Material im
  Inventar repariert ihn: für einen Mast 6 Eisenbarren, 8 Redstone und 4 Kupferbarren, für einen Rover 6 Eisenbarren, 4 Redstone
  und 8 Kohle.
- **Kampf:** In Stufe 1 100 bis 150 Blöcke vor der Station steht ein Lager. Ab 40 Blöcken erscheinen die Gegner, höchstens 4
  gleichzeitig. Sie greifen nur Spieler an, verändern keine Blöcke, brennen nicht und hinterlassen nur Erfahrung. Geht der
  Spieler weg, verschwinden sie. In einer friedlichen Welt gibt es diese Missionen nicht.
- **Gefangene befreien:** Drei Wächter bewachen das Lager. Sind sie besiegt, macht ein Rechtsklick auf einen Gefangenen alle
  frei. Sie folgen dem Spieler und zählen, sobald sie auf dem Gelände der Marsstation sind. Spieler können sie nicht verletzen, alles andere schon, solange die Mission
  daran scheitern kann. Befreite nimmt auch das Rettungsschiff mit.
- **Seltene Tiere retten:** genauso mit drei Wilderern und der Station auf Verdania. Alle Tiere einer Stufe sind von einer Art und nur für die Mission da:
  Man kann sie nicht füttern, zähmen oder behalten, und Tiere von Spielern haben damit nichts zu tun. Bei „Die letzten ihrer Art“ sind es bis zu 1000 Blöcke.
- **Fracht liefern:** abwechselnd von Luna zu Ares und zurück. Das Paket gilt nur für den Spieler und diese Lieferung; geht es
  verloren, gibt der Absender ein neues.
- **Signalkette:** Leuchtfeuer anklicken, abwechselnd auf Mond und Mars.

### Items und Erze

- **Ausgegebene Items:** Den Weizen für die Kühe, den Datenspeicher, die Fracht, die Laser Gun und den geliehenen Gravitationslaser gibt die Mission selbst aus. Sie sind
  markiert und verschwinden, sobald ihre Stufe oder Lieferung vorbei oder abgebrochen ist: aus Inventar, Händen, Cursor, Werkbank, Endertruhe
  und aus Bündeln und Shulker-Kisten darin; aus einer Kiste, wenn der Spieler sie öffnet; war er offline, beim nächsten
  Betreten. Wegwerfen geht nicht, beim Tod und bei anderen Spielern verschwinden sie. Man kann sie weder verarbeiten noch
  verfüttern oder aufhängen. Wer sie verliert oder keinen Platz im Inventar hatte, bekommt sie dort neu, wo es sie gab. Eigene
  Items bleiben immer, auch gleiche.
- **Sternpunkte** von früher werden beim nächsten Betreten 1:1 zu Space Coins; ist das Geld in Core aus, folgt die Auszahlung
  später.
- **Erze der Planeten:** Mondkristall-Erz in neuen Mond-Chunks zwischen Höhe -40 und 80, Marserz in neuen Mars-Chunks zwischen
  -50 und 40, [Leuchtharz](worlds.md#verdania) auf Verdania; alle werden so schnell abgebaut wie Eisenerz und geben ab der Steinspitzhacke ein Stück (Glück und Behutsamkeit
  ändern nichts). Aussehen der Kristalle ab Pack 3.0.11, Marserz und Datenspeicher ab Pack 3.0.15, ohne Pack ein Pilzblock.

## Schwere Fracht

Mit eingeschaltetem `gravityLaser`. Container, Triebwerk und Satellit bewegt nur der Gravitationslaser. Der Missionsleiter leiht ihn für
die Mission (nicht mit `ownGear`), einen eigenen gibt es im Shop (150 Coins); er geht genauso, aber auch nur für Objekte der eigenen Mission oder der Party.

| | Java | Bedrock |
|---|---|---|
| Anheben, loslassen | Rechtsklick, bis 12 Blöcke weit | Tippen oder Linksklick |
| Näher, weiter weg (bis 8 Blöcke) | Schleichen und Mausrad | Schleichen und tippen: 2 Blöcke weiter, am Ende wieder nah; oder schleichen und den Platz wechseln |

- **Bewegen:** Das Objekt folgt dem Blick, ein Strahl zeigt, wer es hält. Es geht nicht durch Wände, aber in geschützte Zonen, und ändert
  keine Blöcke, schwebt über Hindernisse, die nicht zu hoch sind, und lässt sich weder einstecken noch schieben. Ohne Laser sinkt es zu
  Boden.
- **Gewicht:** Ein Laser reicht immer, mehrere sind schneller. Volles Tempo (10 Blöcke pro Sekunde) hat der Container mit einem, das
  Triebwerk mit zwei und der Satellit mit drei Lasern.
- **Start und Ziel:** Das Objekt erscheint, sobald jemand mit der Mission näher als 64 Blöcke am Start ist. Es zählt, wenn es losgelassen in
  der Markierung (3 Blöcke um die Mitte) auf dem Boden liegt.
- **Frachter und Frachtflugzeug:** Wer das Objekt eine Sekunde ruhig hinten an einen Frachter hält, lädt es ein; in jeden passt eins. Ein Klick auf den Frachter mit dem Laser in
  der Hand holt es heraus, auch auf Landeplätzen. Nach 30 Minuten an Bord liegt es wieder am Start. Wird der Frachter eingepackt oder
  zerstört, scheitert die Mission; ohne `fail` in der `missions.json` liegt es dann auch wieder am Start.
- **Nichts geht verloren, nichts verdoppelt sich:** Wer den Laser weglegt, stirbt, den Server verlässt, einsteigt oder die Welt wechselt,
  lässt das Objekt los. Sind alle weg, der Chunk entladen, die Mission nicht mehr aktiv oder der Server neu gestartet, liegt es beim
  nächsten Mal wieder am Start. Mit der Mission verschwindet es.

## Missionen in der Party

Mit eingeschalteter [Party](https://github.com/CyberDuckSpace/minecraft-cyberente-core/blob/master/docs/party.md) in Core haben alle in der Party
dieselbe Mission mit demselben Ziel, auch wer auf einem anderen Planeten oder offline ist. Ohne Party und solange sie aus ist,
bleibt alles wie oben.

- **Annehmen:** Einer nimmt für alle an, ab zwei Mitgliedern. Wer das darf, sagt die Einstellung `missions` der Party (Standard:
  alle). Es zählen Level, Stufe und Pause dessen, der annimmt; die anderen machen auch mit, wenn die Mission bei ihnen noch
  gesperrt ist.
- **Laufende teilen:** „Mit Party teilen“ bei der eigenen Mission oder `/mission share` macht sie zu der der Party, mit denselben Regeln
  wie beim Annehmen, aber ohne Prüfung von Level und Pause. Ziel, Zeit, ausgegebene Items und Objekte bleiben. Der Stand zählt gemeinsam für
  alle, bei „jeder für sich“ nur für den, der teilt; die anderen fangen bei null an. Verlässt er die Party, machen die anderen mit Stand
  und Ziel weiter; zählt ihr gemeinsam, müsst ihr Fracht und Objekte von unterwegs dann neu holen.
- **Gemeinsam:** Was einer abgibt oder schafft, zählt für alle. Die Belohnung wird geteilt; was nicht aufgeht, bekommt, wer die
  Mission beendet hat.
- **Jeder für sich:** dasselbe Ziel, aber jeder zählt allein und bekommt die ganze Belohnung, einmal. Die Mission endet, wenn alle
  fertig sind.
- **Eine zur Zeit:** Nimmt die Party eine neue an, endet die laufende für alle, nach einer Rückfrage. Auch `/mission cancel` beendet sie für
  alle. Beides darf nur, wer annehmen darf.
- **Scheitern:** Scheitert sie bei einem, dann bei allen. Wer noch daran arbeitete, hat danach die Pause.
- **Beitreten** beendet die eigene laufende Mission, vorher kommt eine Warnung. Dafür ist man sofort bei der Mission der Party dabei.
  Andere eigene Missionen ruhen, solange die Party eine hat, und behalten ihren Stand.
- **Verlassen:** Wer geht, hinausgeworfen wird oder zu lange offline ist, hat die Mission nicht mehr. Die anderen machen weiter, auch
  wenn der Leiter geht. Löst sich die Party auf, endet sie.
- **Belohnung:** Coins kommen beim nächsten Missionsleiter oder beim nächsten Betreten, Items und Erfahrung bei jedem Missionsleiter. Wer
  beim Abschluss offline ist, bekommt seinen Anteil genauso. Für die Level zählt die Stufe bei allen, die die Mission freigeschaltet
  haben.
- **Tagesmission:** Die doppelten Coins bekommt nur, wessen Tagesmission es ist, auf den eigenen Anteil.
- **Unterwegs:** Gegner, Kühe und Gefangene bleiben, solange einer der Party in der Nähe ist. Gefangene folgen dem, der sie zuletzt
  angeklickt hat, und jemand anderem, wenn er geht. Fracht und Datenspeicher kann jeder der Party abgeben, wenn ihr gemeinsam
  zählt.

## Missionen aus anderen Plugins

Andere Plugins können Aufgabenarten, Missionen und Missionsleiter ergänzen und Missionen starten oder beenden:
[API für Missionen](../missions-api.md).
