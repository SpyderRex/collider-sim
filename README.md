# Collider

An Android game about the Large Hadron Collider. Fly over the real valley, ride through the tunnel, steer the beams together, and go inside the CMS detector to look at 108 real collisions. Then hunt for the J/psi, the upsilon, the Z and the Higgs in CERN's own data.

Kotlin, Jetpack Compose and OpenGL ES 3. Every push to `main` builds an installable APK (see the Actions tab).

- `sim/` physics: the data reader, how tracks bend, the beam, made-up collisions
- `gl/` drawing
- `ui/` screens
- `tools/` the scripts that turned CERN's files, the map and the published dimensions into the files in `assets/`

What's real and what isn't is written out in the game under Learn, What's real. Sources are in `CREDITS.md`.
