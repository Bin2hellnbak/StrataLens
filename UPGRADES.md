# StrataLens improvement tracker

Record new reports here with the version, input type, expected result, observed result and how to reproduce it. Keep personal photos and device identifiers out of the public repository. Close recognition issues only after testing new specimens from separate sources.

## v0.18 quartz review and crop conflicts

[Results and limits](evaluation/v0.18.md). Added 1,386 mineral references and tightened weak suggestions on rare labels. A crop cannot turn a full-frame comparison into an automatic hold. Open issues include smoky quartz misses on alternate labels, low coverage for green minerals, loss of a crocidolite hint, unresolved wrong holds and independent device testing. The Gemporia photo is unverified.

## v0.17 automatic hold review

A weak selenite specialist match could override a conflicting mineral and hold the camera. Added competing-label checks and a regression for repeated 60% matches. [Test plan](TEST_PLAN.md) and [case report](evaluation/v0.17.md). Smoky quartz recognition remains poor. Prioritise independent quartz and gypsum specimens and review newly introduced two-name errors.

## v0.15 common minerals

Two comparison choices are now visible in the camera, with local feature notes. The added natural classifier improves single-name coverage on the 459-image development batch but still misses most specimens. Keep the 19 wrong single-name results and 360 unanswered scans open. Check new UK clusters with other photographers, particularly white quartz versus calcite and amethyst versus cubic fluorite. Test actual phone captures, dark backgrounds and saturated displays. Review the 22 two-choice misses in the 1,999-image batch. [Results and limitations](evaluation/README.md).

## v0.14 mineral checks

On 1,999 additional museum photos, correct suggestions rose from 66 to 79. All 13 gains were tentative hints. Both versions returned 27 disagreements, including 22 eligible for automatic hold. Review those 22 against catalogue associations and alternate views before revising the hold policy. Continue testing with other institutions, ordinary phone photos and non-mineral controls. Investigate agate versus malachite and chalcedony before enabling extra agate hints. See the [full comparison](evaluation/README.md).

## v0.13 field reports

The [Warden Point guide](http://www.discoveringfossils.co.uk/warden-point-isle-of-sheppey/) describes the reported specimen as pyritised Nipa fruit. Added 38 references across ten fossil groups. The source and crop now match. A further Nipa view still needs a crop. A phosphatic lobster burrow misidentified as Belemnite is now a reference and test case. Collect independent palm fruits, burrows, wood and concretions from other sites.

[Regression results](evaluation/README.md) cover 1,793 mineral photos and 55 crabs. Prioritise low mineral coverage and wrong strong suggestions. Test physical portrait preview, zoom and hold stability separately on Samsung hardware.

## Highest priority

| Area | Evidence | Next check |
| --- | --- | --- |
| Natural malachite | The reported screen photo displayed Malachite. The user clarified the result likely appeared during capture. No confirmed freeze bug. Recognition of other samples remains weak. | Collect independent botryoidal, fibrous, massive and polished specimens. Compare chrysocolla, azurite, dioptase, green glass and coatings. Track misses and false matches separately. |
| Unfamiliar minerals | The original 2,477-image benchmark ranked the right label first on 1,101 images. Only 187 of 1,128 in the museum subset ranked first. | Compare alternative on-device encoders and train on more diverse natural examples. Separate splits by specimen, source and photographer. |
| Mixed minerals | The linked baryte plus calcite photo is a reference. Zero full pairs cleared the leave-one-out test on 265 museum examples. | Test separate crystal and matrix regions on unseen specimens. Include pyrite with calcite and isolated minerals as controls. |
| Camera stability | A screenshot cannot measure detection time. A live label can precede a lock when the previous frame was weak or Resume was just tapped. | Test time to first label, missed locks and wrong locks on real moving sequences, including screen glare, moiré and difficult backgrounds. |
| Fossils | Photo benchmark results do not establish beach performance. | Test worn fragments, modern shells, concretions and fossil casts from multiple coasts including UK sites. Keep comparisons worldwide. |

## Device and coverage checks

- Test narrow gypsum in hand, on screens and on natural backgrounds. The 13 of 17 result is a tuning check.
- Check edge-to-edge preview, zoom, focus position, torch, single confirmation haptic, hold and Resume on a physical Galaxy S26 Ultra. Assess zoom and torch reset after Resume and measure heat, frame latency and memory.
- Exercise actual Android installation permission, mobile data override, cancelled downloads and offline launches. Preserve foreground-only updates and offline scans.
- Review low-count labels, synonyms, unverified translations and specimen provenance. Track source licences and avoid reusing test photos for training.

## Release evidence

### v0.7 · Reference agreement

The new uncertain hint requires at least six of the ten closest reference photos to share the classifier's top label, score ≥ 0.40, similarity ≥ 0.55 and margin ≥ 0.015. It never promotes a result to automatic hold. Photos can be correlated. These counts are not confidence percentages.

Single-view Java matcher check with the specialist indexes loaded, using test/AgreementTest.java. The general test set helped tune the rule. These results exclude camera framing, alternate crops and repeated frames.

| Set | Additional hints | Correct hints | Strong correct malachite | Additional correct malachite |
| --- | ---: | ---: | ---: | ---: |
| 2,477 internal examples | 68 | 61 | 9 of 60 | 7 of 60 |
| 185 further museum crops including 80 malachites | 0 | 0 | 3 of 80 | 0 of 80 |
| 200 unrelated images | 0 | 0 | — | — |

The new hints included zero incorrect malachite suggestions in these runs. Seven other hints were wrong. The additional museum set excluded the original selected filenames and pair references but may contain related specimens. Keep the weak museum result open.

### v0.8 · Result percentages

Tap the percentage to inspect the basis for the displayed number. For ordinary results the card shows the historical accuracy of a group of comparable predictions, smoothed with one success and one failure and rounded down. The animation is purely visual. Agreement across successive live frames does not multiply confidence.

| Single-view bucket | Correct / total | Display |
| --- | ---: | ---: |
| Uncertain neighbor suggestions | 61 / 68 | 88% |
| Strong mineral, score gap under 0.12 | 98 / 103 | 94% |
| Strong mineral, gap at least 0.12 | 113 / 117 | 95% |
| Strong fossil group | 265 / 265 | 99% |

These groups come from test/Calibration.java on the same three sets described above. They describe results that passed the relevant filters. They do not measure how many specimens the scanner can identify. Internal examples informed tuning and the source mix includes similar photos. These figures may overstate field accuracy. Recheck on independently collected camera sequences, track accuracy by confidence band and split by surface conditions before interpreting the numbers as individual probabilities.

The specialist selenite and mixed comparison paths show the closest reference cosine similarity as a percentage. This is a visual comparison only. For a pair, Wikipedia offers a separate choice of each mineral. Common names open articles directly and other labels use Wikipedia search.

### v0.9 · Shark teeth and gypsum

A photographed screen showed a Warden Point tooth as selenite at 47% visual similarity. The former specialist accepted a similarity of 0.46 with weak classifier evidence, even from a narrow crop. It now requires the stronger evidence threshold and a similarity of at least 0.48. Fossil leaders block this override. A narrow crop must also have gypsum support in the larger view.

The tooth classifier compares against 23 museum specimens with three views each. It requires support from separate specimens. Photo details and licences are listed in the app credits. A visual match does not establish that a tooth is fossilised or identify its species.

| Photo check | Shark tooth displayed | Strong enough for automatic hold | Selenite displayed |
| --- | ---: | ---: | ---: |
| [Warden Point](https://ukfossils.co.uk/warden-point/) | 10 of 13 | 3 | 0 |
| [Herne Bay](https://ukfossils.co.uk/herne-bay/) | 8 of 8 | 5 | 0 |

The [reported source photograph](https://ukfossils.co.uk/wp-content/uploads/2015/12/nik_1252.jpg) and a centred square crop both returned Shark tooth in Android photo tests. The guide captions the specimen Otodus. These photographs are excluded from the index. Warden Point informed tuning. Herne Bay was checked separately and shares a publisher and similar photographic setup. Photos can show different views of the same tooth.

The specialist gave zero tooth suggestions on 2,847 other single-view embeddings including unrelated controls. These data informed tuning. Test real camera sequences with glare, partial roots, worn teeth, belemnites, shells, pointed quartz, gypsum and ray teeth. The exact phone capture remains untested.

### v0.10 · Named comparisons and camera fixes

- Added 54 named tooth references across 24 labels, including genera and species. This includes 21 UK Fossils photos used in the v0.9 test. They are reference checks from v0.10 onwards. The source for nik_1252.jpg identifies Otodus only. Keep this at genus level.
- Among six additional museum images excluded from the index, the Java matcher named two Otodus megalodon correctly and withheld a specific label on four. This small check shares museum sources with the library. Expand to independent field specimens, different positions along the jaw, worn teeth, similar backgrounds and unknown genera.
- Reported on a Galaxy S26 Ultra, the zoom indicator moved without an apparent change to the live view. Replaced camera-driver zoom with centred digital magnification. Check physical preview detail, focus position, torch and frame alignment after zooming on the device.
- An intermittent frozen preview displayed “No clear match”. The exact device cause is unconfirmed. The app now sets the match card before holding, ignores stale live frames, and attempts to reopen an active preview when frame delivery stops. Manual holds and imported images remain still by design. Verify long sessions on hardware.

### v0.11 · Zoom quality

The v0.10 app enlarged a 720p preview up to 6×. On a 1080 × 2340 display, that left roughly 77 pixels across the guide at maximum zoom. The model expects 224. The new Camera2 path requests zoom before preview delivery and prefers a logical rear camera with a 1920 × 1080 stream. With those dimensions about 691 preview pixels span the guide at every zoom step. This is a sampling measurement, not a measure of optical sharpness. Lens switching, sensor cropping, interpolation, lighting and minimum focus distance depend on the phone.

Test on a physical S26 Ultra at 1×, 2×, 3×, 5× and 6×. Check portrait orientation, focus and sharpness on a fixed subject, daylight versus indoor lighting, the delay before a new match and whether native lens switching works through the Android camera API. Keep this issue open until device feedback arrives.

### v0.12 · Portrait rotation regression

The v0.11 Camera2 preview applied the sensor angle to a TextureView whose camera producer already accounts for sensor mounting. A portrait display with a 90° sensor received another quarter turn. The preview now compensates for display rotation only. Sensor-to-display rotation remains in use for preview dimensions and focus coordinates.

The previous geometry test accepted a sideways image because it checked only centre and bounds. The new regression test places different marks at the top, bottom and left of a simulated upright preview and follows them through the view transform, model input and held frame. It failed against v0.11. Verify on a physical S26 Ultra at launch, after Resume and after zooming.
