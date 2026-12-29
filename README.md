# StrataLens

[Automated test plan](TEST_PLAN.md) · [Latest test report](evaluation/v0.17.md)

[Repeatable recognition tests](evaluation/README.md) ·
[Recognition benchmarks and improvement tracker](UPGRADES.md)
[Download the latest signed Android APK](https://github.com/Bin2hellnbak/StrataLens/releases/latest/download/StrataLens.apk) · [Release notes](https://github.com/Bin2hellnbak/StrataLens/releases/latest)

Android 7 or later. Install v0.2 or later once to enable in-app updates. Keep your existing installation. The package ID and signing certificate are unchanged.

## Updates and privacy

Opening the app fetches a small version file from GitHub Releases. GitHub and its file delivery service receive normal connection data such as an IP address. The updater sends no images, results or device identifiers. Tapping Source opens a UK Fossils or GBIF record in an external app. Tapping Wikipedia passes only the selected name or article URL to your browser or installed link handler. The browser may send normal connection information to Wikipedia. The camera, photo matching and field guide work offline. There are no scheduled jobs, services, ads or analytics.

Tap the result panel and choose **Updates** to disable checks, check manually or change the default Wi-Fi restriction for downloads. A newer release shows its notes and offers **Update** or **Later**. From v0.4 you can approve mobile data once when Wi-Fi is unavailable. Remain in the app while downloading. Leaving the screen stops update work. Android may ask for permission to install apps from StrataLens and will confirm installation.

The updater reconstructs the signed package from a small patch and installed assets. It checks the file digest, package name, version and signing certificate before handing the file to Android. If reuse fails, a separate prompt offers the full APK. The initial APK download is about 174 MiB. Patch sizes depend on the changes.

## Mixed specimens in v0.4

The offline field guide covers minerals and fossil shapes without assuming a location. Try the whole specimen, then the crystals and exposed base separately. The library lists 22 combinations. A plus sign describes a visually similar reference. It cannot establish that both minerals are present. If two reference labels share a mineral and the evidence for the full pair is weaker, the scanner can suggest the shared mineral alone.

There are 265 additional MineralImage5K specimen crops and two field photos represented by numerical features. See [reference list](assets/Pairs.txt). The Sidcup field report's DSCN0139b and DSCN0124b are references. DSCN0127b and DSCN0117b are tuning checks from the same page and may show related specimens. None provides an independent estimate of field accuracy.

The comparison is conservative. In a leave-one-out check on the 265 museum examples, no other example cleared the full-pair similarity and separation thresholds. Expect many misses for unfamiliar specimens. The new comparison layer alone produced no suggestions on 200 unrelated image embeddings. This is a single-view check and does not test the entire camera pipeline.

## Tooth comparisons

A distinctive match may show a named genus or species under “Shark tooth · Similar to”. Tap **Compare teeth** to inspect the leading references, distinguishing features and source links. The percentage measures visual resemblance. The source label is a comparison, not confirmation of species or age. Names follow source records with some nomenclature and spelling updates. See [additional sources](assets/ToothSources.tsv) and [test limitations](UPGRADES.md).

## Camera

Two consecutive eligible scans of the same match hold the full preview and the label. The scanner releases the camera and requests a single Android confirmation haptic. The frame stays in memory during review. Tap Resume to reopen the camera. Automatic holds pause for 1.8 seconds after resuming so you can reframe. Manual photo mode and uncertain results do not trigger a confirmation.

On supported Android 11+ phones, pinch to request camera-level zoom up to 6×, limited by the device. Android chooses the lens and may use digital zoom. The badge follows the ratio reported by the camera. Scanning waits for zoom to settle. Older or incompatible cameras use centred digital magnification capped at 2× or lower to preserve scanner input detail. The scanner continues to compare the centre of the visible preview. Tap to focus on a detail. On devices with autofocus but no selectable focus areas the ring appears at the centre. Mint indicates a successful autofocus response and amber indicates a missed lock. The previous focus mode returns after about three seconds.

The preview extends behind both system bars. Swipe from an edge to show them temporarily. For a narrow crystal, hold it upright and center it in the guide. If the first view is inconclusive, the app checks a closer crop. For screen images, opening the original photo avoids reflections and display artifacts.

The selenite classifier uses 69 additional gypsum specimens with multiple input orientations and backgrounds. In an internal Android photo-mode check it suggested selenite for 13 of 17 separate crystalline gypsum photos. Four remained uncertain. This set informed tuning and is too small to establish field accuracy. The suggestion cannot certify the variety or origin. See the [new source credits](assets/Selenite.txt).

## Identification limits

The v0.15 library lists 14,005 examples, with 1,051 base labels including 14 fossil groups and 10 additional coastal fossil categories. The dedicated tooth index is separate. Many mineral labels have only a few examples. In the version 0.2 benchmark on 2,477 held-out images, 483 cleared the possible-match threshold and 474 of those had the correct label. The rest were uncertain or unclear. These internal results do not establish beach accuracy, species, composition or authenticity. Some archive names are translated.

Personal, noncommercial use. See [credits](assets/Credits.txt) and [collection attribution](assets/Fossils.tsv).

## Maintainer release process

GitHub Actions checks the signed release bundle on pushes to main. When its tag is missing, the workflow reassembles the already signed APK from the small files under signed/, the pinned model, the repository assets and the pinned runtime. It verifies the original certificate before publishing. No signing credential is required for this path.

For a local build use Bash on Linux with JDK 17, Python 3, zip, unzip, curl and the Android SDK platform 35 with build tools 35.0.0. Set ANDROID_HOME. Keep the original keystore outside the checkout. Export KEY as its local path, PASS as its password and CODE as a new integer above the latest version code. Edit NOTES.md, run bash release.sh and test out/StrataLens.apk. Copy out/update.json and out/StrataLens.patch into signed/ and push the corresponding changes to main. Tags use v0.CODE. Never commit credentials.

For optional unattended signing, a trusted administrator can configure STRATALENS_SIGNING in repository Actions secrets. The value is the original password, a colon and the base64-encoded original PKCS12 file on a single line. Protect main and review changes to build scripts and workflows before allowing them access. Keep an independent secure backup. Without this secret the separate automatic signing step is skipped. When enabled, regular pushes generate a new signed release using the workflow run number plus two. Use only one signing route per release.

The Java patch reader can be tested against an older APK by compiling src/Patch.java and test/Rebuild.java into a temporary class directory and running app.stratalens.offline.Rebuild with the old APK, patch, output path and target size. Compare the output to the signed APK. test/UpdatesTest.java covers the prompt, manual settings and foreground lifecycle with Robolectric 4.14.1 on SDK 34.
