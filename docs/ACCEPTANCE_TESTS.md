# Macho+ MVP acceptance tests

## Build and packaging

- [ ] Bootstrap Cactus runtime and Mirage model from the pinned revisions.
- [ ] Verify runtime archive and model SHA-256 values.
- [ ] Run `:app:testDebugUnitTest`.
- [ ] Build debug APK with `-PmachoWithCactus=true`.
- [ ] Verify APK contains `assets/models/mirage.cact`.
- [ ] Verify APK contains `lib/arm64-v8a/libmacho_jni.so`.
- [ ] Verify native linker has no unresolved Cactus symbols.

## Camera and image import

- [ ] First camera use requests permission.
- [ ] Denied camera permission can be retried without app crash.
- [ ] Rear camera preview opens and still capture saves privately.
- [ ] Gallery picker imports a supported image without broad storage permission.
- [ ] EXIF rotation is applied.
- [ ] Large photos are downscaled before RGB conversion.
- [ ] No camera/photo data is transmitted to a network.

## Mirage runtime

- [ ] App copies embedded Mirage weights into app-private storage.
- [ ] Model SHA-256 is verified before native load.
- [ ] Native runtime reports `CACTUS_VISION`.
- [ ] Real image produces a non-empty Mirage JSON result on ARM64 device.
- [ ] Detected objects become editable suggestions.
- [ ] OCR text does not become an inventory item.
- [ ] Native/model errors are surfaced; no fake/demo predictions are shown.

## Stock review and persistence

- [ ] AI suggestion cannot be saved while unconfirmed.
- [ ] Product name, quantity, unit and unit cost are required.
- [ ] Zero/negative quantities and negative costs are rejected.
- [ ] Supplier name and source photo are required.
- [ ] User can add a manual line when no object is detected.
- [ ] Receipt, receipt lines and inventory updates commit in a single transaction.
- [ ] Matching product + unit quantity is increased; different units remain separate.
- [ ] Restart preserves inventory and receipt history.
- [ ] Mirage result alone never changes stock.

## Scope boundary

- [ ] No sign-in, backend, cloud sync, M-Pesa, eTIMS or POS integration.
- [ ] No internet permission is required by the installed MVP.
- [ ] CI uploads a debug-signed test APK artifact only.
- [ ] No merge, deployment or Play Store publishing is performed.
