package ir.darsnegar.ai.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ProjectEntity::class,
        OverrideEntity::class,
        VoiceProfileEntity::class,
        RenderEntity::class,
        DocumentEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class DarsNegarDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun overrideDao(): OverrideDao
    abstract fun voiceProfileDao(): VoiceProfileDao
    abstract fun renderDao(): RenderDao
    abstract fun documentDao(): DocumentDao

    companion object {
        @Volatile
        private var instance: DarsNegarDatabase? = null

        fun get(context: Context): DarsNegarDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                DarsNegarDatabase::class.java,
                "darsnegar.db",
            ).fallbackToDestructiveMigration().build().also { instance = it }
        }
    }
}
