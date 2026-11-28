# Konfiguration

`plugins/IlluniumCustom/config.yml` wird beim ersten Start aus der mitgelieferten Vorlage angelegt. Änderungen gelten **nach Neustart** (kein Hot-Reload). Ungültige Werte, unbekannte Module oder eine fehlerhafte Staff-Liste verhindern den Start des ganzen Plugins mit einer präzisen Meldung im Log; es werden keine Daten gelöscht. Secrets gehören nicht in diese Datei, das MVP braucht keine.

```yaml
modules:                      # <modul>: true|false; fehlende Module sind aktiv
  recipes: true
  groups: true
  marriage: true
  playtime: true
  whitelistguard: true
  whiteliststaging: true
  sit: true
  vanish: true
  spawn: true
  leaderboard: true
  emotes: true
  playtimecolors: true
  beacons: true
  afk: true
  displayframes: true
  recap: true
  history: true

recipes:
  discover-on-join: true      # eigene Rezepte im Vanilla-Rezeptbuch freischalten (v1.6)
  woodcutting-enabled: true   # Holz im Steinschneider (v1.6)

storage:
  filename: data.db           # SQLite-Datei im Pluginordner, nur einfacher Dateiname

groups:
  gec:
    enabled: true
    min-members: 4            # In v1.4 genau 4
    slots: 27                # In v1.4 genau 27
  chat:
    enabled: true
    message-max-length: 256  # Ganzzahl 1..256 Unicode-Codepoints
    cooldown-seconds: 1       # Ganzzahl 0..10; 0 deaktiviert

marriage:
  offline-symbol: "💔"         # Tablist-Zeichen bei offline Partner, nicht leer; Fallback z. B. "✕❤"

whitelistguard:
  check-interval-seconds: 30  # 5..3600
  staff:                      # geschützte Server-Staff-Accounts (keine Gruppen-Mods)
    - {uuid: "069a79f4-44e9-4726-a5be-fca90e38aaf5", name: "Notch"}

vanish:
  auto-vanish-default: true
  auto-vanish-overrides:
    "11111111-1111-4111-8111-111111111111": false # Platzhalter: eigener Survival-Admin

leaderboard:
  cache-seconds: 60           # 30..3600 Sekunden nach abgeschlossenem Snapshot

emotes:
  enabled-in-public-chat: true
  enabled-in-group-chat: true
  tab-completion: true
  aliases:                    # alias: Zeichen; fehlt der Abschnitt, gelten die zehn Standard-Aliase
    skull: "💀"
    heart: "❤"

playtimecolors:
  tiers:                      # genau 10 Einträge, fehlt der Abschnitt, gilt die Standardtabelle
    - {hours: 0, color: GRAY}
    - {hours: 10, color: WHITE}
    # ... bis {hours: 2000, color: YELLOW}

beacons:
  allow-covered-effects: true
  beam-toggle-enabled: false  # muss false sein (B1 blockiert)
  effect-refresh-ticks: 80    # 20..200
```

| Schlüssel | Standard | Regel |
| --- | --- | --- |
| `modules.<id>` | `true` | nur bekannte Module, nur `true`/`false`. Ein deaktiviertes Modul behält seine Daten in `data.db`. |
| `vanish.auto-vanish-default` | `true` | nur Boolean; automatisches Verbergen ausschließlich für Vanilla-OPs |
| `vanish.auto-vanish-overrides` | `{}` | kanonische UUID mit Bindestrichen → Boolean; Namen, Strings wie `"false"` und ungültige UUIDs verhindern den Start |
| `leaderboard.cache-seconds` | `60` | Ganzzahl 30–3600; alte Snapshots bleiben während der nächsten Berechnung verfügbar |
| `storage.filename` | `data.db` | `^[A-Za-z0-9_-][A-Za-z0-9._-]*$`, liegt immer im Pluginordner |
| `marriage.offline-symbol` | `💔` | nicht leer; falls der Vanilla-Font `💔` nicht darstellt, `"✕❤"` setzen |
| `whitelistguard.check-interval-seconds` | `30` | 5–3600; Prüfung ohne Netzwerkzugriff |
| `emotes.enabled-in-public-chat` · `enabled-in-group-chat` · `tab-completion` | `true` | nur Boolean |
| `emotes.aliases` | zehn Standard-Aliase | Abschnitt `alias: "Zeichen"`; Alias 1–32 Zeichen `a-z 0-9 _ + -` (case-insensitiv, keine Duplikate), Zeichen 1–8 sichtbare Codepoints ohne `:`, `§`, Steuer- oder Bidi-Zeichen (ZWJ für Emoji-Folgen erlaubt); höchstens 64 Aliase |
| `playtimecolors.tiers` | Tabelle aus `commands.md` | Liste mit **genau 10** `{hours, color}`; `hours` Ganzzahl ≥ 0, erster Eintrag 0, streng aufsteigend; `color` einer der 16 Minecraft-Farbnamen (case-insensitiv, kein Hex: Team-Namensfarben kennen nur diese) |
| `beacons.allow-covered-effects` | `true` | nur Boolean; `false` = nur Vanilla-Verhalten, Eigentümer und `/beacon info` bleiben |
| `beacons.beam-toggle-enabled` | `false` | nur `false`; `true` bricht den Start ab, weil die Strahlsteuerung technisch nicht umsetzbar ist |
| `beacons.effect-refresh-ticks` | `80` | Ganzzahl 20–200 (kürzeste Vanilla-Wirkung dauert 220 Ticks) |
| `whitelistguard.staff` | `[]` | Liste von `{uuid, name}`. `uuid` mit Bindestrichen, Version 4 (Mojang-Account, keine Offline-UUID), keine Duplikate; `name` 1–16 Zeichen `A-Z a-z 0-9 _`. |

`spawn` hat keine eigenen Schlüssel: Warmup 10 s, Cooldown 60 min und Combat-Tag 30 s sind feste Produktwerte aus Patch v1.2; Cooldowns liegen pro UUID in `data.db`, nicht in der Config.

## Staff-Einträge

- UUID und aktuellen Namen z. B. aus der `whitelist.json` übernehmen, nachdem der Account per `/whitelist add <Name>` eingetragen wurde, oder aus `usercache.json` nach einem Join.
- Pro Start prüft das Plugin jeden Eintrag einmal bei Mojang (UUID muss existieren und aktuell den konfigurierten Namen tragen, Groß-/Kleinschreibung egal). Nur geprüfte Einträge werden geschützt, d. h. nach einem `/whitelist remove` innerhalb eines Prüfintervalls wieder eingetragen.
- Log-Meldungen: `Staff <name> (<uuid>) verified and protected` (OK), `could not be resolved` (UUID unbekannt oder Mojang nicht erreichbar → bis zum nächsten Neustart ungeschützt), `belongs to '<x>', not '<name>'` (Namenswechsel oder Tippfehler → Config korrigieren). Bestehende Whitelist-Einträge bleiben in jedem Fall unverändert.
- Vom Guard eingetragene Accounts erscheinen in `whitelist.json` ggf. mit leerem Namen, bis sie einmal gejoint sind; `/whitelist remove <Name>` funktioniert trotzdem.

## `server.properties` (Betriebsbasis)

```properties
online-mode=true
white-list=true
enforce-whitelist=true
```

`white-list` und `enforce-whitelist` setzt der Guard beim Start und zyklisch wieder auf `true` (Warnung im Log, persistiert in `server.properties`). `online-mode=false` kann er nicht ändern und meldet es bei jedem Start als `ERROR`.

## Patch v1.3

Die UUIDs im Beispiel sind Platzhalter. Für einen sichtbaren Survival-Admin die echte Minecraft-Java-UUID auf `false` setzen und den Server vollständig neu starten. Ohne diese neuen Schlüssel bleibt jeder OP automatisch verborgen. Das beeinflusst nur den nächsten Join, keine manuelle Vanish-Entscheidung während der Sitzung und keine OP-Berechtigung. Nicht-OPs werden nie automatisch verborgen. Alle OPs bleiben aus öffentlichen Leaderboards ausgeschlossen, auch sichtbare Survival-Admins.

`leaderboard` hat stets zehn Zeilen pro Seite und keinen OP-Teilnahme-Schalter. Ohne `playtime` bleibt nur diese Kategorie nicht verfügbar. Mit `modules.leaderboard: false` werden weder Commands noch Listener/Snapshots aktiviert; persistente Zähler bleiben erhalten. Bei `modules.whiteliststaging: false` bleiben sowohl SQLite-Vormerkungen als auch vorhandene native Freigaben unverändert. Staging hat keine zusätzlichen Konfigurationswerte.

## Patch v1.4

Alle neuen Werte sind optional; fehlende Abschnitte verwenden die obigen Defaults. `groups.gec.enabled` und `groups.chat.enabled` akzeptieren ausschließlich Booleans und registrieren bei `false` den jeweiligen Command/Listener nicht. `modules.groups: false` deaktiviert auch beide Features. Gespeicherte Kisten bleiben erhalten; gefüllte Kisten verhindern auch bei deaktiviertem Kistenfeature eine Gruppenauflösung. Zum Leeren das Feature wieder aktivieren.

`min-members` muss genau **4**, `slots` genau **27** sein; andere Werte werden beim Start abgewiesen. Chatlänge 1–256 und Cooldown 0–10 sind Ganzzahlen, Zahlen als Strings werden nicht akzeptiert. Ein ungültiger Wert bricht den Pluginstart ab. Das feste Leaderboard-Farbschema hat keine zusätzliche Einstellung; `leaderboard.cache-seconds` bleibt unverändert.

## Patch v1.5

Alle neuen Abschnitte sind optional; eine v1.4-Config ohne sie startet mit den Defaults (geprüft). Ungültige Aliase, Farben, Schwellen, Booleans als Strings oder `beacons.beam-toggle-enabled: true` brechen den Pluginstart mit präziser Meldung ab. `modules.playtimecolors: true` bei `modules.playtime: false` startet mit Warnung ohne Namensfarben (kein Fallback auf Vanilla-Spielzeit). Für Rückkehr zu v1.4 die alte `config.yml` verwenden: v1.4 lehnt die neuen `modules`-Schlüssel als unbekannt ab.

## Patch v1.6

```yaml
afk:
  automatic: true             # false: nur /afk
  idle-seconds: 300           # 30..86400

history:
  launch-date: ''             # 'JJJJ-MM-TT' = echter Projektstart; leer: "Projektstart nicht hinterlegt"

recap:
  timezone: Europe/Berlin     # Stichtage in realer Ortszeit inkl. Sommer-/Winterzeit
  daily: '23:30'              # Uhrzeiten in Anführungszeichen, nur volle oder halbe Stunde
  weekly-day: SUNDAY
  weekly: '22:00'
  monthly: '18:00'            # immer am letzten Kalendertag
  broadcast-missed: false     # true: neuesten nachgetragenen Recap je Art ankündigen
  include-visible-survival-ops: false
  excluded-uuids: []          # Test-/Staff-Accounts, z. B. ['069a79f4-44e9-4726-a5be-fca90e38aaf5']
```

Alle Abschnitte sind optional; eine v1.5-Config ohne sie startet mit diesen Defaults (fehlende Module sind aktiv). Ungültige Werte brechen den Start mit präziser Meldung ab: Booleans als Strings, `idle-seconds` außerhalb 30..86400, unquotierte Uhrzeiten (YAML liest `23:30` sonst als Zahl), Minuten außer `:00`/`:30`, unbekannte Zeitzone oder eine, deren Offset nicht auf halbe Stunden fällt, unbekannter Wochentag, keine UUID in `excluded-uuids`, `launch-date` nicht ISO. Die Erfassung arbeitet in 30-Minuten-Buckets, daher die Halbstunden-Regel.

`excluded-uuids` gilt ab dem Eintragen für neue Erfassung und für die Community-Zählung in `/history`; bereits archivierte Recaps bleiben unverändert. Vor dem produktiven Start Testaccounts eintragen. `history` liest Zeitzone und Ausschlüsse auch bei `modules.recap: false` aus dem `recap`-Abschnitt. `displayframes: false` registriert das Rahmenrezept nicht; vorhandene Rahmen bleiben markiert. Für Rückkehr zu v1.5 die alte `config.yml` verwenden: v1.5 lehnt die neuen `modules`-Schlüssel ab.
