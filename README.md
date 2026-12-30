# God Weapons (Fabric, Minecraft 1.21.11)

**Stand:** Quellprojekt, noch nie kompiliert oder im Spiel getestet.

## JAR bauen
**Ohne Installation (GitHub):** Neues Repository anlegen, den *Inhalt* dieses Ordners hochladen
(inklusive `.github`), Reiter *Actions* > *build* abwarten, unter *Artifacts* `godweapons-jar` laden.
Nimm `godweapons-1.4.0.jar` (nicht die `-sources`-Datei).

**Lokal:** JDK 21 und Gradle 9.2.1 installieren, hier `gradle build` ausführen. Ergebnis: `build/libs/`.

## Installation (Client UND Server)
1. Fabric Loader 0.18.1 oder neuer für 1.21.11
2. Fabric API 0.141.6+1.21.11 in `mods`
3. `godweapons-1.4.0.jar` in `mods`

Java 21. Für PvP muss die Gamerule aktiv sein: `/gamerule pvp true`.

## Benutzung
`/godweapons sword|axe|mace|spear|all` (ab OP-Level 2; im Singleplayer Cheats aktivieren).
Fähigkeit: **R** (änderbar unter Steuerung > God Weapons). Haupthand hat Vorrang.

## Festgelegte Werte
- Life Steal: 20 % des Nahkampfschadens, maximal 1,5 Herzen pro Sekunde
- Berserker: +2 Angriffsschaden, unter halbem Leben +4
- Time Freeze / Lightning Spear: Reichweite 32 Blöcke
- Gravity Crush: Mittelpunkt am Blickziel (max. 10 Blöcke), Radius 10
- Skyfall: WASD lenkt, Schleichen beschleunigt den Sturz
- Meteor Strike: ab 3 Blöcken Fallhöhe, 6 Schaden im Radius 4, ohne echte Explosion
- Blitz: reiner Partikeleffekt, 36 Schaden, Slowness I für 7 s (Rüstung wirkt)
- Wind Resistance: kein Rückstoß/Schaden durch fremde Windkugeln (auch Breeze)
- Angriffswerte und Eigenschaften wie Netherit-Schwert, -Axt, -Speer und Mace; passende Verzauberungen

## Neu in 1.1.0 (testen)
- [ ] Verzaubertisch und Amboss bei allen vier Waffen
- [ ] Axt deaktiviert Schilde; Mace Schmetterangriff; Speer Stoß, Sturmangriff und Lunge
- [ ] Haltung des Speer-Modells beim Sturmangriff

## Testliste im Spiel
- [ ] Alle vier Commands und `all`; als Nicht-OP erscheint die Fehlermeldung
- [ ] 3D-Modelle in Hand (1./3. Person) und Inventar richtig ausgerichtet
- [ ] Effekte kommen bei Waffe im Inventar und enden ca. 3 s nach Entfernen
- [ ] R mit zwei Waffen nutzt die Haupthand; Cooldown bleibt nach Neuverbinden
- [ ] Time Freeze gegen Mob und Spieler; ohne Ziel kein Cooldown
- [ ] Gravity Crush, Skyfall-Lenkung, Meteor Strike (keine Blockschäden), Blitz
- [ ] Windkugel mit und ohne Speer
- [ ] Alles zusätzlich zu zweit auf einem dedizierten Server

## Neu in 1.2.0
Commands: `/godweapons helmet|chestplate|leggings|boots|armor|shield|carrot|apple|totem|all`
Tasten (änderbar): G = Sonic Boom (volle Rüstung, 60 s), V = Schild-Schockwelle (30 s).

Festgelegt: Sonic Boom 10 Schaden (ignoriert Rüstung), 20 Blöcke, stoppt an Wänden. Schockwelle Radius 6,
immer 1 Herz. Absorption des Apfels hält 2 Minuten. Rüstungswerte wie Netherit.

### Testen
- [ ] +10 Herzen, Reflexion, Spinnweben, Seelensand, Doppelsprung
- [ ] Volle Rüstung: Unsichtbarkeit, Hero of the Village, Sonic Boom
- [ ] Schild: blocken, Haltung in der Hand, Regeneration, Schockwelle, Verzaubern am Amboss
- [ ] Karotte und Apfel essen (Effektzeiten); Totem in Haupt- und Nebenhand
- [ ] Alte Fähigkeiten auf R funktionieren weiterhin

## Neu in 1.4.0 (ersetzt ältere Angaben oben)
- Boots: Dash (B), 8 Blöcke, 15 s. Kein Doppelsprung mehr.
- Elytra (`/godweapons elytra`): +5 Rüstung, Raketenschub (N) im Gleitflug, 15 s.
- `/godweapons bow` und `/godweapons crossbow`, Fähigkeit auf R (40 s / 45 s).
- Apfel: Stärke III 15 s, Regeneration III 7 s. Life Steal: max. 0,5 Herzen pro Sekunde.
- Der Explosionspfeil zerstört Blöcke und trifft auch den Schützen.

### Testen
- [ ] Dash-Weite, Elytra-Gleiten und Raketenschub, Verzierungen auf Rüstung und Flügeln
- [ ] Bogen und Armbrust: Spannen, geladen halten (1. und 3. Person)
- [ ] Explosionspfeil (nur in einer Testwelt!), Laser mit Lähmung und Gift
- [ ] Verzaubern aller neuen Items
