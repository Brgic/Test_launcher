<p align="center">
  <img src="docs/banner.png" alt="Lumen TV" width="820">
</p>

<p align="center">
  <a href="https://github.com/Brgic/Test_launcher/releases/latest/download/LumenTV.apk"><b>⬇️ Neueste APK herunterladen</b></a>
  &nbsp;·&nbsp;
  <a href="https://github.com/Brgic/Test_launcher/releases">Alle Versionen</a>
  &nbsp;·&nbsp;
  <a href="#-schnellstart">Schnellstart</a>
  &nbsp;·&nbsp;
  <a href="#-home-assistant">Home Assistant</a>
</p>

<p align="center">
  <img alt="Version" src="https://img.shields.io/github/v/release/Brgic/Test_launcher?label=Version&color=f5a623">
  <img alt="Android" src="https://img.shields.io/badge/Android-5.0%2B-3b404a">
  <img alt="Bibliotheken" src="https://img.shields.io/badge/Bibliotheken-keine-3b404a">
</p>

Ein schlanker Launcher für Android TV und Google TV im Stil von Apple TV: dein Hintergrund, die Uhr und
eine einzige Leiste mit deinen Favoriten – ohne Werbung, ohne Empfehlungen, ohne Tracking.
Gebaut nur mit dem Android-Framework, deshalb ist die APK rund 110 KB gross und läuft auch auf
schwachen Fernsehern flüssig.

<p align="center">
  <img src="docs/startbildschirm.png" alt="Aufbau des Startbildschirms" width="860"><br>
  <sub>Aufbau des Startbildschirms (Darstellung): Nachricht aus Home Assistant, Favoritenleiste, Knöpfe für Szenen</sub>
</p>

---

## ✨ Funktionen

| | |
|---|---|
| 🏠 **Ruhiger Startbildschirm** | Hintergrund, Uhr oben rechts, darunter eine Leiste mit deinen Favoriten. „Alle Apps“ ist immer die letzte Kachel. |
| 🎨 **Drei Kachelstile** | **Nur Text** (Standard) · **Dezent** mit gedämpften Icons · **Farbig** mit den offiziellen TV-Bannern. |
| 🖼️ **Hintergründe** | 8 Vorlagen (Farbverläufe und Schwarz) oder eigene Bilder vom Gerät. Eigene Bilder werden abgedunkelt, damit die Schrift lesbar bleibt. |
| 🔔 **Nachrichten aus Home Assistant** | Karten oben links, auch über Netflix & Co., mit Bild (z. B. Kamera-Schnappschuss). |
| 🔘 **Knöpfe für Szenen und Skripte** | Was in Home Assistant das Label „Lumen TV“ trägt, erscheint als Knopf unter den Favoriten. |
| 🎛️ **Fernbedienungstasten belegen** | Assistant-, Netflix- oder Herstellertasten öffnen eine App oder starten ein Skript. |
| ✏️ **Alles anpassbar** | Kacheln verschieben, umbenennen, ausblenden. Neue Apps erscheinen von selbst. |
| ⚡ **Flüssig** | Kacheln werden vorgerendert, Animationen laufen auf der GPU. |

---

## 🚀 Schnellstart

1. **APK holen:** [LumenTV.apk](https://github.com/Brgic/Test_launcher/releases/latest/download/LumenTV.apk) herunterladen.
2. **Auf den TV bringen:**
   ```bash
   adb connect <TV-IP>
   adb install -r LumenTV.apk
   ```
   Ohne PC geht es auch mit „Send Files to TV“ und einem Dateimanager.
3. **Als Startbildschirm setzen:**
   - *Klassisches Android TV:* Home-Taste → „Lumen TV“ → „Immer“.
   - *Google TV* (Chromecast, neuere Sony/TCL): Google lässt keine Auswahl zu, siehe [Google TV](#-google-tv).
4. **Fertig.** Favoriten mit langem OK in „Alle Apps“ hinzufügen.

---

## 🎮 Bedienung

| Wo | Taste | Was passiert |
|---|---|---|
| Favoriten | **OK** | App öffnen |
| Favoriten | **lange OK** / Menü | Verschieben · Entfernen · Umbenennen · App-Info · Deinstallieren |
| Favoriten | **▲** | zu den Nachrichten |
| Favoriten | **▼** | zu den Home-Assistant-Knöpfen, dann zu „Alle Apps“ |
| „Alle Apps“-Kachel | **lange OK** | Hintergrund wählen · ausgeblendete Apps wieder zeigen |
| App-Liste | **lange OK** | Zu Favoriten · Umbenennen · Ausblenden · App-Info · Deinstallieren |
| Nachricht | **OK** / **lange OK** | Ausblenden / Alle löschen |

> **Tipp:** „Umbenennen“ funktioniert für jede Kachel, auch für „Einstellungen“ und „Alle Apps“.
> „Original“ holt den App-Namen zurück.

---

## 🏡 Home Assistant

### Nachrichten auf dem TV

Nachrichten erscheinen oben links als Karte (höchstens 4, nach 6 Stunden automatisch weg).

1. Die IP des TVs steht in „Alle Apps“ unter **Home Assistant**, dort gibt es auch „Test senden“.
2. In Home Assistant: *Einstellungen → Geräte & Dienste → Integration hinzufügen →*
   **Notifications for Android TV / Fire TV** und die IP eingeben.
3. In Automationen die neue Aktion nutzen:

```yaml
action: notify.lumen_tv
data:
  title: Haustür
  message: Es hat geklingelt
  data:
    image:
      url: http://homeassistant.local:8123/api/camera_proxy/camera.haustuer
```

Damit Nachrichten auch **über anderen Apps** erscheinen (z. B. während Netflix), einmalig:

```bash
adb shell appops set ch.lumen.tvlauncher SYSTEM_ALERT_WINDOW allow
```

<details>
<summary>🔒 Sicherheit und technische Details</summary>

- Der Empfänger lauscht auf **Port 7676** und startet beim Hochfahren automatisch als stiller Hintergrunddienst,
  auch wenn der TV direkt ins Live-TV startet.
- Nur freigegebene Absender dürfen senden, alle anderen bekommen `403`. Freigegeben ist die IP von Home Assistant
  (`ALLOWED_SENDERS` in `NotifyServer.java`), weitere stehen in `allowed_senders.txt` (siehe unten).
  Die IP von Home Assistant am besten im Router fest reservieren.
- Statt der Integration geht auch ein einfacher POST mit JSON: `{"title": "...", "message": "..."}`.
- Empfänger von Hand starten: `adb shell am broadcast -n ch.lumen.tvlauncher/.BootReceiver`

</details>

### Knöpfe für Szenen und Skripte

Unter der Favoritenleiste erscheinen Knöpfe für Szenen und Skripte aus Home Assistant.

- Welche Knöpfe es gibt, bestimmt das Label **„Lumen TV“** in Home Assistant.
- Home Assistant schickt die Liste als Nachricht mit dem Titel `lumen:buttons`
  (Automation „Lumen TV: Knöpfe an TV senden“).
- Ein Knopfdruck ruft einen geheimen, nur im Heimnetz erreichbaren Webhook auf
  (Automation „Lumen TV: Knopf ausführen“). Ausgeführt wird nur, was das Label trägt. Auf dem TV liegt kein Token.

### Tasten der Fernbedienung belegen

Lumen bringt einen Bedienungshilfen-Dienst mit, der Tasten abfängt. Einmal aktivieren:

```bash
adb shell settings put secure enabled_accessibility_services ch.lumen.tvlauncher/.KeyService
adb shell settings put secure accessibility_enabled 1
```

- **Assistant-, Sprach- oder Suchtaste:** startet das Ziel aus `"remote_key": "script.xyz"` in der Knopfliste.
- **Beliebige Tasten:** in `key_actions.txt` je Zeile `Tastencode=Ziel`. Das Ziel ist ein Paketname (App öffnen)
  oder `scene.x` / `script.x`:
  ```text
  375=org.xbmc.kodi
  779=com.plexapp.android
  4140=script.playstation_starten
  ```
- Welche Codes deine Fernbedienung sendet, steht nach einem Tastendruck in `keylog.txt`.

---

## 🗂️ Einstellungen per Datei (ADB)

Alle Dateien liegen in `/sdcard/Android/data/ch.lumen.tvlauncher/files/`. So lässt sich ein TV auch
aus der Ferne einrichten.

| Datei | Inhalt | Wird … |
|---|---|---|
| `allowed_senders.txt` | IPs, die Nachrichten schicken dürfen (eine pro Zeile) | laufend gelesen |
| `favorites.txt` | Paketnamen der Favoriten, in Reihenfolge | einmal übernommen → `favorites.applied` |
| `hidden.txt` | Paketnamen, die in „Alle Apps“ verschwinden | einmal übernommen → `hidden.applied` |
| `key_actions.txt` | `Tastencode=Ziel` pro Zeile | laufend gelesen |
| `remote_keys.txt` | zusätzliche Tastencodes für die Assistant-Funktion | laufend gelesen |
| `keylog.txt` | die zuletzt gedrückten Tastencodes | vom Launcher geschrieben |

Beispiel:

```bash
adb shell "echo 192.168.1.18 >> /sdcard/Android/data/ch.lumen.tvlauncher/files/allowed_senders.txt"
```

---

## 📺 Google TV

Google TV lässt keinen anderen Startbildschirm auswählen. Zwei Wege:

- **Ohne Systemeingriff:** Mit der App „Button Mapper“ die Home-Taste auf Lumen TV legen.
- **Per ADB** den Google-Launcher abschalten (auf eigene Verantwortung):
  ```bash
  adb shell pm disable-user --user 0 com.google.android.apps.tv.launcherx
  adb shell pm disable-user --user 0 com.google.android.tungsten.setupwraith
  adb shell cmd package set-home-activity ch.lumen.tvlauncher/.MainActivity
  ```
  Rückgängig: `adb shell pm enable com.google.android.apps.tv.launcherx` (und `…setupwraith`).

> ⚠️ Auf manchen Geräten richtet `setupwraith` das WLAN ein. Hängt der TV am WLAN, nach dem Abschalten
> einmal neu starten und prüfen, ob die Verbindung steht.

---

## 🖼️ Eigenes Hintergrundbild

Bild per USB-Stick oder „Send Files to TV“ auf den Fernseher kopieren, dann
**lange OK auf „Alle Apps“ → Hintergrund → Bilder vom Gerät** (einmalig Zugriff erlauben).
Das Bild wird auf Bildschirmgrösse zugeschnitten, abgedunkelt und im Launcher gespeichert. Das Original kann danach weg.

---

## 🛠️ Selbst bauen und anpassen

<details>
<summary>APK bauen</summary>

- **GitHub:** Jeder Push auf `main` startet „APK bauen“ unter *Actions*. Nach rund 3 Minuten liegt die APK als
  neues Release bereit (Tag `v<Version>-<Lauf>`).
- **Android Studio:** Ordner öffnen → *Build → Build APK(s)*.

</details>

<details>
<summary>Wo was im Code steht</summary>

| Was | Wo |
|---|---|
| Spaltenzahl der App-Liste | `COLS` in `Dims.java` |
| Zoom beim Fokus | `FOCUS_SCALE` in `TileView.java` |
| Hintergrund-Vorlagen | `Wallpaper.java` |
| Farben von Kacheln und Fokusrand | `UiKit.java` |
| Entsättigung im Stil „Dezent“ | `setSaturation` in `Images.java` |
| Nachrichten-Empfänger | `NotifyServer.java` |
| Tasten abfangen | `KeyService.java` |

</details>

<details>
<summary>Warum er flüssig läuft</summary>

- Alle Kacheln werden einmal im Hintergrund vorgerendert. Beim Scrollen werden nur fertige Bilder gezeichnet.
- Animationen laufen über die GPU (Grösse, Transparenz, Verschiebung), beim Fokuswechsel wird nichts neu angeordnet.
- Unschärfe ohne teure Filter: Das Bild wird winzig verkleinert und weich wieder hochskaliert.

</details>

## Lizenz

Der Code steht unter der [MIT-Lizenz](LICENSE).
