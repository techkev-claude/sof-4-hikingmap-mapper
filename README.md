# Hiking Map Mapper

Android-App zum Überlagern von Wanderkarten-Fotos über Google Maps mit GPS-Echtzeit-Tracking.

## Features

- **Foto-Overlay**: Kamera-Foto oder Galerie-Bild als transparentes Overlay auf Google Maps
- **Manuelle Kalibrierung**: Verschieben, Drehen und Zoomen des Overlays per Touch-Gesten
- **Ankerpunkte**: Mindestens 2 GPS-Ankerpunkte für präzise Georeferenzierung (per Kartentipp)
- **GPS-Tracking**: Echtzeit-Standortanzeige als blauer Marker auf dem Kartenfoto
- **Track-Aufzeichnung**: Zurückgelegte Route als Linie aufzeichnen und als GPX exportieren
- **Umschalter**: Karten-Modus (Map bewegt sich) ↔ Overlay-Modus (Foto bewegt sich)
- **Export/Import**: Kalibrierungen als JSON teilen und wiederherstellen

## Voraussetzungen

- Android Studio Hedgehog (2023.1.1) oder neuer
- Android SDK 26+
- Google Maps API Key

## Setup

### 1. Google Maps API Key einrichten

1. Öffne die [Google Cloud Console](https://console.cloud.google.com/)
2. Erstelle ein neues Projekt (oder wähle ein bestehendes)
3. Aktiviere die **Maps SDK for Android** unter *APIs & Services → Library*
4. Erstelle einen API Key unter *APIs & Services → Credentials*
5. Beschränke den Key auf deine App (Package: `de.techkev.hikingmapmapper` + SHA-1 Fingerprint)

### 2. API Key in local.properties eintragen

Erstelle/ergänze `local.properties` im Root-Verzeichnis (wird **nicht** in git committed):

```properties
sdk.dir=/path/to/your/android/sdk
MAPS_API_KEY=AIzaSy_DEIN_KEY_HIER
```

### 3. Gradle Wrapper initialisieren

Falls `gradle/wrapper/gradle-wrapper.jar` fehlt (nicht in git):

```bash
# Mit global installiertem Gradle (8.x):
gradle wrapper --gradle-version 8.4

# Oder: Android Studio öffnet das Projekt und lädt alles automatisch herunter
```

### 4. Build & Run

```bash
./gradlew assembleDebug
# oder einfach in Android Studio auf ▶ drücken
```

## Bedienung

### Neue Kalibrierung erstellen

1. **+** antippen → Karte fotografieren oder aus Galerie wählen
2. **Overlay-Modus** aktivieren (grüner Button)
3. Foto mit Gesten über die Google Maps legen:
   - **1-Finger**: Verschieben
   - **2-Finger-Spread/Pinch**: Zoomen
   - **2-Finger-Drehen**: Rotieren
4. **Transparenz-Slider** anpassen um Straßen/Wege zu vergleichen
5. **Ankerpunkte setzen**: Lang-Tipp auf das Kartenfoto → auf entsprechende Stelle in Google Maps tippen → Ankerpunkt gespeichert. Mindestens 2 Punkte setzen.
6. **Speichern** (💾) → Name vergeben

### GPS-Tracking starten

1. Kalibrierung in der Liste antippen → Location-Symbol
2. Standort erscheint als blauer Marker auf dem Kartenfoto
3. **Track aufzeichnen**: Button in der unteren Leiste

### Export

- Kalibrierung: Liste → Teilen-Symbol → JSON-Datei
- GPX-Track: Tracking-Screen läuft, dann über Export-Screen
- Import: Export-Screen → JSON importieren

## Architektur

```
de.techkev.hikingmapmapper/
├── HikingMapApplication.kt      # Hilt Application
├── di/AppModule.kt              # Dependency Injection
├── data/
│   ├── model/                   # Calibration, MapTransform, GeoPoint, AnchorPoint
│   ├── db/                      # Room DB, DAO, Entity
│   └── repository/              # CalibrationRepository
├── ui/
│   ├── MainActivity.kt
│   ├── navigation/AppNavigation.kt
│   ├── theme/                   # Material3 Grün-Theme
│   ├── components/              # TransformableOverlay, LocationMarker, etc.
│   └── screens/
│       ├── home/                # Kalibrierungs-Liste
│       ├── camera/              # Foto aufnehmen
│       ├── calibration/         # Overlay kalibrieren (Kernfunktion)
│       ├── tracking/            # GPS-Tracking
│       └── export/              # JSON/GPX Export
└── util/
    ├── GeoMathUtil.kt           # Affine Transformation GPS↔Pixel
    └── ExportUtil.kt            # JSON & GPX Export/Import
```

## Georeferenzierungs-Mathematik

Die App verwendet eine **affine 2D-Transformation** basierend auf mindestens 2 Ankerpunkten:

- Aus den Ankerpunkten wird Skalierung und Rotation zwischen GPS-Raum und Bild-Pixel-Raum berechnet
- `GeoMathUtil.geoToPixel()`: GPS-Koordinate → Pixel auf dem Foto
- `GeoMathUtil.pixelToGeo()`: Pixel auf dem Foto → GPS-Koordinate
- `GeoMathUtil.imagePixelToScreen()`: Bildpixel → Bildschirmposition (mit Overlay-Transform)

**Hinweis**: Die Transformation setzt voraus, dass das Kartenfoto möglichst senkrecht und ohne perspektivische Verzerrung aufgenommen wurde.

## Bekannte Einschränkungen (V1)

- Kein Offline-Kartenmaterial (Google Maps benötigt Internet)
- Kein Hintergrund-GPS-Tracking (nur bei geöffneter App)
- Keine perspektivische Entzerrung (nur affine Transformation)
- Kein Multi-Layer (1 Kartenfoto pro Kalibrierung)
