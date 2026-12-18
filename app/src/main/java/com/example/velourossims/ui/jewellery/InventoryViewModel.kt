package com.example.velourossims.ui.jewellery

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.velourossims.data.InventoryPreferences
import com.example.velourossims.data.photos.InventoryPhotoStorage
import com.example.velourossims.data.room.InventoryDatabase
import com.example.velourossims.data.room.InventoryRepository
import com.example.velourossims.data.room.JewelleryWithMaterials
import com.example.velourossims.ui.inventory.InventorySort
import com.example.velourossims.ui.settings.InventoryTheme
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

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
    private val repository: InventoryRepository,
    private val preferences: InventoryPreferences,
    private val photos: InventoryPhotoStorage,
) : AndroidViewModel(application) {
    constructor(application: Application) : this(
        application,
        InventoryRepository(InventoryDatabase.open(application)),
        InventoryPreferences(application),
        InventoryPhotoStorage(application),
    )

    private val selectedSort = MutableStateFlow(
        InventorySort.entries.firstOrNull { it.name == preferences.readSort() }
            ?: InventorySort.NEWEST,
    )
    val sort = selectedSort.asStateFlow()
    private val selectedTheme = MutableStateFlow(
        InventoryTheme.entries.firstOrNull { it.name == preferences.readTheme() }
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
        preferences.saveSort(value.name)
    }

    fun selectTheme(value: InventoryTheme) {
        selectedTheme.value = value
        preferences.saveTheme(value.name)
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
        viewModelScope.launch {
            try {
                acceptDraftPhoto(photos.importGalleryPhoto(uri))
            } catch (failure: IOException) {
                Log.w("InventoryViewModel", "Could not import gallery photo", failure)
                failedPhotoImport.value = true
            } catch (failure: SecurityException) {
                Log.w("InventoryViewModel", "Selected gallery photo became unavailable", failure)
                failedPhotoImport.value = true
            } finally {
                importingPhoto.value = false
            }
        }
    }

    fun createCameraPhoto() = photos.createCaptureFile()

    fun discardPhoto(path: String) = photos.discardPhoto(path)

    suspend fun loadPhoto(path: String) = photos.loadPhoto(path)

    fun discardDraft() {
        pendingPhoto?.let(photos::discardPhoto)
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
        originalDraft.photoPath?.takeIf { it != draft.photoPath }?.let(photos::cleanUpSavedPhoto)
        return savedId
    }

    suspend fun updateStock(id: Long, value: Int) = repository.updateStock(id, value)
    suspend fun delete(id: Long, photoPath: String?): Boolean {
        val deleted = repository.deleteJewellery(id)
        if (deleted) photoPath?.let(photos::cleanUpSavedPhoto)
        return deleted
    }
    suspend fun saveMaterial(id: Long?, name: String): Boolean =
        if (id == null) repository.addMaterial(name) != null else repository.renameMaterial(id, name)

    override fun onCleared() {
        repository.close()
    }
}
