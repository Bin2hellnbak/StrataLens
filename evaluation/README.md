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
