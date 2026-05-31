# EtaxWebViewAssistant

EtaxWebViewAssistant is an Android WebView demo for exploring browser-like WebView configuration and assisted navigation in mobile web workflows.

The project is intentionally small. It focuses on practical WebView behavior, login-page loading, page navigation, date-picker interaction, and on-screen diagnostic logs that make mobile WebView automation easier to debug.

> This project is not an official tax application and is not affiliated with any government service.

## Goals

- Provide a minimal Android WebView container that behaves closer to a mobile browser.
- Demonstrate assisted navigation after a user has manually completed login.
- Keep navigation steps observable through an in-app log panel.
- Document safe boundaries for WebView-based workflow assistance.

## Features

- Loads a configured HTTPS login URL in WebView.
- Enables JavaScript, DOM Storage, cookies, third-party cookies, geolocation, popups, downloads, and file chooser support.
- Keeps normal web navigation inside the app while allowing external schemes to open with the system handler.
- Includes a `Refresh` action for manual recovery.
- Includes a `Test` action that demonstrates a multi-step assisted navigation flow.
- Shows a bottom log panel so each automated step can be reviewed or captured in screenshots.

## Assisted Navigation Demo

The current test flow demonstrates:

1. Opening a reminder item.
2. Returning to the reminder list.
3. Opening the notification announcement section.
4. Selecting a date range through the page's date picker.
5. Running a query.

The demo intentionally avoids handling passwords, SMS codes, CAPTCHA, facial recognition, certificate PINs, payment, filing submission, signing, or any other high-risk action.

## Safety Boundaries

This repository is designed for assisted navigation experiments, not bypass automation.

The app should not be used to:

- Bypass CAPTCHA, risk-control, identity verification, or anti-automation protections.
- Collect or store account credentials, SMS codes, certificate PINs, or other sensitive authentication data.
- Silently submit tax filings, payments, authorizations, signatures, or other legally significant actions.
- Impersonate an official application or hide the website origin from users.

Recommended use:

- Let the user complete login and identity checks manually.
- Use assisted navigation only for low-risk page transitions and form preparation.
- Stop before final submission or confirmation steps.
- Keep visible logs so the user can review what happened.

## Project Structure

```text
app/src/main/java/com/example/etaxwebview/MainActivity.java
app/src/main/AndroidManifest.xml
app/src/main/res/values/
```

The demo is intentionally implemented in a single `Activity` to keep the workflow easy to inspect.

## Build And Run

1. Open this repository in Android Studio.
2. Sync Gradle.
3. Run the `app` module on an Android device or emulator.

The project uses the Gradle wrapper included in the repository.

## Configuration

The current login URL is kept as a constant in `MainActivity.java` for demo purposes.

For production-like use, move configurable URLs and workflow definitions to a backend or remote configuration system so they can be updated without releasing a new APK.

## Roadmap

- Move assisted-navigation steps to a structured configuration format.
- Add a page scanner/debug mode for inspecting visible text and clickable elements.
- Add safer step validation based on URL, page title, and visible labels.
- Improve date-picker handling across more component implementations.
- Add documentation and screenshots for common WebView behavior patterns.

## License

No license has been selected yet.
