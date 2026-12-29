# StrataLens automated test and improvement plan

The first goal is to prevent a wrong frozen answer. The second is to give a useful answer more often, including on UK beach finds and natural clusters. Run the checks on demand and on code changes. There is no timed task. Nothing in this suite schedules Android work or uploads camera frames.

## Current operating loop

1. Capture the commit, model digest, corpus versions and environment. Check the tree for uncommitted user work. Use an isolated directory for experiments.
2. Run `bash evaluation/run.sh` with Python 3 and JDK 17. Inspect `out/qa/summary.md` and `out/qa/cases.tsv`. Run `bash evaluation/android.sh` on Linux with Maven, JDK 17, ANDROID_HOME, platform 35 and build tools 35.0.0. Optional FIELD_FIXTURES and SMOKY_FIXTURES point to local camera examples. NEGATIVE_CONTROLS points to the local unrelated-image file. Record missing optional tests explicitly.
3. Rank failures by new false holds, repeated wrong names, missed common finds, then blanks. Identify the precise step responsible by replaying the full image, centre crop, competing classifier scores, final decision and consecutive frames separately.
4. Reproduce one failure with the smallest legal fixture. Add an assertion before changing code. Compare the installed release and one candidate on the same records. Keep training, tuning and final confirmation specimens separate.
5. Run the whole suite again. Record denominators, which cases changed, photos excluded and the next highest-priority failure. Discard changes that trade away safety without review. Keep the last signed package and rollback path.

## What runs automatically

| Check | Coverage and failure condition |
| --- | --- |
| Manifest audit | Check supplemental training directories, label IDs, vector sizes, source paths and every stress group. Keep the two documented shared historical evaluation folders out of new validation. |
| Recognition | Replay 4,306 original records and 1,049 additional mineral records across the batches. The original records include 55 crabs and 459 common minerals. Require coverage floors and upper error bounds separately on each batch. |
| Robustness | Replay 1,098 derived views of 183 of those mineral records. Check each condition separately. Never add these to the independent specimen count. |
| Decision changes | Compare 6,453 case IDs and labels with evaluation/baseline.tsv. Block new wrong hold-eligible outputs, including a changed wrong name on a previously wrong case. Check incorrect single answers and combined errors per batch. A new correct result cannot cancel out a new wrong hold elsewhere. |
| Test integrity | Inject missing and duplicate cases, changed labels, false holds, wrong answers and a 60% selenite lock into temporary reports. Fail if any escape detection. |
| Android simulation | Exercise camera sizing and orientation, zoom, crop, AF, torch, freeze, haptics, resume, loss of preview, flat images, weak selenite sequences and foreground updates. Simulate API 34. Check truncated, corrupted, wrong-size and valid patch streams. |
| Local extension | Run the 1,200 unrelated controls and publisher photo probes when available. Missing files are a coverage gap. Do not copy private fixtures to public CI. |

The report uses exact archive keys. An association response on a single-label test is conservatively counted as a mismatch even if one component agrees. Gypsum and its selenite variety are separate labels. A hold opportunity means a single frame was eligible. Only sequence tests can show an actual lock. Report hints, two-name comparisons, broader fossil groups and blanks separately.

## Investigation checklist

Run the relevant investigations in the current session. Start with any newly reported wrong hold or broken camera.

| Area | Investigation | Evidence to add |
| --- | --- | --- |
| Varieties | Smoky quartz, clear quartz, selenite, calcite, topaz and glass | Check tint, prism faces, striations and pointed ends. Compare the full object with narrow crops. Start with the 17 smoky quartz records. |
| Mixtures | Natural clusters and mixed specimens | Amethyst versus purple fluorite, malachite versus chrysocolla, baryte on calcite and pyrite in matrix. Annotate primary, accessory and unresolved minerals separately. |
| UK | UK coastal fossils | Sheppey and Folkestone teeth, burrows, wood, pyritised fruits, ammonites, crab fragments and modern shell mimics. Prefer NHM London and museum records with specimen identifiers. |
| Global | Worldwide fossils | Rotate institutions and taxonomic groups. Evaluate family, genus and species independently. Never give species credit for a correct broad label. |
| Optics | Camera and display shifts | Vary crop, lighting, rotation, background, hand position and visible screen border. Test false confidence from glare, coloured LEDs and moiré. Distinguish true captures from synthetic probes. |
| Controls | Negative controls and motion | Empty scenes, ordinary pebbles, glass, plants, people, printed text and unrelated objects. Test panning between two specimens, focus changes, zoom, manual pause and stale inference callbacks. |
| Release | Audit and release review | Review the confusion table, hardest failures, model and app sizes, network permissions, upgrade compatibility and battery/latency evidence. Report the best reproducible gain and largest unresolved issue. |

## Next work, in priority order

### 1. Separate identification from resemblance

Start with wrong holds. In v0.17 the historical exact-label audit still flags 38 hold opportunities. Inspect each against the source. Distinguish annotation errors, translated names, correct parent but uncertain variety, mixtures and true errors. Record both the original score and audited outcome. Never replace a label merely to improve a score. Retain plausible alternatives only when there is supporting evidence. The user-reported Gemporia image has no verified caption yet. Keep it out of labelled accuracy figures.

### 2. Grow an independent field benchmark

Initial collection targets are 50 independent specimens each for 20 common minerals, 30 each for 15 fossil groups and 500 unrelated scenes. Include at least two institutions per target and independently photographed field samples. These are targets, not current coverage. Store a record key, label, source URL, collection, photographer, licence, locality when known, view type, date and uncertainty. Use catalogue identifiers before visual deduplication. Keep every crop, page thumbnail and alternate view of the same specimen in one split. Quarantine near neighbours and uncertain labels. Keep user screenshots private. Do not redistribute photographs without permission.

Reserve an untouched source or institution for confirmation. Rotate the confirmation set after inspection. Report results by source, class and lighting, including counts for rare groups. Compute specimen-level intervals and report the lower bound as well as point estimates. Include a separate unknown-class set containing minerals the library cannot name.

### 3. Improve the model on evidence

Compare one intervention at a time against the signed baseline. Test specimen segmentation, backgrounds, colour normalisation, shape-sensitive embeddings, common-family ranking and a separate rejection model. Start with the weakest high-volume groups. Compare top-one, top-three, accepted precision, correct coverage over all inputs, false locks and no-answer rate. For two options record both the inclusion rate and the extra wrong alternatives. Fit confidence calibration on a separate partition. Keep similarity labelled as similarity. Do not show a probability until calibration on unseen field images supports it.

### 4. Expand Android and physical-device coverage

Next simulation targets are API 24, 30, 34 and 35, front and rear sensors, 0/90/180/270-degree orientations, unsupported torch, interrupted permission requests and app restarts. Add recorded sequences at different distances and speeds. On a real S26 Ultra and a mid-range device test cold start, 1× through 6×, lens switches, a circular target, edge focus, torch, low light, heat and 30-minute continuous use. Capture median and p95 time to stable result, preview stalls, memory growth, energy usage and incorrect holds per minute. Do not infer hardware success from simulation.

### 5. Release and privacy

Run recognition and Android checks before publication. Test upgrades from retained versions, verify the signed package, reconstruct from the live patch and compare byte-for-byte. Check camera operation offline, no recogniser network calls, no periodic phone workers, foreground-only version checks, cancellation, missing Wi-Fi and corrupted updates. Keep signing credentials outside tests and the repository. If verification fails, keep the last good release available.

### Readiness targets

These are proposed targets for a future reliable release, not claims about the beta. Target at least 95% precision for automatic holds, at least 80% correct single-name coverage on the common field set, under 1% false holds on unknowns, and zero holds from weak or stale frames. Require two consecutive unseen evaluation rounds plus device evidence. Report failures and confidence intervals even when the aggregate passes. A threshold change requires a documented reason and an explicit baseline review. Never automatically rewrite the baseline to turn a failing run green.
