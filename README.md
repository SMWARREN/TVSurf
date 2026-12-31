# 7Movies for Android TV

[![Android builds](https://github.com/SMWARREN/TVSurf/actions/workflows/android.yml/badge.svg?branch=7movies)](https://github.com/SMWARREN/TVSurf/actions/workflows/android.yml?query=branch%3A7movies)

An independent, remote-controlled WebView client for the sites listed at [7movies.fyi](https://7movies.fyi/). This branch builds the standalone app. For the general-purpose browser, visit [TVSurf on main](https://github.com/SMWARREN/TVSurf/tree/main).

**[Download 7Movies.apk](https://github.com/SMWARREN/TVSurf/releases/download/7movies-v1.6.0/7Movies.apk)** · [Release and checksum](https://github.com/SMWARREN/TVSurf/releases/tag/7movies-v1.6.0)

**Downloader code** `4821912` · [Installation steps](#install-with-downloader) · [aftv.news/4821912](https://aftv.news/4821912)

![Site chooser with domain names, website icons and the remember option](docs/chooser.png)

## How it works

- Select a domain with the arrow keys and OK. Check **Remember my choice** before selecting to open it by default. Use **Menu → Change site** to see the current list again.
- The app checks the directory on launch and on site changes. A missing preferred domain brings the chooser back. If the directory fails to load, the app uses the last successful list or 7movies.la on first use.
- Use the arrows to move between controls and Back to leave fullscreen or return to the previous screen. Menu also offers a pointer, reload, skip intro and unmute for compatible players.
- **Continue watching** keeps up to 12 unfinished titles and their playback positions locally. You can clear them in that menu. Browser cookies and site history are separate. Sites and image providers receive normal network requests.

![Remote focus on a movie tile in the Google TV emulator](docs/navigation.png)

## Compatibility

Designed for Android TV, Google TV and Android-based Fire OS devices with WebView. The chooser and website were tested in a Google TV 12 emulator. Earlier builds ran on an Amazon AFTHA004. This does not guarantee support for every provider, codec or DRM system. Vega OS, Roku OS, Samsung Tizen, LG webOS and Apple tvOS cannot install the Android APK directly.

This is an unofficial client. Website branding, including the [launcher artwork](https://7movies.la/7-icon.png?v=2), belongs to its respective owners. The app does not host or bundle films. Only play content you are authorized to access.

## Get 7Movies onto your TV

### Install with Downloader

1. Install **Downloader by AFTVnews** from the Amazon Appstore on Fire TV or Google Play on Android TV or Google TV.
2. Open **Downloader** and select the URL field. Choose **Clear** if an address is already there. Enter **4821912** and select **Load** (or **Go** on older versions).
3. Wait for the redirect to the 7Movies download page. If the download doesn't start, select **Download 7Movies.apk**.
4. If the TV blocks installation, allow **Downloader** to install apps, then press **Back** to return to Downloader. Select **Install** on the download confirmation or open **7Movies.apk** from **Files**.
   - **Fire OS** — Go to **Settings → My Fire TV → Developer Options → Install unknown apps → Downloader**. If Developer Options is hidden, go to **My Fire TV → About**, highlight your device name and press **OK** seven times.
   - **Android TV or Google TV** — Look under **Settings → Apps → Special app access → Install unknown apps → Downloader**. Menu names vary by model.
5. Confirm the installer shows **7Movies**, then select **Install** or **Update** and choose **Open**. Turn off Downloader's install permission afterward.

If the code doesn't work, enter [smwarren.github.io/TVSurf/7/](https://smwarren.github.io/TVSurf/7/) directly in Downloader. Keep the capital letters in the address.

### Install with the TV's file manager

1. Download **7Movies.apk** from the link above. Choose the APK under release assets, not the source archive. Check the signature or checksum below.
2. Copy the APK to a USB drive and connect it to your TV. If your TV lacks a USB port, transfer the file with a trusted file-transfer app or use the computer method below.
3. Open the APK with your TV's file manager. If prompted, allow **Install unknown apps** for that file manager. On Fire OS, look under **Settings → My Fire TV → Developer Options**. On Android TV or Google TV, look under **Settings → Apps → Special app access**. Labels vary by model.
4. Select **Install**, then **Open**. Turn off the install permission afterward. To find 7Movies later, open your TV's Apps list and look for the red 7.

![7Movies launcher banner](res/drawable-nodpi/banner.png)

### Install from a computer over Wi-Fi

Install Google's [SDK Platform Tools](https://developer.android.com/tools/releases/platform-tools) and put adb on your PATH. Connect the TV and computer to the same trusted network. Open a terminal in the directory containing the APK. Replace the capitalized placeholders below.

**Fire OS** — In **Settings → My Fire TV → About**, select the device name seven times if Developer Options is hidden. Enable **ADB Debugging** in Developer Options. Find the TV's address in **About → Network**. Run the following and approve the prompt on the TV. [Amazon connection guide](https://developer.amazon.com/docs/fire-tv/connecting-adb-to-device)

```sh
adb connect TV_IP:5555
adb devices -l
```

**Android TV / Google TV** — In **Settings → System → About**, select **Android TV OS build** seven times. In **Developer options**, enable **Wireless debugging** if available. Choose **Pair device with pairing code**. Enter the pairing code when prompted. Use the separate connection port shown on the main Wireless debugging screen for the second command. [Android pairing guide](https://developer.android.com/tools/adb#wireless)

```sh
adb pair TV_IP:PAIRING_PORT
adb connect TV_IP:CONNECTION_PORT
adb devices -l
```

**On either platform**, copy the TV identifier from the first column of the devices list into TV_SERIAL. Confirm that the status is device. Then run these commands.

```sh
adb -s TV_SERIAL install -r 7Movies.apk
adb -s TV_SERIAL shell am start -n la.sevenviewer.tv/.MainActivity
adb disconnect TV_SERIAL
```

Disable debugging when finished. Keep the same signing key for upgrades. A local debug build and a GitHub release use different keys. Uninstalling an existing build erases its saved data.

## Updates and search

When 7Movies opens, it checks public GitHub releases for stable `7movies-v` tags. The check sends no saved sites, history or search terms. Choose **Later** to keep browsing or **Update** to download the APK. The first time, allow installs from 7Movies in the TV settings and press Back. Confirm **Install** in the system installer. You can disable install permission again afterward.

Before installation the app compares the GitHub SHA-256 digest, package name, version and signing certificate. Only builds with the same signing key can update in place. If your TV blocks installs, use the manual steps above. Offline checks fail quietly.

On supported live search pages, type to filter, press **Search** to finish typing, then press **Down** to browse results. Press **OK** to open the selected item. Standard search forms still submit normally.

## Verify a download

Download 7Movies.apk.sha256 alongside the APK from the same release. On macOS use `shasum -a 256 -c 7Movies.apk.sha256`. On Linux use `sha256sum -c 7Movies.apk.sha256`. On Windows compare `Get-FileHash .\7Movies.apk -Algorithm SHA256` with the file. To check the build's GitHub provenance with the [GitHub CLI](https://cli.github.com/), run the following.

```sh
gh attestation verify 7Movies.apk --repo SMWARREN/TVSurf
```

## Build and test

On macOS or Linux, install JDK 17, Node.js 20+, Android SDK Platform 35 and Build Tools 35.0.0. Set ANDROID_HOME to the SDK root and put the JDK on PATH. Run the following from this branch.

```sh
./build.sh
npm install --no-save playwright@1.56.1
npx playwright install chromium --only-shell
node tests/playback.js
```

The build downloads checksum-pinned jsoup, AndroidX WebKit and a JVM test dependency. It runs Java tests and JavaScript syntax checks and writes out/7Movies-debug.apk. The local signing key lives under build. Keep it private. CI also runs simulated browser playback tests. Tagged builds matching 7movies-v plus the manifest version are signed in a separate release job. Review the [workflow](.github/workflows/android.yml) for the exact commands. Tests cannot cover every website or TV.
