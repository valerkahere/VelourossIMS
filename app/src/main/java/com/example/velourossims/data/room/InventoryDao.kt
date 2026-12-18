package com.example.velourossims.data.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
internal interface InventoryDao {
    @Query("SELECT * FROM jewellery ORDER BY createdAt DESC, id")
    fun observeInventory(): Flow<List<JewelleryRecord>>

    @Transaction
    @Query("SELECT * FROM jewellery ORDER BY createdAt DESC, id")
    fun observeInventoryWithMaterials(): Flow<List<JewelleryWithMaterials>>

    @Transaction
    @Query("SELECT * FROM jewellery WHERE id = :id")
    fun observeJewellery(id: Long): Flow<JewelleryWithMaterials?>

    @Query("SELECT EXISTS(SELECT 1 FROM jewellery WHERE photoPath = :path)")
    suspend fun hasPhotoReference(path: String): Boolean

    @Query("SELECT * FROM materials ORDER BY nameKey, id")
    fun observeMaterials(): Flow<List<MaterialRecord>>

    @Insert
    suspend fun insertJewellery(record: JewelleryRecord): Long

    @Query("UPDATE jewellery SET name = :name, stock = :stock, photoPath = :photoPath WHERE id = :id")
    suspend fun updateJewellery(id: Long, name: String, stock: Int, photoPath: String?): Int

    @Query("UPDATE jewellery SET stock = :stock WHERE id = :id")
    suspend fun updateStock(id: Long, stock: Int): Int

    @Query("DELETE FROM jewellery WHERE id = :id")
    suspend fun deleteJewellery(id: Long): Int

    @Query("DELETE FROM jewellery_materials WHERE jewelleryId = :jewelleryId")
    suspend fun deleteMaterialLinks(jewelleryId: Long)

    @Insert
    suspend fun insertMaterialLinks(links: List<JewelleryMaterialLink>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMaterial(record: MaterialRecord): Long

    @Query("UPDATE OR IGNORE materials SET name = :name, nameKey = :nameKey WHERE id = :id")
    suspend fun renameMaterial(id: Long, name: String, nameKey: String): Int
}
