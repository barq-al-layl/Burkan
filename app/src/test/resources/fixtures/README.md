# Fixtures

Shell output the parsers and flows are tested against. Each file follows a format in `docs/device-notes.md`.

- The lines the device notes quote are copied from them. Everything else — the other lines in a dump, the process
  IDs, the third-party apps — is filler written to the same shape. Third-party package names are invented
  (`com.example.*`, `org.example.*`, `net.example.*`); none comes from a real phone's app list.
- `gfxinfo-*.txt`: the notes give only the `Pipeline=` line. The rest of the dump is filler.
- `gfxinfo-all.txt`: `dumpsys gfxinfo` with no package. The headings and the `Pipeline=` lines are in the shape
  captured on the phone; the processes and the numbers are filler.
- `resolve-activity-home*.txt` and `role-holders-home.txt`: written from the formats in the device notes, which
  are expected from Android's source and not yet captured on the phone.
- `dumpsys-activity-recents.txt` and `dumpsys-activity-processes-states.txt`: in the shape of Android 14 and 17
  emulators (30 Dec 2026), with this phone's packages and invented ones. Not yet captured on the phone.
- When a capture from the device shows a shape these files do not, add it as a new fixture rather than editing an
  old one.
