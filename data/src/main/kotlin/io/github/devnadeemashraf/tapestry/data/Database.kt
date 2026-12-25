package io.github.devnadeemashraf.tapestry.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** [id] is a keyed hash of the card number. The number itself is never written to disk. */
@Entity(tableName = "cards")
internal data class CardEntity(
    @PrimaryKey val id: String,
    val lastFour: String,
    val product: String,
    val nickname: String,
    val kite: Int,
    val expiry: String?,
    val balancePaise: Long?,
    val scannedAt: String,
    val sample: Boolean = false,
)

@Entity(
    tableName = "taps",
    primaryKeys = ["cardId", "at", "operator", "terminal", "kind"],
    foreignKeys = [ForeignKey(CardEntity::class, ["id"], ["cardId"], onDelete = ForeignKey.CASCADE)],
)
internal data class TapEntity(
    val cardId: String,
    val at: String,
    val operator: String,
    val terminal: String,
    val kind: String,
    val sequence: Int,
    val farePaise: Long,
    val balanceBeforePaise: Long?,
)

internal data class CardWithTaps(
    @Embedded val card: CardEntity,
    @Relation(parentColumn = "id", entityColumn = "cardId") val taps: List<TapEntity>,
)

@Entity(tableName = "station_tags", primaryKeys = ["operator", "terminal"])
internal data class StationTagEntity(val operator: String, val terminal: String, val name: String)

@Dao
internal interface TapestryDao {
    /** One query for both tables, so a screen never sees a card without its new taps. */
    @Transaction
    @Query("SELECT * FROM cards ORDER BY sample, rowid")
    fun cards(): Flow<List<CardWithTaps>>

    @Query("SELECT * FROM station_tags")
    fun tags(): Flow<List<StationTagEntity>>

    @Query("SELECT * FROM cards WHERE id = :id")
    suspend fun card(id: String): CardEntity?

    @Query("SELECT COUNT(*) FROM cards")
    suspend fun cardCount(): Int

    @Upsert
    suspend fun save(card: CardEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun add(taps: List<TapEntity>): List<Long>

    /** Returns how many taps were new. */
    @Transaction
    suspend fun record(card: CardEntity, taps: List<TapEntity>): Int {
        save(card)
        return add(taps).count { it != -1L }
    }

    @Upsert
    suspend fun tag(tag: StationTagEntity)

    @Query("DELETE FROM station_tags WHERE operator = :operator AND terminal = :terminal")
    suspend fun untag(operator: String, terminal: String)

    @Query("UPDATE cards SET nickname = :nickname, kite = :kite WHERE id = :id")
    suspend fun restyle(id: String, nickname: String, kite: Int)

    @Query("DELETE FROM cards WHERE id = :id")
    suspend fun remove(id: String)

    @Query("DELETE FROM cards WHERE sample = 1")
    suspend fun removeSamples()
}

@Database(entities = [CardEntity::class, TapEntity::class, StationTagEntity::class], version = 1, exportSchema = true)
internal abstract class TapestryDatabase : RoomDatabase() {
    abstract fun dao(): TapestryDao
}
