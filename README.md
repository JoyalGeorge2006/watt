# Watt

A battery app that measures instead of estimating. Six pages: Now, Health, Use, Charge, Session, Settings.
Built with Kotlin and Jetpack Compose on Material 3 Expressive.

Every figure in the app comes from the phone: battery level, charge counter, current, voltage and
temperature are recorded by a foreground service, and capacity, wear in cycles, drain rates and time
left are derived from those samples. Where Android does not expose something (per-app power draw,
design capacity on most phones, platform state of health), the app says "not measured" rather than
showing an estimate.

No internet permission.

## Build

    ./gradlew :app:assembleRelease

`keystore.properties` (gitignored) must exist next to `settings.gradle.kts` with `storePassword` and
`keyPassword` for `keystore/watt.jks`. The keystore is committed so updates stay installable; the
password is not.
