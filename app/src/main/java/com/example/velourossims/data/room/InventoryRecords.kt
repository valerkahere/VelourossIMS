package com.example.velourossims.data.room

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Junction
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "jewellery")
internal data class JewelleryRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val stock: Int,
    val createdAt: Long,
    val photoPath: String?,
)

@Entity(tableName = "materials", indices = [Index(value = ["nameKey"], unique = true)])
internal data class MaterialRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val nameKey: String,
)

@Entity(
    tableName = "jewellery_materials",
    primaryKeys = ["jewelleryId", "materialId"],
    foreignKeys = [
        ForeignKey(
            entity = JewelleryRecord::class,
            parentColumns = ["id"],
            childColumns = ["jewelleryId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = MaterialRecord::class,
            parentColumns = ["id"],
            childColumns = ["materialId"],
        ),
    ],
    indices = [Index("materialId")],
)
internal data class JewelleryMaterialLink(val jewelleryId: Long, val materialId: Long)

internal data class JewelleryWithMaterials(
    @Embedded val jewellery: JewelleryRecord,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = JewelleryMaterialLink::class,
            parentColumn = "jewelleryId",
            entityColumn = "materialId",
        ),
    )
    val materials: List<MaterialRecord>,
)
