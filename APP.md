   
# **MASTER PROJECT SPECIFICATION**  
# **DarsNegar AI — Intelligent Educational Video Studio for Teachers**  
## **1. YOUR ROLE AND MISSION**  
Act as a senior software architect, Android engineer, AI engineer, multimedia engineer, speech-processing specialist, educational technology researcher, UI/UX designer, DevOps engineer, and quality assurance engineer.  
Your mission is to research, architect, implement, test, and deliver a production-oriented Android application named **DarsNegar AI**.  
This product is an intelligent educational video production studio designed initially for Iranian fifth-grade elementary school teachers.  
The application must transform official textbook content, selected pages, paragraphs, images, diagrams, and teacher-provided materials into engaging educational videos featuring:  
- High-quality Persian AI narration.  
- 10 female and 10 male AI voice options.  
- Optional verified personal voice cloning for teachers.  
- Pronunciation correction using the teacher's own voice.  
- AI-generated motion graphics and animated scenes.  
- Educational storytelling and visual explanations.  
- A visual timeline editor.  
- Multiple video formats and export options.  
The product must be designed for future expansion to all Iranian school grades and educational subjects.  
**Core product philosophy:**  
AI should not simply read textbook content aloud. It should transform educational concepts into understandable visual learning experiences.  
Do not create a simple text-to-video application.  
Build a genuine educational content production system.  
## **2. MANDATORY PROJECT DOCUMENTATION**  
Before implementation:  
1. Research comparable educational video creation products.  
2. Research current AI voice synthesis and voice cloning technologies.  
3. Research Persian TTS quality and pronunciation support.  
4. Research motion graphics and video rendering frameworks.  
5. Research the official Iranian textbook publication system.  
6. Evaluate available APIs, licensing, costs, limitations, and integration requirements.  
7. Create a detailed technical architecture.  
8. Create a development roadmap.  
9. Create a feature dependency matrix.  
10. Create an acceptance testing plan.  
Save all research and decisions in:  
docs/MASTER_PROJECT_SPEC.md  
Also create:  
- docs/RESEARCH.md  
- docs/ARCHITECTURE.md  
- docs/DATABASE_SCHEMA.md  
- docs/API_SPECIFICATION.md  
- docs/VOICE_SYSTEM.md  
- docs/VIDEO_RENDERING.md  
- docs/EDUCATIONAL_CONTENT.md  
- docs/SECURITY_AND_PRIVACY.md  
- docs/TESTING_PLAN.md  
- docs/ROADMAP.md  
- docs/KNOWN_LIMITATIONS.md  
- docs/CHANGELOG.md  
The MASTER_PROJECT_SPEC.md is the primary source of truth.  
At the beginning of every development stage, reread the relevant requirements.  
At the end of every stage:  
- Update documentation.  
- Update implementation status.  
- Run relevant tests.  
- Identify unfinished requirements.  
- Resolve blocking defects.  
- Record decisions and deviations.  
Never silently remove requirements.  
Never claim a feature is complete without a working implementation and a corresponding test.  
## **3. PRODUCT SCOPE**  
Initial target:  
- Country: Iran.  
- Language: Persian (Farsi).  
- Educational system: Iranian national curriculum.  
- Initial educational level: Fifth-grade elementary school.  
- Initial users: Teachers.  
- Primary platform: Android.  
- Secondary platform: Web-based administration and content management.  
The application must support RTL layouts, Persian typography, Persian numerals where appropriate, and correct Persian text rendering.  
Support the Jalali calendar.  
All UI labels, dialogs, notifications, and onboarding instructions must initially be in Persian.  
Keep the architecture multilingual-ready.  
## **4. OFFICIAL TEXTBOOK MANAGEMENT**  
Create a dynamic textbook catalog.  
Primary official source:  
[https://chap.sch.ir/](https://chap.sch.ir/ "https://chap.sch.ir/")  
Never hardcode textbook contents as permanent application data.  
Implement a versioned textbook management system.  
Textbook hierarchy:  
Academic Year  
 → Educational Level  
 → Grade  
 → Subject  
 → Book  
 → Chapter  
 → Lesson  
 → Page  
 → Content Block  
Initially support fifth-grade books for the currently verified academic year.  
The system must:  
1. Identify the official academic year.  
2. Retrieve or import the appropriate textbook metadata.  
3. Record book title and edition.  
4. Store official source information.  
5. Detect textbook version changes.  
6. Allow authorized administrators to update textbook content.  
7. Preserve previous editions.  
8. Prevent outdated books from being presented as current.  
9. Support manually uploaded PDF textbooks.  
10. Support teacher-provided educational documents.  
Do not invent a textbook list or assume that a previous year's edition is current.  
Verify the actual current official fifth-grade textbook catalog before publishing it.  
### **PDF processing**  
Implement:  
- PDF preview.  
- Page thumbnails.  
- Text extraction.  
- Persian OCR.  
- Image extraction.  
- Table extraction.  
- Diagram identification.  
- Mathematical formula recognition.  
- Page numbering reconciliation.  
- Text correction and verification.  
Allow teachers to select:  
- Entire book.  
- Entire chapter.  
- One lesson.  
- One page.  
- Multiple pages.  
- One paragraph.  
- A specific sentence.  
- A manually selected region.  
- An image.  
- A diagram.  
- A table.  
- A combination of selected elements.  
The original textbook content must remain distinguishable from AI-generated explanations.  
Never silently rewrite official textbook text.  
## **5. EDUCATIONAL AI ENGINE**  
Create an educational analysis engine.  
Input:  
Selected textbook content and teacher instructions.  
Output:  
A structured educational video plan.  
The AI must identify:  
- Main concept.  
- Learning objectives.  
- Important terminology.  
- Prerequisite knowledge.  
- Difficult concepts.  
- Appropriate examples.  
- Misconceptions students may have.  
- Suitable visual representations.  
- Recommended teaching sequence.  
- Appropriate narration style.  
- Suggested review questions.  
The generated script must be suitable for fifth-grade students.  
Avoid unnecessarily complicated terminology.  
Use familiar examples from everyday life.  
Preserve mathematical accuracy and scientific correctness.  
For mathematics:  
- Verify every calculation.  
- Preserve units.  
- Show solution steps.  
- Use accurate diagrams.  
- Never invent mathematical relationships.  
For science:  
- Use scientifically accurate illustrations.  
- Distinguish simplified educational models from actual physical structures.  
- Avoid misleading anatomy or scientific diagrams.  
For Persian:  
- Preserve correct spelling.  
- Use natural Persian sentence structure.  
- Apply correct punctuation.  
- Support correct pronunciation of names and technical terminology.  
For all subjects:  
Create separate sections for:  
1. Original textbook content.  
2. AI-generated educational explanation.  
3. Teacher-added explanation.  
4. Optional supplementary examples.  
The teacher must approve the script before video rendering.  
## **6. VOICE STUDIO**  
Create a dedicated Voice Studio.  
### **6.1 Built-in AI voices**  
The target catalog must contain:  
- 10 female voices.  
- 10 male voices.  
Total target: 20 voices.  
Do not create fake voice options that all use the same underlying speaker.  
Every voice must have a distinct voice identity.  
For each voice, store:  
- Voice ID.  
- Gender classification.  
- Language.  
- Accent.  
- Speaking style.  
- Speed range.  
- Available emotion controls.  
- Provider.  
- Model identifier.  
- Quality test results.  
- Availability status.  
Provide:  
- Voice preview.  
- Side-by-side comparison.  
- Favorite voices.  
- Recently used voices.  
- Sample narration.  
- Speed adjustment.  
- Pitch adjustment when supported.  
- Emotion and delivery controls when supported.  
Suggested speaking styles:  
- Friendly teacher.  
- Energetic narrator.  
- Calm instructor.  
- Storyteller.  
- Professional educator.  
- Clear and slow narration.  
- Child-friendly narration.  
- Expressive narration.  
Evaluate all voices using actual Persian educational sentences.  
Do not assume that an English-quality voice is automatically suitable for Persian.  
The system must gracefully handle providers that do not support a required language or feature.  
### **6.2 Provider architecture**  
Implement a provider-independent voice interface.  
Potential providers to evaluate:  
- ElevenLabs.  
- Microsoft Azure Speech.  
- Google Cloud Text-to-Speech.  
- Persian-capable local or regional providers.  
- Open-source local TTS engines.  
Do not hardcode the entire application around one vendor.  
Implement:  
VoiceProviderInterface  
Required operations:  
- listVoices()  
- previewVoice()  
- synthesizeSpeech()  
- cloneVoice()  
- verifyVoiceOwnership()  
- getVoiceCapabilities()  
- getJobStatus()  
- deleteVoice()  
- estimateUsage()  
Only expose operations actually supported by a provider.  
Provider credentials must remain on the backend.  
Never place secret API keys in the Android application.  
### **6.3 Teacher Voice Registration**  
Create a complete Teacher Voice Registration workflow.  
The teacher must:  
1. Read an initial guided Persian recording script.  
2. Record their voice inside the application.  
3. Listen to the recording.  
4. Re-record poor-quality samples.  
5. Receive recording quality feedback.  
6. Verify their identity and ownership of the voice.  
7. Explicitly consent to voice cloning.  
8. Submit samples to the selected voice provider.  
9. Wait for processing.  
10. Test the generated voice.  
11. Approve the voice profile.  
Analyze:  
- Background noise.  
- Room echo.  
- Clipping.  
- Recording volume.  
- Speaking consistency.  
- Audio duration.  
- Pronunciation clarity.  
- Sample completeness.  
Support gradual voice-profile improvement through additional recordings.  
Allow the teacher to maintain multiple approved speaking styles if the underlying provider supports them.  
Do not promise perfect voice cloning from a short sample.  
The system must distinguish between instant cloning and professional voice training.  
Provide clear recording recommendations.  
### **6.4 Teacher Voice Security**  
A teacher's voice is sensitive personal data.  
Implement:  
- Explicit consent.  
- Ownership verification.  
- Secure storage.  
- Encryption.  
- Access control.  
- Voice usage history.  
- Revocation.  
- Voice profile deletion.  
- Audio sample deletion.  
- Provider deletion requests.  
- Data retention policies.  
Never use a teacher's voice for another account without explicit authorization.  
Never make a teacher's voice publicly available by default.  
## **7. PRONUNCIATION CORRECTION STUDIO**  
This is a core product capability.  
Create a dedicated pronunciation correction editor.  
The teacher must be able to select:  
- One word.  
- Multiple words.  
- A sentence.  
- A paragraph.  
- A complete narration segment.  
For each selected segment:  
1. Show the original text.  
2. Show the generated audio.  
3. Highlight the corresponding audio waveform.  
4. Display segment timestamps.  
5. Allow the teacher to play the original pronunciation.  
6. Allow recording the correct pronunciation.  
7. Analyze the teacher's recording.  
8. Generate a corrected speech segment.  
9. Preview the replacement.  
10. Apply or reject the correction.  
The corrected output should preserve the teacher's voice identity and natural delivery as closely as technically possible.  
Implement a pronunciation override dictionary.  
Each entry should support:  
- Original written form.  
- Correct spoken form.  
- Phonetic representation where supported.  
- IPA representation where supported.  
- Language.  
- Context.  
- Teacher-specific or global scope.  
- Approval status.  
Support Persian-specific issues, including:  
- Ambiguous vowel pronunciation.  
- Technical vocabulary.  
- Compound words.  
- Proper names.  
- Abbreviations.  
- Numbers.  
- Fractions.  
- Mathematical symbols.  
- Scientific terms.  
### **Critical audio editing requirement**  
Never regenerate the complete video just because one word is corrected.  
Implement localized regeneration.  
Rebuild only:  
- The affected audio segment.  
- Its necessary timing alignment.  
- Any directly dependent scene animation.  
Preserve all unrelated scenes and assets.  
Support undo, redo, version history, and A/B comparison.  
Do not promise perfect preservation of timing or voice identity if the selected speech engine cannot guarantee it. Provide alignment correction when replacement duration differs.  
## **8. MOTION GRAPHICS ENGINE**  
Create a reusable motion graphics system.  
The output must not be a simple slideshow.  
The system should generate scenes containing actual movement and meaningful visual explanations.  
Required animation styles:  
1. Cartoon Character Animation.  
2. Paper Cutout Animation.  
3. Flat Motion Graphics.  
4. Educational Infographics.  
5. 3D Educational Visualization.  
6. Whiteboard Animation.  
7. Illustrated Storytelling.  
8. Animated Diagrams.  
9. Kinetic Typography.  
10. Mixed Media Animation.  
Every style must have a reusable template library.  
Each scene should support:  
- Background.  
- Foreground elements.  
- Characters.  
- Objects.  
- Text.  
- Illustrations.  
- Transitions.  
- Camera movement.  
- Zoom.  
- Pan.  
- Rotation.  
- Scale.  
- Motion paths.  
- Entrance animation.  
- Exit animation.  
- Sound effects.  
- Voice synchronization.  
### **Educational animation requirements**  
For each educational concept, select an appropriate visual representation.  
Examples:  
Eye anatomy:  
- Eye cross-section.  
- Lens.  
- Retina.  
- Light path.  
- Brain connection.  
- Animated visual explanation.  
Mathematics:  
- Animated fractions.  
- Number lines.  
- Ratio comparisons.  
- Geometric diagrams.  
- Step-by-step equations.  
Science:  
- Animated processes.  
- Scientific models.  
- Labelled diagrams.  
- Cause-and-effect visualizations.  
Persian language:  
- Story scenes.  
- Character dialogue.  
- Animated vocabulary.  
- Sentence structure demonstrations.  
Use accurate visual representations.  
Avoid generating decorative animations unrelated to the educational content.  
### **Animation generation pipeline**  
Implement:  
Educational Concept  
 → Visual Planning  
 → Scene Generation  
 → Asset Generation  
 → Motion Assignment  
 → Timeline Construction  
 → Rendering  
 → Quality Validation  
Keep the renderer independent of the AI script-generation system.  
Use a structured Scene JSON format.  
Store each scene independently.  
Support reusable animation components.  
## **9. VIDEO PROJECT EDITOR**  
Create a visual editing workspace.  
The interface must include:  
- Video preview.  
- Scene list.  
- Timeline.  
- Narration track.  
- Background music track.  
- Subtitle track.  
- Visual asset track.  
- Scene properties.  
- Project settings.  
Teacher editing capabilities:  
- Add scene.  
- Remove scene.  
- Duplicate scene.  
- Reorder scenes.  
- Change narration.  
- Change voice.  
- Change visual style.  
- Replace images.  
- Edit captions.  
- Modify animation speed.  
- Change background.  
- Add music.  
- Adjust audio levels.  
- Modify transitions.  
- Preview individual scenes.  
- Preview the complete video.  
Implement autosave.  
Support project recovery after application crashes.  
Use non-destructive editing.  
Every project should preserve its editable source structure.  
## **10. VIDEO OUTPUT**  
Required export formats:  
- MP4.  
- H.264 video.  
- AAC audio.  
Required aspect ratios:  
- 16:9 landscape.  
- 9:16 portrait.  
- 1:1 square.  
Required resolutions:  
- 720p.  
- 1080p.  
- Optional 4K when the rendering infrastructure supports it.  
Provide export presets.  
Allow:  
- Subtitles enabled/disabled.  
- Teacher branding.  
- School logo.  
- Intro and outro.  
- Background music.  
- Watermark settings.  
- Audio normalization.  
- Quality settings.  
Generate a thumbnail and video metadata.  
The system must validate:  
- Audio/video synchronization.  
- Missing media.  
- Black frames.  
- Broken scene transitions.  
- Text overflow.  
- Incorrect aspect ratio.  
- Rendering failures.  
Provide export progress and cancellation.  
Preserve editable project files separately from rendered MP4 files.  
## **11. MUSIC AND SOUND DESIGN**  
Create a licensed sound library.  
Support:  
- Background music.  
- Intro sound.  
- Transition sound effects.  
- Educational sound effects.  
- Character sounds.  
- Ambient sound.  
Music must never overpower narration.  
Use automatic audio ducking when narration is active.  
Only use properly licensed or user-owned assets.  
Provide clear asset licensing information.  
## **12. EDUCATIONAL ASSESSMENT GENERATOR**  
After generating a video, optionally generate:  
- Multiple-choice questions.  
- Short-answer questions.  
- Review exercises.  
- Flashcards.  
- Printable worksheets.  
- Lesson summaries.  
- Educational activities.  
All questions must be based on the selected lesson.  
Provide teacher editing and approval.  
Do not expose answers to students before the teacher chooses to do so.  
## **13. USER INTERFACE AND EXPERIENCE**  
Design a premium, modern, professional Persian Android application.  
The interface must feel like a professional content creation studio rather than a basic educational application.  
Use:  
- Jetpack Compose.  
- Material 3.  
- RTL layout.  
- Modern typography.  
- Accessible contrast.  
- Smooth animations.  
- Consistent spacing.  
- Responsive layouts.  
- Dark and light themes.  
Main navigation:  
1. Dashboard.  
2. Create Video.  
3. My Projects.  
4. Voice Studio.  
5. Textbook Library.  
6. Asset Library.  
7. Settings.  
Creation workflow:  
Step 1: Select academic year.  
Step 2: Select grade.  
Step 3: Select textbook.  
Step 4: Select lesson.  
Step 5: Select pages or content.  
Step 6: Analyze educational material.  
Step 7: Review AI-generated script.  
Step 8: Select narration voice.  
Step 9: Select animation style.  
Step 10: Configure video settings.  
Step 11: Generate preview.  
Step 12: Edit scenes and pronunciation.  
Step 13: Render final video.  
Step 14: Export and share.  
Every step must allow returning to previous steps without losing work.  
## **14. TECHNICAL ARCHITECTURE**  
Use a modular architecture.  
### **Android**  
- Kotlin.  
- Jetpack Compose.  
- MVVM.  
- Clean Architecture.  
- Coroutines.  
- Room.  
- DataStore.  
- Retrofit or Ktor.  
- Media3 ExoPlayer.  
- WorkManager.  
- Media3 Transformer where appropriate.  
### **Backend**  
- Python.  
- FastAPI.  
- PostgreSQL.  
- SQLAlchemy.  
- Alembic.  
- Redis.  
- Celery or an equivalent job queue.  
- WebSocket progress notifications.  
### **AI**  
Implement independent interfaces for:  
- LLM.  
- OCR.  
- Speech recognition.  
- TTS.  
- Voice cloning.  
- Image generation.  
- Motion planning.  
### **Video**  
Evaluate:  
- FFmpeg.  
- Remotion.  
- Rive.  
- Lottie.  
- Custom rendering components.  
Use the most suitable combination based on actual rendering tests.  
### **Storage**  
Use:  
- PostgreSQL for structured metadata.  
- Object storage for large media.  
- Local caching for Android.  
- Versioned project assets.  
### **Important architectural rule**  
The Android application must never contain privileged provider credentials.  
All expensive AI operations must be asynchronous backend jobs.  
Provide retry, cancellation, progress, timeout handling, and error recovery.  
## **15. DATABASE DESIGN**  
Create proper entities for:  
- Users.  
- Teachers.  
- TeacherVoiceProfiles.  
- VoiceSamples.  
- VoiceConsents.  
- VoiceProviders.  
- VoiceCatalog.  
- AcademicYears.  
- Grades.  
- Textbooks.  
- TextbookEditions.  
- Chapters.  
- Lessons.  
- Pages.  
- ContentBlocks.  
- Projects.  
- ProjectScenes.  
- SceneAssets.  
- SceneTimeline.  
- NarrationSegments.  
- PronunciationOverrides.  
- AudioVersions.  
- RenderJobs.  
- RenderOutputs.  
- EducationalQuestions.  
- MusicAssets.  
- UserPreferences.  
- AuditLogs.  
Use foreign keys and appropriate indexes.  
Support soft deletion where appropriate.  
Keep a complete project version history.  
## **16. SECURITY, PRIVACY AND COPYRIGHT**  
Implement:  
- Secure authentication.  
- Role-based access.  
- Encrypted transport.  
- Secure secret management.  
- Protected file downloads.  
- Signed download URLs.  
- Upload validation.  
- Rate limiting.  
- Audit logs.  
- Secure deletion workflows.  
Voice samples and cloned voices must be protected.  
Teacher data must not be used for model training without separate explicit consent.  
Respect the intellectual property and usage rights of textbooks, images, music, fonts, and generated assets.  
Do not assume that publicly downloadable textbook PDFs automatically grant unrestricted redistribution or commercial reuse.  
Maintain source attribution and licensing metadata.  
## **17. COST AND RESOURCE MANAGEMENT**  
AI video generation can be expensive.  
Create a cost estimation system.  
Before expensive generation, estimate:  
- Text processing.  
- TTS character usage.  
- Voice cloning usage.  
- Image generation.  
- Video rendering.  
- Storage.  
- Bandwidth.  
Show estimated cost to the teacher or administrator where applicable.  
Provide:  
- Job limits.  
- Usage history.  
- Quotas.  
- Retry policies.  
- Provider fallback.  
- Low-cost generation modes.  
Do not silently switch to a paid provider.  
Online AI services must be configurable and explicitly enabled.  
Support local processing for suitable operations where feasible.  
Never claim that a local engine provides equivalent quality without benchmarking.  
   
   
## **18. ADMINISTRATION PANEL**  
Create a web-based administration panel.  
Admin capabilities:  
- Manage teachers.  
- Manage academic years.  
- Manage textbook catalog.  
- Import textbook editions.  
- Manage voice providers.  
- Manage available voices.  
- Review voice quality tests.  
- Manage animation templates.  
- Manage media assets.  
- Monitor render jobs.  
- Monitor system health.  
- Manage usage quotas.  
- Review errors.  
- Manage licenses.  
- Update educational content.  
Only authorized administrators can publish textbook editions and global educational templates.  
## **19. TESTING AND QUALITY ASSURANCE**  
Create automated tests for:  
- Authentication.  
- Book selection.  
- PDF processing.  
- OCR.  
- Persian text handling.  
- Script generation.  
- Voice selection.  
- Voice registration.  
- Pronunciation correction.  
- Timeline editing.  
- Rendering.  
- Video export.  
- Audio synchronization.  
- Project recovery.  
- Data deletion.  
- Security permissions.  
Create realistic Persian test materials for fifth-grade education.  
Include tests for:  
- Persian numerals.  
- Mathematical fractions.  
- Scientific terminology.  
- Compound words.  
- Arabic-derived vocabulary.  
- Names.  
- Punctuation.  
- Mixed Persian and English text.  
For every generated video, verify:  
- The selected content is represented correctly.  
- Narration matches the approved script.  
- Animation corresponds to the educational concept.  
- Captions are readable.  
- Audio is synchronized.  
- Output is playable.  
Create a benchmark dataset of representative Persian educational sentences and record actual voice quality results.  
Do not use subjective assumptions as test results.  
   
   
   
## **20. DEVELOPMENT STAGES**  
Implement the project in the following stages.  
### **Stage 1 — Research and Architecture**  
Complete research, requirements, architecture, database design, API contracts, and development documentation.  
### **Stage 2 — Android Foundation**  
Build the Android application shell, navigation, Persian RTL interface, authentication, and project dashboard.  
### **Stage 3 — Textbook Management**  
Implement the official textbook catalog, PDF import, PDF preview, page selection, OCR, and content extraction.  
### **Stage 4 — Educational AI**  
Implement educational analysis, script generation, concept extraction, and teacher approval.  
### **Stage 5 — Voice Studio**  
Implement the voice provider abstraction, 20-voice catalog target, preview, recording, consent, and teacher voice registration.  
### **Stage 6 — Pronunciation Correction**  
Implement word-level transcript alignment, teacher recording, pronunciation overrides, localized audio replacement, and version history.  
### **Stage 7 — Motion Graphics**  
Implement reusable scene components, animation templates, scene generation, and motion planning.  
### **Stage 8 — Video Rendering**  
Implement scene rendering, timeline composition, audio mixing, subtitles, preview, and MP4 export.  
### **Stage 9 — Video Editor**  
Implement non-destructive scene editing, project autosave, preview, and localized regeneration.  
### **Stage 10 — Assessment and Sharing**  
Implement educational questions, worksheets, sharing, and export management.  
### **Stage 11 — Administration**  
Implement textbook administration, voice management, asset management, job monitoring, and analytics.  
### **Stage 12 — Production Readiness**  
Complete security review, automated tests, performance tests, device compatibility tests, documentation, and release builds.  
   
   
   
## **21. IMPLEMENTATION RULES**  
These rules are mandatory.  
1. Build real functionality, not UI-only mockups.  
2. Never use fake success responses.  
3. Never present an unavailable voice as working.  
4. Never invent official textbook information.  
5. Never expose provider API keys in the client.  
6. Never overwrite existing user projects destructively.  
7. Never regenerate unrelated scenes when a localized change is sufficient.  
8. Never silently replace the selected textbook edition.  
9. Keep the Android client independent of specific AI vendors.  
10. Maintain complete technical documentation.  
11. Implement error handling for every external integration.  
12. Use interfaces and dependency injection for replaceable services.  
13. Write maintainable, production-quality code.  
14. Provide migrations for database changes.  
15. Keep automated tests synchronized with implementation.  
When modifying existing files, preserve existing working functionality.  
Do not provide incomplete placeholder implementations as completed features.  
When a feature depends on an external API, implement its integration contract and a real testable configuration path.  
If credentials are unavailable, clearly identify the required configuration rather than fabricating a successful response.  
   
   
## **22. REQUIRED DELIVERABLES**  
The final delivery must include:  
16. Complete Android Studio project.  
17. Complete backend source code.  
18. Administration panel source code.  
19. Database migrations.  
20. API documentation.  
21. Environment configuration templates.  
22. Automated tests.  
23. Voice provider integration documentation.  
24. Video rendering documentation.  
25. Deployment instructions.  
26. Android APK build instructions.  
27. Release checklist.  
28. Known limitations.  
29. Cost estimation documentation.  
30. Complete project README.  
Build a debug APK and a release-ready APK when the environment permits.  
Do not publish releases, use paid APIs, or incur external costs without authorization.  
   
   
## **23. FINAL ACCEPTANCE CRITERIA**  
The project must not be declared complete until the following workflow works end to end:  
31. A teacher installs the Android application.  
32. The teacher creates an account.  
33. The teacher selects the correct academic year.  
34. The teacher selects fifth grade.  
35. The teacher selects an officially verified textbook.  
36. The teacher selects a lesson and a page.  
37. The system extracts the selected educational content.  
38. The AI generates an editable educational script.  
39. The teacher approves the script.  
40. The teacher selects an actual available female or male voice.  
41. Alternatively, the teacher uses their verified personal voice profile.  
42. The system generates narration.  
43. The system generates visually meaningful animated scenes.  
44. The teacher previews the result.  
45. The teacher selects an incorrectly pronounced word.  
46. The teacher records the correct pronunciation.  
47. The system generates and previews the replacement audio.  
48. Only affected segments are regenerated.  
49. The teacher approves the correction.  
50. The final video is rendered and exported.  
51. The exported MP4 plays correctly on Android.  
52. The editable project remains available for future modifications.  
A successful build alone is not sufficient.  
A functional end-to-end educational video generation workflow is required.  
## **24. FINAL VERIFICATION**  
Before declaring any stage complete, perform a final verification.  
Check the original requirements, implementation status, automated tests, unresolved defects, security, documentation, and deliverables.  
Report:  
- Completed features.  
- Partially completed features.  
- Unimplemented features.  
- Known limitations.  
- External dependencies.  
- Required credentials.  
- Test results.  
- Next development stage.  
**Never declare the entire project complete while any mandatory acceptance criterion remains unverified.**  
The final goal is a real, maintainable, extensible educational video production platform for teachers, not a prototype that merely looks functional.  
   
