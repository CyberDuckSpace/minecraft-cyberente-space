![CyberEnte Space](images/banner.png)

> CyberEnte Space – Paper-Plugin für Minecraft: Extra-Funktionen, die nicht in CyberEnte gehören. Für den CyberEnte-Server.

[![Release](https://img.shields.io/github/v/release/CyberDuckSpace/minecraft-cyberente-space?label=Release&style=for-the-badge)](https://github.com/CyberDuckSpace/minecraft-cyberente-space/releases/latest)
[![Build](https://img.shields.io/github/actions/workflow/status/CyberDuckSpace/minecraft-cyberente-space/ci.yaml?branch=master&label=Build&style=for-the-badge)](https://github.com/CyberDuckSpace/minecraft-cyberente-space/actions)
[![Lizenz](https://img.shields.io/github/license/CyberDuckSpace/minecraft-cyberente-space?label=Lizenz&style=for-the-badge)](LICENSE)

## 📥 Installation

[Core](https://github.com/CyberDuckSpace/minecraft-cyberente-core) lädt Space von selbst. Neu installiert ist alles aus:
`/space features` zeigt die Funktionen, `/space features enable <funktion>` schaltet sie ein.

## 📚 Mehr

[Übersicht](docs/README.md) · [Rezepte](docs/recipes.md) · [Funktionen](docs/features.md) · [Befehle](docs/commands.md) · [Konfiguration](docs/configuration.md) · [Preise](docs/economy.md) · [API für Missionen](docs/missions-api.md) · [Fahrzeuge für Entwickler](docs/vehicles.md) ·
[Hilfe für Spieler](docs/help.md) · [Wie alles zusammenhängt](https://github.com/CyberDuckSpace/minecraft-cyberente/blob/master/docs/architecture.md)

## 🧪 Selbst bauen

Mit JDK 25:

```bash
./gradlew build        # build/libs/CyberEnte-Space-paper.jar
./gradlew runServer    # Testserver zum Ausprobieren
./gradlew serverTestShards   # alle Tests, auf mehrere echte Server verteilt
./gradlew serverTestEverywhere   # dasselbe auf Paper und Folia, vor einem Release
./gradlew serverTest   # alle Tests nacheinander auf einem Server, mit -PtestFolia auf Folia
./gradlew serverTest -PtestOnly=guards,races   # nur diese Gruppen, alle stehen in SpaceServerTest
./gradlew serverTest -PtestOnly=town -PtestSeed=65,1   # Straße nach Quakenburg auf Erden mit diesen Seeds
```

## 👥 Autoren

🐤 [@CyberEnte](https://www.github.com/cyberente) · 🍪 [@KeksGauner](https://www.github.com/keksgauner)
