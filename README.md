# Etax WebView Demo

This Android demo embeds the Beijing etax website in a WebView.

## Entry behavior

- Default page: the full `tpass` login URL currently known to work.
- Refresh button: reloads the current page.

The login URL is still kept as a constant in `MainActivity.java` for this demo. For production use, move it to backend or remote configuration so it can be updated without publishing a new APK.

## Browser-like capabilities

- JavaScript, DOM Storage, Database
- Cookie and third-party Cookie
- Popups and new window handling
- File chooser
- Download handling
- Geolocation permission handling
- External scheme fallback

## Run

Open this folder in Android Studio, sync Gradle, then run the `app` module.
