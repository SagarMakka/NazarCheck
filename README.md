# NazarCheck 2.0

An offline Android app for reviewing possible monitoring on your own phone. Android 8.0 (API 26) or later. Built for Android 16 (API 36). The UI uses English with short Hinglish safety notes.

## Updating from 1.0

The distributed APK uses the same package ID and signing key as the original release and increments the version code to 2. Install over version 1.0 to keep local comparison history. Tap **Scan this phone** again after the update. The animated fingerprint is a visual only. The moving line and dots follow the device animation preference. The progress display advances with the package inventory. The scanner neither reads nor enrols fingerprints.

## Before you start

A person who monitors your phone may see the installation, screen or settings changes. If that could put you in danger, seek help from another trusted device before using this app. Preserve evidence only where safe. For personal safety guidance see [FTC advice](https://consumer.ftc.gov/articles/stalkerware-what-know).

## Using the app

1. Open the APK using a trusted file manager. Keep Google Play Protect enabled. If you allow that file manager to install unknown apps, switch the setting off again once installed. Do not override a security block.
2. Tap **Scan this phone**. It reviews other applications visible to Android in the current profile. It does not run continuous monitoring. A first scan establishes a local comparison point.
3. Review **Priority**, then **Monitoring**, **No icon**, **Matches** and **Special**. Inspect **System** as well. To find the newest installations choose **Apps → Recent**. Permission filters use Android's reported grant flags. The gallery filter also includes declarations for all-files access.
4. Tap a result. Compare the application label, launcher label, package ID, installer, install/update times, permission flags, special access and signing fingerprints. Launcher-only hiding in an OEM home screen may leave the launcher entry visible here. No entry is normal for many services.
5. **Save app report** or **Save full report** creates a plain-text file only after you choose the location. It contains sensitive data. Avoid shared folders. The app cannot delete exported copies when you clear comparison history.
6. **App info / Force stop** opens Android's controls. Force stop is temporary. Revoke unnecessary permissions there. **Request uninstall** launches the Android confirmation flow for user apps. For active device management, check the relevant administrator or workplace policy first. Do not remove essential system components. Return from App info or uninstall to run a fresh scan. After changing other settings tap **Scan again** manually.
7. **Protection** gives access to privacy, security, VPN, keyboard and other Settings screens. Names vary by manufacturer. On supported phones use Privacy dashboard to check actual recent camera, microphone or location use. Also check Google Play Protect, OS updates, account sessions and location sharing from a trusted device.

8. Tap **Explore detection list** or **Protection → Detection list** and enter a name such as Mrecorder or Pinardin. Entries in this reference list are independent of installed apps. Tap one to see its match counts and what the last scan found. Hosts are used only for files you choose. A missing match cannot rule out another build.

## Reading the results

| Section | How to interpret it |
| --- | --- |
| Priority | A listed spyware identifier or a high-concern combination of enabled access. Verify it before making changes. |
| Monitoring | A parental-control, location-sharing or remote-support tool. Having the parent-side app does not show that this phone is supervised. |
| Photo vaults | Exact matches for selected vault packages. Their purpose is private storage. A vault alone does not trigger an alert. Check that you recognise it before changing anything. |
| Special access | Observed accessibility services, notification access, administrators, keyboards and always-on VPN. Check any you do not recognise. |
| No launcher icon | Enabled user apps without a launcher activity. Add-ons and service packages often appear here. |
| Limited checks | Tap for unavailable checks and affected applications, then verify in system settings. |

## Evidence and limits

- The Android sandbox prevents ordinary apps from reading arbitrary app-private content. Installer and initiating package metadata can reflect a later update or a restore. These fields do not identify a person. App permissions cannot establish live use, call recording, a recipient device, email address, or exfiltration.
- A missing launcher entry alone does not raise an alert. Known targeted spyware and stalkerware package or current certificate matches get priority, including system apps. Parental control or other watchware matches prompt review. A signer can be shared. Packages can be reused and historical records can go stale.
- For enabled user apps, a hidden launcher entry combined with observed Accessibility, notification access or device admin raises priority. A missing entry combined with internet and camera, microphone, background location, SMS reception or call-history grants can also raise priority. Other rules require several independent privileges, such as Accessibility plus notification access with internet. The Pinardin child package with relevant access may rise to Priority. Engine.java holds the exact rules.
- A large number of permission grants, internet, background location alone, and service declarations alone no longer produce monitoring alerts. The scanner has no general allowlist for banks, popular apps or Play Store installs. The stricter rules can miss novel tools. Check Special access manually too.
- Android may withhold special access information. Some checks depend on vendor settings. Declarations such as overlay, all-files, startup, notification listener and VPN service may be present with no active grant. Runtime access may be restricted by AppOps, media selections or one-time grants. Default keyboard, enabled notification listeners, accessibility services, device administrators and always-on VPN are checked on a best-effort basis. An unavailable check or null setting cannot rule out access.
- The scanner can miss OEM-hidden entries, software in another user, work or private profile, unknown malware, compromised firmware, non-app exploits, and account-based spying. Device patch level is displayed without claiming a vulnerability audit. A negative result cannot establish that the phone is clean. This is an independent review tool with no government certification or affiliation. For serious cases use a trusted forensic specialist. See [MVT's introduction](https://docs.mvt.re/en/latest/introduction/).
- **Protection → Choose local file** optionally checks a pre-existing DNS or text log, CSV, or Android bug report ZIP you own. It looks for exact ASCII package and host tokens, including listed IPs. In ZIPs it streams the first root bugreport*.txt within 512 entries. Limit 64 MiB uncompressed, including preceding entries, or 80 distinct findings. No live packet capture or decryption. A string can represent blocked traffic, a text mention, or an old entry. Pegasus and Wintego checks are host indicators in imported text only. They cannot detect all infections.
- The manifest asks only for installed-package visibility and permission to request uninstall. No internet, accessibility, storage, location, contacts, camera or microphone permission. Inputs are processed locally. Local comparison uses SHA-256 fingerprints of package + first install time, and of label, launcher, selected access flags, current signer and enabled state. The most recent scan replaces the previous baseline. Package changes between scans can be missed. These hashes are private app data, not a guarantee of anonymity. Clear them in Protection.
- **Changes** reflects new packages or changed selected fields. A removed package count means entries no longer seen, possibly due to profile or visibility changes. The version and update time are displayed separately and do not by themselves trigger a change.

## Build from source

Use Linux, JDK 17 or 21, Bash, zip, Android SDK platform 36 and build-tools 35.0.0. No Gradle or remote dependencies are used by the build. Update the SDK path as needed.

```bash
export ANDROID_HOME="$HOME/Android/Sdk"
./test.sh
export KEYSTORE="$HOME/nazarcheck-local.p12"
read -r -s -p 'New local signing password: ' KS_PASS
export KS_PASS
keytool -genkeypair -alias local -keyalg RSA -keysize 3072 -validity 10000 \
  -keystore "$KEYSTORE" -storepass:env KS_PASS -dname "CN=Local build"
./build.sh
unset KS_PASS
```

The resulting signed package is written to build/NazarCheck-2.0.apk. Override BUILD_TOOLS or ANDROID_JAR for nonstandard SDK layouts. The original signing key is excluded. A build signed by another key cannot update the original in place. Preserve any evidence before replacing a build.

## Data credits and reproducibility

See SOURCES.md for sources, licences and changes. assets/indicators.tsv is bundled. No separate downloads are needed to compile. The database does not automatically refresh. snapshot.txt records input hashes and unique key counts. test.sh checks matching, safety-related heuristics and log handling with synthetic data. It does not test detection rates against live threats.

## Optional emulator test

After building locally, keep the same signing environment available and run `./smoke.sh`. In a clean test emulator use the SDK's adb commands below. Do not install the test package on a personal phone. It is only a test runner, has no launcher entry and requests no permissions. It uses Android instrumentation to launch a scan, check that the scanner can find the test package without a false alarm, and open the details, protection and catalogue screens. It also checks the three result groups and ordinary grants using synthetic data in the test process.

```bash
adb install -r build/NazarCheck-2.0.apk
adb install -r build/qa/QA.apk
adb shell am instrument -w in.nazarcheck.smoke/in.nazarcheck.app.Smoke
adb uninstall in.nazarcheck.smoke
```

## Release checks

The signed APK checksum is in SHA256SUMS. The release certificate's SHA-256 fingerprint is f26d96046c8ca9b4e6fc65676dc26213165849b46ff9318d639b705f2ba038be. Validate with the Android SDK's apksigner verify --verbose --print-certs. The release was checked with unit tests and on an Android 9 emulator with a harmless, non-launchable QA package. No live malware or physical phones were used. Passing these checks does not estimate a real-world detection rate.
