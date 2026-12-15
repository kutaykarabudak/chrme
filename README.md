# Chrome Redirect

An Android application built with Kotlin, Jetpack Compose, and Material 3 that automatically redirects matching domains in Google Chrome to configured HTTPS destinations using an Android Accessibility Service.

## Core Features

- **Accessibility Service Redirector (`RedirectService`)**: Monitors `com.android.chrome` URL bar (`com.android.chrome:id/url_bar`) events when the URL bar is unfocused, matches exact hosts and subdomains against saved rules, prevents redirect loops, and enforces a 2.5-second cooldown between redirects.
- **Global Enable Toggle**: Quickly pause or resume automatic redirection via `SharedPreferences`.
- **Rule Management**: Add domain-to-HTTPS redirect rules with validation (requires distinct, valid HTTPS destinations) and delete existing rules with confirmation dialogs.
- **Accessibility Settings Shortcut & Status**: Displays live Accessibility Service status and provides a one-tap shortcut to system Accessibility Settings.

## Tech Stack

- **Language**: Kotlin (AGP 9.1.1 built-in Kotlin)
- **UI**: Jetpack Compose + Material Design 3 + Edge-to-Edge
- **Architecture**: MVVM (`RedirectViewModel` + `StateFlow` + `RedirectRepository`)
- **Min / Target / Compile SDK**: 26 / 36 / 36

## Setup Notes

1. Install the app on an Android device with Google Chrome (`com.android.chrome`).
2. Open **Erişilebilirlik iznini aç** in the app and enable the **Chrome Redirect** accessibility service.
3. On Android 13+ sideloaded installations, allow restricted settings in the app's system info screen if Accessibility permission is restricted.
4. Redirect behavior depends on Chrome's address bar view ID (`com.android.chrome:id/url_bar`) remaining unchanged.
