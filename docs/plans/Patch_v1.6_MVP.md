# IlluniumCustom — Patch v1.6 MVP

> **Status:** Produktentwurf zur Freigabe; keine Implementierung oder Produktionsfreigabe.  
> **Repository:** https://github.com/illuuuuusion/illunium-custom  
> **Basis:** `main`, Git-Tree `09681ad7ec2d59afe4b76508fa6bb26eaef89cda` (read-only geprüft am 28.11.2026).  
> **Runtime:** Paper 26.3, Java 25; im Repository gepinnt: `26.3.build.207-stable`.  
> **Einsatz:** Illunium Forever-World, langfristiger Vanilla-naher Survival-Server im Lategame.  
> **Dokumenttyp:** MVP / Produktvertrag für Patch v1.6. Technische Hinweise und Abnahmekriterien, kein vollständiger Implementation Plan.

## 1. Ziel und Umfang

Patch v1.6 verbessert Baukomfort, Dekoration und das gemeinsame Erleben der Forever-World. Die Erweiterungen sollen auch für Spieler mit Netherite-Ausrüstung, Elytra und bestehenden Farmen langfristig relevant sein. Es gibt keine neuen Fortschrittsabkürzungen, Teleports, Kampfboni oder verpflichtenden Client-Erweiterungen.

| ID | Feature | Ergebnis |
| --- | --- | --- |
| H | Server-Chronik | `/history` zeigt Weltgeschichte, Gesamtstatistiken und Community-Rekorde. |
| A | AFK | Automatischer AFK-Status und `/afk`; dezente Kennzeichnung in der Tablist. |
| R | Rezeptbuch | Alle unterstützten eigenen Rezepte werden automatisch freigeschaltet. |
| F | Unsichtbare Itemframes | Craftbarer Displayrahmen, sichtbar wenn leer, unsichtbar wenn befüllt. |
| W | Holz im Stonecutter | Effiziente Holzverarbeitung für alle vorhandenen Holzfamilien; Bambusblock zu 8 Bambus. |
| D | Recaps | Tägliche, wöchentliche und monatliche Community-Rückblicke mit gespeicherten Statistiken. |

### 1.1 Unveränderte Rahmenbedingungen

- Eine eigenständige Paper-JAR, modular aufgebaut, vorhandene SQLite-Datenbank, UUID-basierte Identitäten.
- Keine Pflicht für weitere Plugins, Clientmods oder Resourcepacks; kein Ersatz für bestehende Client-Komfortmods.
- Keine Discord-/Lumen-Anbindung, keine automatische Veröffentlichung außerhalb des Minecraft-Servers.
- Kein TPA, Home-System, zusätzlicher Teleport, Economy-System, PvP-Wettbewerb oder Ranking-Belohnungen.
- Alle bisherigen Features und Daten bleiben erhalten: Gruppen, `/gec`, `/g`, Marriage, Playtime, Spawn-Limits, Whitelist-Staging, Vanish, Leaderboards, Beacons, Emotes und v1.5-Rezepte.
- Keine Änderung an der bisherigen Definition der `/playtime` oder an bestehenden Leaderboard-Kategorien. Der Ausschluss von Diamanten und Ancient Debris gilt für die **neuen Recaps**, nicht als Löschauftrag für das bestehende Diamant-Leaderboard.

## 2. Server-Chronik (`history`)

### 2.1 Spielerfunktion

`/history` öffnet eine kompakte, farbige Chat-Ausgabe über die Geschichte der Forever-World. Alle Spieler können die Chronik einsehen; keine GUI, Sidebar oder externe Website erforderlich.

| Anzeige | Inhalt |
| --- | --- |
| Projektbeginn | Tatsächlich dokumentiertes Startdatum der Forever-World und Weltalter in Tagen. |
| Community | Anzahl bekannter tatsächlich beigetretener Spieler, ohne OP-/Testkonten, soweit belastbar identifizierbar. |
| Gesamtspielzeit | Kumulierte öffentliche Community-Spielzeit seit verfügbarer Erfassung. |
| Gesamtaktivität | Platzierte und abgebaute Blöcke, getötete Mobs, gelaufene Strecke, Verzauberungen, weitere verfügbare Recap-Statistiken. |
| Rekorde | Aktivster dokumentierter Tag (Spielerzahl), größter Bau-Tag, höchste dokumentierte Tages-Spielzeit. |
| Meilensteine | 100.000 / 1 Mio. / 10 Mio. platzierte Blöcke; 1.000 / 10.000 / 100.000 Stunden Community-Spielzeit, sofern tatsächlich erreicht und erfasst. |
| Rückblicke | Verweise auf den letzten Daily-, Weekly- und Monthly-Recap. |

- Chronikdaten werden langfristig gespeichert. Keine Resets beim Jahreswechsel oder Patch-Upgrade.
- Das echte Projektstartdatum wird vom Admin als `history.launch-date` (ISO `YYYY-MM-DD`) konfiguriert. Ohne belegtes Datum wird „Projektstart nicht hinterlegt“ angezeigt, nicht das Plugin-Installationsdatum als Weltstart ausgegeben.
- Historische Daten werden nur übernommen, wenn Quelle und Zeitraum tatsächlich passen. Vor v1.6 vorhandene `/playtime`- und Vanilla-/Leaderboard-Gesamtwerte können separat als historische Gesamtwerte mit ihrem bekannten Erfassungsbeginn angezeigt werden. Sie werden nicht künstlich auf einzelne Tage verteilt oder mit v1.6-Deltas doppelt addiert.
- Öffentliche Community-Gesamtwerte mit verlässlichem Vanish-Filter beginnen ab v1.6; vorherige Gesamtwerte nur dann in öffentlichen Aggregaten verwenden, wenn deren Herkunft und Ausschlüsse sicher geklärt sind. Sonst auslassen bzw. transparent als separate, abweichende Historie kennzeichnen.
- Keine Behauptung, eine frühere Rekordzeit oder vergangene tägliche Spielerzahl zu kennen, wenn diese nie gespeichert wurde. Bei fehlender Historie „noch nicht erfasst“ statt 0.
- Meilensteine sind einmalige, kosmetische Chronik-Einträge. Kein Item, XP, Rang oder sonstiger Vorteil; keine automatischen Chat-Broadcasts außerhalb der Recaps.
- Test-/Staff-Ausschlüsse sind UUID-basiert und konfigurierbar. Vor dem produktiven Start des Trackings einmalig prüfen, welche Testaccounts und Testdaten nicht in die Chronik gehören. Keine automatische Löschung historischer Werte.

### 2.2 Commands

| Command | Verhalten |
| --- | --- |
| `/history` | Übersicht: Weltalter, Community, Gesamtaktivität und Rekorde. |
| `/history milestones` | Erreichte Meilensteine mit Datum und Messwert. |
| `/history records` | Dokumentierte Rekordtage und deren Werte. |
| `/recap` | Letzten abgeschlossenen Daily-Recap anzeigen. |
| `/recap daily`, `/recap weekly`, `/recap monthly` | Letzten gespeicherten Rückblick der jeweiligen Art anzeigen. |
| `/recap <daily\|weekly\|monthly> <YYYY-MM-DD>` | Gespeicherten Rückblick anhand seines Abschlussdatums öffnen. |

Alle Commands nutzen `illuniumcustom.use` (Standard: jeder). Ausgaben sind nur an den Absender gerichtet. History-/Recap-Abfragen verursachen keine neue Auswertung sämtlicher Offline-Spieler auf dem Server-Thread.

## 3. AFK-Status (`afk`)

### 3.1 Regeln

- Jeder Spieler kann sich mit `/afk` manuell als AFK markieren. Eine erneute Verwendung hebt den Status auf.
- Nach **5 Minuten** ohne aktive Eingabe wird der Spieler automatisch AFK. Der Grenzwert ist konfigurierbar; Auto-Erkennung kann abgeschaltet werden, `/afk` bleibt dann verfügbar.
- Jede echte, vom Spieler ausgelöste Bewegung (WASD, Springen, Sneaken, Sprinten, aktive Elytra-/Fahrzeugsteuerung) beendet AFK sofort. Auch bewusstes Drehen der Kamera, Chatten, Ausführen eines anderen Commands und aktive Inventar-/Block-/Entity-Interaktion gelten als Aktivität.
- Passive Bewegung durch Wasser, Fahrzeuge ohne aktive Eingabe, Knockback, Kolben oder serverseitige Teleports allein hebt AFK nicht auf. Kleine Positionskorrekturen und reine Server-Ticks sind keine Eingabe. Eingabe- und Bewegungsereignisse müssen auf dem gepinnten Paper-Build getestet werden.
- `/afk` selbst darf nicht unmittelbar wieder den gerade gesetzten Status löschen.
- Der Zustand ist sitzungsbezogen: beim Quit entfernen, beim nächsten Join aktiv beginnen. Keine Speicherung eines AFK-Flags über Neustarts nötig.
- Keine automatische Kick-Funktion, keine AFK-Immunität, keine Änderung an Mob-Spawns, Farmen, Schaden oder bestehender `/playtime`. AFK-Zeit zählt weiterhin zur bisherigen Spielzeit. Optional kann Recap-Aktivzeit separat ausgewiesen werden, ohne `/playtime` umzudefinieren.
- Keine globale Chatmeldung bei jedem Statuswechsel. Nur kurze private Rückmeldung beim manuellen Umschalten bzw. automatischem AFK-Status.

### 3.2 Tablist-Design

- **Aktiv:** Name in seiner bisherigen Playtime-Farbe.
- **AFK:** Nur der eigentliche Spielername erscheint dunkelgrau und kursiv (`DARK_GRAY` + `ITALIC`). Dies simuliert geringere Opazität; tatsächliche Alpha-Transparenz für einzelne Tab-Namen wird im Vanilla-Client nicht als MVP versprochen.
- Gruppen-Tag und Marriage-Herz behalten Farbe und Formatierung. Kein zusätzliches `[AFK]` nötig; über dem Kopf bleibt die normale Namensfarbe bestehen.
- Sobald der Spieler wieder aktiv ist, erhält er sofort die aktuelle Playtime-Farbe zurück. Ein Stufenwechsel während AFK bleibt im Hintergrund erhalten.
- `AppearanceService` bleibt einziger Renderer; AFK meldet nur den Status, erzeugt kein zweites Scoreboard und setzt nicht selbst `playerListName`.
- Verborgene OPs bleiben verborgen: kein AFK-Hinweis, keine öffentliche Statusmeldung, kein Wiederauftauchen in der Tablist. `/unvanish` zeigt den aktuellen Status korrekt.

## 4. Eigene Rezepte im Vanilla-Rezeptbuch (`recipes`)

### 4.1 Bestehende und neue Rezepte

Alle vorhandenen und neuen eigenen Crafting- und Ofenrezepte werden automatisch bei Join bzw. beim Aktivieren des Moduls für bereits online befindliche Spieler freigeschaltet. Es ist nicht erforderlich, das Rezept vorher manuell zu craften oder einen Befehl zu nutzen.

| Rezept | Eingabe | Ausgabe |
| --- | --- | --- |
| Quartz | 1 normaler Quartzblock | 4 Netherquartz |
| Tuff | 2 Basalt + 2 Kies | 4 Tuff |
| Cinnabar | 4 Sulfur-Blöcke + 1 roter Farbstoff | 4 Cinnabar |
| Calcit | 2 Stein + 2 Knochenmehl | 2 Calcit |
| Bruchtiefenschiefer | 2 Bruchstein + 2 Basalt | 4 Bruchtiefenschiefer |
| Toter Busch | 1 Farn im normalen Ofen | 1 toter Busch (200 Ticks, 0 XP) |
| Unsichtbarer Displayrahmen | 1 normaler Itemframe + 1 Glasscheibe | 1 markierter Displayrahmen |

- Crafting-Rezepte erscheinen im passenden Vanilla-Rezeptbuch und lassen sich anklicken; Ofenrezept im Ofen-Rezeptbuch. Das 3×3-Cinnabar-Rezept bleibt wegen seiner fünf belegten Felder auf eine Werkbank beschränkt.
- Keine Änderungen an bestehenden Rezeptmengen, Vanilla-Rezepten oder Vanilla-Freischaltungen.
- Stonecutter-Rezepte werden im normalen Auswahlmenü des Steinschneiders angeboten; sie benötigen kein zusätzliches Crafting-Buch-UI.
- Vorhandene Namespaced Keys beibehalten, nur eigene Keys registrieren/entfernen. Bei Disable keine fremden Rezepte oder Entdeckungen löschen.
- Technisch: registrierte Keys über die passende Paper-API (z. B. `Player#discoverRecipes`) entdecken lassen; Darstellung, Anklickbarkeit, Resultat-Metadaten und Shift-Crafting mit echtem 26.3-Client prüfen. Kein Versprechen, dass allein die serverseitige Registrierung alle Client-UI-Anforderungen erfüllt.

## 5. Unsichtbare Displayrahmen (`displayframes`)

### 5.1 Crafting und Kennzeichnung

- Shapeless: **1 normaler Itemframe + 1 Glasscheibe → 1 unsichtbarer Displayrahmen**.
- Name im Inventar: **„Unsichtbarer Itemrahmen“**; kurze Lore: „Sichtbar, solange leer“.
- Das Item ist weiterhin ein gewöhnlicher Vanilla-Itemframe mit eindeutigem plugin-eigenem persistentem Marker. Umbenennen im Amboss erzeugt oder entfernt den Spezialstatus nicht; der Name allein ist kein Identitätsnachweis.
- Kein permanenter schwebender Text am platzierten Rahmen. Die Kennzeichnung im Inventar/Tooltip reicht aus.
- Im MVP nur normale Itemframes. Glow Itemframes bleiben Vanilla; eine leuchtende Spezialvariante kann später ergänzt werden. Unbeabsichtigte Umwandlung eines markierten Rahmens über Vanilla-Glow-Crafting darf nicht zu einem defekten oder duplizierten Spezialitem führen; im MVP diese Kombination ablehnen und dokumentieren.

### 5.2 Verhalten

| Zustand | Anzeige |
| --- | --- |
| Spezialrahmen leer | Normal sichtbar und bedienbar. |
| Spezialrahmen mit Item | Rahmen unsichtbar, Item sichtbar, normal drehbar. |
| Item entfernt | Rahmen sofort wieder sichtbar. |
| Normaler Vanilla-Rahmen | Unverändert, unabhängig vom Inhalt. |

- Auf allen von Vanilla unterstützten Befestigungsflächen platzierbar. Karten, Kompasse und andere gültige Items funktionieren wie in Vanilla; keine Änderung an Rotation, Kartenanzeige, Comparator-Verhalten oder Hitbox.
- Kein `fixed`-Modus, keine zusätzliche Unzerstörbarkeit und kein Schutz vor anderen Spielern. Es bleibt ein normales dekoratives Objekt.
- Beim Platzieren wird der Marker des Items auf die Entity übertragen. Sichtbarkeit wird vom tatsächlichen Inhalt abgeleitet; abgebrochene Interaktionen ändern sie nicht.
- Beim Abbauen wird der markierte Rahmen mit Namen/Lore korrekt zurückgegeben, wenn Vanilla einen Rahmen droppen würde. Das enthaltene Item wird exakt einmal nach Vanilla-Regeln gedroppt. Keine zusätzlichen Drops in Creative, bei deaktivierten Entity-Drops oder wenn ein Ereignis den Abbau verhindert.
- Explosion, Verlust des Trägerblocks, Entity-Schaden, Chunk-Unload/Load und Neustart beachten. Normale Vanilla-Rahmen niemals global umschalten.
- Kein Duping durch mehrere Interaktionen im selben Tick, Drop-Ersatz, Creative oder Umwandlung. Reale Client-E2E-Abnahme ist Voraussetzung; insbesondere Karten mit eigener Darstellung prüfen.
- Beim Deaktivieren des Moduls dürfen markierte Entities/Items nicht zerstört oder in normale Rahmen umgeschrieben werden. Sichtbarkeit geladener Spezialrahmen beim ordentlichen Disable auf sichtbar zurücksetzen; nach Reaktivierung anhand des Inhalts wiederherstellen. Bei Hard-Crash oder Entfernen der JAR können bereits gespeicherte unsichtbare Entities verbleiben, bis das Modul wieder geladen oder kontrolliert bereinigt wird.

## 6. Holzverarbeitung im Steinschneider (`recipes` / `woodcutting`)

### 6.1 Grundprinzip

Der normale Vanilla-Steinschneider wird zusätzlich zum Holzschneider. Kein neuer Block, keine neue GUI und kein Command. Alle auf dem Ziel-Build vorhandenen **Holzfamilien** erhalten konsistente Rezepte für ihre verfügbaren strukturellen Varianten, einschließlich Nether-Holz, Bambus und neu hinzugekommener Holzarten. Die Liste wird gegen den tatsächlichen Material-/Recipe-Registry-Stand des gepinnten Builds geprüft, nicht auf eine veraltete feste Liste von Holzarten begrenzt.

**MVP-Auswahl:** gleichartige Baumaterialien und einfache Holzformen. Nicht jeder Gegenstand, der Holz enthält, wird zu einem Steinschneider-Output. Ein Steinschneider-Rezept verbraucht einen einzelnen Eingabeblock, daher bleiben komplexe Produkte mit zusätzlichen Zutaten oder höherem Materialbedarf (z. B. Türen, Falltüren, Zauntore, Schilder, Boote, Truhen, Werkbänke, Redstone-Bauteile) vorerst beim normalen Crafting. Das verhindert stark verbilligte Funktionsblöcke und hält das Menü übersichtlich. Diese Scope-Entscheidung ist ein Vorschlag zur Freigabe.

### 6.2 Mengen und Varianten

| Eingabe | Auswahl im Stonecutter | Ausgabe |
| --- | --- | ---: |
| 1 Planke einer Holzfamilie | Treppe derselben Familie | 1 |
| 1 Planke | Stufen/Slabs derselben Familie | 2 |
| 1 Planke | Zaun derselben Familie (falls vorhanden) | 1 |
| 1 Stamm, Holzblock, entrindeter Stamm/Block bzw. Nether-Stem/Hyphae | Zugehörige Planken | 4 |
| 1 solcher Stamm/Holzblock | Zugehörige Treppen | 4 |
| 1 solcher Stamm/Holzblock | Zugehörige Stufen/Slabs | 8 |
| 1 solcher Stamm/Holzblock | Zugehörige Zäune | 4 |
| 1 Stamm/Holzblock/Stem/Hyphae (unentrindet) | Passende entrindete Variante | 1 |
| 1 Bambusblock oder entrindeter Bambusblock | Bambusplanken / Bambustreppe / Bambusstufe / Bambuszaun | 2 / 2 / 4 / 2 |
| 1 unentrindeter Bambusblock | Entrindeter Bambusblock | 1 |
| 1 Bambusplanke | Bambusmosaik | 1 |
| 1 Bambusmosaik | Bambusmosaiktreppe / Bambusmosaikstufe | 1 / 2 |
| **1 normaler Bambusblock** | **Bambus (Item)** | **8** |

- Bambus hat in Vanilla nur zwei Planken pro Block, deshalb keine 4er-Ausbeute wie normale Stämme. Rückgewinnung: exakt 8 Bambus, nicht 9; der normale 9-Bambus-Craftingweg zum Block bleibt unverändert. Kein Rückrezept für den entrindeten Bambusblock (bewusst vorgeschlagen, da es kein normaler Kompressionsblock mehr ist).
- Keine Konvertierung zwischen verschiedenen Holzarten, kein Rückcraften von Planken, Stufen, Treppen oder Zäunen zu Stämmen, keine unentgeltliche 1:1-Umwandlung von Stämmen in allseitige Holzblöcke, keine Rückumwandlung von Mosaik in Planken oder von entrindetem in unentrindetes Holz.
- Rezeptmengen dürfen nie Ressourcen vermehren, wenn man beliebig zwischen Vanilla- und Custom-Rezepten wechselt. Erlaubte Effizienz: 1 Planke → 1 Treppe statt Vanilla 6 → 4; 1 Planke → 2 Stufen bleibt Vanilla-effizient.
- Ausschließlich gültige, vorhandene Materialvarianten registrieren; keine erfundenen Treppen, Zäune oder Slabs. Falls ein Rezept bereits nativ existiert, nicht doppelt registrieren oder Vanilla überschreiben.
- Bestehende Steinrezepte bleiben unverändert. Alle neuen Rezepte sind für alle Spieler verfügbar, inkl. normalem Shift-Klick/Stack-Verarbeitung.

## 7. Daily, Weekly und Monthly Recaps (`recap`)

### 7.1 Termine und Zeiträume

Zeitzone **`Europe/Berlin`** (automatische Sommer-/Winterzeit). Es handelt sich um reale Uhrzeiten, nicht Minecraft-Tage oder Server-Uptime.

| Recap | Veröffentlichung | Auswertungszeitraum |
| --- | --- | --- |
| Daily | Jeden Tag, 23:30 Uhr | Letzter Daily-Stichtag 23:30 bis aktueller 23:30 |
| Weekly | Sonntag, 22:00 Uhr | Letzter Sonntag 22:00 bis aktueller Sonntag 22:00 |
| Monthly | Letzter Kalendertag des Monats, 18:00 Uhr | Letzter Monats-Stichtag 18:00 bis aktueller Monats-Stichtag 18:00 |

**Festlegung:** Zeiträume sind halb-offen `[Beginn, Ende)` und je Recap-Art lückenlos. Ereignisse am Ende zählen zum nächsten Zeitraum. Damit gehen auch Aktivitäten nach Sonntag 22:00 oder nach Monatsende 18:00 nicht verloren. Die ersten/letzten Stunden eines Kalenderzeitraums können deshalb vom klassischen Kalendertag, der Kalenderwoche oder dem Kalendermonat abweichen; im Recap steht immer der genaue Zeitraum. Weekly/Monthly werden aus denselben zeitlich zugeordneten Messdaten berechnet, nicht blind aus bereits veröffentlichten Daily Recaps, da die Stichtage unterschiedlich sind.

- Jeder Recap wird automatisch als kompakter farbiger Chat-Block an aktuell online befindliche Spieler veröffentlicht und dauerhaft archiviert. Kein Chat-Spam durch mehrere Einzelmeldungen pro Spieler oder Kategorie. Die privaten `/recap`-Commands sind jederzeit nutzbar.
- Wenn niemand online ist, wird der Recap trotzdem gespeichert. Beim nächsten Login keine automatische Nachhol-Flut.
- War der Server zum Stichtag offline, fehlende Zeiträume beim nächsten Start aus tatsächlich erfassten Daten nachtragen, mit Kennzeichnung „nachgetragen“; nicht vergangene Online-Zeit erfinden. Nur der neueste verspätete Rückblick je Art darf optional automatisch angekündigt werden; Standard: nur archivieren.
- Bei zwei zeitgleichen Terminen entstehen getrennte, eindeutig benannte Archiv-Einträge. Keine Verschiebung oder Auslassung.
- Der erste Zeitraum nach Einführung ist gegebenenfalls unvollständig, mit sichtbarem Hinweis „Erfassung seit …“. Kein erfundener Backfill, wenn historische Zeitauflösung fehlt.
- Jede Kombination aus Recap-Art und Abschlusszeit ist eindeutig. Kein erneutes Erzeugen oder Zurücksetzen nach Restart. Veröffentlichung erst nach erfolgreicher Speicherung; Crash zwischen Speicherung/Versand ist nicht atomar über SQLite und Chat lösbar. Archiv ist maßgeblich; lieber eine selten verpasste Auto-Meldung (per Command abrufbar) als doppelte Broadcasts.

### 7.2 Statistiken

| Kategorie | Messgröße |
| --- | --- |
| Spieler online gewesen | Anzahl unterschiedlicher berechtigter Accounts mit öffentlich sichtbarer Session im Zeitraum; Namensliste im Detail-/Abruftext. |
| Gleichzeitige Spieler | Höchste Zahl öffentlich sichtbarer berechtigter Spieler im Zeitraum. |
| Community-Spielzeit | Summe der erfassten öffentlich sichtbaren Online-Zeit; parallele Sessions addieren sich. |
| Platzierte Blöcke | Erfolgreiche Spielerplatzierungen, Multi-Block-Placement ohne doppelte Zählung. |
| Abgebaute Blöcke | Erfolgreich vom Spieler abgebaute Blöcke; keine automatisch durch Maschinen/Explosionen entfernten Blöcke als persönliche Leistung. |
| Mob-Kills | Getötete Nicht-Spieler-Mobs mit gültiger Spieler-Zuordnung (auch zurechenbare Projektile); keine Spieler-Kills. |
| Verzauberungen | Anzahl erfolgreicher Verzauberungsvorgänge am Zaubertisch, ein verzaubertes Item = ein Vorgang, nicht Anzahl der einzelnen Enchantments; auch verzauberte Bücher. |
| Gelaufene Distanz | Zu Fuß: Gehen, Sprinten, Schleichen; keine Teleports, Fahrzeuge oder Elytra-Strecke. |
| Elytra-Distanz | Optionaler eigener Wert für tatsächlich erfasste Gleitstrecke; nur wenn die Vanilla-Statistik auf dem Zielbuild zeitlich korrekt messbar ist. |
| Angelfänge | Erfolgreiche Angel-Fänge gemäß festgelegter Vanilla-Statistik. |
| Totems ausgelöst | Erfolgreiche Totem-Rettungen. |
| Spawn-Nutzungen | Erfolgreiche `/spawn`-Teleports, keine abgebrochenen Versuche. |
| Tode | Anzahl Tode; nur als Gesamtsumme, kein „meiste Tode“-Sieger im Recap. |

**Ausdrücklich ausgeschlossen:** separate Diamanterz-/Diamanten- und Ancient-Debris-Wertungen (auch kein Mining-Sieger nach Erzsorte), Player-Kills, K/D, ausgeteilter PvP-Schaden, PvP-Rewards. Diamant- und Ancient-Debris-Blöcke zählen wie andere Blöcke ausschließlich in der allgemeinen Zahl abgebauter Blöcke. Der bestehende v1.3-Leaderboard-Datensatz bleibt unverändert.

- Die öffentlichen Highlights sind maximal drei bis fünf je Rückblick: z. B. Baumeister (platziert), Bergarbeiter (alle Blöcke), Jäger (Mob-Kills), Verzauberer (Zaubertisch), Entdecker (Fuß-/Elytra-Distanz), Angler. Daily maximal drei Highlights, Weekly/Monthly maximal fünf, nach einer festen Prioritäts-/Rotationsregel. Gleichstände ausweisen, Nullwerte nicht als Rekord feiern.
- Keine Items, XP, Ränge, Belohnungen, Strafen oder Wettbewerbssaisons. Keine Anti-Farm-Logik nötig: Mobfarmen sind ein akzeptierter Teil von Lategame-Survival.
- Nur tatsächlich beobachtete, gültige Aktivitäten zählen. Creative-/Spectator- und versteckte Vanish-Aktivitäten sind ausgeschlossen. Standardmäßig auch konfigurierte Test-/Staff-UUIDs ausschließen; **sichtbar spielende Survival-OPs können ausdrücklich für Recaps zugelassen werden**, ohne die bestehende OP-Ausschlussregel der Leaderboards zu ändern. Policy einheitlich für Online-Listen, Summen, Rekorde und Highlights anwenden. Keine nachträgliche Offenlegung früherer versteckter Aktivität durch `/unvanish`.
- Bei Online-Zeit und gleichzeitiger Spielerzahl müssen Sichtbarkeitswechsel sowie Gamemode-/Session-Wechsel berücksichtigt werden. Ein ausschließlich versteckter Admin taucht weder als Name noch als numerischer zusätzlicher Spieler im Recap auf.
- AFK ist kein Ausschlussgrund für Community-Online-Zeit; kein heimlicher Wechsel der `/playtime`-Definition. Optional separat aktive Zeit nur dann ausweisen, wenn sie korrekt ab v1.6 erfasst wird.
- Der öffentliche Chat zeigt die Zahl der Online-Gewesenen sowie eine begrenzte, lesbare Namensliste; wenn mehr als zehn Namen, nur Anzahl und Hinweis auf `/recap`-Detail. Der Abruf stellt die vollständige Liste paginiert bereit. Keine Koordinaten oder privaten Chat-Inhalte.

### 7.3 Beispiel (fiktive Werte)

```text
══════════ ILLUNIUM | DAILY RECAP ══════════
Zeitraum: 27.11. 23:30 – 28.11. 23:30

Spieler: 14 aktiv gewesen | Peak: 9 gleichzeitig
Gemeinsame Online-Zeit: 63h 42m
Blöcke platziert: 28.492 | Abgebaut: 41.208
Mob-Kills: 1.263 | Verzauberungen: 37
Zu Fuß: 127,4 km | Angelfänge: 52
Totems: 4 | Tode: 6 | Spawn-Teleports: 11

Baumeister: Spieler A – 8.420 Blöcke platziert
Jäger: Spieler B – 489 Mob-Kills
Verzauberer: Spieler C – 12 Verzauberungen

Alle Details: /recap daily
═══════════════════════════════════════════
```

Weekly und Monthly verwenden dieselbe visuelle Sprache, zeigen die Gesamtsummen des jeweiligen Zeitraums, zusätzliche Highlights und gegebenenfalls neu erreichte Chronik-Rekorde. Kein Inventar-GUI, kein Bossbar-Overlay und keine dauerhafte Sidebar.

## 8. Architektur und Repository-Anknüpfung

Der geprüfte Repository-Stand enthält v1.5 (Beacons, Emotes, Playtime-Farben), die sechs bestehenden Custom-Rezepte, Group Chest/Chat, Leaderboard-Tracking, `PlaytimeReadService`, `VisibilityService` und `AppearanceService`. Datenbankschema derzeit V5. Das ist der geprüfte Quellstand, keine Aussage zum derzeit laufenden Produktions-JAR.

| Vorhandener Baustein | Nutzung in v1.6 |
| --- | --- |
| `recipes/RecipesModule.java` | Rezeptregistrierung, Discovery, neue Stonecutting-/Displayframe-Rezepte. |
| `appearance/AppearanceService.java` | AFK als eigener Anzeigezustand; Prefix, Namensfarbe und Herz bleiben getrennt. |
| `playtime/PlaytimeReadService.java` | Historische Gesamtspielzeit read-only, keine zweite Playtime-Datenbank. |
| `leaderboard/CustomMetricTracker.java`, `VanillaStatisticReader.java` | Vorhandene Regeln/Zähler wiederverwenden oder gemeinsame Statistik-Erfassung extrahieren, wo sinnvoll. |
| `spawn/SpawnTeleportSucceeded.java` | Erfolgreiche Spawn-Teleports als Quelle für Recaps. |
| `core/VisibilityService.java` | Einzige Quelle für öffentliche Anwesenheit; keine Abfrage von Vanish-Interna. |
| `core/module/Modules.java`, `ModuleContext` | Module und schlanke gemeinsame Read-/Event-Schnittstellen. |
| `storage/Database.java` | Additive Migration(en) ab V6, falls beim Implementierungsstart noch V5 aktuell ist. |

Technische Leitplanken (für den späteren Implementation Plan):

- `history`, `recap`, `afk`, `displayframes` als abgegrenzte Features; Holzschnitt und Rezeptbuch als Erweiterung des Recipes-Moduls. History und Recap teilen einen kleinen read-only Statistikdienst. Feature-Abhängigkeiten explizit und bei Deaktivierung sinnvoll behandelt; keine doppelten Listener oder doppelte Zählung.
- Persistente zeitlich zugeordnete Statistik-Deltas bzw. hinreichend feine Buckets (Stichtage exakt abgrenzen), pro UUID und Metrik; Session-/Peak-Messung passend zu den Sichtbarkeitsintervallen. Kein Vollscan aller Offline-Spieler alle Ticks, kein permanentes ungefiltertes Event-Log aller einzelnen Blockaktionen.
- Vanilla-All-Time-Snapshots allein reichen für präzise Daily-/Weekly-/Monthly-Zuordnung und Vanish-Filter nicht aus. Ereignisse bzw. verifizierte Vanilla-Statistik-Deltas zeitnah erfassen, begrenzt puffern, regelmäßig persistieren; bei Restart/Reconnect/Reset keine negativen oder doppelten Deltas. Unzuverlässige optionale Messwerte auslassen statt schätzen. Aktuelle Bukkit-API nur auf dem Server-Thread; SQL/Sortierung/Archivabfragen asynchron entsprechend vorhandener Architektur.
- Checkpoint- und Shutdown-Flush, idempotente Batch-/Archiv-IDs, Fehler-/Retry-Verhalten. Bei Hard-Crash kann uncommittete Aktivität verloren gehen; dokumentierter maximaler Checkpoint-Zeitraum, keine erfundenen Werte. Erst nach persistiertem Abschluss veröffentlichen.
- Für Frames persistenten Item-/Entity-Marker verwenden, keine separate Koordinaten-Datenbank als einzige Identität. Geladene Frames bei Chunk-/Entity-Load und nach Neustart synchronisieren; kein dauerhafter Scan aller Welt-Chunks.
- Keine NMS-/Packet-Hacks, wenn die stabile API genügt. Die aktuelle öffentliche API-Dokumentation gehört zur 26.3-Familie und kann einen neueren Build dokumentieren: jede konkret verwendete Methode gegen den tatsächlich gepinnten Build 207 kompilieren und auf Staging testen. Kein stillschweigendes Paper-Upgrade.

### 8.1 Vorgeschlagene Konfiguration

```yaml
modules:
  history: true
  recap: true
  afk: true
  displayframes: true
  # recipes bleibt bestehendes Modul

recipes:
  discover-on-join: true
  woodcutting-enabled: true
  # Displayframe-Rezept nur registrieren, wenn displayframes aktiv ist.

afk:
  automatic: true
  idle-seconds: 300

history:
  launch-date: '' # tatsächliches Projektstartdatum eintragen

recap:
  timezone: Europe/Berlin
  daily: '23:30'
  weekly-day: SUNDAY
  weekly: '22:00'
  monthly: '18:00' # immer letzter Kalendertag
  broadcast-missed: false
  include-visible-survival-ops: false
  excluded-uuids: [] # Testaccounts etc.
```

Bestehende Config darf nicht überschrieben werden. Neue Keys mit kompatiblen Defaults ergänzen. Keine Secrets oder Discord-Token. Einstellungen/Abhängigkeiten validieren; `history` zeigt bei deaktiviertem `recap` nur verfügbare gespeicherte Historie bzw. klaren Hinweis, statt Fehlern oder erfundenen Zahlen.

## 9. MVP-Abnahme (Release-Gate)

### H — Chronik

- [ ] `/history` funktioniert für normale Spieler; tatsächlicher Projektstart bzw. klarer Hinweis bei fehlendem Datum.
- [ ] Weltalter, Gesamtsummen, Rekorde und Meilensteine korrekt beschriftet; Meilensteine werden nur einmal gespeichert.
- [ ] Alte Playtime/Leaderboard-Daten unverändert; keine doppelte Addition oder erfundene frühere Tageswerte.
- [ ] Historische Recaps weiterhin nach Neustart abrufbar, inklusive eindeutigem Zeitraum.

### A — AFK

- [ ] `/afk` setzt und entfernt den Status; automatische Erkennung nach fünf Minuten.
- [ ] Aktive Bewegung und andere echte Interaktionen beenden AFK sofort; passive Drift allein nicht.
- [ ] AFK-Name kursiv/dunkelgrau nur im Tab, danach ursprüngliche bzw. inzwischen aktualisierte Playtime-Farbe.
- [ ] Gruppe, Marriage, Nametag und Vanish bleiben korrekt; AFK wird beim Quit entfernt.
- [ ] Keine Auswirkung auf Playtime, Farmen, Gesundheit, Spawn-Cooldown oder Login.

### R/F/W — Rezepte und Rahmen

- [ ] Alle sechs vorhandenen Custom-Rezepte unverändert und im passenden Rezeptbuch sichtbar/anklickbar; neuer Rahmen ebenfalls.
- [ ] Normaler Rahmen unverändert; Spezialrahmen sichtbar wenn leer, unsichtbar wenn befüllt; Item-Drehung und Entnahme funktionieren.
- [ ] Marker über Item-Stack, Platzieren, Abbau, Chunk-Reload und Server-Restart erhalten; kein Dupe bei Explosion, Support-Break, Creative, abgebrochener Interaktion oder Spezial-Glow-Umwandlung.
- [ ] Holzrezepte für alle gültigen Familien, auch Nether/Bambus und weitere Holzarten des Zielbuilds, im Stonecutter-Menü verfügbar.
- [ ] Treppen/Slabs/Zäune und Stamm-Ausbeute entsprechen Mengenmatrix. Bambusblock ergibt exakt acht Bambus; kein Materialgewinn über Rezeptzyklen.
- [ ] Vanilla-Steinrezepte, Shift-Crafting, Shift-Klick, Rezeptbuch und /gec-Interaktionen bleiben korrekt.

### D — Recaps

- [ ] Simulierte und reale Stichtage: 23:30 täglich, Sonntag 22:00, letzter Kalendertag 18:00; Monate mit 28/29/30/31 Tagen und Sommer-/Winterzeit.
- [ ] Keine Lücken oder Überschneidungen innerhalb einer Recap-Art; Ereignis genau auf Stichtag zählt einmal in den Folgezeitraum. Weekly/Monthly korrekt unabhängig von Daily-Cutoff.
- [ ] Spielerzahl, Peak, Online-Zeit, Bau-/Abbau-Zahlen, Mob-Kills, Verzauberungen, Distanz, Fänge, Totems, Spawn-Erfolge und Tode korrekt; keine Doppelzählung durch alte Tracker, Multiplace oder Retry.
- [ ] Keine separaten Diamant-/Ancient-Debris- oder PvP-Kategorien. Verzauberung am Tisch zählt einmal, Amboss/Grindstone/abgebrochener Vorgang nicht.
- [ ] Vanish-Aktivität nicht öffentlich sichtbar, auch nicht in Aggregaten, Highlights oder gespeicherter Namensliste; sichtbare Survival-OPs nur gemäß expliziter Konfiguration.
- [ ] Offline-Stichtag, erster Teilzeitraum, fehlende Daten, Neustart während Flush und erneute Ausführung sauber behandelt; keine doppelten Broadcasts.
- [ ] `/recap`-Abruf privat, keine Chat-Spam-Schleife; archivierte Werte unveränderlich.

### Gemeinsames Release-Gate

- [ ] `./gradlew clean check build --no-daemon` mit Java 25 und gepinnter Paper-API erfolgreich.
- [ ] Datenbankmigration aus V5 auf Kopie einer realistischen Testdatenbank; alle alten Module und Daten intakt. Keine ausgelieferte Migration ändern.
- [ ] Isolierter Paper-Server und echte Vanilla-Clients: Rezeptbuch, Stonecutter, Frame-Drops, AFK-Tablist und Vanish-Integration manuell abgenommen.
- [ ] Recap-Lasttest mit typischer Forever-World-Aktivität; keine sichtbaren Tick-Spitzen oder blockierenden Massenscans.
- [ ] README, Commands, Konfiguration, Architektur, Changelog und Entwicklungstests dokumentiert.
- [ ] Vor Rollout konsistentes Backup von DB, Config und Welt/Entity-Daten; Rollback beachten: ältere JAR akzeptiert neueres Schema nicht. Welt- und DB-Restore nicht unkoordiniert gegeneinander ausführen; seit Backup entstandene Änderungen können verloren gehen.
- [ ] Menschliche Produktionsfreigabe; kein automatisches Deployment allein durch CI oder `latest`-Release.

## 10. Bewusst festgelegte Vorschläge zur Freigabe

Diese Details waren nicht vollständig vorgegeben und sind für dieses MVP konkretisiert:

1. AFK nach fünf Minuten, manuell togglebar, dunkelgrau/kursiv statt echter Transparenz.
2. Displayrahmen-Rezept: normaler Rahmen + Glasscheibe; nur normale Rahmen, keine Glow-Variante im MVP.
3. Holzschnitt umfasst alle Holzfamilien, einfache Strukturformen und Entrinden. Komplexe Funktionsgegenstände bleiben beim Crafting; normaler Bambusblock → 8 Bambus, entrindeter nicht.
4. Recaps sind stichtagsbasierte, lückenlose Intervalle in deutscher Zeitzone statt klassischer Kalenderintervalle mit vorzeitig veröffentlichten, unvollständigen Summen.
5. Enchants = erfolgreiche Zaubertisch-Vorgänge, nicht Amboss-Kombinationen oder einzelne enchantment types.
6. Chronik enthält kosmetische Meilensteine und dokumentierte Rekorde; keine automatische Rekonstruktion fehlender Vergangenheit. Projektstartdatum und eventuelle Testaccount-Ausschlüsse vor Einführung festlegen.
7. Recaps/Chronik unabhängig von bestehenden Leaderboards; OPs standardmäßig ausgeschlossen, explizite Option für sichtbar Survival-spielende OPs. Keine Diamant-/Ancient-Debris-Highlights, kein PvP-Ranking.

## 11. Referenzen für die anschließende Umsetzung

- Repository: https://github.com/illuuuuusion/illunium-custom — `docs/plans/`, `src/main/java/de/illunium/custom/`, `src/main/resources/`.
- Paper 26.3 API: https://jd.papermc.io/paper/26.3/index.html
- ItemFrame-Sichtbarkeit: https://jd.papermc.io/paper/26.3/org/bukkit/entity/ItemFrame.html
- Recipe-/Stonecutter-API: https://jd.papermc.io/paper/26.3/org/bukkit/inventory/package-summary.html
- Vanilla-Holz- und Bambusmengen: https://minecraft.wiki/w/Planks ; https://minecraft.wiki/w/Bamboo_Mosaic ; https://minecraft.wiki/w/Stairs

**Definition of Done:** Alle vereinbarten Features sind nutzbar, die Daten bestehen Neustarts, der Vanilla-Client benötigt keine Erweiterung, bestehende Funktionen bleiben intakt und alle verpflichtenden Abnahmen sind auf Staging dokumentiert. Dieses Dokument autorisiert weder einen GitHub-Commit noch einen Rollout.
