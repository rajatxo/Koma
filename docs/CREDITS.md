# Credits and licences

## Music

| Track | Artist | Licence | Use |
| --- | --- | --- | --- |
| Celestia | Ghostrifter Official | CC BY-ND 3.0 | background loop on the full-screen focus page |

- Source: https://soundcloud.com/ghostrifter-official (via https://www.free-stock-music.com)
- Licence: https://creativecommons.org/licenses/by-nd/3.0/

CC BY-ND 3.0 is **not** CC0. It allows commercial use, but:

- **BY** — credit is required. The app shows "Celestia · Ghostrifter Official · CC BY-ND 3.0" on the
  full-screen page while the track plays, and keeps it in this file.
- **ND** — no derivatives. Ship the file byte-for-byte as published. Do not trim, loop-edit, remix or
  re-encode it; a looping *player* is fine, an edited *file* is not.

## Where the file goes

`app/src/main/assets/music/celestia.mp3`

The music icon only appears on the full screen once that file exists. `mp3` is already marked
`noCompress` in `app/build.gradle.kts` so `AssetFileDescriptor` playback works.
