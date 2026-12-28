# Fahrzeuge für Entwickler

Alle Fahrzeuge (Autos, Boote, UFO, Raumschiffe) sagen auf dieselbe Weise, was sie können. Leiste, Menü, Plätze auf Bedrock und die Wörter
von `/vehicle` entstehen aus dieser Liste. Alles liegt in `vehicles/`.

| Klasse | Aufgabe |
|---|---|
| `VehicleAction` | Was es überhaupt gibt: Wort für `/vehicle`, Name, Symbol und Platz auf Bedrock (`VehicleSlot`) |
| `VehicleTool` | Eine Aktion eines bestimmten Fahrzeugs: was sie tut, wann es sie gibt (`when`), die Zahl im Namen |
| `VehicleControls` | Welche Taste (`VehicleKey`) oder welcher Platz der Leiste was auslöst |
| `VehicleTools` | Führt das aus, für jedes Fahrzeug gleich; bringt die Hupe mit |
| `Vehicle` | Das Fahrzeug: `tools()`, `canUse(action)`, `setColor`, `setHorn` |
| `Vehicles` | Alle Flotten: wer fährt gerade was |
| `DriverListener`, `ActionCommands`, `VehicleToolMenu` | Tasten, `/vehicle <wort>` und Menü, ohne ein Fahrzeug zu kennen |

**Hupe und Farbe** hat jedes Fahrzeug von selbst: `VehicleTools` legt die Hupe an, `/vehicle horn` und `/vehicle color` gehen über `Vehicles`.

**Neue Aktion:** Eintrag in `VehicleAction`, Text für den Namen, und das Fahrzeug nennt ein `VehicleTool` dafür. Beispiel Rakete:

```java
VehicleTool.of(VehicleAction.ROCKET, this::count, this::fire).when(this.rockets::isEnabled)
```

**Neues Fahrzeug:** `Vehicle` und `Fleet` umsetzen, im Konstruktor `VehicleTools` mit seinen `VehicleControls` anlegen und die Flotte in
`VehicleModule#open` anmelden.

- `VehicleControls.byKeys`: Der Fahrer behält seine Leiste. Die Hupe nimmt die erste freie Taste, Leertaste vor F.
- `VehicleControls.byHotbar`: Die Leiste wählt das Werkzeug, Rechtsklick benutzt es, die Hupe ist das letzte.

Auf Bedrock kommt nur ein Wechsel des Platzes sicher an. Dort wirkt ein Tipp auf den Platz aus `VehicleSlot` sofort.

Eine eigene Tastenwahl je Spieler kann später `VehicleControls` ersetzen, sonst muss sich dafür nichts ändern.

**Mit Absicht nicht vereinheitlicht:** Licht (geht von selbst an), Rammen und Schwimmen, das Menü von `/vehicle` in Autos und Booten (Modell, Farbe,
Hupe) und `ShipAbility`, also was nur Raumschiffe brauchen, etwa Laderaum, Boxen und Reisen.

## Waffen

Wer wo getroffen werden darf, steht nur in `combat/HitRules`. Jede Waffe fragt `canHit(angreifer, ziel)` und verletzt mit `HitRules.hurt`, dann
gelten PvP der Welt, andere Plugins und die Party von selbst. Angreifen kann jedes Lebewesen, auch eine Wache.
Einen Strahl bis zum ersten Block oder Ziel liefert `combat/RegionRay`, er endet an der Region. Die Regeln für Spieler: [Raketen und Laser](features.md#raketen-und-laser-des-jägers).
