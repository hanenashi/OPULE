# OPULE on Android

**OPULEApp 0.1.0-preview.11** is the current native Android build. The two
wrappers are earlier experiments with the browser extension. Each APK has
its own application ID, storage and OPU sign-in.

| App | Gradle module | Application ID |
| --- | --- | --- |
| [OPULEApp](#native-opuleapp-preview) | `:nativeapp` | `dev.hanenashi.opule.nativeapp` |
| [OPULE WebView](#android-system-webview-preview) | `:webview` | `dev.hanenashi.opule.webview` |
| [OPULE GeckoView](#geckoview-preview) | `:app` | `dev.hanenashi.opule` |

## GeckoView preview

The APK opens OPU in GeckoView with OPULE bundled. It has its own Gecko profile,
so sign in using OPU’s normal form. The preview does not import accounts or
cookies from Kiwi, Firefox or Kiwoun.

## Build

Use Node.js, JDK 17 or newer, and the Android SDK with platform 37.2. Set
`ANDROID_HOME` to the SDK directory and run from the repository root:

```sh
./android/gradlew -p android :app:assembleDebug :app:lintDebug
```

The output is `android/app/build/outputs/apk/debug/app-debug.apk`. By default it
is an ARM64 debug APK for Android 8 or later. Use `-PopuleAbi=x86_64` to build for
an x86-64 Android emulator. In-place upgrades require the same debug key and
application ID (`dev.hanenashi.opule`).

## Design and scope

The Gradle wrapper and Activity follow Kiwoun’s single-activity GeckoView shell.
Gradle runs the shared OPULE build in Gecko mode and packages the whole extension,
including the crop editor, icons and Cropper.js license. GeckoView registers
`opule@hanenashi.dev` before loading the OPU homepage. The app opens elsewhere
only when Android handles an explicit web link. Android’s document picker
handles file inputs. It streams selected documents into app-private cache files
because GeckoView’s prompt API resolves files by path. Back follows web history
or backgrounds the app.
[Kiwoun Android reference](https://github.com/hanenashi/kiwoun/blob/0d98e925e8d6fa1b933ecc476559fd32256be8ee/docs/android.md)
· [Mozilla’s built-in WebExtension documentation](https://source.firefox.dev/docs/mobile/android/geckoview/consumer/web-extensions.html)

This preview has no native download saver or color picker. Broad gallery and
upload coverage, clipboard behavior, and recovery after process death are
still open. The Chrome/Edge extension has a separate public ZIP.

## First verification, 2026-12-10 JST

The ARM64 preview is 101 MiB. Android lint, APK signature verification and all
40 browser-extension unit tests passed. All 14 extension files are present.
The Gecko manifest adds the extension ID. The other 13 files exactly match the
public Chromium ZIP.

On an Android 15 x86-64 emulator, the app started at live OPU, opened the native
sign-in page, and returned to the uploader with Android Back. The file chooser
accepted a synthetic PNG from Downloads, the cached copy matched by SHA-256,
and an app background/resume round trip kept the unsent selection. The Pixel’s
wireless debugging transport did not connect. No upload was submitted.

After wireless debugging reconnected, ADB installed and verified
`0.1.18-android.1` on the Pixel 10a running Android 17. The owner then reported
that the upload queue, cropping, and resizing worked on that device.

## Android System WebView preview

Build the side-by-side preview with an Android SDK that includes platform 36:

```sh
./android/gradlew -p android :webview:assembleDebug :webview:lintDebug
```

`android/webview/build/outputs/apk/debug/webview-debug.apk` is the debug APK.
It is named **OPULE WebView** on the launcher (`dev.hanenashi.opule.webview`) and
uses its own OPU sign-in and app storage. It uses Android's installed WebView,
so the package carries no native browser-engine libraries. The first APK is
2.7 MiB, compared with 101 MiB for the GeckoView build.

The wrapper loads the live OPU origin and runs the shared OPULE bundle on that
origin. The packaged crop frame and icons are served from the app asset origin.
WebView preferences use the app's OPU-origin local storage. Android's picker
provides the selected document URIs. The wrapper has no JavaScript-to-native
bridge. The preview has no download saver. [Android local web content](https://developer.android.com/develop/ui/views/layout/webapps/load-local-content)

Android 15 emulator testing used its installed WebView and local synthetic
OPU responses. The test exercised stored settings, a 36 MP JPEG in the upload
queue, the bundled crop editor, and resize/conversion to a 640 × 427 WebP.
The synthetic upload confirmed both files and the second PNG matched the input
bytes. On live signed-out OPU, the Android chooser opened, cancelled, and
returned a readable PNG to the file input. No live upload was submitted.
The owner later reported that the WebView build worked on Pixel. See the
[handoff](handoff.md#native-android-brainstorming-2026-12-14-jst) for the
feedback that led to OPULEApp.

## Native OPULEApp preview

OPULEApp is the Kotlin and Compose app in `:nativeapp`. It runs on
Android 8.0 or newer. Image editing uses Android 9 or newer. Its separate
application ID lets you install it alongside both wrappers.

### Build and install

Use JDK 17 or newer and Android SDK platform 37. Set `ANDROID_HOME` to the
SDK directory and run from the repository root:

```sh
./android/gradlew -p android :nativeapp:assembleDebug :nativeapp:lintDebug
```

The debug APK is at `android/nativeapp/build/outputs/apk/debug/nativeapp-debug.apk`.
With an authorized device connected through ADB, install it using:

```sh
adb install -r android/nativeapp/build/outputs/apk/debug/nativeapp-debug.apk
```

An in-place update requires the same signing key. On Windows, use
`android\gradlew.bat` in place of `./android/gradlew`.

### Sign-in and gallery

On the launcher, open **OPULEApp**. The app opens the original OPU sign-in when
you tap **Přihlásit se**. Use OPU's **Přihlásit trvale?** setting if you want
persistent sign-in. In the gallery, **Obnovit** reloads the first page. Tap a file
to open its detail. **OPU** opens the original gallery in the browser, which
has its own sign-in.

The adaptive Compose grid starts on page one. Load more pages with
**Další stránka**, then select and copy or share files in order. See
[gallery controls](#gallery-paging-selection-and-sharing-preview6) and
[upload controls](#native-upload-preview2).

The app's private WebView keeps the OPU session and runs the shared gallery
parser on authenticated pages. It passes file metadata and link templates to
Kotlin. Native thumbnails fetch the OPU image URLs directly and bypass the
native disk cache.

### Device tests

```sh
./android/gradlew -p android :nativeapp:connectedDebugAndroidTest
```

Preview.7 passed 16 device tests covering crop handles, gallery parsing and pagination,
selection order and templates, image preparation and animation handling.
The suite uses synthetic images and gallery fixtures. See the
[handoff](handoff.md#native-crop-and-visual-foundation-preview7-2026-12-15-jst)
for preview.7 verification.

### First native Pixel verification, 2026-12-14 JST

On Teneichan (Pixel 10a, Android 17), the clean preview detected the signed-out
redirect and opened OPU's real sign-in form. After sign-in, the live gallery
showed three columns in portrait and seven in landscape. A screenshot was
sampled locally to confirm thumbnail rendering. A force-stop and relaunch
reopened the gallery without asking for the password again. This used OPU's
ordinary sign-in. Survival across a device reboot or server-side expiry has
not been measured.

The debug APK is about 13 MiB. APK signature verification, Android lint, three
on-device parser tests, and all 40 extension regression tests passed.

### Native upload, preview.2

Open **Nahrávání → Přidat fotky**, or share images to **OPULEApp** from Android.
The queue shows local previews and sizes. Remove files individually or clear
the queue before tapping **Nahrát**. **Kopírovat** and **Sdílet** send confirmed
direct links from the results. If OPU confirms only part of a batch or the
response is lost, check the gallery before discarding that batch and starting
another.

The preview accepts up to 12 images and 48 MiB per batch. The app streams
picker/share URIs into its private cache and preserves the originals' bytes.
A dedicated WebView serves the staged files to the shared upload helper on a
randomized local path. It reuses the OPU cookie jar and requests native
`Keep size` and `Auto`. The queue is scoped to the running app session. Crop,
resize and a native gallery deletion interface are future work.

On Teneichan, Android's multi-select document picker imported a PNG and JPEG.
A single explicit upload returned two links. Both public files matched the
inputs byte-for-byte. Decoded dimensions were 174 × 108 and 222 × 126.
The test entries were removed using their exact receipt matches. Android share
intents with granted MediaStore URIs were also exercised.

### JPEG preparation and queue order, preview.3

Use **JPEG při přidání** to set a longest-edge limit for new JPEGs. The setting
starts off and remembers your choice. Presets are 2048, 1600, 1280, 1024 and
640 px. You can also enter a custom value from 256 to 4096 px. The reduction
happens before the preview enters the queue, and applies to both Android
sharing and the picker. In a queued JPEG's **⋮ → Upravit JPEG** editor, change the
limit or tap **Obnovit originál**. The arrows change upload order.

On Android 9 and newer, scaled decoding uses Android ImageDecoder and honors
EXIF orientation. Reduced images are encoded as sRGB JPEG at quality 90.
Smaller JPEGs and other file formats pass through byte-for-byte. Edits
regenerate from the cached original. The 48 MiB upload cap still applies,
with up to 96 MiB for retained originals. Restoring an original must fit
the upload cap. [Android ImageDecoder](https://developer.android.com/reference/android/graphics/ImageDecoder)

### Crop and export, preview.4

Open **⋮ → Upravit JPEG** on a queued JPEG. Drag a corner to resize the crop
or drag inside the frame to move it. **1:1**, **4:3** and **16:9** set a
centered crop you can adjust. **Celá fotka** clears the crop and keeps the
output settings.

The editor can export JPEG, PNG or WebP from a JPEG source. Use the
longest-edge limit and, for JPEG and WebP, the quality slider.
**Použít** replaces the queued output. **Zrušit** discards the draft.
**Obnovit originál** returns the exact original file. The queue shows the
output filename, dimensions and bytes. Each new edit starts from the
original before region decoding, resizing and encoding. Animated files stay unchanged. Preview.5 adds static PNG and WebP inputs as described below.
[Android BitmapRegionDecoder](https://developer.android.com/reference/android/graphics/BitmapRegionDecoder)

### Transparent images and confirmed thumbnails, preview.5

**⋮ → Upravit fotku** accepts JPEG, static PNG and static WebP on Android 9
or newer. Editing a PNG or WebP starts with its source format selected.
PNG and WebP exports preserve transparency. JPEG export uses a white
background, as indicated in the editor. The automatic resize on import still
applies only to JPEG.

Animated PNG and WebP are identified by their container metadata and marked
**Animace · originál** in the queue. GIFs also keep their original bytes.
The editor leaves these files out of the crop and export workflow.
[PNG specification](https://www.w3.org/TR/png-3/) ·
[WebP container specification](https://developers.google.com/speed/webp/docs/riff_container)

After OPU confirms an upload, **Potvrzené odkazy** matches each receipt URL
against OPU's first gallery page and uses its thumbnail when available.
A format placeholder and the link remain visible when a thumbnail is missing.
Tap a result to open the confirmed file in the browser.

### Gallery paging, selection and sharing, preview.6

In the gallery, **Další stránka** appends the next OPU page and keeps the
current scroll position and selection. **Obnovit** starts again at the
first page. If another page cannot load, the earlier items remain available
and the footer offers a retry.

Tap **Vybrat** or hold a photo to start selecting. Then tap to toggle
individual files, or hold a second file to select the range from the last
selected file. Numbered badges show selection order. **Zrušit** and Android
Back exit selection mode. A normal tap outside selection mode opens the native detail in
preview.8. Its browser button opens the original file.

**Kopírovat** and **Sdílet** offer URL, Markdown, HTML image, and HTML link.
The text follows selection order. Markdown and HTML use OPU's configured
templates. Formats are available when every selected file supplies that
template.

### Crop controls and appearance, preview.7

The editor uses orange corner and edge handles with a larger touch area around
the image. Drag a handle to resize the frame, or drag inside the frame to move
it. The thirds grid and dimmed exterior make the crop easier to judge. The
editor shows crop dimensions in oriented source pixels and reports the output
dimensions separately when resizing. The crop frame exposes accessibility
actions for moving and resizing it.

Tap **Výstup** to open the size, format and quality controls. The frame and
settings stay in place when the panel closes or the phone rotates. Landscape
puts the settings beside the image. **Použít** and **Zrušit** stay within reach.
The app follows Android's light or dark appearance.

### Gallery navigation and local settings, preview.8

**Galerie**, **Nahrávání** and **Nastavení** share a tab strip. The OPULE mark
opens About. **OPU** opens the original gallery in the browser, and
**Obnovit** reloads the native gallery from the first page.

The gallery shows photos without filenames under each tile. A normal tap
opens the native detail with the filename and original URL. Use **Kopírovat
URL** or **Otevřít v prohlížeči** from that screen. Long-press selection,
ordered sharing and paging still use the gallery controls.

Under **Nastavení**, choose the system, dark or light appearance, two to
five portrait columns, and whether thumbnails fill their tiles or fit
inside them. Landscape adapts the grid to the available width. The settings
also link to the existing JPEG import limit. These preferences are stored
on the device.

### Upload workspace and results, preview.9

The queue shows larger previews and the file's format, staged size and
dimensions when prepared. Use **Upravit**, **Originál** or **Odebrat** from
the file row. Drag the reorder control toward a visible row to move the
file. Tap the same control for accessible move-up and move-down commands
when the destination is outside the current viewport. The upload button
and staged total stay below the list.

Open **Poslední výsledky** for thumbnails and confirmed links from the most
recent batch with receipts. You can reorder links, pick an available URL,
Markdown or HTML template, and copy or share one link or the whole list.
Format and order choices apply while that results view is open. The queue
continues to display an uncertain upload status and holds the batch until
you review the gallery and explicitly discard the staged files.

### Gallery categories, preview.10

Use **Všechny kategorie** above the gallery to switch to a category supplied
by OPU. Changing categories starts at page one and clears the current
selection. **Další stránka** and **Obnovit** stay within the active category;
the category menu also works when the category is empty. A confirmed upload
returns the gallery to all categories so the new files and their thumbnails
can be found.

### OPU account overview, preview.11

Open **Nastavení → Účet OPU** to check the account's gallery page size and
current URL, Markdown and HTML templates. The overview reads the native OPU
settings page using the app's authenticated session. The template values are
selectable as plain text. To edit account settings, use **Původní nastavení
OPU** to open the original form in your browser.
