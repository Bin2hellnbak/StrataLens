# StrataLens recognition tests

Run `bash evaluation/run.sh` with JDK 17 from the project root. It compiles the production Java matcher and checks coverage and false suggestions independently. These files stay outside the APK. Keep them out of training and the reference index.

## v0.13 single-view replay

| Set | Photos | Correct strong | Wrong strong | Correct hints | Wrong hints | Broader | No suggestion |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Mineral development, v0.12 | 1197 | 29 | 14 | 3 | 0 | 0 | 1151 |
| Mineral development, v0.13 | 1197 | 29 | 8 | 9 | 1 | 0 | 1150 |
| Mineral validation, v0.12 | 596 | 16 | 10 | 3 | 1 | 0 | 566 |
| Mineral validation, v0.13 | 596 | 16 | 5 | 7 | 1 | 0 | 567 |
| Crab development, v0.13 | 55 | 33 | 0 | 0 | 0 | 5 | 17 |

The separate mineral validation batch produced a correct suggestion on 23 of 596 photos (3.9%). Of 29 suggestions, six disagreed with the archive label. Only 138 top choices agreed before filtering. Most mineral photos remain unresolved. This is a fixed regression suite now. Use fresh specimens and collections to measure future generalisation.

Strong means eligible for a possible hold after repeated frames. Hints include tentative results. The first column after total in the script counts first choices before display filtering. Scores require exact index labels. Compound suggestions count as misses on single-mineral targets. Decapod is a broader correct group for crabs. The replay bypasses the camera, encoding, second crop and temporal logic. It cannot measure phone performance or prove a species identification.

## Provenance and protocol

Each gzipped record contains one big-endian int32 label index (-2 for fossil crab) and 768 big-endian float32 DINOv2 features before centering. TSV lines follow record order. The runner checks each label against the index. Source photos are excluded.

* Mineral sets use [Sergey Nesteruk's MineralImage5K](https://www.kaggle.com/datasets/sergeynesteruk/minerals) from the Fersman Mineralogical Museum. Cropped to specimen boxes and converted to features. Derived mineral evaluation data is [CC BY-NC-SA 4.0](https://creativecommons.org/licenses/by-nc-sa/4.0/). TSV files list labels and archive paths. Sampling used seeds 1330 and 94163, up to 12 photos per label per batch and one per folder per batch. Previously selected filenames were excluded. A 0.96 feature similarity cutoff removed seven likely overlaps from the two batches. The 408 labels are archive names. Synonyms, shared photographers, repeat specimens and mixed minerals remain possible.
* Crab records are CC0 museum media via [GBIF](https://www.gbif.org/). See crabs.tsv for taxon, locality, occurrence number, image URL, licence, creator, rights holder and catalogue number after the target label. Reference records and near duplicates were excluded. These images informed threshold choice and share collections with references. They measure development performance only.
* The camera interface test accepts a local directory of original [Warden Point](http://www.discoveringfossils.co.uk/warden-point-isle-of-sheppey/) photos via the JVM property `shore`. It checks the named Nipa reference and burrows at two scales and rejects palm labels on other subjects. These are regression examples. The second Nipa view outside the index worked only cropped. Same-site photos may show the same specimen.

For each next pass, verify original captions and catalogue data, quarantine duplicate specimens, tune on development data, then score a separate batch once. Log misses, false matches and broader labels separately. Retain difficult negatives and compare against the prior signed version before publishing.

## v0.14 mineral expansion

The new index uses 1,199 additional specimens across 273 existing labels from the same MineralImage5K source and licence. See [archive paths](../assets/Minerals.tsv). The test script needs Python 3 for the manifest audit and JDK 17 for the matcher. It checks class IDs, record counts and specimen folders. The two historical mineral batches share two folders, so treat them as regression data. Neither overlaps the new training folders.

After excluding earlier selected specimen folders, the sampling pass shuffled sorted paths with seed 31991 and took one photo per folder, capped at 65 per label. The first 1,200 were candidates for the reference index. The next 2,000 were reserved for a new test after choosing thresholds. A cosine similarity screen at 0.96 removed likely overlaps. All new mineral vectors come from specimen-box crops. Shared lighting and photographers are still possible.

The supplemental comparison stores signed 8-bit features scaled by 512. Using the original and supplemental vectors together, it fits normalised ridge weights (regularisation 2) and normalised class centroids. It combines the closest example, ridge score and centroid similarity with weights 0.35, 0.45 and 0.20. Only an unanswered mineral scan can get a new hint. The original top label must agree, at least four of the ten closest examples must support it and both the ridge and combined scores must clear margin checks. Agate was prone to false suggestions and is excluded from this fallback. Selenite keeps its specialist checks. Hints display similarity, cannot engage the automatic hold and do not affect strong results.

| Regression batch | Correct suggestions before → after | Wrong before → after | Unanswered before → after |
| --- | ---: | ---: | ---: |
| Museum, 1,197 | 38 → 42 | 9 → 9 | 1150 → 1146 |
| Validation, 596 | 23 → 27 | 6 → 6 | 567 → 563 |
| Older mixed, 2,477 | 561 → 567 | 21 → 21 | 1895 → 1889 |
| Green minerals, 185 | 4 → 4 | 0 → 0 | 181 → 181 |
| Unrelated controls, 200 | 0 → 0 | 0 → 0 | 200 → 200 |

The earlier candidate added six incorrect hints on the two historical mineral sets. Thresholds were revised using those results, so gains there cannot establish performance on new specimens. The original raw top ranking is unchanged. Broad coverage of unfamiliar minerals remains an open problem.

### Fresh comparison before release

Of 2,000 candidate photos, 1,999 across 404 archive labels remained after screening. Four records use the app spelling Selenite (gypsum) for the same Gypsum Selenite label ID. No test image or vector was used for fitting. The fresh batch is now a regression set. Future evaluations need another unused batch.

| Release | Correct strong | Wrong strong | Correct hints | Wrong hints | No suggestion |
| --- | ---: | ---: | ---: | ---: | ---: |
| v0.13 | 53 | 22 | 13 | 5 | 1906 |
| v0.14 | 53 | 22 | 26 | 5 | 1893 |

Both versions ranked the exact archive label first 450 times. Of 106 suggestions from v0.14, 79 agreed with the archive. That is 74.5% among suggestions and just 4.0% of all photos. The 13 additional correct hints are encouraging, but this sample does not rule out added false suggestions in other collections. In particular the 22 strong mismatches warrant further work on automatic holds. Compound responses count as disagreements even when they contain the target mineral.

## v0.15 common minerals and offline comparisons

A separate classifier covers 21 common natural mineral labels. It combines a ridge classifier (65%), class centroid (15%) and nearest example (20%). The first two were fitted from the base library and both expansions. They use centred DINOv2 features and L2-normalised weights with regularisation 3. The app stores quantised features and weights locally. Original labels remain in the wider index. Added 28 multi-view field comparisons from [Field.tsv](../assets/Field.tsv), with credits in [Credits.txt](../assets/Credits.txt). A close field reference can take priority over an existing automatic hold. New single-name suggestions always show visual similarity and remain tentative. A two-name comparison does not identify a specimen or freeze the preview.

The 1,869 additional MineralImage5K archive records use the same noncommercial licence as the earlier mineral batches. The sampler excluded previously sampled specimen directories, shuffled sorted paths with seed 571, and took at most 180 per label, one per folder. Every fourth record was reserved for evaluation. A 0.96 similarity filter removed 34 possible overlaps, including gypsum specialist references. This left 1,376 added training records in [Natural.tsv](../assets/Natural.tsv) and 459 evaluation records in [natural.tsv](natural.tsv). These are development and regression results. Thresholds were revised after inspecting preliminary outputs. Shared collections and photographers limit generalisation.

| Photo batch | v0.14 correct / wrong | v0.15 correct / wrong | Two options, includes label / misses | Blank |
| --- | ---: | ---: | ---: | ---: |
| Common minerals, 459 | 16 / 16 | 41 / 19 | 37 / 2 | 360 |
| Museum, 1,197 | 42 / 9 | 54 / 11 | 16 / 12 | 1104 |
| Validation, 596 | 27 / 6 | 33 / 8 | 10 / 2 | 543 |
| Previous fresh set, 1,999 | 79 / 27 | 103 / 29 | 29 / 22 | 1816 |
| Older mixed, 2,477 | 567 / 21 | 576 / 23 | 25 / 10 | 1843 |
| Green minerals, 185 | 4 / 0 | 4 / 0 | 4 / 0 | 177 |
| Unrelated controls, 200 | 0 / 0 | 0 / 0 | 0 / 0 | 200 |

For the script's single-name counts add correctStrong, correctHints and correctField, and similarly for wrong suggestions. The last two columns record two-choice comparisons separately. Of the 459 common-mineral images, the original top choice agreed with the exact label on 90. Of 60 single-name outputs, 41 agreed. The camera crop and frame stabilisation are outside these vector replays. In particular the script cannot measure how often a strong result will lock on a real phone.

### Photo tests

CameraTest accepts the JVM property field.crystals pointing to a local directory of labelled examples. It checks square and tighter crops, then probes a rotated, more saturated image surrounded by a narrow border. These probes are simulations. They do not reproduce a physical display, the uploaded screenshots, phone optics or moiré. scot_0 is the [Scottish quartz photo](https://www.thestonecircle.co.uk/post/5-types-of-crystals-can-you-find-in-scotland) and is excluded from the new field references. The reference set includes the [Gem-A jasper](https://gem-a.com/gem-hub/british-gems-what-gemstones-can-be-found-in-great-britain/) and two Wikimedia fluorite photos. They test retrieval of known examples. They do not establish accuracy on unfamiliar fluorite or jasper.

All ten specimen examples included the intended name at both ordinary crops. The two-choice UI was needed for the tighter Scottish quartz and amethyst crops. With the simulated display distortion, eight returned the intended name. The Gem-A jasper and one green fluorite went unanswered. The unrelated portrait remained unanswered. This small check includes indexed reference photos and is not an accuracy estimate.

## v0.18 quartz and mineral review

The [results and tradeoffs](v0.18.md) cover the fixed suite, new specimens and additional local controls. The two Android test classes include 288 preview and focus geometry configurations, repeated ambiguous frames, a simulated crop conflict and a check that a competing detail cannot lock over a comparison. The optional SMOKY_FIXTURES directory holds files 475.jpg, 484.jpg, 510.jpg, 534.jpg and 549.jpg in the order listed in the report. These optional photos stay outside the repository.

For additional controls run `python3 evaluation/extra_controls.py /path/to/imagenette2-160/val evaluation/control_exclusions.txt /tmp/new-controls.bin` with the local encoder, NumPy, ONNX Runtime and Pillow. The extractor samples 100 photos per category with seed 12818 after excluding the original 200. Set NEGATIVE_CONTROLS to the binary file or a concatenation of both control files. The runner requires zero displayed names and zero comparisons. These are unlabelled negatives for the scanner, not a representative measure of all non-mineral scenes.

The source for [1,386 reference paths](../assets/Crystals.tsv) and [1,049 additional test paths](unseen.tsv) is [Sergey Nesteruk's MineralImage5K](https://www.kaggle.com/datasets/sergeynesteruk/minerals), from the Fersman Mineralogical Museum. The visual features and model derived from these specimen crops are provided under [CC BY-NC-SA 4.0](https://creativecommons.org/licenses/by-nc-sa/4.0/). Each new specimen folder is used once. The order was randomised with seed 24018 after excluding earlier selections. Class quotas produced 1,387 training candidates across 18 labels. The separate batch was capped at 24 per label except quartz (115) and topaz (80), with 1,050 candidates. Screening for feature similarity of 0.96 or higher removed one record from each set. Checks include within-set comparisons, previous references and tests, the gypsum and pair collections, and the new training vectors before accepting test records. The manifests record the final split. The additional set is now a fixed regression test.

For the extra classifier, normalise each of the two 384-dimensional DINOv2 channels after subtracting the original mean. Weight each channel equally as in the base index. Combine the archive and normalised supplemental vectors with new training examples. Group Smoky Quartz, Quartz (Smoky), Quartz Smoky, Morion and Quartz (Morion) for the specialist. Fit a multiclass ridge regression with regularisation 2 and normalise each output vector. Store the ridge vectors, class means normalised to unit length and new examples as signed bytes scaled by 512. A second ridge fit for quartz, the dark varieties, amethyst and citrine uses equal class weight and centres on the average of the four class means before fitting. The scanner only uses its quartz and amethyst scores as additional checks. In CrystalReview the combined score uses 60% ridge, 25% nearest neighbour and 15% centroid. It is an internal ranking. No additional model output can initiate a hold. Raw archive labels remain unchanged in the exact-match audit.

The comparison against v0.17 uses the original baseline plus the v0.17 replay of the extra batch. The earlier 5,404 case IDs have not been rewritten. Extra gates check the new batch, total correct suggestions, smoky quartz inclusion and malformed comparison rows. Only local test commands and repository events run checks. There is no scheduled test task.
