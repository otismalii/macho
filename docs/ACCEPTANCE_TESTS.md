# MVP acceptance criteria

## Android shell
- [ ] Gradle sync succeeds with pinned toolchain.
- [ ] Debug build succeeds with machoWithCactus=false.
- [ ] App launches on Android API 26+.
- [ ] Camera permission requested only when camera is opened.
- [ ] Camera preview and still capture work on a physical phone.
- [ ] Gallery import works.
- [ ] App remains usable when camera permission is denied.

## Model asset
- [ ] Pinned model download completes.
- [ ] SHA-256 matches recorded digest.
- [ ] Asset is packaged without compression.
- [ ] Model is copied to app-private files and re-verified before native loading.
- [ ] Missing/corrupt asset produces a clear error.

## Native runtime
- [ ] Exact Cactus release and Android ABI are recorded.
- [ ] Header and static library come from the same build.
- [ ] cactus_load succeeds.
- [ ] Model capability check identifies Mirage.
- [ ] Known image produces structured JSON on physical ARM64.
- [ ] Repeated calls remain serialized and do not crash.
- [ ] Native errors surface without stale output.

## Retail workflow
- [ ] Model suggestions are visibly provisional.
- [ ] Staff can edit labels.
- [ ] Quantity, unit, cost and supplier reference require manual confirmation.
- [ ] AI output never automatically mutates stock.
- [ ] Persistence/export tested before public pilot.

## Field validation
- [ ] Test with 3–5 consenting retailers and representative phone hardware.
- [ ] Record inference time, memory, battery and thermal behaviour.
- [ ] Record label/OCR accept, edit and reject rates.
- [ ] Obtain repeat-use and willingness-to-pay feedback.
