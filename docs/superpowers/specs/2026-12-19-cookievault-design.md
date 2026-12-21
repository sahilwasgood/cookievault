# Cookie Vault — YTM Cookie & Key Helper (Design + Research)

Date: 2026-12-19 · Status: building v1

## Research summary (verified from source, Dec 2026)

Lineage (verified): **ViMusic → InnerTune → OuterTune → pre-v14 Metrolist**;
Metrolist v14+ is a Kotlin-Multiplatform rewrite. **Prism** (Yigder, Android-only
Compose) and **BitChord** (KMP) are independent apps that depend on Metrolist's
`innertubex` library; **LastWave** (Clash-Projects) also uses InnerTubeX; **SimpMusic,
Kreate, AsterTune, RiMusic** are siblings. All GPL-3.0. Metrolist org repos:
Metrolist, innertubex, quackjs, faraday, metroserver, metroproto, metrosite, metrobot,
MetrolistManager, coverart-lib, package taps.

### How every client actually authenticates (verified in code)

All four use the **same** Innertube credential scheme:

1. **Harvest (primary): in-app WebView.** Load `accounts.google.com/ServiceLogin`
   (continue → `music.youtube.com`), or `AddSession` for adding another account.
   Then read `CookieManager.getCookie("https://music.youtube.com")` (**not**
   `document.cookie` — that misses HttpOnly `SID`/`SAPISID` cookies) and probe
   `window.ytcfg` for `LOGGED_IN`, `VISITOR_DATA`, `DATASYNC_ID`, `SESSION_INDEX`,
   `DELEGATED_SESSION_ID` (BitChord `YTCFG_PROBE`; Metrolist `extractAuthData`;
   Prism polls `onPageStarted`/`doUpdateVisitedHistory`; LastWave polls every 1.2 s
   with a desktop UA stripped of `; wv`).
2. **Manual paste (fallback):** structured token text
   `***INNERTUBE COOKIE*** =…`, `***VISITOR DATA*** =…`, `***DATASYNC ID*** =…`,
   `***AUTH USER*** =…` (Metrolist), or raw header / JSON export / Netscape
   `cookies.txt` (LastWave `CookieNormalizer`, Metrolist `normalizeCookieInput`).
3. **Signing:** `Authorization: SAPISIDHASH <ts>_<sha1(ts + " " + SAPISID + " " + https://music.youtube.com)>`,
   `X-Goog-AuthUser: <session index>`, `X-Goog-Visitor-Id: <visitorData>`,
   `X-Goog-PageId` + `context.user.onBehalfOfUser = dataSyncId` for brand channels.
4. **Required cookie:** one of `SAPISID`, `__Secure-3PAPISID`, `__Secure-1PAPISID`
   (BitChord explicitly rejects `APISID`). `visitorData` can also be fetched fresh
   from `https://www.youtube.com/sw.js_data` (Metrolist `fetchFreshVisitorData`).
5. **PO tokens:** playback-only BotGuard tokens. Metrolist/LastWave/BitChord mint
   them in a headless WebView (`po_token.html`, GenerateIT); browsing/library does
   not need them. **A cookie helper does not need PO tokens** — copied cookies are
   consumed by the target client, which mints its own.
6. **Multi-account:** BitChord is the model — encrypted registry of independent
   `GoogleAccountSession{cookie, profiles[]}` (Personal + Brand channels), one
   active session at a time, journaled account transitions. Metrolist/LastWave hold
   a single session but switch among its accounts/brand channels.
7. **Storage norms differ:** Metrolist = custom AES-GCM over Keystore
   (`metrolist.settings.secrets.v1`); BitChord = EncryptedSharedPreferences
   (AES256-GCM MasterKey) with self-repairing fallback; Prism = plain DataStore for
   the cookie, Keystore-sealed only for Spotify tokens; LastWave = DataStore prefs.

### "Keep the cookie alive forever" — reality

There is **no refresh flow**. Google rotates cookies (especially with a browser tab
left open) and risk-checks sessions; `__Secure-3PAPISID` survives rotation longest
(observed since 2025-04). Practically: validate periodically, warn on 401/403,
prompt a one-tap re-harvest in the in-app WebView. Typical exported-cookie lifetime
is weeks–months, incidentally up to ~2 years if never rotated/logged out per
ytmusicapi. We promise detection + fast re-login, not immortality.

### Other APIs (verified)

- **Last.fm:** two flows — desktop browser token (`auth.getToken` → user authorizes
  → `auth.getSession`, Prism) and mobile username/password (`auth.getMobileSession`,
  Metrolist/older BitChord). Every call signed `api_sig = md5(sorted params + secret)`;
  session key `sk` is the long-lived credential.
- **ListenBrainz:** paste the user token; `GET /1/validate-token` (`Authorization: Token …`),
  `POST /1/submit-listens`. No OAuth.
- **Spotify:** PKCE with user-created developer app (Prism), loopback redirect;
  tokens Keystore-sealed. Metrolist uses WebView cookie scraping for *import* only.
- **Discord RP:** OAuth2+PKCE (Metrolist) with refresh token in encrypted settings.
- **teal.fm:** ATProto app password + DID. **LRCLIB/KuGou:** no auth.

## Product: Cookie Vault

Android-first (the clients' home platform; only place with real Glance widgets),
native Kotlin + Jetpack Compose (Material 3), single Gradle module.

Features (v1):
- **Accounts vault:** N Google accounts (independent cookies — BitChord model),
  each with visitorData/dataSyncId/authUser/pageId, name/email/handle, status
  (valid/expired/unknown), last-validated time. Encrypted at rest: AES-256-GCM
  with an Android-Keystore-wrapped key; vault JSON in internal storage only,
  excluded from backups.
- **Add account:** (a) WebView sign-in with user-triggered "Complete sign-in"
  (Metrolist #5221 lesson), UA stripped of `; wv`; (b) paste token/cookie/header/
  JSON/Netscape, normalized like Metrolist/LastWave. Google cookies cleared between
  adds (per-domain removal, BitChord style) so accounts never bleed together.
- **One-click copy:** per account — full Metrolist-format token text (pastes into
  Metrolist/Prism/BitChord/LastWave), raw `Cookie:` header, `SAPISID`, `visitorData`,
  `dataSyncId`. Copy auto-clears from clipboard after 60 s.
- **Validate + keep-alive:** SAPISIDHASH-signed `accountMenu` check per account;
  WorkManager periodic worker (every 6 h) re-validates all accounts and posts a
  notification only on expiry. Re-harvest is one tap.
- **Keys vault:** Last.fm (api key + secret + username → browser-token exchange via
  `cookievault://lastfm` deep link → session key; paste-session also supported),
  ListenBrainz token (validated live), each with copy buttons. Spotify/Discord
  fields reserved in the model, not v1 flows.
- **Home-screen widget (Glance):** per-widget account picker at placement time;
  shows initial avatar, account name, status dot; tap copies that account's full
  token and toasts. Account-specific by construction.
- **UI:** Prism-like Material You: dynamic color, expressive rounded shapes,
  artwork-style gradient headers per account (deterministic hue from account id),
  bottom navigation (Accounts / Keys / How to). No tracking, no server.

Non-goals: playback, PO-token minting, desktop app (later Tauri port), Play Store
distribution (YTM ToS grey area — sideload/personal only).

## Stack decisions

- Language: Kotlin (matches every client; best widget + WebView + Keystore support).
- Storage: manual AES-GCM + Keystore (Jetpack Security is deprecated/final 1.1.0).
- Networking: `HttpURLConnection` only (no OkHttp dependency) for validation and
  scrobbler auth calls.
- Min SDK 26, target/compile SDK 34 (installed), Compose BOM 2024.12.01,
  AGP 8.7.3, Kotlin 2.0.21. Dependencies kept minimal on purpose.
