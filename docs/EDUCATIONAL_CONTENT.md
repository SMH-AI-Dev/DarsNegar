# Educational content

- UI, generated text, and built-in examples are Persian-first (`fa-IR`) and RTL.
- The Android bundled catalog is explicitly sample content with `verified=false`; it is not presented as an official textbook catalog.
- The configured academic-year entry in the sample JSON is stale and must not be treated as current. Current official year and editions must be imported from and checked against [chap.sch.ir](https://chap.sch.ir/) before publication. The official site was inaccessible to the web research tool during this pass, so this repository does not assert a verified ۱۴۰۵–۱۴۰۶ catalog.
- Host PDF import preserves extracted source text in the project. It accepts selectable-text PDFs and rejects scans with an honest message until OCR is available.
- Host scenario prompting asks the local model to avoid repeated scenes and stay grounded in the supplied text. Local model output is not a verified official explanation and requires teacher review before timeline generation.
- Android currently has deterministic local lesson analysis and educational scene templates; it is not a connected LLM agent. No official textbook or year should be silently inferred from the sample catalog.
- A future production curriculum catalog must version academic years, grade/subject/book/edition/chapter/lesson/page, record official source and license metadata, and retain superseded editions.
