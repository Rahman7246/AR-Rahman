# AR-Rahman Android prototype

An offline-first Android land-drawing prototype with Bengali user-interface labels.

## Current prototype
- Touch-to-add vertices on a 2D canvas
- Polygon area calculation in drawing units
- Basic ASCII DXF LWPOLYLINE import/export
- No network permission or network dependency

## Important limitations
- This is not yet a GNACAD-equivalent CAD application.
- DXF support is currently a deliberately small subset (first LWPOLYLINE).
- DWG import/export is not implemented. DWG requires a compatible engine/library and license review.
- Drawing scale, units, dimensions, snapping, layers, PDF export, robust file parsing, tests and APK build remain to be implemented.

## Build
Open this folder in Android Studio (recent version), allow Gradle sync, then Build > Build APK(s).


## Bengali language
- Main screen labels and status messages are in Bengali.
- Bengali glyphs use the Android system sans-serif font fallback. The app does not bundle a separate Bengali font file.
