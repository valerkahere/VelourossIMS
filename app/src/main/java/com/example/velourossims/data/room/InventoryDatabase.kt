package com.example.velourossims.data.room

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [JewelleryRecord::class, MaterialRecord::class, JewelleryMaterialLink::class],
    version = 1,
    exportSchema = true,
)
internal abstract class InventoryDatabase : RoomDatabase() {
    abstract fun inventoryDao(): InventoryDao

    companion object {
        fun open(context: Context): InventoryDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                InventoryDatabase::class.java,
                "inventory.db",
            ).build()
    }
}
