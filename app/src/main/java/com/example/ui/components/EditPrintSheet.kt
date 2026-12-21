package com.example.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppSettings
import com.example.data.CustomerEntity
import com.example.data.PrintRecordEntity
import com.example.ui.PrintFormState
import com.example.util.Formatters
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditPrintSheet(
    record: PrintRecordEntity,
    settings: AppSettings,
    customers: List<CustomerEntity> = emptyList(),
    existingTags: List<String> = emptyList(),
    createDirectPhotoFile: () -> File,
    onLoadBitmapForCrop: (Uri, (Bitmap?) -> Unit) -> Unit,
    onSaveCroppedBitmap: (Bitmap, (String?) -> Unit) -> Unit,
    onDeleteUnsavedPhoto: (String?) -> Unit,
    onSave: (PrintFormState) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showDeleteDialog by remember { mutableStateOf(false) }

    var form by remember(record.id) {
        mutableStateOf(
            PrintFormState(
                modelName = record.modelName,
                gramsText = if (record.totalGrams > 0.0) Formatters.formatInputNumber(record.totalGrams) else "",
                supportGramsText = if (record.supportGrams > 0.0) Formatters.formatInputNumber(record.supportGrams) else "",
                isFailed = record.isFailed,
                quantity = record.safeQuantity,
                printDateMillis = record.printDateMillis,
                photoPath = record.photoPath,
                note = record.note,
                tagsText = record.tags,
                isOrder = record.isOrder,
                isPersonal = record.isPersonal,
                orderStatus = record.parsedOrderStatus,
                dueDateMillis = record.dueDateMillis ?: Formatters.todayLocalStartMillis(),
                customerName = record.customerName,
                prepaymentText = if (record.prepayment > 0.0) Formatters.formatInputNumber(record.prepayment) else "",
                agreedPriceText = if (record.agreedPrice > 0.0) Formatters.formatInputNumber(record.agreedPrice) else "",
            )
        )
    }
    var savedSubmitted by remember(record.id) { mutableStateOf(false) }
    var unsavedDraftPhoto by remember(record.id) { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            if (!savedSubmitted && unsavedDraftPhoto != null && unsavedDraftPhoto != record.photoPath) {
                onDeleteUnsavedPhoto(unsavedDraftPhoto)
            }
        }
    }

    val handleNewPhotoSaved = { savedPath: String? ->
        if (savedPath != null) {
            if (unsavedDraftPhoto != null && unsavedDraftPhoto != record.photoPath) {
                onDeleteUnsavedPhoto(unsavedDraftPhoto)
            }
            unsavedDraftPhoto = savedPath
            form = form.copy(photoPath = savedPath, isSavingPhoto = false, photoErrorRes = null)
        } else {
            form = form.copy(isSavingPhoto = false, photoErrorRes = R.string.error_photo_save_failed)
        }
    }

    val photoActions = rememberPhotoCaptureActions(
        createDirectPhotoFile = createDirectPhotoFile,
        onLoadBitmapForCrop = { uri, cb ->
            form = form.copy(isSavingPhoto = true, photoErrorRes = null)
            onLoadBitmapForCrop(uri) { bmp ->
                form = form.copy(isSavingPhoto = false)
                cb(bmp)
            }
        },
        onSaveCroppedBitmap = { bitmap, cb ->
            form = form.copy(isSavingPhoto = true, photoErrorRes = null)
            onSaveCroppedBitmap(bitmap, cb)
        },
        onPhotoReady = handleNewPhotoSaved,
        onCameraError = { errRes ->
            form = form.copy(isSavingPhoto = false, photoErrorRes = errRes)
        },
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.sheet_edit_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_edit_sheet_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_sheet),
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            PrintFormFields(
                form = form,
                settings = settings,
                customers = customers,
                existingTags = existingTags,
                onFormChange = { form = it },
                onTakePhotoClick = { photoActions.launchCamera() },
                onPickGalleryClick = { photoActions.launchGallery() },
                onRemovePhotoClick = {
                    val current = form.photoPath
                    if (current != null && current == unsavedDraftPhoto && current != record.photoPath) {
                        onDeleteUnsavedPhoto(current)
                        unsavedDraftPhoto = null
                    }
                    form = form.copy(photoPath = null)
                },
                onSaveClick = {
                    val nameError = if (form.modelName.trim().isEmpty()) {
                        R.string.error_name_required
                    } else null
                    val gramsError = if (form.isOrder) {
                        null
                    } else {
                        val parsedGrams = Formatters.parseDecimalInput(form.gramsText)
                        if (parsedGrams == null || parsedGrams <= 0.0) {
                            R.string.error_grams_invalid
                        } else null
                    }
                    val prepaymentError = if (form.isOrder && form.prepaymentText.isNotBlank()) {
                        val parsedPrep = Formatters.parseDecimalInput(form.prepaymentText)
                        if (parsedPrep == null || parsedPrep < 0.0) {
                            R.string.error_prepayment_invalid
                        } else null
                    } else null
                    if (nameError != null || gramsError != null || prepaymentError != null) {
                        form = form.copy(
                            nameErrorRes = nameError,
                            gramsErrorRes = gramsError,
                            prepaymentErrorRes = prepaymentError,
                        )
                        return@PrintFormFields
                    }
                    savedSubmitted = true
                    onSave(form)
                },
                saveButtonText = stringResource(R.string.action_save_changes),
                testTagPrefix = "edit",
                secondaryAction = {
                    OutlinedButton(
                        onClick = { showDeleteDialog = true },
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                        modifier = Modifier
                            .heightIn(min = 52.dp)
                            .testTag("edit_delete_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_delete_record),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                },
            )
        }
    }

    if (showDeleteDialog) {
        DeleteConfirmationDialog(
            modelName = record.modelName,
            quantity = record.safeQuantity,
            onConfirm = {
                showDeleteDialog = false
                savedSubmitted = true
                onDelete()
            },
            onDismiss = { showDeleteDialog = false },
        )
    }
}
