# Changelog

## Unreleased — Patch v1.6

Schema **v6** (additive Migration `V6__recaps_history.sql`), keine neuen Abhängigkeiten. Produktvertrag: [`docs/plans/Patch_v1.6_MVP.md`](./docs/plans/Patch_v1.6_MVP.md).

- Recaps (`recap`): Daily 23:30, Weekly Sonntag 22:00, Monthly letzter Kalendertag 18:00 (`Europe/Berlin`, Sommer-/Winterzeit), halb-offene lückenlose Zeiträume je Art. Erfassung pro Spieler in 30-Minuten-Buckets (Online-Zeit, platziert, abgebaut, Mob-Kills, Zaubertisch-Vorgänge, zu Fuß, Elytra, Angelfänge, Totems, `/spawn`-Erfolge, Tode); nur sichtbare Survival/Adventure-Spieler, OPs und `excluded-uuids` standardmäßig ausgeschlossen. Unveränderliches Archiv (SQL-Trigger), Broadcast nur nach Speicherung und nur einmal; verpasste Stichtage werden „nachgetragen“ archiviert. `/recap [daily|weekly|monthly] [JJJJ-MM-TT] [Seite]`. Keine Diamant-/Ancient-Debris-, PvP- oder Belohnungskategorien.
- Chronik (`history`): `/history`, `/history records`, `/history milestones` — Projektstart (`history.launch-date`), Weltalter, Community, Gesamtsummen ab v1.6, Rekordtage, einmalige kosmetische Meilensteine, Links auf die letzten Recaps; historische `/playtime`-Summe separat gekennzeichnet. Fehlende Historie heißt „noch nicht erfasst“.
- AFK (`afk`): `/afk` und automatisch nach 300 s ohne echte Eingabe; nur der Tablist-Name wird dunkelgrau/kursiv (`AppearanceService.setAfk`), Nametag, Gruppen-Tag und Herz bleiben. Passive Bewegung beendet AFK nicht. Keine Broadcasts, kein Einfluss auf `/playtime`.
- Rezeptbuch: alle eigenen Crafting-/Ofenrezepte werden beim Join freigeschaltet (`recipes.discover-on-join`).
- Holz im Steinschneider (`recipes.woodcutting-enabled`): Treppen, Stufen, Zäune, Planken und Entrinden für jede Holzfamilie des Builds (inkl. Nether, Bambus, Cherry, Pale Oak); Bambusblock → 8 Bambus. Keine Holzart-Umwandlung, kein Rückweg zu Stämmen.
- Unsichtbare Displayrahmen (`displayframes`): Itemrahmen + Glasscheibe → „Unsichtbarer Itemrahmen“ (PDC-Marker), sichtbar solange leer; Abbau gibt den Spezialrahmen genau einmal zurück. Glow-Umwandlung und Autocrafter-Nutzung gesperrt.
- Rezepte werden gebündelt registriert/entfernt (ein Resend statt ~200).
- Drittes Opt-in-Prüfplugin `v16ProbeJar`.

## Unreleased — Patch v1.5

Schema unverändert (**v5**), keine neuen Abhängigkeiten. Plan: [`docs/plans/Patch_v1.5_Implementation_Plan.md`](./docs/plans/Patch_v1.5_Implementation_Plan.md). Die Planungsdokumente liegen jetzt unter `docs/plans/`.

- Beacons (`beacons`): Verdeckte Beacons mit gültiger Pyramide geben die im Vanilla-Menü bezahlte Auswahl mit Vanilla-Stufe, -Reichweite, -Dauer und Stufe-II-Regel; das Menü arbeitet unter Dach mit der echten Stufe. Eigentümer (UUID des Platzierers) im Beacon, `/beacon info`, Admin-Recovery `/ic beacon setowner` mit Audit-Log.
- **B1 blockiert:** Strahl bei freiem Himmel ausblenden ist mit Vanilla-Clients nicht möglich (Client berechnet den Strahl selbst); kein `/beacon beam`, `beacons.beam-toggle-enabled` nur `false`.
- Chat-Emotes (`emotes`): zehn konfigurierbare `:alias:` im öffentlichen Chat und in `/g`, case-insensitiv, ohne Rekursion oder Formatinterpretation; Tab-Completion per Paper-Chat-Completions bzw. `/g`-Vorschlägen. Signierte Nachricht bleibt erhalten, nur geänderte Nachrichten bekommen neuen Anzeigeinhalt.
- Spielzeit-Namensfarben (`playtimecolors`): zehn feste Stufen von 0 h (grau) bis 2.000 h (gelb) aus der bestehenden `/playtime`-Zeit, über dem Kopf und in der Tablist; Gruppen-Tag und Marriage-Herz unverändert, verborgene Spieler ohne Farbe. `AppearanceService` bleibt einziger Renderer (`setNameColor`).
- Rezepte: Tuff (2 Basalt + 2 Kies → 4), Cinnabar (4 Sulfur + roter Farbstoff → 4), Calcit (2 Stein + 2 Knochenmehl → 2), Bruchtiefenschiefer (2 Bruchstein + 2 Basalt → 4, Menge laut Plan-Annahme) und Ofen Farn → toter Busch (200 Ticks, 0 XP).
- Zweites Opt-in-Prüfplugin `v15ProbeJar`; Build-Task für Prüfplugins vereinheitlicht. Automatisierte und isolierte Paper-Prüfungen sind dokumentiert; Client-E2E und Produktionsfreigabe offen.

## Unreleased — Patch v1.4

Schema **v5**, additiv auf v4: `V5__group_chests.sql`. Keine neuen Abhängigkeiten. Plan: `Patch_v1.4_Implementation_Plan.md`.

- `/gec`: eine gemeinsame 27-Slot-Kiste pro Gruppen-ID für alle Rollen ab vier eingetragenen Mitgliedern. Unter vier bleiben gefüllte Kisten zur Entnahme zugänglich; leere sind gesperrt.
- Versionierte Paper-NBT-Snapshots mit Revisionen, gemeinsamem Live-Inventar, dedupliziertem Laden, Checkpoints nach Änderungen und finalem Flush beim Schließen/Stop. Beschädigte Daten und Speicherfehler sperren den Zugriff.
- Gruppen-Lifecycle schließt entfernte Mitglieder aus offenen Kisten aus. Normales und Admin-Disband benötigen eine leere, geschlossene, bestätigte Kiste; SQL-Trigger schützt zusätzlich vor dem Löschen gefüllter Kisten.
- `/g <Nachricht>`: privater, flüchtiger Chat an aktuelle Online-Mitglieder, Gruppenfarbe, maximal 256 Unicode-Codepoints, standardmäßig eine Sekunde Cooldown pro Sender; Vanish-Sender werden abgewiesen.
- Leaderboards erhalten farbige Kategorien, Gold/Silber/Bronze, hervorgehobene Werte und klickbare Seitenwechsel. Statistikberechnung, Filter, Gleichstände und Cache bleiben erhalten.
- Strikte, kompatible Defaults unter `groups.gec` und `groups.chat`; separate Feature-Schalter. Automatisierte Tests und isolierte Paper-Prüfungen sind dokumentiert; echte Client-E2E und Produktionsfreigabe bleiben offen.

## Unreleased — Patch v1.3

Schema **v4**, additiv auf v2: `V3__leaderboards.sql`, `V4__whitelist_staging.sql`. Keine neuen Abhängigkeiten. Plan: `Patch_v1.3_Implementation_Plan.md`.

- `/leaderboard` und `/lb`: elf Survival-Kategorien, zehn Einträge pro Seite, eigene Platzierung, Wettbewerbsränge bei Gleichstand und Offline-Historie. Aktuelle OP-UUIDs werden immer ausgeschlossen, unabhängig von Auto-Vanish.
- Vanilla-Statistiken werden in kleinen Main-Thread-Schritten gelesen, reine Zahlen auf einem Worker sortiert; Playtime nutzt die bestehende Messung mit Bulk-Read und laufenden Sessions.
- Eigene persistente Zähler für Platzierungen, echte Totem-Rettungen, erfolgreiche Spawn-Teleports (Session-ID dedupliziert) und das seit v1.3 beobachtete höchste XP-Level; DB-Fehler puffern und wiederholen.
- `/ic whitelist stage|unstage|staged|preview|launch|status|retry`: asynchron verifizierte Java-Profile zunächst nur in SQLite. Expliziter Launch friert die Liste ein, nutzt die native Whitelist und bestätigt UUID plus nichtleeren Namen. Persistierte Claims und Recovery schützen vor Dopplungen; bereits angewendete Accounts werden nach manueller Entfernung nicht erneut freigegeben.
- `vanish.auto-vanish-default` (weiterhin `true`) und strikte UUID/Boolean-Overrides erlauben sichtbare OP-Joins; manuelle Vanish-Commands bleiben erhalten.
- Betriebsdokumentation enthält Launch-Checkliste, konsistente Sicherung inklusive `ops.json`, Rollback und offene Client-Abnahme. Kein produktiver Rollout.

## Unreleased — Patch v1.2

Schema **v2** (neue additive Migration `V2__spawn_cooldowns.sql`), keine neuen Abhängigkeiten. Plan: `Patch_v1.2_Implementation_Plan.md`. Ersetzt nur die v1.1-Spawn-Regeln.

- Spawn: `/spawn` teleportiert erst nach **10 s** Warmup; Positionsänderung, wirksamer Schaden, fremder Teleport, Weltwechsel, Tod oder Quit brechen ohne Cooldown ab.
- Spawn: **60 min** Cooldown pro Spieler, erst nach erfolgreichem Teleport; in SQLite gespeichert, übersteht Neustarts.
- Spawn: PvP-Treffer (Nahkampf oder per Paper zugeordnetes Projektil) sperren `/spawn` für Angreifer und Opfer **30 s**; jeder Treffer erneuert. Flüchtig, kein Combat-Log-Schutz, keine Monster-Nähe-Prüfung.

## Unreleased — Patch v1.1

Additiv zu 0.1.0-rc.1, Schema unverändert (v1), keine neuen Abhängigkeiten. Plan: `Patch_v1.1_Implementation_Plan.md`.

- Groups: `/group color` akzeptiert zusätzlich `#RRGGBB`; bestehende Farbnamen bleiben gültig.
- Sit: neu gedrückte W/A/S/D-, Sprung-, Sneak- oder Sprint-Taste steht sofort auf, ohne Rücksetzen auf den Sitzpunkt.
- Marriage: Herzpartikel, wenn beide Partner sneaken (gleiche Welt, ≤ 3 Blöcke); verborgene Partner gelten als offline.
- Vanish (neu, `modules.vanish`): Vanilla-OPs joinen verborgen, `/unvanish` · `/vanish`; Core-`VisibilityService` für andere Module.
- Spawn (neu, `modules.spawn`): `/spawn` zum Welt-Spawn aus `/setworldspawn`, mit Standplatzprüfung.
- Difficulty: kein Modul; Vanilla `/difficulty` persistiert nachweislich (pro Welt), dokumentiert.

## 0.1.0-rc.1 — 21.10.2026

Erster Release Candidate des MVP für Paper 26.3 (Build 207), Java 25. Schema v1.

- Core: modulare Registry, validierte Config, SQLite mit Migrationen auf eigenem Thread, UUID-basierte Identitäten, `/ic status`.
- Recipes: `1 × Quartz-Block → 4 × Nether Quartz` (shapeless).
- Groups: Gruppen mit Name, Tag, Farbe, Rollen Leader/Mod/Member, Einladungen (5 min), Bestätigungen (30 s), Admin-Recovery `/ic group`.
- Marriage: Antrag/Annahme/Ablehnung/Scheidung, höchstens eine Ehe pro UUID.
- Appearance: Gruppen-Tag über dem Kopf und in der Tablist, Marriage-Herz in der Tablist für alle Zuschauer.
- Playtime: `/playtime [player]`, Checkpoint alle 60 s, Quit- und Shutdown-Flush.
- Whitelist Guard: native Whitelist und Enforcement bleiben an, Mojang-verifizierte Staff-Accounts werden wieder eingetragen.
- Sit: `/sit`, `/unsit` mit nicht persistenten, markierten Sitz-Entities und Orphan-Cleanup.
- CI: Build, Tests, SHA-256 und `build-info.txt` als Artefakt; rollendes Pre-Release `latest`.

Offen vor der Produktionsfreigabe: Gameplay-Abnahme mit Vanilla-Clients (siehe `docs/operations.md`).
