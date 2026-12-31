# Model Licenses (`MODEL_LICENSES.md`)

`Miro-Next` does **not** bundle any ML weights inside the APK or repository. All local translation models are planned for optional user-triggered download with SHA-256 verification.

| Role | Model (`yakuyomi-engine` `models-v5`) | Approx. Size | License | Policy in MIRO |
| --- | --- | --- | --- | --- |
| Detector | `dbnet_detect.ncnn` (fp16) | ~153 MB | `GPL-3.0` (`manga-image-translator`) | Allowed for optional download with attribution & SHA-256 check. |
| OCR | `ocr_48px_ctc.ncnn` (fp16 / mixed) | ~83 MB | `GPL-3.0` (`manga-image-translator`) | Allowed for optional download with attribution & SHA-256 check. |
| Inpainter | AOT-GAN inpainter (NCNN) | — | `GPL-3.0` (`manga-image-translator`) | Allowed for optional download with attribution & SHA-256 check. |
| Optional Night-Read `charseg` | `manga_seg_s` (YOLO11-seg, AGPL-3.0 / Manga109-s) | ~20 MB | Restricted / Research / Non-commercial | **DO NOT BUNDLE.** Keep BYOM / disabled by default. |
| Optional Night-Read `charseg` | `cartoonseg` (RTMDet-Ins) | ~126 MB | Unclear / Missing upstream LICENSE | **DO NOT BUNDLE.** Keep BYOM / disabled by default. |
