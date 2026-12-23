# DoomHeroes (Paper 1.21.11)

Heldenprotokoll im DOOM-Design mit 8 Helden: **Thor, Loki, Spider-Man, Captain America, Falcon, Doctor Strange, Scarlet Witch, Cyclops**.

## Befehl (nur OP)
| Befehl | Wirkung |
|---|---|
| `/hero` | Menü öffnen (Alias: `/doom`) |
| `/hero <held> [Spieler] [einstellung=wert ...]` | Held vergeben, z. B. `/hero thor Steve bolts=5` |
| `/hero off [Spieler]` | Kräfte entfernen |
| `/hero items [Spieler]` | Ausrüstung neu geben |
| `/hero status [Spieler]` | Einstellungen anzeigen |
| `/hero reload` | config.yml neu laden |

Helden-Namen: thor, loki, spiderman, captain, falcon, strange, scarlet, cyclops (Schreibfehler wie `cycops` oder `scarlett` werden erkannt).
Nur Spieler mit der Berechtigung `doom.admin` (Standard: OP) dürfen `/hero` benutzen.

## Bedienung
- **Taste F**: Kraft 1
- **Schleichen + F**: Kraft 2
- Rechtsklick mit der Ausrüstung löst dieselben Kräfte aus.

| Held | F | Schleichen + F |
|---|---|---|
| Thor | Donnerschlag | Sturmflug |
| Loki | Blink | Chaos-Magie |
| Spider-Man | Netz-Schwung | Netz-Falle |
| Captain America | Schildwurf | Schildwall |
| Falcon | Boost-Flug | Redwing-Schlag |
| Doctor Strange | Sling-Ring-Portal | Zeitstein |
| Scarlet Witch | Chaos-Strahl | Realitätsverzerrung |
| Cyclops | Optischer Strahl | Voller Strahl |

Über dem Spielernamen schwebt der Heldenname. Einstellungen: `plugins/DoomHeroes/config.yml`.

## Bauen
`mvn package` (Java 21) oder per GitHub Actions (`.github/workflows/build.yml`). Ergebnis: `target/DoomHeroes.jar`.

## Resource Pack
Der Ordner `resourcepack/` enthält das Pack (eigene Item-Texturen, Namespace `doomheroes`). Jedes Item nutzt das Item-Modell `doomheroes:<held>`.
Eigene Texturen: PNG-Dateien in `resourcepack/assets/doomheroes/textures/item/` ersetzen (gleicher Dateiname), neu zippen (pack.mcmeta muss im obersten Ordner der ZIP liegen).
