# LinkDoors

Ein Fabric-Mod fuer Minecraft 1.21.1.

## Idee
LinkDoors verbindet immer genau zwei Tueren als Paar. Beim Oeffnen wird die Gegentuer geoeffnet. Beim Durchgehen mit kurzem Portal-Delay wirst du zur anderen Tuer teleportiert.

## Features
- Eigene `Link Door` mit Dark-Oak-Optik
- Hard Pairing ueber `pair_id` im Item (beide Tueren aus demselben Craft gehoeren zusammen)
- Paar funktioniert auch nach Splitten/Weitergeben des 2er-Stacks
- Portal-Partikel an aktiven, offenen LinkDoors
- Delay beim Durchgang (aktuell 25 Ticks)
- Wenn eine Tuer abgebaut wird, wird die Verknuepfung entfernt

## Crafting-Rezept
Ergebnis: `2x linkdoors:link_door`

Pattern:

```text
OOO
PEP
OOO
```

Zutaten:
- `O` = `minecraft:dark_oak_planks`
- `P` = `minecraft:obsidian`
- `E` = `minecraft:ender_pearl`

## Wichtige Pairing-Regel
- Fuer ein funktionierendes Paar muessen beide Tueren aus demselben gecrafteten 2er-Stack stammen.
- Der Stack darf gesplittet oder an andere Spieler weitergegeben werden, die `pair_id` bleibt erhalten.

## Test-Kommandos
Item geben:

```mcfunction
/give @p linkdoors:link_door 2
```

Rezepte neu laden:

```mcfunction
/reload
```

## Nutzung
1. Zwei LinkDoors aus demselben Paar platzieren.
2. Eine Tuer oeffnen (die Gegentuer geht auch auf).
3. In die offene Tuer gehen und kurz warten (Portal-Delay).
4. Teleport zur Gegentuer.

## Dev
Build:

```bash
./gradlew build
```

Client starten:

```bash
./gradlew runClient
```
