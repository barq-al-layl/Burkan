# Publishing on F-Droid

How Burkan is published on [F-Droid](https://f-droid.org), what a new version needs to get there, and where its
build may stumble. F-Droid builds the app itself from this repository, so everything it needs has to be here.

## In place

- **The store listing**, in `fastlane/metadata/android/en-US/`: the title, a short and a full description, a
  changelog for each version code, the icon and six screenshots. F-Droid reads these straight from the repository.
  The screenshots are copies of the app's own screenshot tests, so they show sample data only.
- **No dependency list in the APK.** `dependenciesInfo` is switched off in `app/build.gradle.kts`, as F-Droid asks.
- **The build recipe**, merged into F-Droid's
  [fdroiddata](https://gitlab.com/fdroid/fdroiddata/-/blob/master/metadata/io.github.barqallayl.burkan.yml) by
  [merge request 51717](https://gitlab.com/fdroid/fdroiddata/-/merge_requests/51717). The copy in
  [`f-droid/io.github.barqallayl.burkan.yml`](f-droid/io.github.barqallayl.burkan.yml) is the recipe as merged,
  for reference. From now on the one in fdroiddata is the one that counts: F-Droid's bot adds each new version to
  it, and this copy is not kept up with it. It carries no comments, because F-Droid's files do not keep them; what
  each part is for is under "The recipe, line by line" below.
- **F-Droid's own checks pass**, run with its tools (`fdroidserver` 2.4.5) against this repository: `fdroid lint`
  has no complaint, `fdroid rewritemeta` changes nothing, and `fdroid scanner` finds 0 problems in the source.
- **The recipe asks for a reproducible build.** F-Droid builds the app, checks that its build is the same as
  the APK published on GitHub, and then ships that APK, signed with this project's own key.
- **1.1.0 built on F-Droid's build server**, in the build cycle that started on 19 October 2026, where it is
  listed as `io.github.barqallayl.burkan:2`. With `Binaries` in the recipe, a build whose APK differs from the
  published one fails, so a successful one is a reproduced one. 1.1.0 was also the first release with
  `gradle/verification-metadata.xml`, a pinned checksum for the Gradle distribution, Kotlin 2.4.21 and Material 3
  1.5.0-beta01; the build server took all of them.
- **The package page**, <https://f-droid.org/packages/io.github.barqallayl.burkan/>, published on 22 October
  2026 with 1.1.0, three days after the build cycle started. It says the version is "built and signed by the
  original developer": F-Droid ships the APK from GitHub, so an install from either place updates from the other.
  A new version reaches the page only when the build cycle that built it has finished and been published, usually
  a day or more after the build itself, and nothing here or in the recipe hurries it.
- **Nothing F-Droid forbids.** The licence is Apache-2.0, every library is open source, and the libraries come from
  Maven Central, Google's repository and JitPack, all of which F-Droid trusts. There is no Google Play Services,
  Firebase, advertising or analytics, and the licence list is generated without the network.

## Releasing a new version

F-Droid finds new versions by itself. Its bot checks the repository's tags, and for a tag shaped like `v1.2.3`
reads `versionName` and `versionCode` from `app/build.gradle.kts` at that tag, adds a build entry for it to the
recipe in fdroiddata and updates `CurrentVersion`. Nothing in fdroiddata is edited by hand for a release. What a
release needs here:

1. **A higher `versionCode`**, and the new `versionName`, in `app/build.gradle.kts`. A tag whose `versionCode` is
   not higher than the last one is not picked up. The release pull request has both: release-please raises
   `versionName`, and the workflow sets `versionCode` to one more than `main`'s.
2. **A changelog** for each processor's version code, as
   `fastlane/metadata/android/en-US/changelogs/<versionCode>1.txt`, `…2.txt` and `…3.txt`, the same text in each,
   of at most 500 characters. F-Droid shows each APK's with that APK. The release pull request has them too, made
   from the version's section of `CHANGELOG.md`; edit them there if they need it.
3. **Screenshots that match the app**, whenever a screen has changed since the last release. F-Droid shows the
   store listing from the tag it built, so screenshots updated after the tag wait for the next release. Copy the
   current baselines from `app/src/test/screenshots` over `fastlane/metadata/android/en-US/images/phoneScreenshots`:
   `HomeActivePreview` as `1.png`, `HomeRunningDarkPreview` as `2.png`, `SetupPairPreview` as `3.png`,
   `HomeActiveOneUiDarkPreview` as `4.png`, `LogSucceededPreview` as `5.png` and `SettingsOneUiDarkPreview` as
   `6.png`. Material comes first, as new installs start in it, and the set shows both styles and both themes.
4. **The release itself: merging the release pull request.** release-please tags `v<versionName>`, and
   `release.yml` builds the APKs with `:app:githubRelease` and publishes them under the names the recipe's
   `binary` lines expect. Running `./gradlew :app:githubRelease` from a clean `main` does the same from a
   computer. F-Droid compares its own builds with those APKs, so neither the tag nor an APK may change after the
   release.
5. **Watching the build.** Once the bot has picked up the tag, the version shows on
   <https://monitor.f-droid.org/builds>, with its log if the build fails, and it reaches the package page when
   its build cycle is published. The bot's runs are on the same site, which is where to look if a tag has not
   been picked up within a few days.

The recipe needs a change by hand only when the build itself must change: another JDK, another NDK, a new step
before the build. That is a merge request to fdroiddata, changing the new version's build entry once the bot has
added it.

### The first release with an APK for each processor needs the recipe changed by hand

From the release after 1.1.1, version code 4, a release is an APK for each processor, each with its own version
code: the version's times ten, plus 1 for `armeabi-v7a`, 2 for `arm64-v8a` and 3 for `x86_64` (41, 42 and 43).
The universal APK, code 40, is for GitHub only. The recipe knows one APK per version, so its bot would add a single
entry with code 4, which matches no APK the build makes. Once the tag is pushed, a merge request to fdroiddata
replaces the bot's entry, if it has made one, with three, and tells the bot how to make three for every later
version:

```yaml
Builds:
  - versionName: <the new version>
    versionCode: 41
    commit: <the full hash its tag points at>
    subdir: app
    sudo:
      - apt-get update
      - apt-get install -y openjdk-25-jdk-headless
      - update-alternatives --auto java
    gradle:
      - yes
    binary: https://github.com/barq-al-layl/Burkan/releases/download/v%v/Burkan-%v-armeabi-v7a.apk
    output: build/outputs/apk/release/app-armeabi-v7a-release-unsigned.apk
    prebuild: sed -i -e '/foojay/d' ../settings.gradle.kts
    ndk: r28c

  # The same twice more: versionCode 42 with arm64-v8a, and 43 with x86_64, in binary and output.

VercodeOperation:
  - 10 * %c + 1
  - 10 * %c + 2
  - 10 * %c + 3
```

`Binaries` goes, since each build names its own `binary`, and `CurrentVersionCode` becomes 43. With
`VercodeOperation` the bot copies the last three entries for each new tag, computing their codes from the
`versionCode` in `app/build.gradle.kts`, so later releases need nothing by hand again. Each entry builds all four
APKs and keeps its own; the split APKs do not depend on one another, so each is the same as the one published.

The native libraries for 32-bit ARM and x86_64 are stripped by the same NDK as 64-bit ARM's. On 12 November 2026
the four signed APKs of `7d3ae74`, built on a Mac and by `release.yml` on GitHub's Ubuntu, were identical byte for
byte, all four, so they do not depend on the machine that builds them. None has yet been through F-Droid's own
build server; if one of the three does not reproduce there, look at its native libraries first.

### What 1.2.0 brings that F-Droid has not built yet

1.2.0 is version code 4: the first release with an APK for each processor, so the recipe needs the change by hand
described above. Each of these builds on a Mac and on GitHub, and has not yet been through F-Droid's build server.
If a build fails, or its APK differs from the published one, look here first.

- **Three APKs instead of one**, with codes 41, 42 and 43, as above.
- **Shizuku's client libraries**, `dev.rikka.shizuku:api` and `provider` 13.1.5, from Maven Central. They add one
  permission, `moe.shizuku.manager.permission.API_V23`, which F-Droid lists on the app's page: it lets Burkan ask
  Shizuku, when the user has chosen Shizuku, for a shell.
- **Gradle 9.9.1 and the Android Gradle plugin 9.5.1**, with the new distribution's checksum pinned in
  `gradle/wrapper/gradle-wrapper.properties`.
- **Conscrypt 2.9.0 and BouncyCastle 1.87.** Conscrypt's native library is stripped with the same NDK r28c.
- **kotlinx.serialization 1.13.0.**

### What 1.1.1 brought

F-Droid's bot added 1.1.1 to the recipe, at commit `8f278e5` with NDK r28c as before, and F-Droid has published
it: by 12 November 2026 its API offered 1.1.1 as the suggested version. What it brought that 1.1.0 had not:

- **Android 17's second minor SDK.** The app compiles against SDK 37 minor 2 (`release(37) { minorApiLevel = 2 }`
  in `app/build.gradle.kts`), so the build server has to install that platform; 1.1.0 needed only platform 37.
- **Gradle 9.8.2**, with its distribution's checksum pinned in `gradle/wrapper/gradle-wrapper.properties`.
- **kotlinx.serialization 1.12.0.** Nothing to check for it in `gradle/verification-metadata.xml`, which pins only
  the libraries from JitPack.
- **Conscrypt 2.8.0**, whose `libconscrypt_jni.so` is the largest native library in the APK; it is stripped with
  the same NDK as before.
- **A new permission, `ACCESS_LOCAL_NETWORK`.** F-Droid lists an app's permissions on its page. It is the Nearby
  devices permission Android 17 asks for before an app looks for services on the network, and the app uses it
  only to find the phone's own wireless debugging.

## What the build needed

F-Droid's build server (Debian 13) built the app at the first attempt: it had the JDK 25 package, Android
platform 37 and the Gradle version the wrapper names. Its scanner removes the signing configuration from
`app/build.gradle.kts`, as it does for every app, and the Gradle wrapper, which it replaces with its own.

- **The NDK decides whether the build is reproducible.** The first attempt built, but its APK differed from the
  published one in a single library, `libdatastore_shared_counter.so`. A release build strips the debug symbols
  from native libraries, and needs the NDK to do it: the Mac that made the release had one, the build server
  did not, so the server packaged that library as it came. With `ndk: r28c` in the recipe the two builds are
  identical. `app/build.gradle.kts` now names the same version, and `:app:checkRelease` refuses to release
  without it installed.
- **The JDK.** The project builds with JDK 25 and lets Gradle fetch one, which F-Droid does not allow. The recipe
  installs JDK 25 from Debian and removes what would fetch one.
- **A new version must reproduce too.** A release whose APK F-Droid cannot rebuild identically is not published
  there until it can. Changing the NDK, the JDK or the build tools is what to look at first if one does not.

## The recipe, line by line

- `commit`: the full hash of the commit the version's tag points at, `v1.1.0` in the copy here. F-Droid wants
  the hash, not the tag's name, and its bot writes it for each new version.
- `sudo`: installs JDK 25 from Debian's packages and makes it the default, since the project builds with it.
- `gradle: yes`: build the release with Gradle, with no product flavour.
- `prebuild`: takes out the plugin that would fetch a JDK, written the way F-Droid's other recipes write it.
  The recipe once also removed `gradle/gradle-daemon-jvm.properties`; a reviewer had that line taken out, and
  the build passes without it.
- `ndk`: installs the NDK the release was built with, so native libraries are stripped the same way.
- `Binaries` and `AllowedAPKSigningKeys`: where the APK of each release is published, and the fingerprint of
  the certificate it must be signed with. Together they ask for the reproducible build. The task
  `:app:githubRelease` publishes each APK under the name `Binaries` expects. From version code 4 each build's own
  `binary` takes the place of `Binaries`, as above.
- `AutoUpdateMode` and `UpdateCheckMode`: a new version is picked up from a tag shaped like `v1.2.3`, with the
  version name and code read from `app/build.gradle.kts` at that tag.

## The same app from two places

With the reproducible build, F-Droid ships the same APK as this repository's releases, signed with the same key,
so an install from one can be updated from the other. That holds only while every release reproduces: a version
F-Droid cannot rebuild identically is not published there until it can.

If the reproducible build is dropped, F-Droid signs with its own key instead, and Android will not update one
with the other: someone who installed from one has to uninstall before installing from the other, and sets the
app up again. That choice cannot be reversed later.

## What the review asked for

A static review of the merge request, on 10 October 2026, found one thing to fix and one to consider. Both are
answered by 1.1.0.

- **Three permissions nobody asked for.** The APK of 1.0.0 declares `READ_PHONE_STATE`, `READ_EXTERNAL_STORAGE`
  and `WRITE_EXTERNAL_STORAGE`. The adb library's manifest names no SDK version, so the manifest merger takes
  it for a library from before Android 1.6 and adds the permissions every app had then. The app's manifest now
  removes the three, and `app/build/outputs/logs/manifest-merger-release-report.txt` is where to look if they
  come back.
- **A smaller APK.** About 7 MB of the 15 MB of 1.0.0 is native code for processors no Galaxy S23 has (x86,
  x86_64 and 32-bit ARM). The build was limited to 64-bit ARM in 1.1.0; from version code 4 each processor has its
  own APK, so each stays about that size.
