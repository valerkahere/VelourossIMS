package com.example.velourossims.ui.inventory

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.graphics.ImageDecoder
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.velourossims.data.enqueuePhotoCleanup
import com.example.velourossims.data.inventoryPhotoDirectory
import com.example.velourossims.data.InventoryDatabase
import com.example.velourossims.data.InventoryRepository
import com.example.velourossims.data.JewelleryWithMaterials
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn

internal data class JewelleryDraft(
    val id: Long? = null,
    val name: String = "",
    val stock: String = "",
    val materialIds: Set<Long> = emptySet(),
    val photoPath: String? = null,
) {
    constructor(saved: JewelleryWithMaterials) : this(
        saved.jewellery.id,
        saved.jewellery.name,
        saved.jewellery.stock.toString(),
        saved.materials.map { it.id }.toSet(),
        saved.jewellery.photoPath,
    )
}

internal class InventoryViewModel(
    application: Application,
    private val database: InventoryDatabase,
    private val preferences: SharedPreferences,
    private val cleanupPhoto: (String) -> Unit = {},
) : AndroidViewModel(application) {
    constructor(application: Application) : this(
        application,
        InventoryDatabase.open(application),
        application.getSharedPreferences("inventory", Context.MODE_PRIVATE),
        { path -> enqueuePhotoCleanup(application, path) },
    )

    private val repository = InventoryRepository(database)
    private val selectedSort = MutableStateFlow(
        InventorySort.entries.firstOrNull { it.name == preferences.getString("sort", null) }
            ?: InventorySort.NEWEST,
    )
    val sort = selectedSort.asStateFlow()
    private val selectedTheme = MutableStateFlow(
        InventoryTheme.entries.firstOrNull { it.name == preferences.getString("theme", null) }
            ?: InventoryTheme.SYSTEM,
    )
    val theme = selectedTheme.asStateFlow()
    val pieces: StateFlow<List<JewelleryWithMaterials>?> = repository.observeInventoryWithMaterials()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val materials = repository.observeMaterials()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    private val editableDraft = MutableStateFlow(JewelleryDraft())
    val draft = editableDraft.asStateFlow()
    private var originalDraft = JewelleryDraft()
    private var pendingPhoto: String? = null
    private val importingPhoto = MutableStateFlow(false)
    val photoImportInProgress = importingPhoto.asStateFlow()
    private val failedPhotoImport = MutableStateFlow(false)
    val photoImportFailed = failedPhotoImport.asStateFlow()

    fun sortBy(value: InventorySort) {
        selectedSort.value = value
        preferences.edit().putString("sort", value.name).apply()
    }

    fun selectTheme(value: InventoryTheme) {
        selectedTheme.value = value
        preferences.edit().putString("theme", value.name).apply()
    }

    fun startEditor(saved: JewelleryWithMaterials? = null) {
        discardDraft()
        originalDraft = saved?.let(::JewelleryDraft) ?: JewelleryDraft()
        editableDraft.value = originalDraft
        failedPhotoImport.value = false
    }

    fun changeDraft(transform: (JewelleryDraft) -> JewelleryDraft) {
        editableDraft.value = transform(editableDraft.value)
    }

    fun hasDraftChanges() = editableDraft.value != originalDraft

    fun acceptDraftPhoto(path: String) {
        discardDraft()
        failedPhotoImport.value = false
        pendingPhoto = path
        changeDraft { it.copy(photoPath = path) }
    }

    fun importGalleryPhoto(uri: Uri) {
        if (importingPhoto.value) return
        importingPhoto.value = true
        failedPhotoImport.value = false
        val context = getApplication<Application>()
        viewModelScope.launch {
            var staged: File? = null
            try {
                withContext(Dispatchers.IO) {
                    val directory = inventoryPhotoDirectory(context)
                    directory.mkdirs()
                    val file = File.createTempFile("gallery-", ".image", directory)
                    staged = file
                    val input = context.contentResolver.openInputStream(uri)
                        ?: throw IOException("The selected photo could not be opened")
                    input.use { source -> file.outputStream().use { source.copyTo(it) } }
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, _, _ ->
                        decoder.setTargetSize(1, 1)
                    }.recycle()
                }
                acceptDraftPhoto(checkNotNull(staged).absolutePath)
                staged = null
            } catch (failure: IOException) {
                Log.w("InventoryViewModel", "Could not import gallery photo", failure)
                failedPhotoImport.value = true
            } catch (failure: SecurityException) {
                Log.w("InventoryViewModel", "Selected gallery photo became unavailable", failure)
                failedPhotoImport.value = true
            } finally {
                staged?.delete()
                importingPhoto.value = false
            }
        }
    }

    fun discardDraft() {
        pendingPhoto?.let { File(it).delete() }
        pendingPhoto = null
    }

    suspend fun save(draft: JewelleryDraft): Long {
        val savedId = repository.saveJewellery(
            draft.id,
            draft.name,
            checkNotNull(draft.stock.toIntOrNull()),
            draft.materialIds,
            draft.photoPath,
        )
        pendingPhoto = null
        originalDraft.photoPath?.takeIf { it != draft.photoPath }?.let(cleanupPhoto)
        return savedId
    }

    suspend fun updateStock(id: Long, value: Int) = repository.updateStock(id, value)
    suspend fun delete(id: Long, photoPath: String?): Boolean {
        val deleted = repository.deleteJewellery(id)
        if (deleted) photoPath?.let(cleanupPhoto)
        return deleted
    }
    suspend fun addMaterial(name: String) = repository.addMaterial(name)
    suspend fun renameMaterial(id: Long, name: String) = repository.renameMaterial(id, name)

    override fun onCleared() {
        database.close()
    }
}
