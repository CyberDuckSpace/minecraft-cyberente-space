![CyberEnte Space](images/banner.png)

> CyberEnte Space – Paper-Plugin für Minecraft: Extra-Funktionen, die nicht in CyberEnte gehören. Für den CyberEnte-Server.

[![Release](https://img.shields.io/github/v/release/keksgauner/minecraft-cyberente-space?label=Release&style=for-the-badge)](https://github.com/keksgauner/minecraft-cyberente-space/releases/latest)
[![Build](https://img.shields.io/github/actions/workflow/status/keksgauner/minecraft-cyberente-space/ci.yaml?branch=master&label=Build&style=for-the-badge)](https://github.com/keksgauner/minecraft-cyberente-space/actions)
[![Lizenz](https://img.shields.io/github/license/keksgauner/minecraft-cyberente-space?label=Lizenz&style=for-the-badge)](LICENSE)

## 📥 Installation

[Core](https://github.com/keksgauner/minecraft-cyberente-core) lädt Space von selbst. Neu installiert ist alles aus:
`/space` zeigt die Funktionen, `/space enable <funktion>` schaltet sie ein.

## 🔨 Rezepte

<img src="docs/images/recipes/ufo.svg" alt="Rezept: UFO" width="400">
<img src="docs/images/recipes/ship_scout.svg" alt="Rezept: Späher" width="400">
<img src="docs/images/recipes/ship_rescue.svg" alt="Rezept: Rettungsschiff" width="400">
<img src="docs/images/recipes/ship_freighter.svg" alt="Rezept: Frachter" width="400">
<img src="docs/images/recipes/ship_fighter.svg" alt="Rezept: Jäger" width="400">
<img src="docs/images/recipes/moon_laser.svg" alt="Rezept: Abwehr-Laser" width="400">
<img src="docs/images/recipes/suit.svg" alt="Rezept: Raumanzug" width="400">
<img src="docs/images/recipes/vehicle_classic.svg" alt="Rezept: Klassisches Auto" width="400">
<img src="docs/images/recipes/vehicle_sports.svg" alt="Rezept: Sportwagen" width="400">
<img src="docs/images/recipes/vehicle_sedan.svg" alt="Rezept: Limousine" width="400">
<img src="docs/images/recipes/vehicle_compact.svg" alt="Rezept: Kleinwagen" width="400">
<img src="docs/images/recipes/vehicle_van.svg" alt="Rezept: Bus" width="400">
<img src="docs/images/recipes/vehicle_rover.svg" alt="Rezept: Raumauto" width="400">
<img src="docs/images/recipes/vehicle_battle.svg" alt="Rezept: Kampfauto" width="400">
<img src="docs/images/recipes/vehicle_speedboat.svg" alt="Rezept: Rennboot" width="400">
<img src="docs/images/recipes/vehicle_motorboat.svg" alt="Rezept: Motorboot" width="400">
<img src="docs/images/recipes/vehicle_fishingboat.svg" alt="Rezept: Fischerboot" width="400">

Einzelheiten: [Funktionen](docs/features.md#-rezepte)

## 📚 Mehr

[Funktionen](docs/features.md) · [Befehle](docs/commands.md) · [Konfiguration](docs/configuration.md) ·
[Hilfe für Spieler](docs/help.md) · [Wie alles zusammenhängt](https://github.com/keksgauner/minecraft-cyberente/blob/master/docs/architecture.md)

## 🧪 Selbst bauen

Mit JDK 25:

```bash
./gradlew build        # build/libs/CyberEnte-Space-paper.jar
./gradlew runServer    # Testserver zum Ausprobieren
./gradlew serverTest   # automatische Tests auf einem echten Server
```

## 👥 Autoren

🐤 [@CyberEnte](https://www.github.com/cyberente) · 🍪 [@KeksGauner](https://www.github.com/keksgauner)
