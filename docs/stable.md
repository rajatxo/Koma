# Stable checkpoints

The app is about to be rebuilt from the ground up (hero leaf animation), so this file
keeps one known-good build we can always come back to.

**Current stable: 0.1.93** — the custom time capsule onboarding.

| Version | Date | What it is | Code commit | APK sha256 |
|---|---|---|---|---|
| **0.1.93** | 10 Dec 2026 | Custom time capsule with the draggable ruler; weekly total on the apps page | `97086de` | `9dfd70f70bfeccbc0a4b9330f35f177803290d64de76702f914eb4755844fa68` |
| 0.1.92 | 10 Dec 2026 | First hour dial (digits never visible — do not use) | `5f10e3e` | — |
| 0.1.91 | 10 Dec 2026 | One-line daily total in hot red, shorter skip label | `e0c4b52` | — |

Only add a row after CI is green **and** the build has been opened on the phone.
Doc-only commits do not create a new checkpoint — the last row stays stable.

## Back to it

```sh
git fetch origin
git checkout -B stable origin/main
git reset --hard 97086de          # code; the version bump commit after it is CI's
```

The signed APK is kept on the release, aliased to a stable name:

- `https://github.com/rajatxo/Koma/releases/download/latest/koma-release.apk`
- `https://github.com/rajatxo/Koma/releases/download/latest/icho-release.apk`

Both are byte-identical copies of `Koma-v0.1.93.apk`. To republish them after a green
build: download `Koma-v<ver>.apk`, copy it to both alias names, upload with
`gh release upload latest … --clobber`, then re-download and compare `sha256sum`.
