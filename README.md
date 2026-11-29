# Lumen TV – Android-TV-Launcher im Apple-TV-Look

Schlank (keine Bibliotheken, nur Android-Framework, APK ca. 50 KB) und auf flüssige Bewegung getrimmt.

## Was er kann
- **Ruhiger Startbildschirm:** dein Hintergrund, Uhr mit Datum oben rechts und unten eine einzige Leiste mit deinen Favoriten
- **Alle Apps** als letzte Kachel der Leiste (oder Pfeil nach unten): separate Liste mit Milchglas-Effekt
- **Kachelstil:** „Nur Text“ (App-Name auf Glas, bei Fokus weiss; Standard), „Dezent“ (Glaskacheln mit gedämpften Icons) oder „Farbig“ (offizielle TV-Banner). Umschalten oben in der App-Liste
- **Hintergrund:** 7 Farbverlauf-Vorlagen oder eigene Bilder vom Gerät. Öffnen über „Hintergrund“ in der App-Liste oder lange OK auf „Alle Apps“
- **Lange OK** (oder Menü-Taste) auf einer Favoriten-Kachel: Verschieben, Aus Favoriten entfernen, Umbenennen, App-Info, Deinstallieren
- **Lange OK** in der App-Liste: Zu Favoriten hinzufügen/entfernen, Umbenennen, App-Info, Deinstallieren
- **Umbenennen:** jede Kachel (auch „Einstellungen“ und „Alle Apps“) bekommt einen eigenen Namen; „Original“ stellt den App-Namen wieder her
- Neu installierte oder entfernte Apps erscheinen bzw. verschwinden automatisch

## Benachrichtigungen aus Home Assistant
Oben links erscheinen Nachrichten aus Home Assistant als Glaskarten (max. 4, nach 6 Stunden automatisch weg).
Pfeil nach oben aus der Favoritenleiste wählt eine Karte, OK blendet sie aus, lange OK → „Alle löschen“.

**Einrichten (einmalig):**
1. Die IP des TVs steht in der App-Liste unter „Home Assistant“ (dort gibt es auch „Test senden“).
2. Home Assistant → Einstellungen → Geräte & Dienste → Integration hinzufügen → **Notifications for Android TV / Fire TV** → IP eingeben.
3. In Automationen die neue Aktion `notify.<name>` nutzen, z. B.:
   ```yaml
   action: notify.lumen_tv
   data:
     title: Haustür
     message: Es hat geklingelt
     data:
       image:
         url: http://homeassistant.local:8123/api/camera_proxy/camera.haustuer
   ```
   Das Bild (z. B. Kamera-Schnappschuss) wird in der Karte angezeigt.

Der Launcher empfängt auf Port 7676. Alternativ geht auch JSON per POST: `{"title": "...", "message": "..."}`.

**Absicherung:** Nur die Absender in `ALLOWED_SENDERS` (`NotifyServer.java`, aktuell die IP von Home Assistant) dürfen Nachrichten schicken; alle anderen Geräte bekommen `403`. Weitere Home-Assistant-Instanzen lassen sich ohne neuen Build freigeben: eine IP pro Zeile in `/sdcard/Android/data/ch.lumen.tvlauncher/files/allowed_senders.txt` (z. B. per ADB `echo 192.168.1.18 > …`). Die IP von Home Assistant am besten im Router fest reservieren.

**Favoriten per ADB vorgeben:** eine `favorites.txt` (ein Paketname pro Zeile) im selben Ordner wird beim nächsten Start einmalig übernommen und danach in `favorites.applied` umbenannt.

**Auch über anderen Apps einblenden** (z. B. während Netflix): Der Launcher braucht dafür die Berechtigung „Über anderen Apps einblenden“. Auf den meisten TVs gibt es dafür kein Menü, daher einmalig per ADB:
```
adb shell appops set ch.lumen.tvlauncher SYSTEM_ALERT_WINDOW allow
```
Danach erscheint jede neue Nachricht 8 Sekunden lang oben links, egal welche App läuft.

Der Empfänger startet automatisch beim Hochfahren des TVs und läuft als stiller Hintergrunddienst – auch wenn der TV direkt ins Live-TV startet. Von Hand (per ADB) starten: `am broadcast -n ch.lumen.tvlauncher/.BootReceiver`

## Knöpfe für Szenen und Skripte
Über der Favoritenleiste erscheinen Textknöpfe für Home-Assistant-Szenen und -Skripte (Pfeil nach oben aus der Favoritenleiste, OK löst aus).
- Welche Knöpfe erscheinen, bestimmt das Label **„Lumen TV“** in Home Assistant (Szenen und Skripte).
- Home Assistant schickt die Liste über den Benachrichtigungs-Empfänger (Titel `lumen:buttons`) – Automation „Lumen TV: Knöpfe an TV senden“.
- Ein Knopfdruck ruft einen geheimen, nur lokal erreichbaren Webhook in Home Assistant auf – Automation „Lumen TV: Knopf ausführen“. Es wird nur ausgeführt, was das Label trägt. Kein Token auf dem TV nötig.

## Eigenes Hintergrundbild auf den TV bringen
Bild z. B. mit „Send Files to TV“ oder per USB-Stick auf den Fernseher kopieren. Danach in „Hintergrund“ → „Bilder vom Gerät anzeigen“ (einmalig Zugriff erlauben) oder „Datei auswählen…“.
Das Bild wird auf Bildschirmgröße zugeschnitten und im Launcher gespeichert. Das Original kannst du danach löschen.

## Warum er flüssig läuft
- Alle Kacheln werden einmal im Hintergrund vorgerendert. Beim Scrollen werden nur fertige Bilder gezeichnet
- Animationen laufen über die GPU (Scale, Alpha, Translation), kein Neu-Layout beim Fokuswechsel
- Unschärfe ohne teure Filter: Bild wird winzig verkleinert und gefiltert hochskaliert

## APK bauen

### Variante A: GitHub (ohne eigenen PC-Setup)
1. Neues (gerne privates) Repository auf GitHub anlegen und den Inhalt dieses Ordners hochladen.
2. Unter **Actions** startet „APK bauen“ automatisch (sonst „Run workflow“ klicken).
3. Nach ca. 3 Minuten unten beim Lauf **LumenTV-APK** herunterladen und entpacken.

### Variante B: Android Studio
Ordner öffnen → *Build → Build App Bundle(s)/APK(s) → Build APK(s)*.

## Auf den TV bringen
- Per ADB: `adb connect <TV-IP>` und `adb install app-release.apk`
- Oder ohne PC: APK z. B. mit „Send Files to TV“ übertragen und mit einem Dateimanager installieren

## Als Standard-Launcher setzen
- **Klassisches Android TV / viele Boxen:** Home-Taste drücken → „Lumen TV“ wählen → „Immer“.
- **Google TV (z. B. Chromecast, neuere Sony/TCL):** Google erlaubt dort keine Auswahl. Möglichkeiten:
  - App „Button Mapper“: Home-Taste auf Lumen TV legen (ohne Systemeingriff).
  - Oder per ADB den Google-Launcher deaktivieren (auf eigene Verantwortung):
    `adb shell pm disable-user --user 0 com.google.android.apps.tv.launcherx`
    Rückgängig: `adb shell pm enable com.google.android.apps.tv.launcherx`

## Anpassen
- Spaltenzahl der App-Liste: `COLS` in `Dims.java`
- Zoomstärke: `FOCUS_SCALE` in `TileView.java`
- Hintergrund-Vorlagen: `Wallpaper.java`
- Entsättigung im dezenten Stil: `setSaturation` in `Images.java`


## Assistant-Taste der Fernbedienung belegen

Lumen bringt einen Bedienungshilfen-Dienst mit, der die Assistant-, Sprach- oder Suchtaste abfängt und
damit eine Szene oder ein Skript in Home Assistant auslöst. Das Ziel steht als `"remote_key": "script.xyz"`
in der Knopfliste, die Home Assistant schickt. Ohne `remote_key` bleibt die Taste unverändert.

Aktivieren per ADB:

```
settings put secure enabled_accessibility_services ch.lumen.tvlauncher/.KeyService
settings put secure accessibility_enabled 1
```

Hersteller-Tasten mit eigenem Code lassen sich in `remote_keys.txt` (eine Zahl pro Zeile) im App-Ordner
ergänzen; die zuletzt gedrückten Codes stehen in `keylog.txt`.

**Mehrere Tasten frei belegen:** `key_actions.txt` im App-Ordner, eine Zeile pro Taste im Format
`Tastencode=Ziel`. Ziel ist ein Paketname (App öffnen, z. B. `1234=org.xbmc.kodi`) oder `scene.x` /
`script.x` (Home Assistant über den Webhook der Knopfliste). Die Tastencodes stehen in `keylog.txt`.

**Kacheln ausblenden:** Langer Druck auf eine App in „Alle Apps“ → „Ausblenden“. Die App bleibt installiert.
Zurückholen: lange auf „Alle Apps“ drücken → „Ausgeblendete wieder zeigen“. Per ADB lassen sich Paketnamen in
`hidden.txt` (eine Zeile pro App) im App-Ordner vorgeben; die Datei wird einmalig übernommen.
