![Hey Sally: hands-free voice control for Spotify on an Android phone](docs/images/hey-sally-banner.png)

# Spotify Wake Probe

An experimental Android voice assistant for controlling the installed Spotify app with **Hey Sally**. This is an independent project, not an official Spotify product.

Wake recognition runs locally with Vosk. After the ready cue (Sally says "Yes", or beeps if speech is unavailable), Android's configured speech recognizer captures one command. Spotify App Remote controls playback, and Spotify Web API resolves named music and saved playlists.

For complete installation steps, all command forms, bug reports, pull requests and the APK release checklist, read [TESTING_AND_DISTRIBUTION.md](TESTING_AND_DISTRIBUTION.md).

Alpha.8 adds a spoken ready cue (Sally says "Yes" instead of beeping), clearer spoken failures when the phone's internet connection is not working, more detailed diagnostics, and optional, experimental [car conversations](#car-conversations-experimental), which use a car's hands-free microphone and speakers for each conversation. It uses the same release certificate as alpha.7, so it installs over alpha.7 and keeps your settings.

Alpha.7 added optional [place-based listening](#what-it-is-for): Sally can listen only while the phone is on Wi-Fi or has Bluetooth audio connected, and closes the microphone otherwise. It introduced a new release certificate, so uninstall alpha.6 or earlier before installing alpha.7 or later (see [RELEASE_SIGNING.md](RELEASE_SIGNING.md)).

Alpha.6 added [incoming call interruption](docs/CALL_INTERRUPTION.md): grant Phone permission to pause media at ringing and suspend Sally until the call ends. Steve reported a successful incoming call test through his car system on 22 October 2026 using the updated Pixel 8 Pro installation. The download below includes this fix.

## What it is for

- **Spotify only, for now.** Hey Sally controls the Spotify app. It does not control YouTube Music, Deezer, Apple Music or any other player, and has no search or playlist support for them. See the [roadmap](#roadmap-toward-an-assistant-replacement).
- **An Android phone connected over Bluetooth.** The intended setup is an Android phone paired to a car stereo, headset or Bluetooth speaker. You pair the phone with the car in Android as usual; the app has no pairing or Bluetooth logic of its own and does not start when a Bluetooth device connects. It listens with the phone's own microphone, so keep the phone in the cabin. Music and spoken replies play through the phone's normal media output, which is the Bluetooth device while it is connected. By default the app does not use a car or headset microphone; the optional [car conversations](#car-conversations-experimental) mode does. Short tests with a Pixel 8 Pro have passed over Bluetooth in a car and with Bluetooth-connected devices at home. Other cars, speakers and headsets, and the ready cue on each route, are not validated.
- **Optional place-based listening (alpha.7).** Tick **Only listen on Wi-Fi or with Bluetooth audio connected** and tap Start. Sally then listens only while the phone is on any Wi-Fi network or has any Bluetooth audio device connected (car, speaker, headphones), and closes the microphone otherwise, so Android's green mic dot goes off. It reads no network names or location. After Wi-Fi or Bluetooth drops, Sally waits 15 seconds before pausing, so leaving home in the car does not restart capture. A command or reply in progress always finishes first. Wi-Fi off/on, including reopening from the background and a locked wake afterwards, passed on a Pixel 8 Pro; Bluetooth audio as the trigger is not yet tested on a phone. With car conversations on, this applies to the phone-microphone listening between conversations.
- **Hands-free, including a locked phone.** Say the wake phrase, wait for Sally to say "Yes", then speak one command. See [what cannot be replicated](#what-cannot-be-replicated-and-why) for the limits.

## Download the test APK

[Download Hey Sally 0.2.1-alpha.8 for ARM64 Android](https://github.com/Fudnut/hey-sally-pixel-phone-assistant-replacement/releases/download/v0.2.1-alpha.8/Hey-Sally-0.2.1-alpha.8-arm64.apk). Read [INSTALL.md](INSTALL.md) for phone installation, your own Spotify Developer setup, commands and bug reports. This is an experimental prerelease for Android 14+, not a Play Store release. No compilation is needed; Spotify registration/authorization is still required.

The public APK has a separate signing identity from private trial/self-built APKs; do not uninstall an existing trial to resolve a signature conflict without saving its diagnostics and choosing a migration. From alpha.7 the public APK uses a new release certificate, so it cannot update alpha.6 or earlier: uninstall the earlier APK first, which clears Sally's settings and Spotify authorization. Alpha.8 uses the same certificate as alpha.7 and installs over it. See [RELEASE_SIGNING.md](RELEASE_SIGNING.md).

## Status and requirements

- Prototype tested on a Pixel 8 Pro running Android 17. Other phones and long-term reliability are not established.
- Android 14 or later; ARM64 device. The current build targets API 37.
- Spotify installed and authorized, a Spotify Developer application of your own, and appropriate account access. Premium is required for the development application's owner under current Spotify rules.
- This replaces the phone's default digital assistant while selected. It requires microphone and notification permissions and displays Android's microphone indicator whenever it listens. With place-based listening on, the indicator goes off away from Wi-Fi and Bluetooth audio. Car conversations also uses Android's audio-settings permission to route Sally's audio to the car.
- Set up and test while stationary. False wakes, missed commands and background/audio-route interactions remain possible.

Ordinary speech during a video session caused repeated false activations at normal volume. Current source decodes against a closed vocabulary of Hey Sally plus about 250 ordinary words, so unrelated speech has other words to land on, and still requires an exact Hey Sally result. In private Pixel trials with the maintainer's voice and the phone's own microphone, intentional wakes were accepted at about 40 cm, at 1.5 m, in a car, with music playing, in a pocket with the screen off, and with a Bluetooth device connected (5 of 6 attempts in each of the last three trials), and no trial produced a false wake: not a five-minute video-call speech window, about twelve minutes of loud car audio, nor 35 minutes of a quiet room. Limits: loud music from the phone's own speaker masks the wake phrase (see [Limitations](#limitations-and-verification)). Wake does not use a Bluetooth microphone. Continuous listening is not cheap: over 35 minutes screen-off on battery the whole phone used about 76 mAh (roughly 130 mA, about 1.5% of capacity) and the app process averaged about a quarter of one CPU core. That would be very roughly 60% of a battery per 24 hours if it continued, but it is one short, uncontrolled sample. A screen-off profile on 26 October found the same 24% of a core, almost all of it the Vosk wake decoder running on the phone's low-power cores; Android's audio services add about another 9% of a core whenever the microphone is open. Current source passes audio to the wake decoder only while there is sound: a level gate opens on any 200 ms block louder than a quiet room and stays open 5 s after the last one. In a 30-minute screen-off quiet-room trial on 6 December 2026 the app process used 7.7% of a core, and a soft wake right after the silence was accepted. Steady road noise or music keeps the gate open, so there is no saving there. The audio services' share is unchanged, because the microphone stays open. Place-based listening stops both while the phone is away from Wi-Fi and Bluetooth audio. Other voices and accents are untested. These changes are in 0.2.1-alpha.5, whose exact public APK has not itself been installed on a phone; the trials above used a private debug build of the same wake source. See [wake checks](tests/WAKE_CHECKS.md).

## Build from source

Requirements: PowerShell, Git, an Android SDK containing API 37 and its required build tools, and a JDK compatible with Gradle 9.3.1 (JDK 17 or newer supported by that Gradle version).

```powershell
# Run in the repository root. Both downloads verify pinned SHA-256 values.
./fetch-spotify-sdk.ps1
./fetch-model.ps1

# Set this to your own Android SDK installation.
$env:ANDROID_HOME = 'C:\path\to\Android\Sdk'
./gradlew.bat :app:assembleDebug
./tests/check-playlists.ps1
```

Gradle uses your machine's standard debug signing key. No personal signing key or Spotify Client ID is included. The APK is created at `app/build/outputs/apk/debug/app-debug.apk`. On other platforms, use `./gradlew` and PowerShell (`pwsh`) for the download scripts.

Install the debug APK using Android's normal developer tools. A build signed with a different key cannot update an existing installation of the same package. Do not uninstall an existing trial merely to test this copy: uninstalling loses its settings and private history. The public prerelease uses a dedicated release certificate; local debug builds remain separate.

## Configure Spotify and Android

1. Register your own application in the [Spotify Developer Dashboard](https://developer.spotify.com/dashboard). Configure redirect URI `http://127.0.0.1:8765/callback`.
2. If Android package/signature fields are offered, use `com.steve.spotifywakeprobe` and the SHA-1 fingerprint from **your** build (`./gradlew.bat :app:signingReport`). The package is retained for compatibility; the repository contains no personal registration values.
3. Enter your Developer Client ID in the app and tap **Save Client ID**. A Client ID is public configuration; never put a Client Secret in the Android app.
4. Use **Authorize Spotify playback** and **Authorize named music and private playlists** while unlocked. The latter uses PKCE and requests private-playlist access.
5. Grant microphone and notification permissions. Choose **Spotify Wake Probe** under Android Settings → Apps → Default apps → Digital assistant app. The app can open Default apps settings for you.
6. Say **Hey Sally**, wait for Sally to say **Yes** (or the fallback beep), then speak a command. Use a fresh wake phrase for each command. After reboot, unlock once so the offline model is accessible.

A public repository does not remove Spotify's API access restrictions. Development-mode apps require allowed users and have limited capacity; check the current [quota-mode documentation](https://developer.spotify.com/documentation/web-api/concepts/quota-modes). Others should configure their own Developer application rather than expect access through a shared personal registration.

## Commands

The limited-test APK includes expanded control phrasing, numeric songs outside playlist browsing, spoken ordinary failures and additional wake diagnostics. It also cancels superseded ordinary requests and bounds their completion. Exact-release device tests remain outstanding.

| Say after "Yes" | Behavior |
| --- | --- |
| Open Spotify | Open the Spotify app |
| Pause / Stop / Resume | Control current playback; Stop pauses |
| Next song / Previous song | Change track |
| Play song Stand by Me | Search for a song |
| Play artist The Beatles | Search for an artist |
| Play playlist followed by its name | Match a saved playlist, including one you built from your local files (see below) |
| List my playlists | Read five playlist names with numbers |
| More playlists | Read the next page |
| Play two / Play number two | Select a number already read aloud while playlist browsing is active |
| Play Liked Songs | Play the collection if Spotify exposes it |
| Play DJ | Play Spotify DJ if available to your account |
| Play Daily Mix two / Play Made For You 02 | Request Daily Mix 2; supported numbers are 1–6 |
| Play radio followed by an artist | Match a recommended or saved Radio playlist |
| Play Local Files | Only a shortcut for a saved playlist named exactly Local Files. Spotify's own Local Files collection could not be started by the app. To play local tracks, add them to a playlist and say `Play playlist` and its name |

Controls accept filler words such as `please`, `the` and `music`: for example, `pause the music`, `skip this song` and `play the next song`. Named song, artist and playlist requests retain their titles.

Playlist numbering expires three minutes after the last successful readout. `play number two` always means playlist selection and asks for a fresh list when none is active. Outside an active browse, bare `play one` or `play 1` searches for a numeric song title; use `play song one` to request it while browsing. A request such as `play number of the beast` or `play number 9 dream` searches the full title; `number` selects a playlist only when the whole remainder is a number. Names are matched within a bounded lookup, so not every available Spotify collection is guaranteed to be found.

Radio cannot generate any artist's station on demand. If a station is absent from recommendations, open the artist in Spotify, choose **Go to Radio**, and save the station before retrying the voice command. The save-and-retry workflow has passed a device test.

Made For You means Daily Mix 1–6 here. Availability of DJ and personalized collections depends on Spotify and the account.

**Local files.** Spotify's Local Files collection was not exposed to the app on the tested device, so it cannot be started directly by voice. Instead, in Spotify, add your local tracks to a normal playlist, make sure they play on that phone, then call the playlist by name, for example `Play playlist Local Music`. A playlist named exactly Local Files also works with `Play Local Files`; if none exists the app says so aloud rather than playing something unrelated. Local tracks only play on the phone that holds the files.

## Speech and audio

The command-language selector supports US, Australian, UK and New Zealand English, or the phone's English locale. It does not automatically detect an accent. The offline wake model remains US English. With phone input, Vosk captures a command only when no Android recognition service is available; an available service that fails does not automatically fall back to Vosk. In experimental car-conversation mode, wake still uses the phone's microphone; command audio comes from the confirmed car Bluetooth input and uses the local English Vosk model, so other command languages and contact-name accuracy are not established. Offline command recognition is not guaranteed. Replies and the ready "Yes" use Android's default text-to-speech voice; "Yes" is spoken at full speech volume. If the voice engine is not ready within about 1.5 seconds, most often on the first wake after Sally starts, she beeps instead. In car-conversation mode, music sounds like telephone/mono audio only while a conversation holds the car's hands-free route, and returns to stereo afterwards.

Wake capture requests Android's privacy-sensitive microphone mode to reduce interference from other background recorders. This can prevent background song identification or other recording features while listening. Stop the listener when another recording app needs the microphone. Call/camera/recorder coexistence is not fully validated.

## Privacy and diagnostic history

- The wake recognizer processes microphone audio locally. App-owned code does not save audio recordings or command transcripts.
- After waking, command audio may be processed online by the configured Android speech service, such as Google Speech Services. Provider behavior is outside this app's control.
- Spoken playlist names go to the configured text-to-speech engine, whose voice may use network processing.
- Named music queries and Spotify authorization requests go to Spotify. No Gemini integration or project-operated backend is used.
- OAuth tokens are stored encrypted using Android Keystore. Android backup and device transfer are disabled for app data.
- Private debug builds can report up to three 30-second microphone-level and wake-stage summaries after capture starts, plus input type/sample-rate metadata. A debug-only switch can also compare capture sources, adding the source name, echo-cancellation/noise-suppression/gain flags and per-category level results. These contain aggregate levels and fixed keyword flags/counts; no audio, recognized words or transcripts. Release builds do not emit these probes or honour the switch.
- Up to 4,096 diagnostic events remain in app-private storage. They contain timestamps, command categories, counts and outcomes, not playlist names, Spotify URIs or recognized words. Heard commands and Spotify connection results also note the network category (Wi-Fi, mobile, other or none), whether Android has validated its internet access, whether it is metered, and the mobile signal level (0–4). No network names, addresses or location are recorded. Spotify connection failures record the error type, not its message. Debug builds also record each car command's overall input level and duration, with no audio or words. Routine non-matching wake results are counted in five-minute summaries, which may be delayed by Android sleep; a partial summary is saved when the service stops. These counts may reveal nearby speech/noise activity. Accepted wakes, debounce rejections, timing and lock/screen states still reveal usage patterns.
- **Copy diagnostic history** puts that history on the clipboard for voluntary sharing. Review it before posting publicly. **Start fresh diagnostic trial** clears the previous timeline; copy it first if needed. Clearing app storage or uninstalling deletes it.

## Car conversations (experimental)

**Off by default.** Tick **Car conversations** in Sally and tap Start, while parked. Sally still listens for Hey Sally on the phone's microphone, so music stays in stereo. When you say Hey Sally, she pauses music, connects to the car's Bluetooth hands-free microphone and speakers, says "Yes" through the car, and takes your command and any spoken reply there. When the conversation ends she releases the car's hands-free connection, music returns to stereo, and she goes back to listening on the phone. If the car's microphone is not available, she does not fall back to the phone's microphone for that conversation. Commands in this mode use the local English Vosk model rather than Android's recognizer.

Testing so far, with a Pixel 8 Pro and a 2009 Mitsubishi Pajero. In parked trials on 22 October 2026, an earlier version that kept the car microphone open all the time heard Hey Sally, PAUSE and NEXT through the car, including with the screen off, but music played in mono telephone quality throughout; the current design holds the car connection only during a conversation. On the first drive with the current design (28 October), commands spoken over road noise were not recognized. Alpha.8 now uses the recognizer's best guess so far instead of waiting for a pause in the noise, but this has not yet been re-tested in a car. Other cars, longer drives and command accuracy are untested. Driving operation must be voice-only.

## Roadmap: toward an Assistant replacement

Hey Sally began as a hands-free Spotify controller. The longer-term aim is a small, reliable, rule-based replacement for the parts of Google Assistant that people use most, working from a locked phone and over a car's Bluetooth connection. **Nothing below is built, scheduled or promised.** Each item needs its own permissions, privacy notes and device testing, and the order is not final.

Candidates, roughly in the order being considered:

1. **Alarms and timers**: set, stop and snooze, using Android's public alarm and timer intents.
2. **Calls and incoming texts**: requested and planned, but not implemented. Ordinary contact calls will always require a final voice confirmation. An explicit 000 request needs separate handling; with the existing Phone app, Android's dialler still needs confirmation. For SMS, the initial scope is to announce new SMS messages and ask before reading; RCS and MMS are outside that scope. Both features need separate permissions and parked device testing. See the [contact calling plan](docs/superpowers/plans/2026-10-22-contact-calling.md), [SMS reading plan](docs/superpowers/plans/2026-10-22-sms-reading.md) and [shared design](docs/superpowers/specs/2026-10-22-calls-texts-car-audio.md).
3. **Quick controls**: torch, volume, media keys for other players, do-not-disturb.
4. **Navigation hand-off**: "navigate home" through the Maps intent.
5. **Calendar**: what is on today, add an event.
6. **Other music apps**: basic play, pause and next through Android media controls. Search and playlists would need each service's own API and terms.

The wake detector is meant to stay swappable, so a system hotword interface could replace the CPU-based one if Android ever offers it to third-party apps. No cloud AI model, paid API or Gemini integration is configured or authorised, so open-ended questions and conversation are not on this list.

## What cannot be replicated, and why

Google Assistant runs as a system component with access that ordinary apps do not get. Hey Sally is a normal app selected as the digital assistant, so it can only use public Android interfaces. This list reflects Android and Google documentation as understood on 10 October 2026. Some entries have not been re-tested on a device, so treat them as guidance and open an issue if something is wrong.

| What Assistant does | Why Hey Sally cannot |
| --- | --- |
| Listens with the screen off at very low battery cost | Android's low-power hotword path needs a privileged permission held by system apps. Hey Sally listens continuously on the phone's processor from a foreground service, which costs more battery and shows the microphone indicator whenever it listens. Optional place-based listening limits that to Wi-Fi or connected Bluetooth audio; the indicator itself cannot be hidden. |
| Recognises who is speaking (Voice Match) and gives personal results | Tied to a Google account and Google's models. Hey Sally responds to anyone who says the phrase, including on a locked phone. |
| Acts inside other apps ("message Sam on WhatsApp") | Not implemented here. Android distinguishes assistant-role app actions from app functions: `EXECUTE_APP_FUNCTIONS` is a normal permission, with execution controlled by a runtime allowlist. It does not grant arbitrary access inside apps. See [Android's permission reference](https://developer.android.com/reference/android/Manifest.permission#EXECUTE_APP_FUNCTIONS). Accessibility also has installation and policy restrictions. |
| Reads Gmail, Photos, Drive and other Google account data | Needs the relevant Google APIs, user consent and applicable OAuth verification. A security assessment applies to certain restricted-scope uses involving server storage/transmission, with exceptions; it is not mandatory for every public app. See [Google's requirements](https://developers.google.com/identity/protocols/oauth2/production-readiness/restricted-scope-verification). Not planned. |
| Call Screen, Hold for Me, Direct My Call | Pixel and Google phone features that need call audio, which Android does not give ordinary apps. |
| Voice in Android Auto or a car's own assistant button | Not integrated here. In one parked test, the Pajero's Speak button opened its own voice menu and did not send an Android voice request to the phone; this does not establish behavior for other cars or button actions. Android Automotive OS documents third-party voice-interaction services, distinct from phone-projected Android Auto. See [AOSP's guide](https://source.android.com/docs/automotive/voice/voice_interaction_guide/app_development). |
| Runs Assistant Routines and Google Home devices | Other apps cannot start or edit Routines. Smart-home control through Google's Home APIs with user consent is possible in principle but not planned. |
| Switches Wi-Fi, Bluetooth or airplane mode directly | Android removed direct toggles for ordinary apps; an app can only open the settings screen. Torch, volume and, with a user grant, do-not-disturb are possible. |
| Answers open-ended questions and holds a conversation | Needs a large model, either a paid cloud service or a heavy on-device one. Neither is integrated. |
| Proactive suggestions | Not built and not planned. |

**Regulation.** In July 2026 the European Commission adopted a decision under the Digital Markets Act requiring Google to open several Android features to rival AI assistants in the EU, including always-on hotword detection and system integration. The [Commission's decision](https://digital-markets-act.ec.europa.eu/businesses-portal/interoperability/alphabet-specification-proceedings-interoperability-ai-services_en) sets Android 18/19 implementation deadlines of 1 August 2027/2028; some features depend on a Google certification scheme. This is an EU measure, not evidence of present worldwide availability. This project does not depend on it.

**Installing outside Google Play.** Google is introducing developer verification for apps on certified Android devices, with initial enforcement in participating app stores from 30 September 2026 in Brazil, Indonesia, Singapore and Thailand, followed by phased global rollout starting in 2027. See [Android's verification timeline](https://developer.android.com/developer-verification). Unregistered apps can still be installed through an advanced flow, and the ADB workflow is unchanged, but installing a public APK may become harder.

## Limitations and verification

Short device checks have demonstrated locked-screen wake, basic controls, named music, playlist readout/numbered selection, several special collections and cable-free operation. They do not establish a success rate, battery-life figure, all-day reliability or support across Android devices. Playback callbacks alone do not prove audible output.

**Loud music from the phone's own speaker.** At full volume the speaker saturates the microphone and masks the wake phrase. In one device check with full volume, the phrase was reliably heard at about 200 mm but often missed from 600 to 700 mm (2 of 12 attempts at 650 mm). At half volume or lower, wake worked from 1 m or more. Switching the capture source to `VOICE_COMMUNICATION` (platform echo cancellation) did not help (1 of 12), so the app keeps `VOICE_RECOGNITION`. Lower the volume or speak closer when music is loud. These are single-phone observations (Pixel 8 Pro), not measured success rates.

The focused Java checks cover command parsing, regional settings, playlist paging/expiry and destination matching. A separate local controller harness checks cancellation, completion deadlines, sanitized setup failures and Unicode matching. The call-interruption, place-gate and car-conversation checks run the real listener service against simulated Android call state, audio focus, Wi-Fi, Bluetooth audio and car audio routes. None of them simulate microphone priority, Spotify availability or actual car-speaker output.

## Licence

Copyright (c) 2026 Spotify Wake Probe contributors. The project is licensed under [GNU GPL version 3 only](LICENSE) (`GPL-3.0-only`) with the [limited third-party linking permission](LINKING_EXCEPTION.md). Third-party components retain their own terms; see [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md). Downloaded SDK/model files, credentials, diagnostic exports and debug APKs are excluded from Git.
