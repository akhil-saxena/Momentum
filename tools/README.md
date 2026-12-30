# Tools

Scripts that generate assets checked into the app. Run them from anywhere; they find the
repository from their own location.

| Script | Writes | Needs |
| --- | --- | --- |
| `build_icons.py` | Launcher, splash, notification and store icons under `app/src/main/res` and `store-listing`, from one definition of the mark. Preview sheets go to `build/icon-preview`. | Python 3 with Pillow |
| `compose_store_screenshots.py` | The framed, captioned Play Store screenshots under `store-listing/screenshots`, from the raw captures in `store-listing/screenshots/raw`. Headlines and colours are at the bottom of the script. | Python 3 with Pillow |
| `build_privacy_page.py` | The hosted privacy page in `web`, from `store-listing/privacy-policy.md`. The script says how to publish it. | Python 3 |
| `gen_sounds.py` | Every sound effect as `app/src/main/res/raw/<pack>_<event>.wav`, synthesised from sine partials and noise (no samples). Pass a folder to write somewhere else. | Python 3 |

Change the geometry or colours at the top of `build_icons.py`, or the sound recipes in
`gen_sounds.py`, then run the script and commit the regenerated files with it.

The icon script reproduces the committed icons exactly. The sound script does not reproduce
the committed sounds byte for byte: the noise in some of them was seeded differently when
they were first made, so a rerun changes those files slightly. Listen before committing.
