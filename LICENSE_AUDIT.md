# License Audit — Miro-Next

- **Recommended MIRO License:** `GPL-3.0-or-later` (public repository).
- **Rationale:**
  - `Project-DeepSync/Yugen` is `GPL-3.0`.
  - `joyeli/yakuyomi-engine` is `GPL-3.0` (ported from `manga-image-translator`).
  - `joyeli/Yakuyomi` combines `Apache-2.0` (Mihon) with `GPL-3.0` engine; combined distribution is `GPL-3.0`.
  - `davenarchives/Yorumi` is `MIT` (GPL-3.0 compatible).
  - `aayush2622/Dartotsu` uses **Unabandon Public License (UPL)** = GPLv3 + mandatory public source accessibility. Because `Miro-Next` is a public GitHub repository and does not copy Dartotsu's Dart code directly, keeping `Miro-Next` open-source under GPL-3.0 avoids licensing conflicts.
- **Unresolved / Needs Verification Before Distribution:**
  - Verify `Tajawal` font license (`SIL OFL 1.1` expected) before bundling `.ttf` files.
  - Keep `charseg` optional weights OUT of bundled assets (see `MODEL_LICENSES.md`).
