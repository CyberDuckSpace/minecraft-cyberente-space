# Hilfe

Dieselben Texte wie `/cyberente help <thema>` im Spiel (`src/main/resources/storage/help.json`). Ist eine Funktion
ausgeschaltet, fehlt ihr Thema.

## 🚗 Fahrzeuge: Autos und Boote – `/cyberente help vehicle` (oder `fahrzeug`, `boot`)

- Autos und Boote gibt es an der Werkbank oder im Shop. Im Fahrzeug öffnet `/vehicle` oder **F** das Bordmenü, zu Fuß stellst du mit `/vehicle` Hupen und Steuerung ein.
- Rechtsklick bzw. Benutzen stellt es hin, Boote auch aufs Wasser. Steht dort schon ein Fahrzeug, kommt deins daneben. Rechtsklick auf das Fahrzeug steigt ein. Der Erste fährt, die anderen fahren mit (Bus und Fischerboot 6 Plätze, Klassisch, Limousine und Motorboot 4, die anderen 2).
- **Schleichen** steigt aus. Das Fahrzeug bleibt stehen, bis es jemand einpackt: im Bordmenü, von außen mit **Schleichen** und Rechtsklick, oder zweimal schlagen, dann liegt es als Item da.
- **Besitzer:** Was du hinstellst, gehört dir. Nur du und deine Party fahren und färben es, packen es ein und öffnen den Laderaum. Mitfahren darf jeder, wenn du drin sitzt. Sitzt du 30 Minuten nicht mehr darin, ist es für alle frei. Ein Klick zeigt, wem es gehört.
- Nur mit eingeschalteter Party: Deine Party soll nur mitfahren? `/party settings passengers on`, dann fährt jeder nur seine eigenen Fahrzeuge.
- **Vorwärts** gibt Gas, **Rückwärts** bremst bzw. fährt rückwärts, **Springen** hupt.
- Java: **A** und **D** lenken. Bedrock: Das Fahrzeug lenkt dorthin, wohin du schaust.
- **Farbe:** Rechtsklick mit Farbstoff färbt dein Fahrzeug um. **Hupe:** Autos, Bus, Boote und Raumschiffe haben eigene, du wählst sie im Bordmenü oder mit `/vehicle horn`. **Motor:** Mit Resource-Pack hörst du ihn leise beim Fahren, abschalten in den `/settings`.
- **Boote** (`speedboat`, `motorboat`, `fishingboat`) sind auf dem Wasser schnell und kriechen an Land, bei Autos ist es umgekehrt. Am schnellsten sind Rennboot und Sportwagen.
- Das Raumauto ist für Mond und Mars gebaut: Dort fährt es schneller als auf der Erde.
- Das Kampfauto rammt Mobs, mit **Springen** beißt es zu. Die Hupe liegt dort in der Leiste. Gezähmte Tiere, Dorfbewohner und Spieler sind sicher.
- Autos fahren Stufen von einem Block hoch, der Tacho steht in der Actionbar. Beim Fahren zeigt deine Leiste Bilder: **Mausrad** wählt, **Rechtsklick** benutzt, Bedrock tippt darauf. Platz **9** bleibt dein eigenes Item, **F** öffnet das Bordmenü. Lieber nur ein Bild oder andere Tasten? Das stellst du in den `/settings` ein.
- Nur mit eingeschaltetem `armoredCar`: **Panzerwagen**: zwei Plätze, langsam, vom Mars. **Linksklick** schießt mit einem Laser, **Rechtsklick** mit Raketen, wenn du welche dabeihast (Bedrock: Tippen in der Leiste). Der Turm folgt deinem Blick rundum. Er trifft alle, auch Spieler, nach denselben Regeln wie der Jäger. Wer drin sitzt, bekommt nur die Hälfte vom Schaden. Zum Abbauen braucht er fünf Schläge.

## 🏁 Autorennen – `/cyberente help races` (oder `rennen`)

- `/race` öffnet die Rennen, ein Klick auf das Auto in der Rennecke der Hauptstation auch. Dort siehst du, welche Rennen auf Fahrer warten.
- **Allein auf Zeit** fährst du sofort los. Für ein **Rennen gegen andere** erstellst du eins, lädst ein und startest es. Bis zu 8 fahren mit, deine Party kommt mit, wenn du sie leitest.
- Länge, Aussehen und Runden wählst du aus. Fertige Strecken sind immer gleich, nur dort zählt die beste Runde für die Bestenliste. Zufällige haben jedes Mal andere Kurven.
- Das Auto ist geliehen, für alle gleich schnell und danach wieder weg. Du brauchst also kein eigenes. Steig vor dem Start aus deinem Fahrzeug aus.
- Die Lampen am Rand sind Tore: Alle zählen, der Reihe nach. Hängst du fest, bringt dich `/race reset` zum letzten Tor. Mit `/race leave` steigst du aus.
- **Einsatz:** Wer das Rennen erstellt, legt ihn fest, auch keiner ist möglich. Den Topf teilen sich die ersten drei: 60, 30 und 10 %, bei zwei Fahrern 70 und 30 %. Fällt das Rennen aus, bekommst du ihn zurück. Wer unterwegs aussteigt, verliert ihn.
- Kommen mindestens zwei ins Ziel, gibt es etwas Preisgeld dazu. Nach dem Rennen bist du wieder dort, wo du vorher warst, auch nach einem Verbindungsabbruch. Deine Items bleiben bei dir.

## 🛸 UFO fliegen – `/cyberente help ufo` (oder `raumschiff`)

- Das UFO craftest du ([Bild](recipes.md)): oben in der Mitte ein Glas, mittlere Reihe Eisenblock, Enderperle, Eisenblock, untere Reihe Diamant, Redstoneblock, Diamant (einzelne Diamanten, keine Blöcke).
- Rechtsklick bzw. Benutzen auf den Boden stellt es hin, auf das UFO steigt ein: Der Erste fliegt, drei weitere fliegen mit. Das UFO bleibt stehen, bis es jemand einpackt: im Bordmenü, von außen mit **Schleichen** und Rechtsklick, oder zweimal schlagen, dann liegt es als Item da.
- **Springen** steigt, **Sprinten** sinkt: So kommst du wieder herunter. **Schleichen** steigt aus. Hoch oben fällst du dann schnell und wirst kurz vor dem Boden abgefangen, das leere UFO auch. Über dem Leeren kommt das leere UFO nach kurzer Zeit an den Spawn zurück.
- Mit **Reiseziel** in der Leiste wählst du, wohin es geht: Erde, Hauptstation, Mond oder Mars. Die Auswahl kommt auch, wenn du über den Himmel hinausfliegst. Das UFO fliegt von selbst hin und landet auf der Landebahn, auf der Erde am Spawn. Noch einmal **Reiseziel** bricht den Start ab. Ist der Landeplatz belegt, wartet das UFO 5 Blöcke darüber und landet, sobald er frei ist. Jede Flugtaste gibt dir vorher die Steuerung. Die Nadel von **Reiseziel** zeigt zu deinem Ziel, zum Beispiel einer Basis oder Mission, sonst dorthin, wohin du fliegst.
- **Linksklick** schießt einen Blitz nach unten: Wer direkt unter dem UFO steht, verliert drei Herzen.
- Beim Fahren zeigt deine Leiste Bilder von allem, was dein Fahrzeug kann. **Mausrad** oder Zahlentaste wählt, **Rechtsklick** benutzt es. Auf Platz **9** bleibt dein eigenes Item, zum Beispiel Essen. **F** öffnet das Bordmenü. Deine Items sind nur verdeckt und beim Aussteigen wieder da.
- **Strahl:** Rechtsklick halten zieht alle unter dem UFO hoch, bis 32 Blöcke tief. Lange genug gehalten, sitzen Spieler auf einem freien Platz und Tiere sind an Bord (sechs passen hinein, zahme nur deine eigenen). Ist kein Platz mehr, bleiben sie unter dem UFO hängen.
- Lässt du vorher los, bleiben sie auf ihrer Höhe hängen und fliegen mit. **Kurz rechtsklicken** lässt alle los, dann sinken sie sanft zu Boden. In der Hauptstation tut der Blitz niemandem etwas.
- **Bedrock:** Tippe in der Leiste auf ein Bild, das wirkt sofort. Der Strahl zieht erst hoch, dann hält er fest, dann lässt er los.
- **Tiere absetzen:** Jeder Rechtsklick lässt ein Tier sanft hinunter, das letzte zuerst. Im Bordmenü siehst du alle Tiere an Bord und kannst jedes einzeln absetzen oder als Item ins Inventar nehmen. Rechtsklick mit dem Item auf den Boden setzt es wieder ab.
- **Hupe:** Welche es ist, wählst du im Bordmenü unter Einstellen oder mit `/vehicle horn`.

## 🚀 Raumschiffe – `/cyberente help ships` (oder `raumschiffe`)

- Neben dem UFO gibt es vier weitere Raumschiffe, aus dem Shop oder von der Werkbank. Die Rezepte stehen im Rezeptbuch. Sie fliegen, landen und reisen wie das UFO: **Springen** steigt, **Sprinten** sinkt, **Mausrad** oder Zahlentaste wählt in der Leiste, **Rechtsklick** benutzt es, **F** öffnet das Bordmenü. Bedrock: Tippe auf das Bild in der Leiste.
- **Späher**: ein Platz, mit 117 km/h das schnellste.
- **Rettungsschiff**: sechs Plätze, dazu vier für Tiere. **Rechtsklick** nimmt Tiere mit, die unter dem Schiff stehen, zahme nur vom Besitzer. Am Ziel lässt ein Rechtsklick auf dem Boden alle wieder heraus, im Bordmenü auch einzeln. Sie bleiben an Bord, auch wenn du das Schiff einpackst. **Linksklick** schießt mit einem schwachen Laser.
- **Frachter**: zwei Plätze, langsam, mit einem Laderaum für 54 Stapel. Der Pilot öffnet ihn mit **Rechtsklick**, auf jedem Platz geht `/vehicle cargo`, von außen **Schleichen** und Rechtsklick. Einpacken geht im selben Menü, die Ladung bleibt drin. **Linksklick** schießt mit einem schwachen Laser.
- **Jäger**: zwei Plätze, 84 km/h. **Linksklick** schießt mit Lasern nach vorne, wohin du schaust. Er trifft alle, auch Spieler und Tiere. Sicher sind deine Party und ihre Tiere, solange sie Schaden nicht erlaubt, deine eigenen Tiere und alle in geschützten Gebieten: Hauptstation, Stationen, Landeplätze und der Spawn.
- Mit `tractorBeam`: **Traktorstrahl:** Auch Rettungsschiff und Frachter ziehen Tiere und Spieler hoch, wie das UFO: Rechtsklick halten zieht, Loslassen hält fest, kurz klicken lässt los. Ins Rettungsschiff passen acht, in den Frachter zwölf, Sitze eingerechnet. Spieler dürfen jederzeit aussteigen, zahme Tiere von anderen bleiben unten.
- Raketen (nur mit eingeschaltetem `rockets`): **Rechtsklick** (Bedrock: Tippen in der Leiste, auch `/vehicle rocket`) schießt eine ab, alle zwei Sekunden. Sie fliegt 120 Blöcke weit, platzt am ersten Hindernis und trifft auch, wer daneben steht. Blöcke bleiben heil. Für jede brauchst du eine Rakete im Inventar, vier baust du aus einem Eisenbarren oben, darunter Papier, Schwarzpulver, Papier, unten noch ein Schwarzpulver. Es gelten dieselben Regeln wie beim Laser, und in geschützten Gebieten starten keine.
- Im Raumschiff öffnet `/vehicle` das Bordmenü. Die Aktionen gehen auch einzeln: `/vehicle beam` (hochziehen, festhalten, loslassen), `/vehicle flash` oder `/vehicle laser`, `/vehicle animals` (Tiere aufnehmen oder absetzen), `/vehicle cargo`, `/vehicle honk` und `/vehicle fly [destination]`, zum Beispiel `/vehicle fly moon`.
- Rechtsklick mit Farbstoff färbt dein Raumschiff um, auch das UFO.
- Ein Schiff gehört dem, der es hinstellt: Nur er fliegt es, packt es ein und öffnet den Laderaum. Mehr dazu unter Fahrzeuge.

## ✈️ Flugzeuge – `/cyberente help planes` (oder `flugzeug`, `flugzeuge`)

- Vier Flugzeuge gibt es im Shop oder an der Werkbank. Sie fliegen in jeder Welt, auch auf Mond und Mars, aber nicht von einem Planeten zum anderen. Einsteigen, Leiste, Bordmenü, Farbe, Hupe und Einpacken gehen wie bei den Raumschiffen.
- **Sportflugzeug**: ein Platz, mit 130 km/h das schnellste. **Reiseflugzeug**: sieben Plätze, 84 km/h.
- **Frachtflugzeug**: drei Plätze, 65 km/h. Laderaum, Frachtboxen und schwere Fracht wie beim Frachter, hinten ist die Rampe.
- **Kampfflugzeug**: zwei Plätze, 104 km/h. **Linksklick** schießt mit Lasern nach vorne, nach denselben Regeln wie der Jäger: Er trifft alle, nur nicht in geschützten Gebieten.
- Mit `rockets`: Raketen am Kampfflugzeug: **Rechtsklick**, Bedrock tippt in der Leiste. Jede braucht eine Rakete im Inventar.
- **Einfach wie das UFO** ist voreingestellt: **Springen** steigt, **Sprinten** sinkt, ohne Taste schwebt es.
- **Mit Anlauf** stellst du in den `/settings` bei den Fahrzeugen ein: vorwärts Gas geben, ab 43 km/h mit **Springen** abheben. Wirst du in der Luft zu langsam, sinkt es sanft. Zum Landen sinken lassen, dann mit **Rückwärts** bremsen. Kaputt geht es nie.
- Mit Anlauf zeigt die Anzeige in der Nähe einer Hauptstation, wo die Startbahn liegt. Zu den Basen führt dich `/bases`.
- Steigst du oben aus, wirst du vor dem Boden abgefangen, und das Flugzeug landet von selbst.

## 🌙 Mond – `/cyberente help moon` (oder `mond`)

- Der Mond ist eine Survival-Welt mit Hügeln, Kratern, eigenen Biomen,
  Fundorten mit Truhen, Erzen, Höhlen, einer Raumstation und Mondkühen mit Helm, von denen manche rückwärts laufen (Moonwalk). Es gilt geringe Schwerkraft.
- Auf dem Mond stürzen ab und zu Meteoroiden ein. Ein Abwehr-Laser schießt sie im Umkreis von 64 Blöcken ab. Rezept:
  oben in der Mitte eine Amethystscherbe, mittlere Reihe Eisenbarren, Diamant, Eisenbarren, untere Reihe Eisenbarren,
  Redstoneblock, Eisenbarren. Stell ihn auf 3×3 Metallblöcke mit freiem Himmel; Rechtsklick bzw. Benutzen zeigt, ob er
  bereit ist, und blendet die Grenze seines Schutzes ein oder aus.
- Mit `meteorShowers`: Meteoroiden sind gefährlich und kommen auch als Schauer. Ein Schatten am Boden zeigt, wo einer einschlägt. Unter einem Dach und in geschützten Bereichen bist du sicher.
- Mit `moonMonsters`: Monster gibt es auf dem Mond nur auf der Nachtseite. Weit draußen triffst du selten auf Plünderer.
- In den Räumen der Station gibt es Luft: Dort läufst du wie auf der Erde. Durch ein Loch entweicht sie, das siehst du an den Wolken. Nach 10 Sekunden ist sie weg. Schließ das Loch, dann kommt sie zurück.
- Du kannst eigene Räume bauen. Sie haben Luft, wenn sie rundum dicht sind und eine Tür haben. Die Tür darf offen stehen. Zäune, Gitter und Blätter sind nicht dicht.
- Station, Landeplatz und der Gang dazwischen sind geschützt: Dort und 30 Blöcke drumherum kannst du nichts abbauen, hinstellen oder verändern. Türen, Knöpfe, Druckplatten, Kisten, Öfen, Komposter, Kessel und Betten kannst du benutzen. Die Felder im Gewächshaus kannst du ernten, wenn sie reif sind, sie pflanzen sich selbst neu.
- Eine blaue Wand aus Partikeln zeigt auf Mond und Mars, wo der geschützte Bereich aufhört, wenn ein Admin das eingeschaltet hat. In den `/settings` blendest du sie für dich aus.
- Nur mit eingeschaltetem `safeZones`: Im geschützten Bereich auf Mond und Mars nehmen du, Tiere und Dorfbewohner keinen Schaden.
- Nur mit eingeschaltetem `guards`: Kommt ein Monster in den geschützten Bereich, gräbt sich eine **Wache** aus dem Boden und schießt es ab. Es lässt nichts fallen. Monster mit Namensschild oder Leine verschont sie.
- Weit draußen auf Mond und Mars stehen **Nebenbasen**, wenn ein Admin das eingeschaltet hat: geschützt, mit Luft, Betten und eigenem Lager. Wer eine als Erster findet, öffnet für alle den Warp dorthin.
- Neben den Landeplätzen der Stationen liegt dann eine **Start- und Landebahn**, vor jeder Nebenbasis ein kleiner Landeplatz.
- `/bases` zeigt die Stationen und alle entdeckten Nebenbasen mit Koordinaten. `/bases <base>` gibt dir einen Kompass, der dorthin zeigt und am Ziel verschwindet. Im Fahrzeug zeigt die Nadel in der Leiste dorthin.
- **Kaputte Basen** gehören niemandem: Nimm dir die Beute und bau ab, was du brauchst.
- Wenn ein Admin die Lufterzeuger eingeschaltet hat: Ein Raum auf Mond und Mars braucht für seine Luft auch einen **Lufterzeuger**. Rezept: oben Kupferbarren, Glas, Kupferbarren, mittlere Reihe Eisenbarren, Redstoneblock, Eisenbarren, untere Reihe Eisenbarren, Diamant, Eisenbarren. Stell ihn im Raum auf 3×3 Metallblöcke, dann ist die Luft sofort da. Rechtsklick bzw. Benutzen zeigt, ob er läuft. Die Stationen haben schon einen.
- Ebenso: Eine **Luftleitung** bringt die Luft weiter, auch an einer Tür vorbei. Setz sie Block an Block vom Lufterzeuger oder aus einem Raum mit Luft bis in die Wand des nächsten Raums. Sie ist selbst dicht. Rezept für 8 Stück: oben und unten je drei Kupferbarren, in der Mitte Glas, leer, Glas.
- Die Kisten in der Station öffnen dein Lager, das nur du siehst, wenn ein Admin das eingeschaltet hat: `/cyberente help storage`.

## 💎 Missionen – `/cyberente help missions` (oder `mission`, `missionen`)

- In jeder Station steht jemand mit Missionen: Luna auf dem Mond, Ares auf dem Mars und Orion in der Lobby neben dem
  Spawn. Rechtsklick bzw. Benutzen öffnet die Missionen. Jeder hat andere, bei Orion geht es über mehrere Planeten.
- Eine Mission hat drei Stufen, die letzte kannst du beliebig oft wiederholen. Du bekommst Items, Erfahrung und Space
  Coins. Danach macht diese Mission 5 Minuten Pause, die anderen kannst du gleich annehmen.
- Die erste Stufe ist nah an der Station. Spätere sind oft 300 bis 1000 Blöcke weit weg, nimm dafür ein Raumschiff. Ein Zeitlimit ist
  dann länger. Die letzte Stufe gibt extra ein Item mit Space Coins. Ist am Ziel gebaut, bekommst du ein neues daneben.
- Du kannst bis zu 5 Missionen annehmen, aber nur bei einer geht es voran. Mit `/mission` oder bei jedem Missionsleiter
  wechselst du: Die anderen ruhen und behalten ihren Stand. Abbrechen kostet nichts, nur der Stand in dieser Stufe und die
  Items der Mission sind weg.
- Es gibt fünf Typen: Abbau, Rettung, Bergung, Transport und Kampf. Jede geschaffte Stufe bringt dich im Level ihres
  Typs weiter, und das schaltet neue Missionen frei. Graue sind noch gesperrt, am Knopf steht, was dir fehlt. `/mission
  level` zeigt deine Level.
- Manche Missionen können scheitern, im Menü steht, woran: Die Zeit ist um, du stirbst im Kampf, ein Gefangener stirbt oder die Fracht wird
  zerstört. Dann gibt es keine Belohnung, und nach 5 Minuten Pause fängst du neu an. Deine Level behältst du. Läuft eine Zeit, steht sie in
  der Seitenleiste, aber nur, solange du die Mission verfolgst. In einer Party scheitert ihr zusammen.
- Die Tagesmission steht ganz oben. Sie bringt einmal am Tag doppelte Coins und braucht keine Pause.
- Nur mit eingeschalteter Party: In einer Party habt ihr alle dieselbe Mission mit demselben Ziel. Wer sie annimmt, wählt:
  **gemeinsam** zählt alles zusammen und ihr teilt die Belohnung, **jeder für sich** zählt einzeln und jeder bekommt die ganze.
- Ebenso: Du hast schon allein angefangen? Mit `/mission share` oder dem Knopf **Mit Party teilen** wird deine Mission die der
  Party. Dein Stand bleibt.
- Ebenso: Trittst du einer Party bei, endet deine laufende Mission. Nimmt die Party eine neue an, endet die alte für alle.
  Vorher wirst du gefragt. Wer die Party verlässt, hat ihre Mission nicht mehr. Andere Missionen von dir ruhen so lange.
- Mondkristalle und Marserz: Beides liegt im Gestein, jedes nur auf seinem Planeten. Du brauchst mindestens eine
  Steinspitzhacke. Du kannst auch einen Teil abgeben und später weitermachen.
- Bohrer und Mining-Laser gibt es im Shop auf der Erde oder an der Werkbank. Der **Bohrer** baut ab wie eine Eisenspitzhacke. Der **Mining-Laser** baut aus der Ferne ab, solange du Rechtsklick hältst; auf Bedrock schaltet Tippen ihn an und wieder aus. Kisten, alles mit Inhalt und Geräte lassen beide stehen. *(mit `miningTools`)*
- Mondkühe retten: Geh zum Ziel, dort steht die Herde und leuchtet, das siehst nur du. Die Kühe folgen dir, wenn du Weizen in der Hand hast, oder an
  einer Leine. Führ sie durch das offene Tor im Süden in die Station. Unterwegs fallen Meteoroiden. Stirbt eine Kuh,
  wartet am Ziel eine neue.
- Sonde, Funkmast, Rover und Leuchtfeuer: Am Ziel siehst du einen Lichtstrahl. Klick an, was dort steht. Zum Reparieren
  brauchst du das Material im Inventar. Den Datenspeicher der Sonde bringst du zu Luna; verlierst du ihn, hol dir an
  derselben Stelle einen neuen.
- Piraten und Wächter: Nimm Waffe und Rüstung mit. Sie erscheinen, wenn du nah am Ziel bist, und verschwinden, wenn du
  gehst.
- Laser Gun (nur mit eingeschaltetem `guns`): Für Kampfmissionen brauchst du eine: Der Missionsleiter leiht sie dir oder sagt, wo du sie kaufst. Rechtsklick schießt dorthin, wohin du schaust, bis 32 Blöcke weit; halten schießt weiter. Auf Bedrock
- Nur mit eingeschaltetem `combatGear`: **Energieklinge**, **Energieschild**, **Weltraum-Ration** und **Med-Kit** gibt es im Shop oder an der Werkbank aus Eisenschwert, Schild, Steak und goldenem Apfel, immer mit einem Mondkristall. Die Klinge stößt Gegner weg, nur dieser Schild hält Laser auf, die Ration macht lange satt. Das Med-Kit heilt per Rechtsklick sofort fünf Herzen, danach braucht es 30 Sekunden Pause. Klinge und Schild leiht dir der Leiter für Kampfmissionen.
  tippst du. Sie trifft Monster, wilde Tiere und Spieler, aber niemanden in geschützten Gebieten und niemanden aus deiner Party,
  solange ihr das dort nicht einschaltet. Blöcke bleiben ganz.
- Das Lasergewehr ist stärker und schießt bis 64 Blöcke weit, braucht nach jedem Schuss aber 2,5 Sekunden. Bedient wird es wie die Laser Gun, auch in Kampfmissionen. Es gibt es im Shop oder an der Werkbank. *(mit `guns`)*
- Der Gravitationslaser packt auch Monster (mit `guns` und `gravityLaser`): Rechtsklick hebt es an, Linksklick
  schleudert es weg, noch ein Rechtsklick lässt es los. Auf Bedrock hebt Tippen es an und schleudert es weg,
  Schleichen und Tippen lässt es los. Es tut sich weh, wo es aufprallt. Nach 10 Sekunden lässt der Laser los. Bosse
  und sehr große Monster packt er nicht.
- Gefangene befreien: Besieg erst die Wächter, dann klick einen Gefangenen an. Alle folgen dir. Bring sie lebend in die
  Marsstation.
- Fracht: Hol sie beim einen Missionsleiter ab und bring sie zum anderen. Du bekommst sie einmal, danach zeigt die Seitenleiste nur noch die Abgabe. Verlierst du sie, bekommst du dort eine neue.
- Schwere Fracht (nur mit eingeschaltetem `gravityLaser`): Container, Triebwerk und Satellit sind zu schwer zum Tragen. Dafür brauchst du den Gravitationslaser: Der Missionsleiter leiht ihn dir oder sagt, wo du ihn kaufst. Rechtsklick auf das Objekt hebt es an, dann folgt es deinem Blick, noch ein Rechtsklick lässt
  es los. Schleichen und Mausrad holt es näher oder schiebt es weg. Auf Bedrock geht alles mit Tippen: tippen hebt an und lässt los, beim
  Schleichen schiebt es ein Stück weiter.
- Stell das Objekt in die leuchtende Markierung und lass es los. Durch Wände kommt es nicht, in geschützte Gebiete schon. In einer Party
  könnt ihr zu mehreren anpacken, dann geht es schneller. Verlierst du es, liegt es wieder am Start.
- Für lange Wege: Halt das Objekt kurz ruhig hinten an einen Frachter, dann ist es an Bord. Am Ziel klickst du den Frachter mit dem Laser in der
  Hand an. Packst du ihn vorher ein oder wird er zerstört, ist die Mission gescheitert.
- Was du für eine Mission bekommst (Weizen, Datenspeicher, Fracht), gehört dir nur so lange: Danach verschwindet es, auch
  aus Kisten. Wegwerfen kannst du es nicht. Stirbst du, ist es weg, dann hol es dir dort neu. Deine eigenen Sachen
  behältst du.
- `/mission` zeigt deine Missionen mit Stand, Ziel und Abgabe: Am Ziel ist die Aufgabe, zur Abgabe bringst du, was du
  dort geholt hast. `/coins` zeigt dein Geld.
- Kompass: Klick bei `/mission` deine aktive Mission an, dann bekommst du einen zum Ziel oder zur Abgabe. Liegt der Ort auf einem anderen Planeten, fragt dich dein Raumschiff, ob du hinfliegen willst, und dort zeigt er den Weg. Halt ihn in der Hand, dann steht unten, wie viele Meter es noch sind. Am Ort verschwindet er.
- OPs geben und beenden Missionen mit `/mission admin` und ändern dort Level und Pausen, auch für andere.

## 🔴 Mars – `/cyberente help mars`

- Auf dem Mars springst du höher. Eine kleine Station mit Landeplatz erwartet dein UFO, dort steht auch
  Ares mit seinen Missionen. Im roten Gestein steckt Marserz, das gibt es nur hier.
- Auch hier gibt es in der Station und in eigenen dichten Räumen mit Tür Luft: Dort springst du wie auf der Erde.
- Mit `marsMonsters`: Draußen ist der Mars gefährlich, vor allem nachts und weit weg: **Plünderer** mit Laserwaffen, schnelle **Staubläufer** und starke **Felsbrocken**. In der Station bist du sicher.
- Mit `marsMonsters`: Plünderer zielen einen Moment, bevor sie schießen. Geh dann zur Seite oder in Deckung. Beute gibt es nur für eine begrenzte Zahl von Monstern je Stunde.
- Mit `marsAnimals`: **Rostschafe** und **Panzerlinge** leben nur hier. Züchten: Rostschafe mit Weizen, Panzerlinge mit Spinnenaugen, die Staubläufer fallen lassen.
- Die Kisten in der Station öffnen dein Lager, das nur du siehst, wenn ein Admin das eingeschaltet hat: `/cyberente help storage`.

## 🌍 Erde, Nether und End – `/cyberente help earth` (oder `erde`, `nether`, `end`)

Nur wenn ein Admin `earth` eingeschaltet hat.

- Die Erde ist eine eigene Welt mit einer Station: Landeplätze, Shop, Betten, Lager und **Gaia** mit ihren Missionen. Bauen und Abbauen geht dort nirgends.
- Mit der alten Hauptwelt hat sie nichts zu tun: Portale führen nie dorthin. Stirbst du, wachst du in der Erdstation auf oder in deinem Bett, wenn es nicht in der alten Welt steht.
- Mit `nether`: Das Portal in der Erdstation führt in ein **Schloss im Nether** mit Shop und Lager. Zurück geht es durch dasselbe Portal.
- Mit `end`: Im **End** landet dein Raumschiff neben einer Glaskuppel auf der Dracheninsel, mit Shop und Lager. Der Drache kann sie nicht zerstören. Das Portal der Insel führt zur Erde.
- Mit `duckTown`: Nahe der Erdstation liegt **Quakenburg**, die Stadt der Enten. Hin führt die Straße oder `/warp quakenburg`. Bauen kannst du dort nicht.
- Mit `duckTown`, `missions` und `shop`: Bürgermeisterin **Mathilde** vergibt vor dem Rathaus Missionen. Was du dafür brauchst, verkaufen die Händler am Markt.
- Mit `safeZones`: In den Stationen und 30 Blöcke drumherum nimmst du keinen Schaden, draußen schon.
- Mit `guards`: **Wachen** halten die Stationen frei von Monstern. Draußen gibt es sie wie überall.

## 🦆 Quakenburg – `/cyberente help duck_town` (oder `quakenburg`, `enten`, `fridolin`)

- In Quakenburg leben achtzehn Enten. Ein Klick, und sie sagen etwas. Die mit einem Zeichen über dem Kopf tun mehr: Markt, Rathaus, Werkstatt, Hafen und Fridolin am Teich.
- Fridolin zeigt dir die Stadt: `/town tour` oder ein Klick auf ihn. Er watschelt voraus und wartet, wenn du zurückbleibst. Nur du siehst ihn dabei. Ein Klick beendet die Führung.
- Soll er dich nicht mehr grüßen? `/town guide off`, mit `on` tut er es wieder.
- Nachts sitzen die Enten vor ihren Häusern.

## 🌿 Verdania – `/cyberente help verdania`

Nur wenn ein Admin `verdania` eingeschaltet hat.

- Verdania ist ein Dschungel, der nachts leuchtet, mit Luft zum Atmen. In der Station stehen Landeplätze, Shop, Betten, Lager und **Silva** mit ihren Missionen. Bauen kannst du überall außer an der Station.
- Im Boden steckt **Leuchtharz**, das gibt es nur hier. Du brauchst mindestens eine Steinspitzhacke. Vega kauft es, und die Werkbank für Anzüge braucht es für manche Stufen.
- Wilderer fangen die letzten Tiere mancher Arten. Besieg sie, befreie die Tiere und bring sie zu Fuß oder mit dem Rettungsschiff in die Station.
- Mit `verdaniaAnimals`: Hier leben **Leuchtpanda**, **Kristallhirsch**, **Glühpapagei** und **Nebelkatze**. Zähmen: den Papagei mit Samen, die Katze mit Fisch. Pandas mögen Bambus.
- Mit `safeZones`: In der Station und 30 Blöcke drumherum nimmst du keinen Schaden, draußen schon.

## 🛰️ Hauptstation – `/cyberente help lobby`

- Die Hauptstation ist eine Raumstation im Nichts: eine Kuppel in der Mitte, vier Wege zu den Landeplätzen und ein Ring
  außen herum.
- Dort passiert dir nichts und du wirst nicht hungrig. Bauen und Abbauen geht nicht. Fällst oder
  fliegst du hinaus, wirst du zurückgeschleudert, beim dritten Mal in Folge stehst du wieder in der Mitte.
- Kommst du von einem anderen Server, landest du hier. `/return` bringt dich zurück an deine letzte Position.
- Die Hauptstation kann die Heimat des Servers sein: Dann landest du beim ersten Beitritt und mit `/spawn` hier.
  Stirbst du, wachst du in der Krankenstation neben der Halle auf, auch wenn du ein Bett hast. Gehst du auf Mond oder Mars offline, bist du beim nächsten Mal wieder dort.
- Sind Warps an, bringt dich `/warp` auch ohne UFO zur Hauptstation, zur Mondstation, zum Landeplatz auf dem Mond
  und zur Marsstation.
- In jede andere Welt kommst du mit `/warp <welt>`, wenn ein Admin das eingeschaltet hat.
- OPs legen sie mit `/worlds generate lobby NORMAL LOBBY` an und betreten sie mit `/worlds tp lobby`. Admins
  schalten dort mit `/build` das Bauen ein.

## 🧑‍🚀 Raumanzug – `/cyberente help suit` (oder `raumanzug`)

- Der Raumanzug hat vier Teile: Helm, Oberteil, Hose und Stiefel. Er schützt wie eine Netheritrüstung. Du brauchst ihn nirgends, auch ohne ihn passiert dir auf Mond und Mars nichts.
- Mit Raumanzug baust du schneller ab: Jedes Teil hilft ein Stück, der ganze Anzug macht dich 50 % schneller. Das gilt in jeder Welt und auch für Mondkristalle.
- Rezept: in die Mitte das Netherit-Teil, links und rechts davon je ein Mondkristall, in alle vier Ecken weiße Wolle. Oben in die Mitte kommt beim Helm ein Glas, beim Oberteil ein Redstoneblock, bei der Hose ein Eisenbarren und bei den Stiefeln ein Schleimball. Unten in der Mitte bleibt frei.
- Verzauberungen, Haltbarkeit, Rüstungsbesatz und ein Name vom Amboss bleiben dabei erhalten. Zurück zu normalem Netherit geht es nicht.
- Statt des Netherit-Teils geht im selben Rezept auch eins aus **Leder, Eisen oder Diamant**. Der Anzug schützt dann wie diese Rüstung. In jedes Teil passen Module: bei Leder und Eisen eins, bei Diamant zwei, bei Netherit drei. *(mit `suitModules`)*
- Module gibt es an der **Upgrade-Bank** in der Mondstation und der Marsstation, jedes in drei Stufen. Rechtsklick bzw. Benutzen öffnet sie. Du bezahlst mit Mondkristallen, Marserz und Space Coins. Ein eingebautes Modul verbesserst du dort direkt im Anzug und zahlst nur die nächste Stufe. Du kannst es auch ausbauen und in ein anderes Teil setzen. *(mit `suitModules`)*
- Helm: Nachtsicht, Scanner, mehr Luft unter Wasser. Oberteil: Rucksack mit 9, 18 oder 27 Plätzen, Jetpack, Schutzschild. Hose: schneller laufen, schneller abbauen. Stiefel: Sprungdüsen, weiche Landung, Magnet. *(mit `suitModules`)*
- `/suit` öffnet den Rucksack, startet den Scanner und schaltet Module an und aus. Schneller geht es mit `/suit backpack` und `/suit scan`. Auf Java öffnet auch Schleichen und die Taste zum Handwechsel (F) den Rucksack. *(mit `suitModules`)*
- Jetpack: Spring ab, drück in der Luft noch einmal Springen und halte es. Am Boden füllt er sich wieder. Der Magnet macht Pause, solange du schleichst. *(mit `suitModules`)*
- Was im Rucksack ist, steckt im Anzug: Legst du ihn ab, bleibt es drin. Stirbst du, liegt es mit dem Anzug am Boden. Ein Teil mit Modulen geht nicht kaputt. Es ruht nur, bis du es auf dem Amboss reparierst. *(mit `suitModules`)*
- Den **Kampfanzug** gibt es aus Leder, Kette, Kupfer, Eisen, Diamant und Netherit. Je besser das Material, desto mehr Plätze hat er und desto stärker wirken Module und Verbesserungen. Raumanzüge von früher sind jetzt auch welche und behalten alles. *(mit `combatSuit`)*
- An der Upgrade-Bank verbesserst du jedes Teil: Leder, Kette und Kupfer bis Stufe 3, Eisen bis 4, Diamant bis 5, Netherit bis 7. Es gibt Panzerung und Laserschutz überall, dazu Standfestigkeit am Oberteil, Tempo an der Hose und Sprungkraft an den Stiefeln. Verzauberungen wirken zusätzlich. Dort wählst du auch die Farbe von Akzenten und Visier. *(mit `combatSuit`)*
- Du kannst den Anzug dabei anlassen. Auf Java liegt auf dem freien Platz noch ein Teil, beim Schließen bekommst du es zurück. Geht beim Bezahlen etwas schief, liegt die bezahlte Stufe als Item in deinem Inventar, und du baust sie später ein. *(mit `combatSuit`)*
- Bohrer und Mining-Laser verbesserst du einzeln an der Upgrade-Bank: Tempo, Fläche (bis 3x3 Blöcke) und Glück, beim Laser auch die Reichweite. Mit **Schleichen** bauen sie trotzdem nur einen Block ab. *(mit `miningTools`, die Stufen mit `upgrades`)*
- Laser Gun, Lasergewehr, Energieklinge, Gravitationslaser und Traktorstrahl aufrüsten: Nimm Waffe oder eingepacktes Schiff (UFO, Rettungsschiff, Frachter) einzeln mit zur Upgrade-Bank. Dort wählst du das Gerät und dann einen Wert: Schaden, Reichweite oder Feuertempo, beim Lasergewehr auch Durchschuss (trifft Ziele dahinter), bei der Energieklinge nur Schaden, beim Gravitationslaser Reichweite, Tempo oder Kraft, beim Traktorstrahl Reichweite, Tempo oder Anzahl. Jeder Wert hat eigene Stufen, die meisten sieben, Schaden und das Feuertempo des Lasergewehrs zehn. Sie bleiben am Item und am Schiff. Geliehene Waffen gehen nicht. *(mit `upgrades`)*
- **Akku und Abnutzung:** Laser Gun, Lasergewehr, Bohrer, Mining-Laser, Gravitationslaser, Energieklinge und Jetpack haben einen Akku und nutzen sich ab. Beides steht in der Beschreibung. Bei 0 % Akku oder 100 % Abnutzung geht das Gerät nicht, verloren ist es nie. Geliehene Geräte verbrauchen nichts. *(mit `battery`)*
- **Laden:** Stell dich in einer Station, einer Nebenbasis oder in Quakenburg auf das Ladepad, die leuchtende Platte im Boden. Alle Geräte laden zugleich, in einer Minute sind sie voll. Ein eigenes Ladepad baust du an der Werkbank oder kaufst es bei Nova. Unterwegs lädt eine Energiezelle das leerste Gerät: Rechtsklick, auf Bedrock antippen. *(mit `battery`)*
- **Reparieren:** an der Upgrade-Bank, für Coins oder Mondkristalle. Du zahlst nur, was abgenutzt ist. *(mit `battery`)*

## 🐔 Huhn beschwören – `/cyberente help chicken` (oder `huhn`)

- Rechtsklick bzw. Benutzen mit rohem oder gebratenem Hähnchen auf Ackerboden beschwört ein Huhn.
- Ein Küken steigt aus dem Boden, dreht sich in einer Partikel-Spirale und wird nach 10 Sekunden zum
  Huhn – jedes Mal mit einem anderen Effekt (Magie, Feuer, Natur, Frost, Party oder Seelen).
- Manchmal gibt es eine Überraschung dazu.

## 🎲 Zufallsrezepte – `/cyberente help recipes` (oder `rezepte`)

- In einer Zufallsrezepte-Welt ergibt jedes Rezept an Werkbank und Crafter etwas anderes. `/recipes` zeigt, was du dort
  schon entdeckt hast.
- Craften geht dort nur einzeln, ohne Shift. Endertruhen und Portale sind gesperrt.

## 🚩 Flaggen – `/cyberente help flags` (oder `flaggen`)

- Ein Flaggen-Item bekommst du mit `/flag item <design> [größe]`, alle Designs zeigt `/flag designs`.
- Baue einen Fahnenmast: oben ein Zaun, eine Mauer, ein Eisengitter, eine Kette, ein Endstab oder ein
  Blitzableiter. Auch die Oberseite einer Säule aus vollen Blöcken oder die Seite einer Wand geht –
  jeweils mindestens 3 Blöcke hoch.
- Rechtsklick bzw. Benutzen mit dem Item setzt die Flagge – am Mast auch weiter unten statt an der Spitze
  (die Flagge hängt ab der Oberkante des angeklickten Blocks). Am Mast und auf der Säule
  hängt sie rechts, beim **Schleichen** links; an der Wand ragt sie heraus.
- Mit der Hand abschlagen oder `/flag remove` entfernt die Flagge, das Item bekommst du zurück.
  Rechtsklick bzw. Benutzen auf die Flagge zeigt Infos. In geschützten Gebieten hängt man Flaggen nur im Baumodus auf und ab (`/build`).
- Mit dem Schalter `flagShop`: Iris in der Hauptstation verkauft alle Flaggen für Space Coins. Klick sie an, wähl Flagge und Größe.
- Mit dem Schalter `flagWind`: Steht der Mast frei, also ohne Blöcke rundherum in Reichweite des Tuchs, dreht sich die Flagge
  mit dem Wind.
- Größe: `klein`, `mittel`, `gross`, die Länge in Blöcken (z. B. `4`) oder Länge × Höhe (z. B. `4x2`).

## 🌍 Welten – `/cyberente help worlds` (oder `welten`)

- Welten können eine Gruppe mit eigenem Inventar bilden. Wechselst du die Gruppe, bekommst du das Inventar der neuen
  Gruppe.
- OPs verwalten Welten mit `/worlds`.

## 📊 Seitenleiste – `/cyberente help scoreboard` (oder `sidebar`, `seitenleiste`)

- Rechts am Rand stehen Server, die Versionen von Space und Core, Welt, dein Geld und deine angenommene Mission.
- Hat die Mission Koordinaten in deiner Welt, steht darüber, wo du gerade bist. In Klammern steht, wie viele Blöcke noch fehlen: Bei (+20) muss deine Zahl um 20 größer werden, bei (-20) kleiner.
- `/sidebar` blendet sie aus und wieder ein. Das bleibt gespeichert.

## 🛒 Shop – `/cyberente help shop` (oder `nova`)

- `/shop` öffnet den Shop. Oder klick Nova an: Sie steht in der Hauptstation, in der Raumstation auf dem Mond
  und in der Station auf dem Mars.
- Dort gibt es Autos, Boote, Raumschiffe, Sachen für die Missionen, Waffen und den Raumanzug. Bezahlt wird mit Space Coins, die
  bekommst du für Missionen.
- Wähl eine Gruppe, dann was du willst und wie viel davon. Reicht dein Geld nicht oder ist dein Inventar voll, bezahlst du nichts.
- Nur mit eingeschaltetem `stationShops`: Jede Station hat ihre eigenen Sachen, kaufen kannst du sie nur dort bei Nova. `/shop` zeigt dir unterwegs, was es wo gibt, `/shop base <basis>` das Angebot einer bestimmten Basis.
- Nur mit eingeschaltetem `selling`: Verkaufen: Vega steht neben Nova und kauft an, was die Station braucht. Leg es in ihr Fenster und klick unten in der Mitte. Unten links steht, was sie alles kauft und was sie zahlt. Am Tag geht das nur bis zu einer Grenze. Verzaubertes, Benanntes und Beschädigtes kauft sie nicht. Was du nicht verkaufst, bekommst du beim Schließen zurück.
- Nur mit eingeschaltetem `ownGear`: Werkzeug für Missionen (Laser Gun, Gravitationslaser, Weizen) kaufst du selbst. Was dir fehlt und wo es das gibt, steht bei der Mission. Gibt es das hier nirgends, leiht es dir der Missionsleiter.

## 📦 Lager in den Stationen – `/cyberente help storage` (oder `lager`)

- Rechtsklick bzw. Benutzen auf eine Kiste der Station auf Mond oder Mars öffnet dein Lager dort. Was darin liegt, siehst nur du.
- Jede Station hat ein eigenes Lager. Die Endertruhe in einer Station öffnet die Lager aller Stationen.
- Ein Lager beginnt mit 27 Plätzen. An der Kiste kaufst du mit Space Coins Reihen dazu, bis die Seite voll ist, danach eine zweite Seite. Was du schon hast, behältst du.
- Nur mit eingeschaltetem `stationChest`: Die **Redstone-Truhe** im Lagerraum ist die Stationskiste: Sie gehört allen und hat 324 Plätze auf 6 Seiten. Wähl im Menü eine Seite. Ein Klick legt den Stapel hinein oder nimmt ihn heraus, Rechtsklick die Hälfte oder eines. Der Verlauf zeigt, wer was genommen hat.
- Liegt in einer Kiste noch etwas von früher, öffnet sie sich normal. Ist sie leer, wird sie zum Lager. Kisten, die Spieler
  aufgestellt haben, bleiben normale Kisten.

## 🔨 Auktionshaus – `/cyberente help auction` (oder `auktion`, `auktionshaus`)

- `/auction` öffnet das Auktionshaus: Dort verkaufen sich Spieler gegenseitig Items zum festen Preis.
- Verkaufen: Nimm den Stapel in die Hand und gib `/auction sell <preis>` ein. Das geht in der Lobby und auf Welten mit einer Station.
- Suchen: `/auction search <name>`, mit dem englischen Namen wie diamond.
- Was du kaufst, liegt in deinem Lager in der Station, die du auswählst. Was niemand kauft, kommt in dein Lager zurück.
- Deine Angebote zeigt `/auction own`. Dort nimmst du sie auch zurück.

## 🚚 Abholaufträge – `/cyberente help pickup_orders` (oder `abholauftrag`, `verladekiste`)

- Stell eine Verladekiste dort auf, wo du abbaust, und füll sie. Ein Klick darauf öffnet sie oder gibt einen Abholauftrag auf.
- Du wählst Station und Zeit und hinterlegst den Lohn. Mehr Zeit kostet weniger, mehr bieten geht immer.
- Bis die Fracht da ist, bleibt die Kiste zu. Solange niemand den Auftrag angenommen hat, kannst du ihn zurückziehen.
- Aufträge zeigt `/auction orders`. Annehmen kannst du immer nur einen. Die Zeit dafür steht dabei.
- Lande mit einem Frachter neben der Kiste, klick sie an und lade ein. Dann lande mit demselben Frachter in der Station: Der Lohn kommt von selbst.
- Die Fracht liegt nicht im Laderaum. Geht der Frachter kaputt oder packst du ihn ein, ist sie wieder in der Kiste.
- Mit `cargoBoxes`: Mit **Frachtboxen**: Den Auftrag gibst du in der Box auf. Wer ihn annimmt, holt die ganze Box mit Gravitationslaser oder Traktorstrahl. Schafft er es nicht rechtzeitig, steht sie wieder an ihrem Platz und du bekommst den Lohn zurück.

## 📦 Frachtboxen – `/cyberente help cargo_boxes` (oder `frachtbox`, `frachtboxen`)

- Frachtboxen gibt es bei Nova in der Hauptstation: klein mit 27 Plätzen, groß mit 54. Rechtsklick auf den Boden stellt sie hin, ein Klick öffnet sie. Das geht auf Welten mit einer Station.
- Nur du und deine Party könnt sie öffnen und bewegen. Zum Tragen brauchst du den **Gravitationslaser**. Explosionen machen ihr nichts.
- **In ein Schiff:** Halt die Box kurz ruhig hinten an Frachter oder Rettungsschiff, oder zieh sie mit dem Traktorstrahl hoch. In den Frachter passen vier, ins Rettungsschiff zwei kleine, ins UFO eine kleine.
- Im Laderaum siehst du alle Boxen, öffnest sie, lädst sie aus oder wählst ein Ziel. Landest du an der Station, kommt der Inhalt in das Lager des Besitzers.
- In einer Station leert **Alles ins Lager** die Box. Ist sie leer, packst du sie wieder ein.
- Alte Verladekisten werden zu großen Boxen. Lose Sachen im Laderaum kannst du nur noch herausnehmen.
- Mit `pickupOrders`: Alle deine Boxen zeigt `/auction orders`. Ist eine 24 Stunden in einem Schiff, das du nicht mehr hast, holst du sie dort zurück.
