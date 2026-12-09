# Data model

The current product has two local stores which are not synchronized.

## Android Room (`android/app`)

Database version 1 contains:

- `projects`: project identity, lesson references, serialized script/scenes/export settings, approval state, thumbnail, teacher note, and timestamps.
- `pronunciation_overrides`: local spelling-to-speech overrides.
- `voice_profiles`: teacher name/style and private sample file path. Samples are kept under app-private files; the app backup setting is disabled.
- `renders`: export status and output metadata.
- `documents`: imported teacher documents and local metadata.

The bundled textbook catalog is read from an asset JSON, not registered as an official/versioned catalog. Schema migrations are not yet implemented; the current database builder uses a destructive fallback, which must be replaced before a production upgrade path.

## Local host SQLite (`backend/app/core/db.py`)

- `projects`: title, grade, subject, locale, lifecycle status, source text, scenario JSON, timeline JSON, project version and timestamps.
- `jobs`: project reference, job type/status/progress/message/result/error and timestamps.
- Project media and JSON artifacts live under `backend/data/projects/<id>/`, outside the database.

The Android database and host database are separate. Authentication, server-side teacher profiles, audit history, soft deletion, migrations, and synchronization are not present yet.
