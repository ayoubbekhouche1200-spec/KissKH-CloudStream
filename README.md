# KissKH CloudStream provider (source)

This is an initial, unverified CloudStream plugin source for `https://kisskh.do`.

## Important
- This ZIP contains source code, not an installable `.cs3` plugin.
- The KissKH API paths and JSON response fields are based on an older public KissKH provider implementation. The current `kisskh.do` domain may have changed them.
- Playback, subtitles, and compilation have not yet been verified. Do not treat this as a working release until GitHub Actions succeeds and the provider is tested in CloudStream.

## Project layout
- `KissKH/`: provider module
- `.github/workflows/build.yml`: CI build workflow
- Gradle project files: project configuration

## Build
The workflow attempts to build the plugin using Gradle. A successful build only verifies compilation; it does not prove that KissKH's live API or video links work.
