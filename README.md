# TVSurf

[![Android builds](https://github.com/SMWARREN/TVSurf/actions/workflows/android.yml/badge.svg?branch=main)](https://github.com/SMWARREN/TVSurf/actions/workflows/android.yml?query=branch%3Amain)

A browser for your TV remote. Save a site, press OK to open it, and use the arrow keys to move between links. TVSurf starts empty. The sites in the screenshots are examples.

**[Download TVSurf.apk](https://github.com/SMWARREN/TVSurf/releases/latest/download/TVSurf.apk)** · [TVSurf release notes](https://github.com/SMWARREN/TVSurf/releases/latest)

**Downloader code** `9135372` · [Installation steps](#install-with-downloader) · [aftv.news/9135372](https://aftv.news/9135372)

![TVSurf home showing a selected favourite, site artwork, and remote actions](docs/main-doc.png)

## Will it work on my TV?

Check the operating system under **Settings → About**. A TV brand can ship several operating systems.

| Platform | What we checked |
| --- | --- |
| Android TV 14 | 1080p emulator. Launcher, remote navigation, website loading and server selection. |
| Google TV 12 | 720p emulator. Launcher, remote navigation, website loading and server selection. |
| Amazon Fire TV with Fire OS | TVSurf 1.2.1 installed and opened on a physical AFTHA004 TV. |
| Other Android TV boxes and sticks | Expected to work if the device accepts APKs and has a current Android System WebView. Untested. |
| Vega OS, Samsung Tizen, LG webOS, Roku OS and Apple tvOS | These systems cannot install this Android APK directly. Use a compatible HDMI streaming device. |

The manifest permits Android 5.1 and later. Older WebViews may fail to render modern sites. Controlled emulator tests covered fullscreen, seeking and resume. Streaming services may require their own app, DRM, subscriptions or specific codecs. TVSurf does not supply a catalogue.

## Get TVSurf onto your TV

### Install with Downloader

1. Install **Downloader by AFTVnews** from the Amazon Appstore on Fire TV or Google Play on Android TV or Google TV.
2. Open **Downloader** and select the URL field. Choose **Clear** if an address is already there. Enter **9135372** and select **Load** (or **Go** on older versions).
3. Wait for the redirect to the TVSurf download page. If the download doesn't start, select **Download TVSurf.apk**.
4. If the TV blocks installation, allow **Downloader** to install apps, then press **Back** to return to Downloader. Select **Install** on the download confirmation or open **TVSurf.apk** from **Files**.
   - **Fire OS** — Go to **Settings → My Fire TV → Developer Options → Install unknown apps → Downloader**. If Developer Options is hidden, go to **My Fire TV → About**, highlight your device name and press **OK** seven times.
   - **Android TV or Google TV** — Look under **Settings → Apps → Special app access → Install unknown apps → Downloader**. Menu names vary by model.
5. Confirm the installer shows **TVSurf**, then select **Install** or **Update** and choose **Open**. Turn off Downloader's install permission afterward.

If the code doesn't work, enter [smwarren.github.io/TVSurf/](https://smwarren.github.io/TVSurf/) directly in Downloader. Keep the capital letters in the address.

### Install with the TV's file manager

1. Download **TVSurf.apk** from the link above. Choose the APK under release assets, not the source archive. Check the signature or checksum below.
2. Copy the APK to a USB drive and connect it to your TV. If your TV lacks a USB port, transfer the file with a trusted file-transfer app or use the computer method below.
3. Open the APK with your TV's file manager. If prompted, allow **Install unknown apps** for that file manager. On Fire OS, look under **Settings → My Fire TV → Developer Options**. On Android TV or Google TV, look under **Settings → Apps → Special app access**. Labels vary by model.
4. Select **Install**, then **Open**. Turn off the install permission afterward. To find TVSurf later, open your TV's Apps list and look for the mint wave.

![TVSurf launcher banner](res/drawable-nodpi/banner.png)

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
adb -s TV_SERIAL install -r TVSurf.apk
adb -s TV_SERIAL shell am start -n app.tvsurf.browser/.MainActivity
adb disconnect TV_SERIAL
```

Disable debugging when finished. Keep the same signing key for upgrades. A local debug build and a GitHub release use different keys. Uninstalling an existing build erases its saved data.

## First launch

![First launch with the Add site button highlighted](docs/google-tv-first.png)

1. Select **Add site** and enter a website such as example.org. TVSurf uses HTTPS.
2. Move down to see the suggested name. Leave it blank for automatic naming, or type your own. Sites may provide a social preview, touch icon or favicon. If none works, the tile shows text.
3. Optionally add comma-separated fallback addresses or an HTTPS directory page containing links. Choose **Save**.
4. Select **Servers** to review the actual domains. Check **Remember for this site** before selecting a default. Uncheck it and select a server to prompt again. Review directory links carefully. An external link is not necessarily a trusted mirror.

![Adding a website with its title filled from page metadata](docs/adding.png)

| Remote | Action |
| --- | --- |
| Arrows and OK | Highlight and open a site, link or control |
| Up from a tile | Open site, Servers or Edit |
| Menu | Return to My sites, change server, use the optional pointer or view history |
| Back | Leave fullscreen, go back, or return to My sites |
| Play/Pause, rewind, fast-forward | Control supported players and seek by 10 seconds |

**Continue watching** stores up to 12 unfinished videos on this device. Open History to resume or clear them. Some players hide their position. Saved favourites, directory cache and playback history are local to this app. Opening the library can fetch metadata and images from saved sites and their image hosts. Websites may store their own cookies and local data.

## Updates and search

When TVSurf opens, it checks public GitHub releases for stable `tvsurf-v` tags. The check sends no saved sites, history or search terms. Choose **Later** to keep browsing or **Update** to download the APK. The first time, allow installs from TVSurf in the TV settings and press Back. Confirm **Install** in the system installer. You can disable install permission again afterward.

Before installation the app compares the GitHub SHA-256 digest, package name, version and signing certificate. Only builds with the same signing key can update in place. If your TV blocks installs, use the manual steps above. Offline checks fail quietly.

On supported live search pages, type to filter, press **Search** to finish typing, then press **Down** to browse results. Press **OK** to open the selected item. Standard search forms still submit normally.

## Verify a download

Download TVSurf.apk.sha256 alongside the APK from the same release. On macOS use `shasum -a 256 -c TVSurf.apk.sha256`. On Linux use `sha256sum -c TVSurf.apk.sha256`. On Windows compare `Get-FileHash .\TVSurf.apk -Algorithm SHA256` with the file. To check the build's GitHub provenance with the [GitHub CLI](https://cli.github.com/), run the following.

```sh
gh attestation verify TVSurf.apk --repo SMWARREN/TVSurf
```

## Build and test

On macOS or Linux, install JDK 17, Node.js 20+, Android SDK Platform 35 and Build Tools 35.0.0. Set ANDROID_HOME to the SDK root and put the JDK on PATH. Run the following from this branch.

```sh
./build.sh
npm install --no-save playwright@1.56.1
npx playwright install chromium --only-shell
node tests/playback.js
```

The build downloads checksum-pinned jsoup, AndroidX WebKit and a JVM test dependency. It runs Java tests and JavaScript syntax checks and writes out/TVSurf-debug.apk. The local signing key lives under build. Keep it private. CI also runs simulated browser playback tests. Tagged builds matching tvsurf-v plus the manifest version are signed in a separate release job. Review the [workflow](.github/workflows/android.yml) for the exact commands. Tests cannot cover every website or TV.
