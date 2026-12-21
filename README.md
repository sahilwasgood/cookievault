# Cookie Vault

**One sign-in per account. One tap to copy everywhere.**

Cookie Vault is a small, fast Android helper for people who use open-source YouTube
Music clients (Metrolist, Prism, BitChord, LastWave, …). It signs you in to
YouTube Music once per Google account, stores each session encrypted on your
phone, and copies the exact login token those clients expect — plus your
Last.fm and ListenBrainz credentials — in a single tap.

No server. No tracking. No ads. Everything stays on your device.

## Why

Every client in this ecosystem authenticates the same way (verified in source):
a WebView Google sign-in, the resulting `SAPISID`-family cookie, a SAPISIDHASH
`Authorization` header, `visitorData`/`dataSyncId`, and a structured token blob:

```text
***INNERTUBE COOKIE*** =SAPISID=…; __Secure-3PAPISID=…; …
***VISITOR DATA*** =…
***DATASYNC ID*** =…
***AUTH USER*** =0
***ACCOUNT NAME*** =…
***ACCOUNT EMAIL*** =…
***ACCOUNT CHANNEL HANDLE*** =…
```

Copying that blob, your raw `Cookie:` header, or individual fields by hand —
per account, per client, every time a cookie rotates — is the painful part.
Cookie Vault makes it one tap, and keeps a home-screen widget bound to one account
that copies its token on tap.

## Features

- **Multi-account vault** — independent Google sessions (BitChord-style), each
  encrypted with AES-256-GCM under an Android Keystore key. Excluded from backups.
- **Sign in once** — in-app Google WebView harvests `CookieManager` cookies
  (HttpOnly included) and `ytcfg` identity, or paste a token / Cookie header /
  browser JSON export / cookies.txt.
- **One-click copies** — full token, cookie header, SAPISID, visitorData,
  dataSyncId, QR-code export. Clipboard auto-clears after 60 seconds.
- **Brand channels** — enumerates Personal + Brand profiles per Google login
  (`accounts_list`) and copies the active channel's token.
- **Copy & open** — sends the token and lands you on the paste screen in
  Metrolist (deep link), Prism, LastWave, Echo, ArchiveTune, vivi, Convx,
  Muzza, Flow or SimpMusic.
- **Copy & open** — copies the token and launches Metrolist / Prism / BitChord / LastWave.
- **Looks** — Prism-style theme presets (Aurora, Ocean, Sakura, Forest, Amber, Mono) over Material You.
- **Full Appearance Studio** — font family (System/Manrope/Outfit), font size, density,
  corner scale, pure-black AMOLED, accent swatches, card styles, app-icon variants,
  saved looks + shareable look codes, live preview.
- **Echo-style navigation** — floating pill bar (or docked slim bar) that respects
  gesture/3-button system bars; Dynamic-Island-style status pill in-app and,
  optionally, floating over other apps.
- **Shizuku (optional)** — one-tap battery-whitelist reliability boost for 6-hour keep-alive checks.
- **Keep-alive checks** — signed validation every 6 hours; you get a notification
  only when a login actually expires. (Google rotates cookies with no renewal
  API — anyone promising immortality is guessing. Re-sign-in is one tap.)
- **Keys vault** — Last.fm (browser authorization → session key, MD5-signed
  validation) and ListenBrainz token (live `validate-token`), each copyable.
- **Account widget** — pick an account when placing the widget; tap copies.
- **Prism-like Material You UI** — dynamic color, expressive shapes, per-account
  gradient identity.

## Build

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

Requires JDK 17+ and Android SDK 34. Tested with JDK 21 / SDK 34.

## Design & research

Full research synthesis (Prism, Metrolist + org, LastWave, BitChord, Innertube
auth, PO tokens, scrobbler flows, widget precedents) lives in
[`docs/superpowers/specs/2026-12-19-cookievault-design.md`](docs/superpowers/specs/2026-12-19-cookievault-design.md).

## Honest limits

- Google can rotate or revoke a session at any time (new device/IP, risk checks).
- Embedded-WebView Google sign-in is sometimes blocked; paste-a-token always works.
- Sideload/personal use only. Using third-party YTM clients may violate YouTube's
  Terms of Service; Cookie Vault is a credential utility, not a player.

## License

GPL-3.0. Research code references GPL-3.0 projects (Metrolist, Prism, BitChord,
LastWave) for behavioral compatibility; no code was copied verbatim beyond
small, attributed protocol constants (SAPISIDHASH scheme, token format).
