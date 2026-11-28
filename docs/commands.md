# Commands und Verhalten

Alle Spieler-Commands benötigen `illuniumcustom.use` (Standard: jeder), alle `/ic`-Commands `illuniumcustom.admin` (Standard: OP). Gruppenrollen sind **keine** Bukkit-Permissions. Alle Commands haben Tab-Completion; Regelverstöße werden mit konkreter Fehlermeldung abgelehnt, ohne etwas zu ändern.

## Admin (`/illuniumcustom`, Alias `/ic`)

| Command | Effekt |
| --- | --- |
| `/ic status` | Version, Schema-Version, aktive Module |
| `/ic group inspect <group>` | gespeicherten Zustand und Leader-Invariante prüfen |
| `/ic group setleader <group> <player>` | Leader neu setzen (Ziel muss Mitglied sein; bisheriger Leader wird Mod) |
| `/ic group disband <group>` | Gruppe auflösen, nur bei leerer, geschlossener und gespeicherter Gruppenkiste |
| `/ic beacon setowner <player>` | Eigentümer des Beacons direkt unter den eigenen Füßen setzen (Recovery für vor v1.5 platzierte Beacons; nur als Spieler) |

Jede Admin-Änderung wird mit Absender geloggt (`[admin] <name> ...`). Auch aus der Konsole nutzbar.

## Recipes (`recipes`)

Für alle Spieler ohne Permission, Keys im Namespace `illuniumcustom`. Crafting-Rezepte sind **shapeless** (beliebige Anordnung); nur die genannten Materialien zählen, keine Varianten oder Tags. Vanilla-Rezepte bleiben unverändert. Weitere Rezepte: `RecipesModule.recipes()` ergänzen.

| Key | Zutaten | Ergebnis | Feld |
| --- | --- | --- | --- |
| `quartz_from_quartz_block` | 1 × Quartz-Block (nicht Säule, gemeißelt, glatt, Ziegel) | 4 × Nether Quartz | 2×2 / 3×3 |
| `tuff_from_basalt_gravel` | 2 × Basalt + 2 × Kies | 4 × Tuff | 2×2 / 3×3 |
| `cinnabar_from_sulfur_dye` | 4 × Sulfur-Block + 1 × roter Farbstoff (kein Potent Sulfur) | 4 × Cinnabar-Block | nur 3×3 |
| `calcite_from_stone_bonemeal` | 2 × Stein + 2 × Knochenmehl (kein Bruchstein/glatter Stein) | 2 × Calcit | 2×2 / 3×3 |
| `deepslate_from_cobble_basalt` | 2 × Bruchstein + 2 × Basalt | 4 × Bruchtiefenschiefer | 2×2 / 3×3 |
| `dead_bush_from_fern` | 1 × Farn im **normalen Ofen** | 1 × toter Busch, 0 XP, 200 Ticks | Ofen (nicht Räucherofen/Schmelzofen) |
| `display_frame_from_frame_pane` (Modul `displayframes`) | 1 × Itemrahmen + 1 × Glasscheibe (ungefärbt) | 1 × Unsichtbarer Itemrahmen | 2×2 / 3×3 |

**Rezeptbuch (Patch v1.6):** Alle eigenen Crafting- und Ofenrezepte werden beim Join (und beim Start für bereits Online-Spieler) per `discoverRecipes` freigeschaltet, nur eigene Keys; Vanilla-Entdeckungen bleiben unberührt (`recipes.discover-on-join`).

### Holz im Steinschneider (Patch v1.6)

Der normale Steinschneider bietet für **jede** Holzfamilie des laufenden Builds (gefunden über `*_PLANKS`, daher auch Nether-Holz, Bambus, Cherry, Mangrove, Pale Oak und künftige Arten) einfache Formen an; Keys `woodcut_<eingabe>_to_<ergebnis>`. Nur existierende Materialien, kein Doppeln nativer Rezepte, Vanilla-Steinrezepte unverändert. Abschaltbar mit `recipes.woodcutting-enabled: false`.

| Eingabe | Ergebnis | Menge |
| --- | --- | ---: |
| 1 Planke | Treppe / Stufe / Zaun derselben Familie | 1 / 2 / 1 |
| 1 Stamm, Holz, entrindeter Stamm/Holz, Stem, Hyphae | Planken / Treppen / Stufen / Zäune | 4 / 4 / 8 / 4 |
| 1 unentrindeter Stamm/Holz/Stem/Hyphae | entrindete Variante | 1 |
| 1 Bambusblock oder entrindeter Bambusblock | Bambusplanken / -treppe / -stufe / -zaun | 2 / 2 / 4 / 2 |
| 1 Bambusblock | entrindeter Bambusblock / **Bambus** | 1 / **8** |
| 1 Bambusplanke | Bambusmosaik | 1 |
| 1 Bambusmosaik | Mosaiktreppe / Mosaikstufe | 1 / 2 |

Bewusst nicht: Türen, Falltüren, Zauntore, Schilder, Boote, Truhen, Werkbänke, Redstone-Teile, Holzart-Umwandlung, Rückwege zu Stämmen/unentrindet, Mosaik → Planke, entrindeter Bambusblock → Bambus.

## Unsichtbare Displayrahmen (`displayframes`, Patch v1.6)

„Unsichtbarer Itemrahmen“ (Lore „Sichtbar, solange leer“) ist ein normaler Itemrahmen mit Plugin-Marker (PDC `illuniumcustom:display_frame`); der Name allein zählt nicht, Umbenennen ändert nichts. Leer sichtbar, mit Item unsichtbar (Item sichtbar und drehbar), nach Entnahme sofort wieder sichtbar; die Sichtbarkeit folgt einen Tick nach jeder Änderung dem tatsächlichen Inhalt. Normale Rahmen und Glow-Rahmen bleiben Vanilla. Kein `fixed`, kein Schutz, kein schwebender Text.

- Abbau (Spieler, Explosion, Trägerblock weg): statt des normalen Rahmens fällt genau ein Spezialrahmen, der Inhalt nach Vanilla-Regeln; in Creative oder ohne Entity-Drops nichts zusätzlich.
- Ein Spezialrahmen ist keine Zutat: Glow-Rahmen-Crafting und Autocrafter mit Spezialrahmen werden abgelehnt.
- Modul aus (geordneter Shutdown): geladene Spezialrahmen werden sichtbar, Marker bleiben; beim nächsten Start und Chunk-Laden wird die Sichtbarkeit aus dem Inhalt wiederhergestellt. Nach Absturz oder ohne JAR bleiben gefüllte Rahmen unsichtbar, bis das Modul wieder läuft.

## Groups (`groups`)

Soziale Gruppen mit Name (1–16 Zeichen), Tag (1–5 Zeichen, jeweils `A-Z a-z 0-9 _ -`, case-insensitiv eindeutig) und Farbe (eine der 16 Minecraft-Farben oder `#RRGGBB`, Standard `white`). Pro Spieler höchstens eine Gruppe, genau ein Leader, beliebig viele Mods.

| Command | Effekt | Rolle |
| --- | --- | --- |
| `/group create <name> <tag>` | Gruppe gründen | gruppenlos |
| `/group list` · `/group info [group]` | Gruppen / Gruppeninfo | jeder (auch Konsole) |
| `/group members` | Mitglieder mit Rollen | Mitglied |
| `/group invite <player>` · `/group uninvite <player>` | Einladung (5 Minuten gültig, nur an Online-Spieler) senden/zurückziehen | Leader, Mod |
| `/group accept <group>` · `/group deny <group>` | Einladung annehmen/ablehnen | Eingeladener |
| `/group kick <player>` | Member entfernen (Leader auch Mods) | Leader, Mod |
| `/group promote <player>` · `/group demote <player>` | Member ↔ Mod | Leader |
| `/group rename <name>` · `/group tag <tag>` · `/group color <color\|#RRGGBB>` | Darstellung ändern | Leader |
| `/group transfer <player>` · `/group disband` | Leader übertragen (alter Leader wird Mod) / auflösen, jeweils mit Bestätigung | Leader |
| `/group confirm` · `/group cancel` | Bestätigung (30 Sekunden gültig) / Abbruch | Leader |
| `/group leave` | Gruppe verlassen; Leader müssen vorher übertragen oder auflösen | Mod, Member |

Kick/Promote/Demote/Transfer funktionieren auch für offline Mitglieder (letzter bekannter Name). Einladungen und offene Bestätigungen sind flüchtig und verfallen beim Neustart. Bei `accept` wird erneut geprüft: Frist, Gruppe existiert noch, Einladender ist noch Leader/Mod, Spieler ist noch gruppenlos.

Farben: Name case-insensitiv (`red`, `Light_Purple`) oder genau sechsstelliges Hex **mit** `#` (`#ff8800`); `FF8800`, `#FFF`, `#FFFFFFFF`, `#GG0000`, Format-Codes und MiniMessage werden abgelehnt. Gespeichert wird `NAME` bzw. `#RRGGBB` in Großbuchstaben; ein Hex-Wert, der genau einer Standardfarbe entspricht (`#FF5555`), wird als diese Farbe gespeichert. Tab-Completion schlägt die 16 Namen vor.

Admin-Recovery: siehe oben (`/ic group ...`).

### Gruppenkiste und Gruppenchat (Patch v1.4)

- `/gec`: alle Rollen teilen dieselben **27 Slots**. Ab **vier eingetragenen Mitgliedern**, inklusive Offline-Mitgliedern, überall ohne Warmup/Cooldown/Combat-Tag verfügbar. Die persönliche Vanilla-Enderchest bleibt separat.
- Sinkt die Gruppe unter vier, darf sie vorhandene Items weiter entnehmen. Eine leere Kiste bleibt gesperrt. Einlagen, Shift-Klick aus dem Spielerinventar, Drag in die Kiste, Hotbar-/Offhand-Swap, Double-Click, Creative- und Bundle-Aktionen sind dann gesperrt. Entnehmen per normalem Klick oder Shift-Klick aus der Kiste und Ablegen im Spielerinventar ist möglich. Bei vier Mitgliedern gelten wieder volle Rechte.
- Kick/Leave beendet den Zugriff des entfernten Mitglieds sofort. Zum Auflösen zuerst vollständig leeren, alle Ansichten schließen und die DB-Bestätigung abwarten; danach `/group disband` und `/group confirm` erneut ausführen. Das gilt auch für Admins. Keine rollenbezogenen oder individuellen Besitzrechte innerhalb der Kiste.
- `/g <Nachricht>`: aktuelle Online-Mitglieder einschließlich Sender erhalten `[G] [TAG] Name: Nachricht`, mit Gruppenfarbe. Emote-Aliase werden wie im öffentlichen Chat ersetzt (Patch v1.5, `emotes.enabled-in-group-chat`); Tab schlägt für ein Wort mit `:` passende Aliase vor, nie Spielernamen. Keine öffentliche Zustellung, Offline-Zustellung, Speicherung oder Brücke. Maximal 256 Unicode-Codepoints nach Trim; Benutzereingaben bleiben Text. Standardmäßig eine Sekunde Abstand pro Sender. Im Vanish zuerst `/unvanish` verwenden; verborgene Empfänger dürfen Nachrichten empfangen.
- Beide Commands brauchen `illuniumcustom.use` und Gruppenmitgliedschaft. Konsole wird abgewiesen. Feature-Schalter: `groups.gec.enabled`, `groups.chat.enabled`; beim Abschalten bleiben Daten erhalten.


## Marriage (`marriage`)

| Command | Effekt |
| --- | --- |
| `/marry <player>` | Antrag an einen Online-Spieler (5 Minuten gültig, pro Empfänger nur einer) |
| `/marry accept` · `/marry deny` | Antrag annehmen/ablehnen |
| `/marry info [player]` | Beziehungsstatus (auch offline Spieler, auch Konsole mit Name) |
| `/divorce` · `/divorce confirm` · `/divorce cancel` | Einseitige Scheidung mit Bestätigung (30 Sekunden) |

Höchstens eine Ehe pro UUID, keine Selbstheirat; Ehen überstehen Quit, Namenswechsel und Neustart, Anträge nicht.

**Herzpartikel:** Sneaken beide Ehepartner in derselben Welt mit höchstens 3,0 Blöcken Abstand (`distanceSquared <= 9`), erscheinen etwa einmal pro Sekunde wenige `HEART`-Partikel zwischen und über ihnen, sichtbar für alle Umstehenden; ein Ereignis pro Paar. Keine Partikel, wenn nur einer sneakt, bei größerem Abstand, anderer Welt, offline oder verborgenem (vanished) Partner.

## Playtime (`playtime`)

| Command | Effekt |
| --- | --- |
| `/playtime` | Eigene Spielzeit |
| `/playtime <player>` | Spielzeit eines bekannten Spielers, auch offline (letzter bekannter Name; Konsole nur mit Name) |

Gezählt wird ab der ersten Aktivierung des Plugins, sekundengenau, Ausgabe als `1d 2h 3m`; die laufende Session ist sofort enthalten. Gespeichert wird beim Quit, alle 60 Sekunden und beim geordneten Shutdown. Bei einem Absturz fehlt höchstens die Zeit seit dem letzten Checkpoint (≤ 60 s pro Spieler); doppelt gezählt wird nichts. Keine AFK-Erkennung.

### Spielzeit-Namensfarben (`playtimecolors`, Patch v1.5)

Der **Spielername** über dem Kopf und in der Tablist färbt sich nach der kumulierten `/playtime`-Zeit (kein Import alter Vanilla-Zeit, kein Saison-Reset). Schwellen sind inklusive: mit genau 150:00 h gilt Stufe 5.

| Stufe | ab | Farbe | | Stufe | ab | Farbe |
| ---: | ---: | --- | --- | ---: | ---: | --- |
| 1 | 0 h | `GRAY` | | 6 | 300 h | `BLUE` |
| 2 | 10 h | `WHITE` | | 7 | 500 h | `LIGHT_PURPLE` |
| 3 | 30 h | `GREEN` | | 8 | 800 h | `RED` |
| 4 | 75 h | `DARK_AQUA` | | 9 | 1.200 h | `GOLD` |
| 5 | 150 h | `AQUA` | | 10 | 2.000 h | `YELLOW` |

Gruppen-Tag (auch Hex) und Marriage-Herz behalten ihre Farben; ohne Gruppe/Ehe wird nur der Name gefärbt. Die Stufe wird nicht gespeichert, sondern aus dem Zeitkonto berechnet: höchstens einmal pro Minute ein Bulk-Snapshot (gespeicherte Zeit aller Spieler + laufende Sessions), beim Join sofort aus dem letzten Snapshot. Verborgene (vanished) Spieler erhalten keine Farbe und damit kein Team, das sie verraten könnte; nach `/unvanish` erscheint die Farbe. OPs werden normal gefärbt, bleiben aber aus Leaderboards ausgeschlossen. Ohne `playtime` bleibt das Modul mit Warnung aus. Der Chat-Absendername wird bewusst nicht gefärbt.

## Whitelist Guard (`whitelistguard`)

Die **native** Minecraft-Whitelist bleibt die einzige Zugangsliste; es gibt keine zweite Zugangsliste. Das Staging aus v1.3 ist eine Warteschlange ohne Zugangsrecht. Spieler werden mit Vanilla verwaltet: `/whitelist add|remove|list|reload` (funktioniert auch für Accounts, die noch nie gejoint sind, solange Mojang erreichbar ist).

- Beim Start und alle `check-interval-seconds` (Standard 30): `white-list` und `enforce-whitelist` werden eingeschaltet, falls aus (Warnung im Log, Wert landet in `server.properties`).
- `staff`: geschützte Server-Staff-Accounts (**nicht** Gruppen-Mods) als `{uuid, name}`. Jeder Eintrag wird pro Start einmal bei Mojang geprüft (UUID muss existieren und aktuell diesen Namen tragen). Nur geprüfte Einträge werden nach einem versehentlichen `/whitelist remove` wieder eingetragen. Fehlerhafte oder nicht auflösbare Einträge werden nie freigeschaltet und als `ERROR` geloggt. Offline-Mode-UUIDs (Version 3) werden abgelehnt.
- Das Plugin entfernt oder ändert **keine** anderen Whitelist-Einträge und vergibt keine Rechte. Ein Operator/die Konsole kann die Whitelist weiterhin bewusst ändern; der Guard repariert Fehlkonfiguration, schützt aber nicht vor böswilligen Admins.
- `online-mode=false` wird bei jedem Start als `ERROR` gemeldet.

Betriebsbasis und Launch-Ablauf: [`operations.md`](./operations.md).

## Sit (`sit`)

| Command | Effekt |
| --- | --- |
| `/sit` | Hinsetzen; erneut `/sit` steht wieder auf |
| `/unsit` | Aufstehen |

Nur auf festem Untergrund (Block, Stufe, Treppe, Teppich, …), nicht beim Fliegen/Gleiten, Schwimmen, in Wasser/Lava, beim Reiten, im Bett, im Fall oder als Zuschauer. Aufstehen per `/unsit` oder `/sit` (der Spieler steht danach wieder an der Stelle, an der er sich gesetzt hat) oder per **neu gedrückter** Taste W/A/S/D, Leertaste, Sneak oder Sprint: dann sofort freie Steuerung ohne Rücksetzen, damit der erste Schritt nicht zurückspringt. Mausbewegung allein und Tasten, die schon beim Hinsetzen gehalten wurden, beenden das Sitzen nicht; Eingaben in den ersten 5 Ticks nach dem Hinsetzen werden ignoriert. Der Sitz endet außerdem bei Schaden, Tod, Teleport, Weltwechsel, Quit und Plugin-Stop.

## Vanish (`vanish`)

| Command | Effekt |
| --- | --- |
| `/vanish` | Für andere Spieler verbergen; war man sichtbar, sehen alle einmal gelb `Name left the game` |
| `/unvanish` | Wieder sichtbar (Tablist, Entity), **ohne** Join-Nachricht |

- Nur **Vanilla-Operatoren** (`isOp()`, bei jeder Ausführung geprüft, nur im Spiel). Keine Bukkit-Permission, Gruppenrolle oder `illuniumcustom.admin` reicht; für Nicht-OPs ist der Command nicht sichtbar. Wiederholte Aufrufe sind idempotent (keine doppelte Nachricht).
- Jeder OP joint standardmäßig **verborgen**: keine Join-Nachricht, kein Tablist-Eintrag, keine Entity für andere Spieler (`hidePlayer` pro Zuschauer, auch für später joinende). Der Zustand ist flüchtig: nach `/unvanish` gilt er bis `/vanish` oder Quit, beim nächsten Login gilt die UUID-Policy aus `vanish.auto-vanish-default` und `vanish.auto-vanish-overrides`. Ein OP mit Override `false` joint sichtbar mit normaler Join-Nachricht; auch ein vorheriges manuelles Vanish wird nicht über Quit gespeichert. Änderungen gelten nach vollständigem Neustart.
- Verborgene OPs: keine Quit-, Todes- und Advancement-Nachricht; nicht in Serverlisten-Spielerzahl/-Probe, nicht in Completions von `/marry`, `/group invite`, `/playtime`; `/marry`/`/group invite` an sie meldet „nicht online“; Partner sehen das Offline-Herz, `/marry info` zeigt „offline“, keine Herzpartikel.
- Verliert ein verborgener Spieler OP, wird er innerhalb einer Sekunde sichtbar. Beim Plugin-Stop werden alle wieder sichtbar.
- Kein Spectator-, God- oder NoClip-Modus. Konsole und Log sehen weiter alles.
- **Grenzen:** Chat, Blockänderungen, Geräusche und direkte Interaktion verraten Anwesenheit. `/playtime <OP>` wächst weiterhin (Checkpoint alle 60 s). Das Gruppen-Team auf dem Haupt-Scoreboard enthält den Namen auch im Paket an andere Clients (nicht sichtbar, nur per Protokollanalyse). Vanilla-`/list` und Vanilla-Namensvorschläge filtern laut CraftBukkit nach `canSee`; Abnahme mit echten Clients steht aus.

## Spawn (`spawn`)

| Command | Effekt |
| --- | --- |
| `/spawn` | Teleport zum Welt-Spawn nach 10 Sekunden Warmup (`illuniumcustom.use`, nur Spieler) |

Ziel ist der Welt-Spawn, den Vanilla `/setworldspawn` setzt (`Server#getRespawnWorld`, Standard: Overworld), bei jedem Aufruf neu gelesen — nie Bett/Anker. Kein eigener Spawn, kein `/setspawn`. Ist der Spawn-Block nicht frei (fester Boden, zwei freie Blöcke ohne Flüssigkeit/Feuer), wird die Oberkante derselben Spalte versucht, sonst abgelehnt (beim Start und erneut beim Teleport). Der Spawn-Chunk wird asynchron geladen. Sitzende werden beim Teleport vom Sit-Modul abgesetzt; Vanish bleibt unverändert.

Regeln (Patch v1.2, feste Werte, OPs ohne Ausnahme):

- **Warmup 10 s:** Startmeldung, danach Restzeit in der Actionbar. Teleport frühestens nach 10 s (monotone Uhr; Server-Lag verlängert, verkürzt nie). Erneutes `/spawn` zeigt die Restzeit, startet nichts neu.
- **Abbruch ohne Cooldown** bei Positionsänderung > 0,001 Block (X/Y/Z; Kopfdrehen und Sneaken auf der Stelle zählen nicht), wirksamem Schaden jeder Art (Endschaden > 0, z. B. kein Abbruch bei vollständig geblocktem Schildtreffer), PvP-Beteiligung, fremdem Teleport, Weltwechsel, Tod, Quit und Plugin-Stop. Abbruch hat Vorrang, auch während der Spawn-Chunk für den Teleport lädt.
- **Combat-Tag 30 s:** Fügt ein Spieler einem anderen wirksamen Schaden zu (Nahkampf oder alles, was Paper per `DamageSource#getCausingEntity` einem Spieler zuordnet, z. B. Pfeile), werden **beide** getaggt; jeder weitere Treffer setzt 30 s ab jetzt. Solange verweigert `/spawn` den Start mit Restzeit. Monster-, Umwelt- und Selbstschaden taggen nie (brechen aber einen laufenden Warmup ab).
- **Cooldown 60 min** pro UUID, beginnt erst nach erfolgreichem Teleport; Anzeige `in 42 min 18 s`. Gespeichert in `spawn_cooldowns` (SQLite), übersteht Stop/Start. Abgebrochene, blockierte oder per Event gecancelte Teleports kosten nichts.
- **Bewusst nicht:** keine Monster-Nähe-Prüfung, keine Logout-Strafe, kein Combat-Body. Der Combat-Tag ist flüchtig und endet beim Quit; ein Relog umgeht ihn (akzeptierter Tradeoff, kein Anti-Combat-Log gewünscht).

| Antwort | Bedeutung |
| --- | --- |
| `Teleporting to spawn in 10 seconds. Don't move!` | Warmup läuft |
| `Teleport to spawn cancelled: you moved.` / `you took damage.` / `you are in combat.` / `you were teleported.` | Abbruch, kein Cooldown |
| `You are in combat: /spawn is locked for 24 s.` | Combat-Tag aktiv |
| `/spawn is available again in 42 min 18 s.` | Cooldown aktiv |
| `Teleported to spawn.` → `Next /spawn in 60 minutes.` | Erfolg; zweite Zeile erst nach dem DB-Commit |
| `Your cooldown could not be saved; /spawn stays locked anyway.` | DB-Fehler (Log `SEVERE`), Sperre bleibt im Speicher |

## Difficulty (Vanilla, kein Modul)

Es gibt **keinen** Plugin-Command; Vanilla `/difficulty <peaceful|easy|normal|hard>` persistiert bereits (Gate P6, siehe [`development.md`](./development.md)). Der Wert steht in den Weltdaten, `difficulty=` in `server.properties` gilt nur für neu erzeugte Welten und überschreibt beim Start nicht. Auf Paper wirkt `/difficulty` **nur auf die Welt, in der der Befehl ausgeführt wird** (Konsole: Overworld). Für alle Dimensionen:

```text
difficulty hard
execute in minecraft:the_nether run difficulty hard
execute in minecraft:the_end run difficulty hard
```

## Anzeige (Nametag/Tablist)

- Über dem Kopf: `[TAG] Name` (Tag in Gruppenfarbe, auch Hex), Tablist: `[TAG] Name ❤`.
- Herz nur in der Tablist, für alle Zuschauer: rotes `❤` wenn der Partner online und nicht verborgen ist, sonst graues `💔` (`marriage.offline-symbol`).
- Spielername in der Spielzeit-Farbe (Patch v1.5), über dem Kopf per Team-Farbe, in der Tablist im Listennamen.
- AFK (Patch v1.6): nur der Spielername in der Tablist dunkelgrau und kursiv; Nametag über dem Kopf, Gruppen-Tag und Herz unverändert, kein `[AFK]`.
- Kompatibilität mit anderen Plugins, die Scoreboard-Teams oder Tablist-Namen setzen, ist kein MVP-Ziel (Details: [`architecture.md`](./architecture.md)).

## Survival-Leaderboards (`leaderboard`, Patch v1.3)

`/leaderboard` oder `/leaderboard list` zeigt alle Kategorien mit anklickbarem Befehl. `/lb` ist derselbe Command. `/leaderboard <kategorie> [seite]` zeigt höchstens zehn Zeilen, Seite ab 1 und den eigenen Platz auch außerhalb der Top 10. Nur `illuniumcustom.use` erforderlich, Konsole sieht Seiteninformationen ohne eigenen Rang.

| Schlüssel | Messgröße und Beginn |
| --- | --- |
| `diamonds` | Normales + Tiefenschiefer-Diamanterz, Blöcke statt Fortune-Drops; Vanilla-Historie |
| `placed` | Tatsächlich platzierte Positionen inkl. MultiPlace in Survival/Adventure; seit v1.3 |
| `mined` | Summe gültiger Vanilla-Block-Abbaustatistiken |
| `playtime` | Bestehendes Playtime-Modul einschließlich laufender Session; bei deaktiviertem Modul nicht verfügbar |
| `distance` | Gehen + Sprinten + Sneaken, Zentimeter als m/km; Vanilla-Historie |
| `mobs` | Vanilla-Mob-Kills |
| `deaths` | Alle Vanilla-Tode |
| `totems` | Nicht gecancelte Rettungen mit echter Totem-Hand; seit v1.3 |
| `spawn` | Nur erfolgreiche `/spawn`-Teleports, keine Versuche/Abbrüche; seit v1.3 |
| `fishing` | Vanilla-Angelfänge, nicht nur essbare Fische |
| `peaklevel` | Höchstes seit v1.3 beobachtetes Level, initial aktuelles Level; fällt bei Tod/XP-Ausgabe nicht |

Positive Werte absteigend, bei Gleichstand gleicher Wettbewerbsrang (1, 1, 3), Zeilenfolge nach letztem Namen und UUID. Neue Spieler: „Du hast noch keinen Eintrag“. Alle aktuellen Vanilla-OP-UUIDs, auch offline oder sichtbar, sind ausgeschlossen. Keine Online-/Offline-Kennzeichen, kein PvP-Ranking, keine Belohnungen oder Resets. Keine Sidebar oder Scoreboard-Änderung.

Die Anzeige nutzt fertige Snapshots; der nächste Scan beginnt nach `leaderboard.cache-seconds`. Große Offline-Kohorten verlängern die Berechnung. Währenddessen bleibt der vorherige Stand sichtbar, beim ersten Scan erscheint ein Vorbereitungshinweis. Keine sekundengenaue Anzeige versprochen.

## Whitelist-Staging (`whiteliststaging`, Patch v1.3)

Nur **Vanilla-OP oder Serverkonsole**; das Permission-Flag `illuniumcustom.admin` allein reicht nicht. Kein eigener `/whitelist`-Alias. Alle Befehle beginnen mit `/ic whitelist`:

| Unterbefehl | Wirkung |
| --- | --- |
| `stage <Name>` | Java-Profil asynchron anhand Mojang prüfen; UUID und aktuellen Namen ausschließlich in SQLite vormerken. Noch **kein Zugang**. Bereits nativ erlaubte Accounts werden so gemeldet. |
| `unstage <Name>` | STAGED-/FAILED-Vormerkung entfernen; keine native Entwhitelistung. Während Launch/Recovery gesperrt. |
| `staged [seite]` | Zehn verifizierte Einträge pro Seite, Status, native Freigabe und Fehler |
| `preview` | Gesamtzahl, STAGED, nativ erlaubt, Fehler und abgeschlossene Einträge; keine Änderung |
| `launch` | Alle zu Beginn STAGED-Einträge als feste Liste übernehmen; neue Vormerkungen bleiben für einen späteren Launch |
| `status` | Laufender/letzter Launch mit Erfolgen, vorhandenen, fehlerhaften und offenen Einträgen |
| `retry` | Nur FAILED-/unterbrochene APPLYING-Einträge, nie APPLIED/ALREADY_PRESENT |

Profilfehler und Teilfehler werden angezeigt; `PARTIAL` ist kein Gesamterfolg. Nach einem DB-Fehler während Launch bleibt der Batch gesperrt: sauber neu starten, Recovery abwarten, `status`, `staged`, dann ausdrücklich `retry`. Recovery bestätigt nur bereits native Erfolge, sie erteilt beim Start keine neuen Zugangsrechte. Wiederholter Launch ist idempotent. Nach erfolgreicher Anwendung bleibt `/whitelist remove <Name>` wirksam; ein APPLIED-Datensatz stellt die Freigabe nicht wieder her. Geschützte Staff-Accounts bleiben von der bisherigen Guard-Policy erfasst.

Vanilla `/whitelist add <Name>` schaltet dagegen **sofort** frei. Ablauf für den Projektstart und Backups: [`operations.md`](./operations.md).

Patch v1.4 rendert Kategorien und Zahlen farbig: Gold/Silber/Bronze für Rang 1–3, dezentes Grau für spätere Ränge, Weiß für Namen und Hellgrün für Werte. `[Zurück]`/`[Weiter]` sind anklickbar. Ränge, Werte, eigene Platzierung, Top 10, Historie, OP-/Vanish-Filter und Cache-Regeln bleiben erhalten.

## Chat-Emotes (`emotes`, Patch v1.5)

Im öffentlichen Chat und in `/g` werden **vollständige** Aliase wie `:skull:` vor der Anzeige durch ein Zeichen ersetzt, case-insensitiv (`:SKULL:` auch). `:skull`, `skull:` und `:skullish:` bleiben Text, unbekannte `:codes:` bleiben exakt erhalten, mehrere Emotes pro Nachricht sind möglich. Ein Durchlauf von links nach rechts, die Ausgabe wird nicht erneut ersetzt. Eingaben werden nie als MiniMessage, Farbcodes oder JSON interpretiert; Commands werden nicht verändert.

| Alias | Zeichen | Alias | Zeichen |
| --- | --- | --- | --- |
| `:skull:` | 💀 | `:star:` | ★ |
| `:heart:` | ❤ | `:check:` | ✔ |
| `:broken_heart:` | 💔 | `:cross:` | ✖ |
| `:smile:` | ☺ | `:sun:` | ☀ |
| `:sad:` | ☹ | `:music:` | ♫ |

- **Tab:** Paper-Chat-Completions werden pro Spieler hinzugefügt (`:sk` + Tab → `:skull:`) und beim Disable genau diese wieder entfernt. In `/g` liefert der Command selbst die Vorschläge.
- **Signierter Chat:** Der signierte Originaltext bleibt unverändert und meldbar. Nur Nachrichten, die wirklich einen bekannten Alias enthalten, bekommen neuen Anzeigeinhalt; der Vanilla-Client kennzeichnet genau diese als vom Server verändert. Nachrichten ohne Alias bleiben unberührt.
- Emoji wie 💀/💔 zeichnet der Vanilla-Font ggf. einfarbig; wird ein Kästchen angezeigt, in `emotes.aliases` einen Fallback (z. B. `skull: "☠"`) setzen.

## Beacons (`beacons`, Patch v1.5)

| Command | Effekt |
| --- | --- |
| `/beacon info` | Für den Beacon **direkt unter den Füßen** (gleiche X/Z, Y−1; kein Radius, kein Blickziel): Eigentümer, Pyramidenstufe, Himmel frei/überdacht, gewählte Effekte und tatsächliche Wirkung |
| `/ic beacon setowner <player>` | Admin-Recovery, ebenfalls nur auf dem Beacon stehend; als `[admin] ...` geloggt |

- **Unter Dach:** Ein Beacon mit vollständiger Pyramide (Stufe 1–4) gibt seine im Vanilla-Menü gewählten und bezahlten Effekte auch unter einer undurchsichtigen Decke; der Strahl bleibt vom Dach verdeckt. Reichweite (`Stufe × 10 + 10`), Dauer, Intervall (80 Ticks) und Stufe-II-Regel wie Vanilla: Primäreffekt II nur bei Stufe 4 mit gleichem Sekundäreffekt, sonst bei Stufe 4 zusätzlich der Sekundäreffekt (z. B. Regeneration) auf Stufe I. Ohne Pyramide oder ohne Auswahl keine Effekte. Stärkere oder längere vorhandene Effekte bleiben erhalten; mehrere Beacons verstärken sich nicht.
- **Menü unter Dach:** Vanilla aktualisiert die gespeicherte Stufe eines verdeckten Beacons nicht und würde die Auswahl ablehnen. Beim Öffnen meldet das Plugin dem Menü die echte Pyramidenstufe; Bezahlung und Prüfung bleiben Vanilla.
- Bei freiem Himmel versorgt Vanilla den Beacon selbst. Nur geladene, tickende Chunks; Pyramidenblöcke in ungeladenen Chunks zählen nicht. Keine Sounds, Partikel oder Broadcasts durch das Plugin.
- **Eigentümer:** Wer einen Beacon platziert, wird per UUID im Beacon selbst gespeichert (Namenswechsel unkritisch). Abbauen löscht ihn; ein Item überträgt keinen alten Eigentümer. Vor v1.5 gesetzte Beacons haben keinen Eigentümer; OP-Rechte oder Gruppenrollen geben keinen Zugriff.
- **Kein `/beacon beam`:** Einen einzelnen Strahl bei freiem Himmel auszublenden, ist mit Vanilla-Clients nicht möglich (Patch v1.5 B1 blockiert, Begründung in [`development.md`](./development.md)). Das Plugin bietet deshalb keinen Strahl-Command an.

## AFK (`afk`, Patch v1.6)

| Command | Effekt |
| --- | --- |
| `/afk` | AFK an/aus (private Rückmeldung) |

Automatisch AFK nach `afk.idle-seconds` (Standard 300) ohne echte Eingabe; abschaltbar mit `afk.automatic: false`, `/afk` bleibt. Aktivität beendet AFK sofort: Bewegungstasten/Springen/Schleichen/Sprinten (auch Fahrzeug- und Elytra-Steuerung, per `PlayerInputEvent`), Drehen der Kamera, Chat, andere Commands, Inventar-, Block- und Entity-Interaktion, Hotbar-Wechsel, Drop. Passive Bewegung (Wasser, Kolben, Knockback, Teleport, Fahrzeug ohne Eingabe) zählt nicht. Nur sitzungsbezogen, nichts gespeichert; kein Kick, keine Broadcasts, keine Wirkung auf `/playtime`, Farmen, Schaden oder Spawn-Cooldown. Verborgene OPs zeigen nach außen nichts; nach `/unvanish` erscheint der aktuelle Status.

## Recaps (`recap`, Patch v1.6)

| Command | Effekt |
| --- | --- |
| `/recap` | letzter Daily-Recap |
| `/recap daily\|weekly\|monthly` | letzter gespeicherter Recap der Art |
| `/recap <art> <JJJJ-MM-TT> [seite]` | Recap mit Abschluss an diesem Tag; Seite der vollständigen Namensliste (20 je Seite) |

Stichtage in `Europe/Berlin`: Daily täglich 23:30, Weekly Sonntag 22:00, Monthly letzter Kalendertag 18:00. Zeiträume `[letzter Stichtag, Stichtag)`, lückenlos je Art; ein Ereignis genau auf dem Stichtag zählt zum nächsten Zeitraum. Weekly/Monthly werden aus denselben Messdaten berechnet, nicht aus Daily-Recaps. Der erste Zeitraum zeigt „Erfassung seit …“.

- Veröffentlichung: ein farbiger Chat-Block an alle Online-Spieler, erst nach erfolgreicher Speicherung, je Art und Stichtag genau einmal (auch nach Neustart). Mehr als zehn Teilnehmer → nur Anzahl und Link auf `/recap`. Niemand online → nur gespeichert.
- Server war zum Stichtag offline → beim Start „nachgetragen“ aus den tatsächlich erfassten Daten archiviert, ohne Ankündigung (`recap.broadcast-missed: true` kündigt je Art nur den neuesten an).
- Statistiken: aktive Spieler, Peak gleichzeitig, gemeinsame Online-Zeit, platziert (Mehrblock einmal je Position), abgebaut, Mob-Kills (Vanilla `MOB_KILLS`, inkl. Projektile), Verzauberungen (ein Zaubertisch-Vorgang = 1), zu Fuß (Gehen/Sprinten/Schleichen), Elytra, Angelfänge, Totems, `/spawn`-Erfolge, Tode (nur Summe). Highlights: Daily 3, Weekly/Monthly 5 aus Baumeister, Bergarbeiter, Jäger, Verzauberer, Entdecker, Angler — feste Reihenfolge, täglich um eine Kategorie rotiert, Gleichstände gemeinsam, Nullwerte nie.
- Gezählt wird nur sichtbare Survival/Adventure-Aktivität; Creative/Spectator, Vanish, `recap.excluded-uuids` und OPs (außer `include-visible-survival-ops: true`) fehlen in Summen, Namen, Peak und Highlights. AFK zählt weiter als online. Keine Diamant-/Ancient-Debris-, PvP-, K/D- oder Belohnungskategorien; der v1.3-Leaderboard-Bestand bleibt unverändert.

## Chronik (`history`, Patch v1.6)

| Command | Effekt |
| --- | --- |
| `/history` | Projektstart und Weltalter, Community, Gesamtsummen, Rekorde, Meilensteine, letzte Recaps |
| `/history records` | Aktivster Tag (Spieler), höchster Peak, größter Bau-Tag, höchste Tages-Spielzeit mit Datum |
| `/history milestones` | Erreichte Meilensteine (100.000 / 1 Mio. / 10 Mio. Blöcke, 1.000 / 10.000 / 100.000 h) mit Datum und Stand |

Projektstart nur aus `history.launch-date`, sonst „Projektstart nicht hinterlegt“. Community = bekannte beigetretene Accounts ohne OPs und `recap.excluded-uuids`. Gesamtsummen = alle Daily-Recaps + noch nicht archivierte Erfassung (Stand ≤ 60 s), ab v1.6; ohne Erfassung „noch nicht erfasst“. Die vor v1.6 erfasste `/playtime`-Summe steht separat und ohne Vanish-Filter gekennzeichnet daneben, sie wird nie addiert. Meilensteine werden beim Daily-Abschluss einmalig gespeichert, rein kosmetisch. Ohne `recap`-Modul zeigt `/history` die gespeicherte Historie mit Hinweis.
