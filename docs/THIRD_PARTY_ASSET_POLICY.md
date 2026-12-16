# Third-Party Motion Assets and Licensing Policy

Status: implementation policy for DarsNegar. This document is an engineering compliance checklist, not legal advice.

## Goals

- Keep DarsNegar distributable as an Android application without inheriting non-commercial restrictions from bundled assets.
- Preserve attribution and license notices for every vendored dependency and reusable effect.
- Avoid shipping third-party voices, footage, photographs, logos, character likenesses, music, or demo compositions without a file-level permission review.
- Make the in-app motion catalog usable offline after assets are installed.

## Source repository decisions

### 1. three.js

Source: https://github.com/SMH-AI-Dev/three.js

The repository LICENSE identifies the three.js code as MIT-licensed. DarsNegar may vendor the required runtime modules and addons, subject to:
- Pinning an exact upstream commit or release.
- Keeping the complete MIT license and copyright notice in the app's Open Source Licenses screen and distribution notices.
- Recording the vendored file list and source revision.
- Auditing examples, models, textures, fonts, audio, and other non-core assets separately. The top-level MIT notice is not treated as blanket permission for every file in the repository.

### 2. SMH-pixel

Source: https://github.com/SMH-AI-Dev/SMH-pixel

The repository LICENSE identifies the project code as MIT-licensed and names Patch and Hugo Duprez. DarsNegar may integrate selected effect implementation code, subject to:
- Pinning an exact source revision.
- Retaining the MIT notice and copyright attribution.
- Auditing each effect's dependencies and bundled media.
- Reimplementing or replacing any item whose provenance or third-party rights cannot be established.
- Avoiding extraction of third-party media from example/demo folders unless its own license explicitly permits redistribution.

The app's effect catalog must identify each effect's source package, source revision, category, local asset path, and license identifier.

### 3. Lemo-Opuscar

Source: https://github.com/SMH-AI-Dev/lemo-opuscar

The repository's LICENSE and REUSE.toml are file-specific. Apply these rules:

- Original code covered by the repository's MIT rule may be used with the MIT notice retained, after auditing the code and its dependencies.
- Markdown documentation, style guides, demo descriptions, and image-generation prompts are CC BY-NC 4.0. Do not bundle, redistribute, or adapt those documents/prompts into the DarsNegar app or its downloadable catalog.
- The repository grants a limited additional permission to read/follow/adapt the documentation to make one's own films and include it in those film project files. That permission does not authorize distributing the docs or adapted versions to app users as a reusable style library.
- Project demo films, posters, stills, and pictures are generally CC BY 4.0 for the licensable contributions, requiring attribution and change notices. However, third-party elements inside them retain their own licenses. For the initial DarsNegar release, do not bundle these demo media files; use original app-authored previews instead.
- Exclude the six identified demo narration tracks made with Microsoft Edge TTS or Doubao/Volcengine. Do not extract or reuse these voice tracks.
- Exclude Clawd, Anthropic product UI redraws, third-party marks/logos, third-party characters/works, and any asset whose rights are not expressly granted.
- Third-party footage, photos, maps, music, sample libraries, models, textures, fonts, and data must be reviewed against each style's CREDITS and REUSE.toml entries and the original source terms. If a file's full rights chain is unclear, do not ship it.

## DarsNegar asset acceptance rules

An asset may be bundled only when all of the following are true:

1. Its exact source file and source revision are recorded.
2. Its license is known at file level, not inferred from a repository's general description.
3. The license permits redistribution in an Android application and the intended commercial/non-commercial use.
4. Required notices, attribution, change notices, and source links are stored with the asset metadata and included in the app's Open Source Licenses screen.
5. Any embedded third-party content has been independently cleared.

Default allow-list:
- MIT, Apache-2.0, BSD-2-Clause, BSD-3-Clause, ISC, CC0-1.0, and OFL-1.1, provided the exact file is actually under that license and notices are retained.
- CC BY 4.0 only after checking the exact asset's credits and embedded third-party components, and only when attribution/change notices can be shown.

Default deny-list:
- CC BY-NC, CC BY-ND, proprietary/service terms, unknown licenses, assets with unclear provenance, unlicensed voices/music/footage, protected characters and logos, and files whose source credits are missing.
- Do not treat a generated/AI-produced image, voice, or video as automatically rights-cleared; record the tool/model and verify its applicable terms.

## Original content strategy

Where a source example cannot be redistributed safely:
- Create a new DarsNegar-owned scene, shader, particle system, transition, or motion preset from scratch.
- Use the external project only as an engineering reference at the level allowed by its license and documentation permissions; do not copy restricted prompts, descriptions, media, or protected expressive elements.
- Store the new asset with an internal DarsNegar license identifier, creation date, source notes, and author.
- Keep a generated preview clip or thumbnail that is itself original and stored locally.

## Required in-app attribution

Provide an Open Source Licenses screen listing:
- Component/effect name.
- Copyright holder.
- SPDX license identifier.
- Source repository URL and pinned revision.
- Whether the file was modified.
- Required license text and attribution.
- Any additional third-party notices.

Do not show a repository-level license as proof that every media file in that repository is cleared.

## Implementation gates

Before merging any imported asset:
- Run a file-level license/provenance audit.
- Verify no denied media or prompts are included in the APK.
- Verify all required license texts are packaged.
- Add a test that checks the catalog's license metadata and rejects unknown/denied license states.
- Keep the app's own narration recordings, user-imported media, and saved motion compositions in private local storage; do not upload them by default.
