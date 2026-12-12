# Reference comparison method

The visual authority is the user-owned website under `android-app/repo`. The reference screenshots are captures of that actual website, and the native screenshots are captures of the running Android application. Source files and original screenshots are not modified by the comparison script.

## Reproduce

Install Python and Pillow, then run from the repository root:

```shell
python tools/compare_reference.py --self-test
python tools/compare_reference.py
```

The second command requires all sixteen screen/theme pairs in `docs/evidence/reference` and `docs/evidence/screens`: Home, Flow, Graph and Settings in Mist, Periwinkle (`peri`), Graphite and Midnight. It fails if a capture is missing. Paths can be changed with `--reference-dir`, `--native-dir` and `--output-dir`.

The output includes machine-readable metrics with SHA-256 hashes and original capture dimensions, a Markdown table, explicitly labeled derived error heatmaps, and a comparison slider linking to the actual captures. No output is a replacement or retouched version of an original screenshot.

## Calculation

Each entire capture is converted to RGB. If dimensions differ, an in-memory copy is resized to 390 × 844 with Pillow LANCZOS resampling. There is no crop, registration, translation, color correction, pixel exclusion or masking. A capture with unexpected framing therefore incurs the corresponding error rather than silently hiding it. This dimension normalization can rescale different source aspect ratios, so original dimensions are recorded for interpretation. Standard captures are opaque PNGs; alpha is discarded during RGB conversion.

- **RGB MAE, 0–255:** sum of absolute reference/native differences across all three channels, divided by three times the number of pixels.
- **RGB RMSE, 0–255:** square root of the mean squared difference across the same channels and pixels.
- **Pixels with maximum-channel difference >10:** the percentage of pixels for which at least one RGB channel differs by strictly more than ten. Exactly ten is not counted. This threshold describes a diagnostic statistic, not a visual acceptance threshold.

Heatmaps show each pixel's maximum channel error, from black at zero to yellow at 255. Their title strip is added only to the derived diagnostic image and is excluded from the numeric calculation. The synthetic self-test checks identity, full black/white difference, the strict >10 boundary and the pixel denominator.

## Interpretation and limitations

These are diagnostic measurements. There is no arbitrary pass score, parity certification or claim of 100% identity. Lower error means closer full-frame RGB values, not necessarily better usability or correct financial behavior. The table must be read with the screenshots, interaction tests and the PR's known differences.

The website's demo day is 29, while the native app displays the actual day. Real ledger totals and truthful grouped-shop counts can differ from the website's fixed sample values, including the reference's `+46 shops`. Such differences remain fully included in the metrics. They must not be disguised by replacing live values with screenshot text.

Graph positions depend on camera state, force-layout cooling, frame rate and capture time. A website and native capture taken at different simulation frames can differ substantially even when both use the same force constants. Theme rendering, native font/browser rasterization, anti-aliasing, gradients, shadows and blur can also differ. These effects are measured, not masked or subtracted. Record capture timing/state when evaluating the Graph pair.

A screenshot cannot prove that navigation, animation timing, OCR, permissions, encryption or Samsung background scheduling works. Those require separate behavior and device checks. Emulator captures do not constitute physical Samsung S22 testing or Play Store approval.
