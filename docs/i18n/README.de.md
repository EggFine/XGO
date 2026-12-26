<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="../images/de/banner-dark.webp">
  <img src="../images/de/banner-light.webp" alt="XGO | X auf Android personalisieren" width="100%">
</picture>

[English](../../README.md) &ensp; [简体中文](README.zh-Hans.md) &ensp; [日本語](README.ja.md) &ensp; [한국어](README.ko.md) &ensp; **Deutsch** &ensp; [Français](README.fr.md) &ensp; [العربية](README.ar.md)

<a href="https://github.com/EggFine/XGO/releases"><img src="../images/xgo.svg" alt="XGO Canary 0.1.0"></a>
<img src="../images/android.svg" alt="Android 13+">
<img src="../images/api.svg" alt="libxposed API 102">
<img src="../images/x.svg" alt="X 12.54.2-prod.01">

Mit dem LSPosed-Modul XGO kannst du X (Twitter) auf Android personalisieren. Passe den Startseiten-Feed, die untere Leiste, die Seitenleiste, die Suche und die Verknüpfungen in deinem Profil an.

**[Installation](#installation)** &emsp; [Funktionen](#funktionen) &emsp; [Häufige Fragen](#häufige-fragen) &emsp; [Aus dem Quellcode bauen](#aus-dem-quellcode-bauen) &emsp; [Feedback](https://github.com/EggFine/XGO/issues/new)

</div>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="../images/de/app-dark.webp">
  <img src="../images/de/app-light.webp" alt="XGO mit Funktionsübersicht, Vorschau der unteren Leiste und drei Suchmodi" width="100%">
</picture>

<sub>Die Bilder zeigen den Vorschaumodus von XGO. Welche Tabs und Menüs X anbietet, hängt vom Konto ab.</sub>

## Funktionen

- **Startseiten-Feed** Zwei Spalten, Lesekarten oder ein Beitrag pro Bildschirm. Im Vollbild wechselst du vertikal zwischen Beiträgen und horizontal zwischen Fotos. Der Pfeil links oben schaltet die Kopfleiste um. Bei Videos blendet der Knopf rechts oben Text und Aktionen aus oder ein. Die schwarze Leiste unten bleibt sichtbar. Bei übersetzten Beiträgen kannst du zum Original wechseln.
- **Feed-Filter** Für „Für dich“ und „Folge ich“ gelten getrennte Regeln, auch im Original. Filtere markierte Werbung, Reposts, Zitate, Antworten, Links oder Medientypen. Vorlagen behalten deine Stichwörter, Konten, Domains und Ausnahmen. Pause und Zurücksetzen gelten je Feed.
- **Beitragsaktionen** Im Vollbild kannst du Aktionen sortieren oder ausblenden. Zähler, Antwortfeld und Profilbild sind einzeln wählbar. Häufig genutzte Seiten kannst du oben anheften.
- **Medien speichern** Über das Downloadsymbol bei geeigneten öffentlichen Beiträgen auf der Startseite kannst du einzelne Bilder, ganze Bildserien oder freigegebene MP4-Dateien auswählen. Android speichert sie in `Download/XGO`. Geschützte oder eingeschränkte Medien werden übersprungen.
- **Kompatibilität** Der optionale Bericht zeigt erkannte Funktionen, Filtertreffer und Rückfälle auf die Originalansicht. Er enthält nur Status und Zähler und wird beim Beenden von X gelöscht.
- **Profile** Unter Funktionen → Profile speicherst du bis zu 12 Konfigurationen mit Filterlisten auf dem Gerät. Prüfe die Unterschiede, wähle einzelne Bereiche aus und mache den letzten Wechsel vor weiteren Änderungen rückgängig. Auch in der Vorschau kannst du Profile lokal speichern, ohne X zu ändern.
- **Schnellzugriff** Häufige Schalter oben in den Funktionen anordnen oder direkt in der Suche bedienen.
- **Lesen** Schriftgröße und Zeilenabstand für eigene Layouts mit Vorschau ändern. Im Vollbild lassen sich die Aktionen nach links verschieben. Die Originalansicht von X bleibt unverändert.
- **Profile übertragen** Aktuelle Einstellungen oder Profile als unverschlüsselte JSON-Datei exportieren. Filterlisten sind standardmäßig ausgenommen. Beim Import werden nur Kopien hinzugefügt. Beim Anwenden eines Profils ohne Listen bleiben die lokalen Listen erhalten.
- **Filter testen** Vergleiche beide Feeds mit Beispieltext, Konto, URL oder Beitragsart. Du siehst den Grund für jede Entscheidung. Die Eingaben bleiben nur im Arbeitsspeicher.
- **Untere Leiste** Verfügbare Tabs wie Grok ausblenden oder neu anordnen und den Post-Button mittig platzieren. Ungelesenes wie in X, als Punkt oder gar nicht anzeigen.
- **Seitenleiste** Wähle einzelne Menüpunkte aus oder starte mit der Vorauswahl **Favoriten**. Du kannst auch alle Einträge auf einmal ein- oder ausblenden.
- **Ich** Öffne dein Profil über einen zusätzlichen Tab am Ende der Leiste. Unter den Profilangaben ist Platz für Verknüpfungen, auch zu ausgeblendeten Menüpunkten.
- **Suche** Lass die Suche in der unteren Leiste oder verschiebe sie an den oberen Rand der Startseite. Lege fest, was sich beim Antippen öffnet.

### Was öffnet sich beim Tippen auf die Suche?

| Modus | Ansicht |
| :--- | :--- |
| **Trends** | Die Entdecken-Seite von X mit aktuellen Themen. Bei einer Neuinstallation ist das die Standardeinstellung. |
| **Suchverlauf** | Die Suchansicht von X mit den letzten Suchanfragen, sofern vorhanden. |
| **Direktsuche** | Ein leeres Feld ohne Trends oder Verlauf. Erst beim Absenden erhält X deine Suchanfrage. |

Die Suche oben blendet den Tab unten vorübergehend aus. Der Modus bleibt beim Verschieben erhalten. Die Direktsuche löscht keinen Verlauf. X kann weiterhin neue Suchanfragen speichern.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="../images/de/more-dark.webp">
  <img src="../images/de/more-light.webp" alt="Menüs der Seitenleiste, Verknüpfungen im Profil und geänderte Einstellungen" width="100%">
</picture>

### Ausgeblendete Menüs im Profil behalten

1. Blende unter **Funktionen → Seitenleiste** die gewünschten Einträge aus.
2. Tippe unter **Funktionen → Ich** auf **Ausgeblendete Menüs hinzufügen** oder wähle einzelne Verknüpfungen. Die erste Verknüpfung aktiviert den Tab **Ich**.
3. Beende X vollständig, öffne die App erneut und tippe auf **Ich**. Der Import ergänzt vorhandene Verknüpfungen einmalig. Danach kannst du beide Listen unabhängig voneinander ändern.

## Installation

Du brauchst **Android 13 oder neuer** und **LSPosed mit libxposed API 102 und Unterstützung für Remote Preferences**. Als Referenz dient **X `12.54.2-prod.01`** (`312542001`).

Ab Canary 0.2.0 prüft XGO bei anderen Versionen die Kompatibilität jeder Funktion automatisch. Bei fehlenden oder mehrdeutigen Treffern überspringt XGO die betroffene Funktion und behält deine Einstellungen bei. Die APK von `12.54.3-prod.01` (`312543001`) wurde offline geprüft. Die Bestätigung auf einem Gerät steht noch aus.

1. Installiere die signierte APK aus den [Releases](https://github.com/EggFine/XGO/releases) oder dem [LSPosed-Modulverzeichnis](https://github.com/Xposed-Modules-Repo/com.eggfine.xgo/releases). Ein [Debug-Build](#aus-dem-quellcode-bauen) hat eine andere Signatur. Notiere deine Einstellungen, bevor du ihn deinstallierst.
2. Aktiviere XGO und wähle als Ziel ausschließlich X (`com.twitter.android`). Öffne XGO anschließend erneut.
3. Wähle unter **Funktionen** die gewünschten Optionen. Bei bestehender Verbindung speichert XGO automatisch. Erzwinge das Beenden von X und öffne X erneut.

> [!TIP]
> In **Funktionen** führt die Suche direkt zur passenden Einstellung. **Änderungen** zeigt alle Anpassungen. **Zurücksetzen** gilt in einer Kategorie nur für diese Seite, unter **Änderungen** für alle Funktionseinstellungen.

## Häufige Fragen

<details>
<summary><b>Warum sehe ich keine Änderungen?</b></summary>

Im Vorschaumodus speichert XGO keine Änderungen. Prüfe die Build-Nummer von X, den Geltungsbereich, die Verbindung zu LSPosed und die Unterstützung für Remote Preferences. **Geladen** bestätigt nur, dass das Modul im Hauptprozess von X läuft. Falls X abstürzt, deaktiviere XGO in LSPosed und starte X neu.

</details>

<details>
<summary><b>Warum sehe ich nur ein leeres Suchfeld?</b></summary>

Wähle unter **Funktionen → Suche** den **Suchverlauf** und starte X neu. **Verlauf** in der Seitenleiste ist ein eigenes Menü. Wenn die Suchansicht von X nicht geöffnet werden kann, bittet XGO um einen neuen Versuch und protokolliert `history_unavailable`. XGO liest den Verlauf nicht aus und protokolliert keine Suchbegriffe.

Wenn du in einer älteren Version Trends ausgeblendet hast, bleibt das Verhalten beim Update erhalten. Für das obere Feld gilt zunächst **Direktsuche**, für den unteren Tab **Suchverlauf**. Danach kannst du den Modus unabhängig von der Position ändern.

</details>

<details>
<summary><b>Wie ändere ich die Sprache?</b></summary>

Wähle unter **Start → Darstellung → Sprache** eine der sieben Sprachen oder **Wie System**. Verknüpfungen und Hinweise in X folgen der Sprache von X.

</details>

<details>
<summary><b>Welche Gesten funktionieren in der angepassten Leiste?</b></summary>

Wenn XGO eine eigene Schaltflächenleiste zeichnet, bleiben Ungelesen-Markierungen sowie kurzes und langes Tippen auf reguläre Tabs erhalten. Die Auswahl per Wischgeste und das aufklappbare Menü der schwebenden Schaltfläche entfallen in dieser Ansicht.

</details>

## Aus dem Quellcode bauen

Installiere die Android SDK Platform 37.2 und ein JDK, das zum Gradle Wrapper passt. Unter Windows ersetzt du `./gradlew` durch `gradlew.bat`.

```sh
git clone --recurse-submodules https://github.com/EggFine/XGO.git
cd XGO
./gradlew -PshadowUiPath=vendor/shadow-ui :app:assembleDebug :app:testDebugUnitTest
```

Die APK liegt unter `app/build/outputs/apk/debug/app-debug.apk`. Bei einem vorhandenen Klon holt `git submodule update --init --recursive` die Submodule nach. Der Befehl oben verwendet die festgelegte Revision von shadow-ui. Ohne den Parameter bevorzugt Gradle einen lokalen Klon unter `../shadow-ui`.

<details>
<summary><b>Kompatibilität und Diagnose</b></summary>

Manifest und Methodensignaturen wurden für diesen X-Build statisch geprüft. Seitenleiste, Profilverknüpfungen und die Suche von X müssen noch auf einem Gerät mit angemeldetem Konto geprüft werden. Die [Modulkonfiguration](../../app/src/main/resources/META-INF/xposed) beschränkt den Geltungsbereich auf X. Die Einstellungs-App fordert keine Internetberechtigung an.

[XNavigation](../../app/src/main/java/com/eggfine/xgo/hook/XNavigation.kt) protokolliert die Registrierung der Hooks mit `navigation_installed`. Achte bei der unteren Leiste auf `classic_rendered` oder `glass_rendered` und beim oberen Suchfeld auf `title_rendered`. [DrawerHooks](../../app/src/main/java/com/eggfine/xgo/hook/DrawerHooks.kt) filtert eine Kopie der Menüliste.

Im LSPosed-Protokoll zeigt `compatibility_matched` einen neu erkannten Einstiegspunkt. `feature_skipped` nennt die übersprungene Funktion und den Grund.

Aktiviere auf der Startseite **Startzeit messen** und starte X neu. Filtere das LSPosed-Protokoll nach `XGO`. Der Eintrag `event=application_created duration_us=…` misst nur die Dauer von `XApplication.onCreate()` in Mikrosekunden.

Die Optionen findest du unter [Navigation](../../app/src/main/java/com/eggfine/xgo/Navigation.kt) und [Menüeinstellungen](../../app/src/main/java/com/eggfine/xgo/ModuleSettings.kt). Die Tests verwenden Testdoubles für Profil und Suche.

</details>

## Projekt und Unterstützung

XGO ist ein unabhängiges Projekt ohne Verbindung zu X. Es nutzt [shadow-ui](https://github.com/EggFine/shadow-ui), [Jetpack Compose](https://github.com/androidx/androidx) und [libxposed](https://github.com/libxposed).

Unter **Info → XGO unterstützen** stehen WeChat Pay, Alipay und USDT zur Auswahl. Du kannst den QR-Code in `Pictures/XGO` speichern oder die Binance-ID kopieren. XGO löst keine Überweisungen aus.
