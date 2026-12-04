# GMLocation

> A Material Design 3 remake of VirtGO (Ying Suo): a cleaner UI for Android fake-GPS.

GMLocation is an Android mock-location app **forked from the open-source VirtGO (GoGoGo)** project, with the entire interface rebuilt in **modern Material Design 3**: mist-blue palette, glass cards, a one-screen home page and a round floating joystick, fully adapted to Android 17 edge-to-edge and display cutouts.

## Features

- Pick a point on the map, long-press to reverse-geocode
- Search places or coordinates; results appear only after pressing Enter
- Start / stop mocking with one FAB tap; pick a new point while mocking to teleport
- Round floating joystick with walk / run / drive speeds
- History of mocked locations and searches, deletable
- Settings: three speeds, altitude, random offset, history expiry, hide joystick, open log

## Relationship to VirtGO

GMLocation is a fork of [VirtGO / GoGoGo](https://github.com/ZCShou/GoGoGo). The core mock-location capability comes from it; this project focuses on the UI and interaction rewrite.

## Build

- JDK 21, compileSdk / targetSdk 37, minSdk 27
- Gradle Wrapper 9.9.3, Android Gradle Plugin 9.5.3
- Put your Baidu Map AK into `local.properties` as `MAPS_API_KEY` and `MAPS_SAFE_CODE`

```bash
./gradlew :app:assembleDebug
```

## Version

2.0.0

## License

[GNU General Public License v3.0](LICENSE), keeping the original VirtGO attribution.

## Disclaimer

For learning and testing only. Do not use it for privacy invasion, fraud or any illegal purpose.
