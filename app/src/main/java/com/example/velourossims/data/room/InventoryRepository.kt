package com.example.velourossims.data.room

import androidx.room.withTransaction

internal class InventoryRepository(private val database: InventoryDatabase) {
    private val dao = database.inventoryDao()

    fun close() = database.close()

    fun observeInventory() = dao.observeInventory()

    fun observeInventoryWithMaterials() = dao.observeInventoryWithMaterials()

    fun observeJewellery(id: Long) = dao.observeJewellery(id)

    fun observeMaterials() = dao.observeMaterials()

    suspend fun saveJewellery(
        id: Long?,
        name: String,
        stock: Int,
        materialIds: Set<Long>,
        photoPath: String?,
    ): Long {
        require(name.isNotBlank()) { "Jewellery name is required" }
        require(stock >= 0) { "Stock cannot be negative" }
        require(materialIds.isNotEmpty()) { "At least one material is required" }
        val trimmedName = name.trim()

        return database.withTransaction {
            val savedId = if (id == null) {
                dao.insertJewellery(
                    JewelleryRecord(
                        name = trimmedName,
                        stock = stock,
                        createdAt = System.currentTimeMillis(),
                        photoPath = photoPath,
                    ),
                )
            } else {
                check(dao.updateJewellery(id, trimmedName, stock, photoPath) == 1) {
                    "Jewellery no longer exists"
                }
                dao.deleteMaterialLinks(id)
                id
            }
            dao.insertMaterialLinks(materialIds.map { JewelleryMaterialLink(savedId, it) })
            savedId
        }
    }

    suspend fun updateStock(id: Long, stock: Int): Boolean {
        require(stock >= 0) { "Stock cannot be negative" }
        return dao.updateStock(id, stock) == 1
    }

    suspend fun deleteJewellery(id: Long): Boolean = dao.deleteJewellery(id) == 1

    suspend fun addMaterial(name: String): Long? {
        val trimmedName = name.trim()
        require(trimmedName.isNotEmpty()) { "Material name is required" }
        return dao.insertMaterial(
            MaterialRecord(name = trimmedName, nameKey = trimmedName.lowercase()),
        ).takeUnless { it == -1L }
    }

    suspend fun renameMaterial(id: Long, name: String): Boolean {
        val trimmedName = name.trim()
        require(trimmedName.isNotEmpty()) { "Material name is required" }
        return dao.renameMaterial(id, trimmedName, trimmedName.lowercase()) == 1
    }
}
