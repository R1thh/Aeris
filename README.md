<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="assets/aeris-banner.png" />
  <source media="(prefers-color-scheme: light)" srcset="assets/aeris-banner-light.png" />
  <img src="assets/aeris-banner.png" alt="Aeris" width="720" />
</picture>

<h3>A music player for Android, built on Metrolist</h3>

<a href="https://github.com/R1thh/Aeris/releases"><img src="https://img.shields.io/badge/releases-pre--release-orange?style=for-the-badge&labelColor=0d1117" alt="Releases" /></a>
<a href="https://github.com/R1thh/Aeris/blob/aeris-monochrome/LICENSE"><img src="https://img.shields.io/badge/license-GPL--3.0-blue?style=for-the-badge&labelColor=0d1117" alt="License" /></a>

</div>

<br>

> [!IMPORTANT]
> **Aeris is a fork of [Metrolist](https://github.com/MetrolistGroup/Metrolist)**, which is licensed under the GNU GPL v3.
> Everything that makes this app play music — the YouTube streaming engine, the playback architecture,
> the library and sync code — is Metrolist's work. Aeris changes the interface and adds an optional
> lossless source. See [Credits](#credits) for the full attribution, which the license requires us to keep.

<br>

> [!WARNING]
> <details>
>   <summary>Using Aeris to access YouTube Music may violate YouTube's Terms of Service.</summary>
>   <p>You use Aeris at your own risk. You are solely responsible for any consequences. Neither the Aeris maintainer nor Metrolist's contributors are liable for damages, claims or actions against your account. No reports of bans or restrictions are known, but that does not guarantee your account's safety.</p>
> </details>
>
> YouTube Music is region-restricted. If the service is unavailable in your region, you need a [VPN or proxy in a supported region](https://one.one.one.one/) to use the app. [Changing your DNS](https://developers.cloudflare.com/1.1.1.1/setup/) can bypass some blocks.

<br>

<div align="center">

<h1><a id="what-aeris-changes"></a>What Aeris changes</h1>
</div>

Aeris is not a redesign of the player internals. It is a redesign of the surface: how you move
between screens, how the app looks, and how playback is sourced.

- **Floating navigation dock.** Four glyph tabs inside a rounded glass panel that hovers over the
  page instead of a full-bleed slab pinned to the edge. The selected tab sits inside a pill; the rest
  are bare glyphs. The glyphs are drawn from scratch — an outline house, a magnifier with an inner
  curl, a clef inside a card, and the Aeris spiral — rather than borrowed from an icon font.
- **Landscape behaves like portrait.** On a landscape phone the app used to switch to a navigation
  rail, which replaced the whole shell: no dock, no Aeris mini player, and the content shifted
  sideways. It now uses the same navigation path as portrait, with the dock and mini player capped at
  408 dp and centred on the same axis. Landscape tablets keep the rail, because their height has room
  for it.
- **No play-button backgrounds.** The filled pill behind every play button is gone app-wide; the
  triangle glyph itself is the affordance, drawn slightly larger.
- **Monochrome palette**, with the mono logo used in-app and for the launcher icon.
- **Optional lossless (FLAC) playback.** See below.
- **"From recent searches" removed.** The block, its stored state and its privacy switch are gone.

<br>

<div align="center">

<h1><a id="lossless"></a>Lossless (FLAC) playback</h1>
</div>

Aeris can ask a lossless server for a track before falling back to YouTube. The switch lives in
**Settings → Playback → Lossless (FLAC)**, and the server address is editable right below it.

**This is off by default and it is optional.** When it is on, playback behaves like this:

1. Aeris asks the configured server for the track.
2. If the server has it, that FLAC stream is played.
3. If anything at all goes wrong — the server is slow, rate-limited, missing the track, or returns
   garbage — Aeris silently falls back to YouTube. **A broken endpoint can never make a song
   unplayable.**

> [!NOTE]
> The default address points at a **third-party server that this project does not own or operate**.
> It is a convenience default, not a promise. If you would rather not depend on someone else's
> infrastructure, point the field at your own server, or clear the field to turn the feature off
> entirely. Nothing in the code hardcodes a host.

Lossless streams are deliberately excluded from the download cache and pre-cache, and Aeris does not
report watch time for audio it did not receive from YouTube.

<br>

<div align="center">

<h1><a id="download-now"></a>Download</h1>
</div>

Builds are published on the [releases page](https://github.com/R1thh/Aeris/releases).

| | |
|---|---|
| Package | `com.metrolist.music` |
| Version | 14.0.0 (versionCode 154) |
| Minimum Android | 7.0 (API 24) |
| Target Android | 17 (API 37) |

> [!IMPORTANT]
> Aeris is signed with its own release key, not the debug key. If a debug build is already installed
> on your device, uninstall it first — the signatures differ and Android will refuse the update.

<br>

<div align="center">

<h1><a id="build"></a>Building from source</h1>
</div>

You need JDK 21 or newer and the Android SDK.

```bash
git clone https://github.com/R1thh/Aeris.git
cd Aeris
git checkout aeris-monochrome

# Debug build
./gradlew :androidApp:assembleDebug

# Release build (needs a signing key)
export KEYSTORE_PATH=/path/to/release.jks
export KEYSTORE_PASSWORD=...
export KEY_ALIAS=...
export KEY_PASSWORD=...
./gradlew :androidApp:assembleRelease
```

Without those four variables the release build still runs, but the APK comes out unsigned and
**cannot be installed**. That is Gradle's behaviour, not a bug.

On a memory-constrained machine, add `--no-parallel --max-workers=2`. This is a large
multi-module Kotlin project and parallel compilation can exhaust a 4 GB heap.

<br>

<div align="center">

<h1><a id="credits"></a>Credits</h1>
</div>

Aeris would not exist without the projects below. The first entry is not optional: the GPL requires
that a fork keep its upstream attribution, and it should.

<table>
  <thead>
    <tr>
      <th align="center">Project</th>
      <th align="center">Contribution</th>
    </tr>
  </thead>
  <tbody>
    <tr>
      <td align="center"><a href="https://github.com/MetrolistGroup/Metrolist">Metrolist</a></td>
      <td><strong>The upstream project.</strong> Playback, streaming, library, sync and the entire application architecture are its work</td>
    </tr>
    <tr>
      <td align="center"><a href="https://github.com/aleksey-saenko/MusicRecognizer">MusicRecognizer</a></td>
      <td>Music recognition through the Shazam API</td>
    </tr>
    <tr>
      <td align="center"><a href="https://github.com/MetrolistGroup/innertubex">InnerTubeX</a></td>
      <td>YouTube streaming engine, developed with help from <a href="https://github.com/ZemerTeam/">ZemerTeam</a></td>
    </tr>
    <tr>
      <td align="center">Lyprio</td>
      <td>Lyrics provider</td>
    </tr>
    <tr>
      <td align="center"><a href="https://github.com/MetrolistGroup/metroserver">metroserver</a></td>
      <td>Listen Together real-time synchronization backend</td>
    </tr>
  </tbody>
</table>

<br>

<div align="center">

<h1><a id="license"></a>License</h1>
</div>

Aeris is distributed under the **GNU General Public License v3.0**, the same license as Metrolist.
See [LICENSE](LICENSE) for the full text.

Because this is a GPL fork, the source stays open. If you distribute a modified build, you must
publish its source under the same license and keep the attribution above.

<br>

<div align="center">

> [!WARNING]
> <h2>Legal disclaimer</h2>
> <p>This project is not affiliated with, funded, authorized or endorsed by YouTube, Google LLC, Metrolist MLS, or their affiliates and subsidiaries. It is an independent fork and is not endorsed by the Metrolist project.</p>
>
> <p>All trademarks, service marks and intellectual property rights referenced in this project belong to their respective owners.</p>

<br/>

**Maintained by [R1thh](https://github.com/R1thh) · built on [Metrolist](https://github.com/MetrolistGroup/Metrolist)**

</div>
