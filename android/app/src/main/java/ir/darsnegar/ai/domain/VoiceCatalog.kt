package ir.darsnegar.ai.domain

import android.speech.tts.Voice
import ir.darsnegar.ai.data.model.VoiceGender
import ir.darsnegar.ai.data.model.VoiceInfo

/**
 * Target catalogue of twenty distinct provider voices. Cloud entries are
 * intentionally marked unavailable until a backend/provider is configured.
 * The Android system voices that really exist on this device are listed
 * separately by [systemVoices].
 */
object VoiceCatalog {

    private data class Target(
        val name: String,
        val gender: VoiceGender,
        val style: String,
        val provider: String,
        val model: String,
        val description: String,
    )

    private val targets = listOf(
        Target("نگین", VoiceGender.FEMALE, "معلم مهربان", "Azure Speech", "fa-IR-DilaraNeural", "لحن آرام و صمیمی مناسب دبستان"),
        Target("مهسا", VoiceGender.FEMALE, "روایتگر داستان", "Azure Speech", "fa-IR-SaraNeural", "قصه‌گویی گرم با مکث‌های طبیعی"),
        Target("ستایش", VoiceGender.FEMALE, "گوینده پرانرژی", "ElevenLabs", "multilingual-v2", "انرژی بالا برای معرفی و جمع‌بندی"),
        Target("آوا", VoiceGender.FEMALE, "آموزگار شفاف", "Google Cloud", "fa-IR-Standard-A", "تلفظ شفاف برای اصطلاحات علمی"),
        Target("نیلوفر", VoiceGender.FEMALE, "آرام و آهسته", "Azure Speech", "fa-IR-DilaraNeural-slow", "مناسب دانش‌آموزان نیازمند تکرار"),
        Target("رها", VoiceGender.FEMALE, "کودک‌یار", "ElevenLabs", "multilingual-v2-child", "لحن بازیگوش و دوستانه"),
        Target("سارا", VoiceGender.FEMALE, "گوینده حرفه‌ای", "Google Cloud", "fa-IR-Wavenet-A", "کیفیت بالا برای مستند آموزشی"),
        Target("ترانه", VoiceGender.FEMALE, "بیان احساسی", "Azure Speech", "fa-IR-SaraNeural-expressive", "تأکید احساسی روی نکات کلیدی"),
        Target("یاسمن", VoiceGender.FEMALE, "معلم دقیق", "Local Persian TTS", "persian-vits-medium", "موتور محلی؛ کیفیت نیازمند سنجش است"),
        Target("هستی", VoiceGender.FEMALE, "راوی علمی", "Azure Speech", "fa-IR-DilaraNeural-science", "مناسب علوم و اصطلاحات تخصصی"),
        Target("آرش", VoiceGender.MALE, "معلم مهربان", "Azure Speech", "fa-IR-FaridNeural", "لحن پدرانه و آرام"),
        Target("بهرام", VoiceGender.MALE, "گوینده پرانرژی", "ElevenLabs", "multilingual-v2-male", "مناسب شروع هیجان‌انگیز درس"),
        Target("کیان", VoiceGender.MALE, "آموزگار شفاف", "Google Cloud", "fa-IR-Standard-B", "تلفظ دقیق اعداد و کسرها"),
        Target("سامان", VoiceGender.MALE, "قصه‌گو", "Azure Speech", "fa-IR-FaridNeural-story", "روایت داستان‌های فارسی"),
        Target("پویا", VoiceGender.MALE, "گوینده آرام", "ElevenLabs", "multilingual-v2-calm", "توضیح گام‌به‌گام مسائل"),
        Target("امیر", VoiceGender.MALE, "معلم جدی", "Google Cloud", "fa-IR-Wavenet-B", "مناسب جمع‌بندی و مرور"),
        Target("حسام", VoiceGender.MALE, "راوی علمی", "Azure Speech", "fa-IR-FaridNeural-science", "اصطلاحات علوم و ریاضی"),
        Target("دانیال", VoiceGender.MALE, "بیان احساسی", "Local Persian TTS", "persian-vits-male", "موتور محلی؛ نیازمند ارزیابی کیفیت"),
        Target("فرهاد", VoiceGender.MALE, "گوینده حرفه‌ای", "ElevenLabs", "multilingual-v2-pro", "کیفیت استودیویی برای انتشار"),
        Target("مازیار", VoiceGender.MALE, "کودک‌یار", "Azure Speech", "fa-IR-FaridNeural-child", "لحن ساده و دوستانه برای دبستان"),
    )

    val catalogue: List<VoiceInfo> = targets.mapIndexed { index, t ->
        VoiceInfo(
            id = "target-${(index + 1).toString().padStart(2, '0')}",
            name = t.name,
            gender = t.gender,
            style = t.style,
            provider = t.provider,
            model = t.model,
            available = false,
            description = t.description,
        )
    }

    fun systemVoices(
        voices: List<Voice>,
        persianAvailable: Boolean,
        fallbackLocaleName: String = "",
    ): List<VoiceInfo> {
        if (!persianAvailable) return emptyList()
        return voices.mapIndexed { index, voice ->
            VoiceInfo(
                id = "device:${voice.name}",
                name = if (index == 0) "صدای دستگاه ۱" else "صدای دستگاه ${index + 1}",
                gender = VoiceGender.UNSPECIFIED,
                style = if (voice.isNetworkConnectionRequired) "آنلاین" else "آفلاین",
                provider = "Android TTS",
                model = voice.name,
                available = true,
                isSystem = true,
                description = "${voice.locale.displayName} • ${voice.quality} • ${voice.name}",
                systemVoiceName = voice.name,
            )
        }.ifEmpty {
            listOf(
                VoiceInfo(
                    id = "device:default",
                    name = "صدای پیش‌فرض فارسی",
                    gender = VoiceGender.UNSPECIFIED,
                    style = "پیش‌فرض دستگاه",
                    provider = "Android TTS",
                    model = fallbackLocaleName.ifBlank { "fa-IR" },
                    available = true,
                    isSystem = true,
                    description = "موتور گفتار فارسی دستگاه",
                    systemVoiceName = null,
                )
            )
        }
    }

    fun findById(id: String, systemVoices: List<VoiceInfo>): VoiceInfo? =
        systemVoices.firstOrNull { it.id == id } ?: catalogue.firstOrNull { it.id == id }
}
