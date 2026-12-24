# DarsNegar AI 🎓🎬

**Persian Educational Video Studio for Teachers**

DarsNegar AI is a production-oriented Android application that transforms textbook content into engaging educational videos with Persian narration, motion graphics, and AI-powered features.

[![Android](https://img.shields.io/badge/Platform-Android-green.svg)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.1.20-blue.svg)](https://kotlinlang.org)
[![License](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

---

## ✨ Features

### 🎥 Video Generation
- **Real H.264/AAC MP4 encoding** using MediaCodec/MediaMuxer
- **10 animation styles:** Flat, Cartoon, Paper Cutout, Infographic, 3D, Whiteboard, Story, Diagram, Kinetic Typography, Mixed Media
- **Multiple aspect ratios:** 16:9 (landscape), 9:16 (portrait), 1:1 (square)
- **HD & Full HD** resolution support
- **Background music** synthesis
- **Automatic subtitles** with Persian typography

### 🎙️ Voice System
- **Multi-provider TTS:**
  - Android System TTS (offline)
  - Azure Speech (fa-IR-DilaraNeural, fa-IR-FaridNeural)
  - ElevenLabs (multilingual, voice cloning)
  - Google Cloud TTS
- **Voice cloning** with consent workflow
- **20 target voices** (10 female + 10 male)
- **Voice quality analysis** (SNR, clipping, duration)
- **Pronunciation correction** with segment-level editing

### 🤖 AI & Intelligence
- **Cloud LLM integration** (OpenAI GPT-4o-mini)
- **Educational script generation** with pedagogy
- **Speech recognition** (Whisper API)
- **Pronunciation analysis** and scoring
- **Assessment generation** (quizzes, flashcards)
- **Offline fallback** with deterministic engine

### 📚 Content Processing
- **PDF parsing** and text extraction
- **Persian OCR** (Tesseract integration)
- **Textbook catalog** management
- **Region selection** (paragraph, sentence, image, diagram)
- **Original vs. AI-generated** content separation

### 🎨 User Interface
- **Jetpack Compose** with Material 3
- **RTL layout** for Persian
- **Vazirmatn font** for beautiful typography
- **11+ screens:** Dashboard, Library, Create Wizard, Editor, Voice Studio, Assets, Settings, Projects, Guide, About
- **Real-time preview** with Canvas rendering
- **Timeline editor** with multi-track support

### 🔒 Security & Privacy
- **Backend API** for credential management
- **Encrypted voice storage**
- **Consent management** for voice cloning
- **JWT authentication**
- **Rate limiting** and quota management

---

## 🏗️ Architecture

```
┌─────────────────────────────────────────────────────────┐
│                   Android App (Kotlin)                  │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐  │
│  │  Compose UI  │  │  ViewModels  │  │  Repositories│  │
│  └──────────────┘  └──────────────┘  └──────────────┘  │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐  │
│  │SceneRenderer │  │VideoExporter │  │ TTS Providers│  │
│  └──────────────┘  └──────────────┘  └──────────────┘  │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐  │
│  │ LLM Provider │  │ Speech Recog │  │ PDF Processor│  │
│  └──────────────┘  └──────────────┘  └──────────────┘  │
└─────────────────────────────────────────────────────────┘
                          ↕
┌─────────────────────────────────────────────────────────┐
│              Backend API (FastAPI/Python)               │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐  │
│  │     Auth     │  │ Voice Cloning│  │  LLM Proxy   │  │
│  └──────────────┘  └──────────────┘  └──────────────┘  │
└─────────────────────────────────────────────────────────┘
                          ↕
┌─────────────────────────────────────────────────────────┐
│              Cloud Services                             │
│  Azure Speech │ ElevenLabs │ OpenAI │ Google Cloud     │
└─────────────────────────────────────────────────────────┘
```

---

## 🚀 Getting Started

### Prerequisites
- Android Studio Hedgehog (2023.1.1) or later
- JDK 17
- Android SDK 35
- Gradle 8.10

### Build

```bash
git clone https://github.com/SMH-AI-Dev/DarsNegar.git
cd DarsNegar
./gradlew assembleDebug
```

### Install

```bash
adb install app/build/outputs/apk/debug/app-debug.apk
```

---

## ⚙️ Configuration

### Cloud Providers (Optional)

Create `local.properties`:

```properties
# Azure Speech
AZURE_SPEECH_KEY=your_azure_key
AZURE_SPEECH_REGION=eastus

# ElevenLabs
ELEVENLABS_API_KEY=your_elevenlabs_key

# OpenAI
OPENAI_API_KEY=your_openai_key

# Backend API
BACKEND_URL=http://your-backend.com
```

**Note:** The app works fully offline without any API keys. Cloud features are optional enhancements.

---

## 📖 Documentation

- [Master Project Specification](APP.md)
- [Open Source Comparison](docs/OPEN_SOURCE_COMPARISON.md)
- [Architecture](docs/ARCHITECTURE.md)
- [API Specification](docs/API_SPECIFICATION.md)
- [Voice System](docs/VOICE_SYSTEM.md)
- [Video Rendering](docs/VIDEO_RENDERING.md)
- [Security & Privacy](docs/SECURITY_AND_PRIVACY.md)

---

## 🎯 Use Cases

### For Teachers
1. Select textbook lesson
2. Choose AI voice or clone your own
3. Generate educational video with animations
4. Correct pronunciation if needed
5. Export and share with students

### For Content Creators
1. Upload PDF textbook
2. Extract text with OCR
3. Generate script with AI
4. Customize animations and style
5. Batch export multiple formats

---

## 🛠️ Tech Stack

### Android
- **Language:** Kotlin 2.1.20
- **UI:** Jetpack Compose (BOM 2025.05.01)
- **Architecture:** MVVM + Repository pattern
- **Database:** Room 2.7.1
- **Async:** Kotlin Coroutines + Flow
- **Media:** MediaCodec, MediaMuxer, Media3 ExoPlayer
- **Serialization:** kotlinx.serialization
- **DI:** Manual (Hilt planned)

### Backend
- **Framework:** FastAPI (Python 3.11+)
- **Database:** PostgreSQL 15
- **Cache:** Redis
- **Queue:** Celery + RabbitMQ
- **Storage:** MinIO (S3-compatible)

### Cloud Services
- **TTS:** Azure Speech, ElevenLabs, Google Cloud
- **LLM:** OpenAI GPT-4o-mini
- **ASR:** OpenAI Whisper

---

## 📊 Project Status

### ✅ Implemented
- Real video rendering (H.264/AAC)
- 10 animation styles
- Persian TTS (system)
- Multi-provider TTS abstraction
- Voice cloning with consent
- Cloud LLM integration
- PDF processing
- Pronunciation editor
- Speech recognition
- Backend API skeleton
- Compose UI (11+ screens)

### 🚧 In Progress
- Cloud provider testing
- Backend deployment
- End-to-end integration

### 📋 Planned
- Official textbook catalog integration
- Advanced timeline editor
- Batch processing
- Social media export
- Teacher collaboration features

---

## 🤝 Contributing

Contributions are welcome! Please read [CONTRIBUTING.md](CONTRIBUTING.md) first.

### Development Workflow
1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Write tests
5. Submit a pull request

---

## 📄 License

This project is licensed under the MIT License - see [LICENSE](LICENSE) file for details.

---

## 🙏 Acknowledgments

- **Vazirmatn Font** by Saber Rastikerdar
- **Azure Speech** for Persian neural voices
- **ElevenLabs** for voice cloning technology
- **OpenAI** for GPT and Whisper APIs
- Open source community for inspiration

---

## 📞 Contact

- **GitHub:** [@SMH-AI-Dev](https://github.com/SMH-AI-Dev)
- **Issues:** [Report a bug](https://github.com/SMH-AI-Dev/DarsNegar/issues)

---

## 🌟 Star History

If you find this project useful, please consider giving it a star ⭐

---

**Made with ❤️ for Iranian teachers and students**


## Additional components

The repository also contains the separate `android/` foundation and optional `backend/` local host. See [the foundation guide](docs/FOUNDATION_README.md) for setup and limitations. The release workflow builds the root Android app.
