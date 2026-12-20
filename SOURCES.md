# Indicator snapshot • 16 December 2026

The table stores category, normalized value, source class and family name. The bundled table contains 649 distinct package IDs, 489 certificate fingerprints and 4,795 host/IP strings. These are indicators, not counts of apps or successful detections.

## Échap

[Échap stalkerware indicators](https://github.com/AssoEchap/stalkerware-indicators), maintained by Julien Voisin and Tek, [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). Extracted package IDs, SHA-1 certificate hashes and listed control domains from ioc.yaml and watchware.yaml. Types S and W preserve the separation between stalkerware and watchware.

## Amnesty International Security Lab

[AmnestyTech investigations](https://github.com/AmnestyTech/investigations), [CC BY 2.0](https://creativecommons.org/licenses/by/2.0/). Type T. Extracted exact domain-name:value, app:id and app:cert.sha256 indicators where present. No other STIX fields are used.

| Repository path | Local input name |
| --- | --- |
| 2021-07-18_nso/pegasus.stix2 | am_pegasus.stix2 |
| 2023-03-29_android_campaign/malware.stix2 | am_malware.stix2 |
| 2024-05-02_wintego_helios/wintego_helios.stix2 | am_wintego_helios.stix2 |
| 2024-12-16_serbia_novispy/novispy.stix2 | am_2024-12-16_serbia_novispy_novispy.stix2 |

## Additional monitoring package IDs

[Google Play parent listing](https://play.google.com/store/apps/details?id=com.pinaidea.pinaguardian.parent) and [AppBrain historical child listing](https://www.appbrain.com/app/pinardin-child/com.pinaidea.pinaguardian.child). Both are W review indicators. A parent app on its own does not establish monitoring of that phone.

The downloaded research lists were filtered, normalized and merged by prepare.py into a sorted table. No source organization endorses NazarCheck. To rebuild the table, obtain the named source files, compare SHA-256 with snapshot.txt, and run `python3 prepare.py /path/to/inputs` with PyYAML installed. Upstream data may change. Review changes, update the counts in tests, credits and snapshot date, then test before redistribution.


## Version 2.0 additions

Engine.java augments the bundled table at startup with six exact package IDs. These bring the app matching list to 655 IDs. Roles are informational. The programme checks installed metadata only.

- [AnyDesk](https://play.google.com/store/apps/details?id=com.anydesk.anydeskandroid)
- [TeamViewer QuickSupport](https://play.google.com/store/apps/details?id=com.teamviewer.quicksupport.market)
- [TeamViewer Host](https://play.google.com/store/apps/details?id=com.teamviewer.host.market)
- [AirDroid Remote Support](https://play.google.com/store/apps/details?id=com.sand.airsos)
- [AirDroid Control Add-on](https://play.google.com/store/apps/details?id=com.sand.remotesupportaddon)
- [AirDroid Parental Control](https://play.google.com/store/apps/details?id=com.sand.airdroidkidp)

A separate private-storage filter checks five package IDs. These do not count as monitoring matches.

- [Hide It Pro](https://play.google.com/store/apps/details?id=com.hideitpro)
- [Audio Manager Gallery Lock](https://play.google.com/store/apps/details?id=com.lw.hideitproaudiomanager)
- [Audio Manager Hide photo](https://play.google.com/store/apps/details?id=com.iswiftapptechnolab.audiomanagerplus)
- [Audio Manager Hide photo Lock](https://play.google.com/store/apps/details?id=com.audiomanager.lock.hide.photos.videos)
- [Audio Manager Hide photo, video](https://play.google.com/store/apps/details?id=com.jimajinjin.audiomanagervault.secretvault)

Mrecorder was already present in the Échap records with four package IDs, two signing fingerprints and fourteen hosts. Tests cover all twenty entries. Public data is historical and can be incomplete. A text mention of a host alone is weak evidence.
