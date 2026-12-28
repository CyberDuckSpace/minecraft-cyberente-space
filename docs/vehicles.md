# Fahrzeuge für Entwickler

Alle Fahrzeuge (Autos, Boote, UFO, Raumschiffe) sagen auf dieselbe Weise, was sie können. Leiste, Menü, Plätze auf Bedrock und die Wörter
von `/vehicle` entstehen aus dieser Liste. Alles liegt in `vehicles/`.

| Klasse | Aufgabe |
|---|---|
| `VehicleAction` | Was es überhaupt gibt: Wort für `/vehicle`, Name und Bild |
| `VehicleTool` | Eine Aktion eines bestimmten Fahrzeugs: was sie tut, wann es sie gibt (`when`), ihr Name gerade (`labelled`), die Zahl darin |
| `ControlLayout` | Welche Taste und welcher Platz der Leiste was auslöst. Kennt kein Fahrzeug; was eins nicht kann, wird übersprungen |
| `ControlGroup` | Auto, Boot, Schiff: je eine übliche Belegung |
| `ControlChoice` | Die Belegung eines Spielers, beim Einsteigen gefragt; bisher für alle die übliche |
| `VehicleTools` | Führt alles aus, für jedes Fahrzeug gleich; bringt Hupe und Bordmenü mit |
| `VehicleBar`, `PacketBar` | Bilder über der Leiste, nur beim Client |
| `Vehicle`, `Vehicles` | Das Fahrzeug (`tools()`, `canUse(action)`, …) und alle Flotten |
| `DriverListener`, `ActionCommands`, `VehicleToolMenu` | Tasten, `/vehicle <wort>` und Menü, ohne ein Fahrzeug zu kennen |

**Hupe und Farbe** hat jedes Fahrzeug von selbst: `VehicleTools` legt die Hupe an, `/vehicle horn` und `/vehicle color` gehen über `Vehicles`.

**Neue Aktion:** Eintrag in `VehicleAction`, Text für den Namen, ein Platz in `ControlGroup`, und das Fahrzeug nennt ein `VehicleTool` dafür:

```java
VehicleTool.of(VehicleAction.ROCKET, this::count, this::fire).when(this.rockets::isEnabled)
```

**Neues Fahrzeug:** `Vehicle` und `Fleet` umsetzen, im Konstruktor `VehicleTools` mit seiner `ControlGroup` und seinen Aktionen anlegen und die Flotte in
`VehicleModule#open` anmelden.

**Leiste:** Der Client bekommt je Platz ein `ClientboundSetPlayerInventoryPacket`, das Inventar auf dem Server ändert sich nie. Paper hat dafür keine
Methode, deshalb sucht `PacketBar` das Paket beim Start; findet es keins, stehen die Namen als Text in der Actionbar. Der Server schickt bei
Änderungen das echte Item, darum kommen die Bilder jede Sekunde neu. Auf Java sind sie Papier mit fremdem Aussehen, sonst würde der Client
einen Block setzen. Fallen lassen und Klicks auf ein Bild bricht `DriverListener` ab.

**Bedrock:** Nur ein Wechsel des Platzes kommt sicher an. Dort wirkt ein Tipp sofort, der Fahrer bleibt auf dem leeren ersten Platz.

**`DriverGrip`:** Java meldet Rechtsklicks mit leerer Hand nicht, darum ist um den Fahrer etwas zum Klicken, außer mit dem eigenen Item in der Hand.

**Mit Absicht nicht vereinheitlicht:** Licht (geht von selbst an), Rammen und Schwimmen, das Menü von `/vehicle` in Autos und Booten (Modell, Farbe,
Hupe) und `ShipAbility`, also was nur Raumschiffe brauchen, etwa Laderaum, Boxen und Reisen.

## Waffen

Wer wo getroffen werden darf, steht nur in `combat/HitRules`. Jede Waffe fragt `canHit(angreifer, ziel)` und verletzt mit `HitRules.hurt`, dann
gelten PvP der Welt, andere Plugins und die Party von selbst. Angreifen kann jedes Lebewesen, auch eine Wache.
Einen Strahl bis zum ersten Block oder Ziel liefert `combat/RegionRay`, er endet an der Region. Die Regeln für Spieler: [Raketen und Laser](features.md#raketen-und-laser-des-jägers).
