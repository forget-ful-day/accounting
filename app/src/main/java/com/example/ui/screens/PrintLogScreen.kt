package com.example.ui.screens

import android.Manifest
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.MainUiState
import com.example.ui.PrintFormState
import com.example.ui.components.PrintFormFields
import com.example.ui.components.rememberPhotoCaptureActions
import com.example.ui.theme.SloyThemeExtras
import com.example.util.Formatters
import com.example.util.OrderNotificationHelper
import java.io.File

@Composable
fun PrintLogScreen(
    uiState: MainUiState,
    initialOrderMode: Boolean = false,
    onConsumeInitialOrderMode: () -> Unit = {},
    createDirectPhotoFile: () -> File,
    onLoadBitmapForCrop: (Uri, (Bitmap?) -> Unit) -> Unit,
    onSaveCroppedBitmap: (Bitmap, (String?) -> Unit) -> Unit,
    onDeleteUnsavedPhoto: (String?) -> Unit,
    onAddRecord: (PrintFormState, () -> Unit) -> Unit,
    onOpenPlasticClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val workshopColors = SloyThemeExtras.colors
    var form by remember { mutableStateOf(PrintFormState(isOrder = initialOrderMode)) }

    LaunchedEffect(initialOrderMode) {
        if (initialOrderMode) {
            form = form.copy(isOrder = true, gramsErrorRes = null, photoErrorRes = null)
            onConsumeInitialOrderMode()
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ -> }

    val handleSavedPhoto = { savedPath: String? ->
        if (savedPath != null) {
            val previous = form.photoPath
            if (!previous.isNullOrBlank()) {
                onDeleteUnsavedPhoto(previous)
            }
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
        onPhotoReady = handleSavedPhoto,
        onCameraError = { errRes ->
            form = form.copy(isSavingPhoto = false, photoErrorRes = errRes)
        },
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag("print_log_screen"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Core wireframe form sits immediately under the centered «Слой» top bar
            item(key = "add_form") {
                PrintFormFields(
                    form = form,
                    settings = uiState.settings,
                    customers = uiState.customers,
                    existingTags = uiState.allExistingTags,
                    onFormChange = { form = it },
                    onTakePhotoClick = { photoActions.launchCamera() },
                    onPickGalleryClick = { photoActions.launchGallery() },
                    onRemovePhotoClick = {
                        onDeleteUnsavedPhoto(form.photoPath)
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
                        if (
                            form.isOrder &&
                            uiState.settings.orderRemindersEnabled &&
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !OrderNotificationHelper.hasNotificationPermission(context)
                        ) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        val currentForm = form
                        onAddRecord(currentForm) {
                            form = PrintFormState(
                                printDateMillis = Formatters.todayLocalStartMillis(),
                                dueDateMillis = Formatters.todayLocalStartMillis(),
                            )
                        }
                    },
                    saveButtonText = stringResource(
                        if (form.isOrder) R.string.action_save_order else R.string.action_save
                    ),
                    testTagPrefix = "add",
                    secondaryAction = if (
                        form.modelName.isNotBlank() ||
                        form.gramsText.isNotBlank() ||
                        form.supportGramsText.isNotBlank() ||
                        form.customerName.isNotBlank() ||
                        form.prepaymentText.isNotBlank() ||
                        form.agreedPriceText.isNotBlank() ||
                        form.note.isNotBlank() ||
                        form.tagsText.isNotBlank() ||
                        form.quantity > 1 ||
                        form.photoPath != null ||
                        form.isOrder ||
                        form.isPersonal ||
                        form.isFailed
                    ) {
                        {
                            TextButton(
                                onClick = {
                                    onDeleteUnsavedPhoto(form.photoPath)
                                    form = PrintFormState()
                                },
                                modifier = Modifier
                                    .heightIn(min = 52.dp)
                                    .testTag("add_reset_button"),
                            ) {
                                Text(stringResource(R.string.action_reset))
                            }
                        }
                    } else null,
                )
            }

            // Twice-a-week reminder banner placed below the core form so first viewport matches sketch
            if (uiState.isWeighInDue) {
                item(key = "weigh_in_banner") {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = workshopColors.warningContainer,
                        ),
                        border = BorderStroke(1.dp, workshopColors.warning.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("weigh_in_due_banner"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(workshopColors.warning),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Scale,
                                    contentDescription = null,
                                    tint = workshopColors.onWarning,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.plastic_banner_due_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = workshopColors.onWarningContainer,
                                )
                                Text(
                                    text = if (uiState.daysSinceLastWeighIn != null) {
                                        stringResource(
                                            R.string.plastic_banner_due_desc,
                                            uiState.daysSinceLastWeighIn,
                                        )
                                    } else {
                                        stringResource(
                                            R.string.plastic_banner_first_desc,
                                            Formatters.formatGrams(uiState.settings.spoolTareGrams, uiState.settings.weightUnit),
                                            Formatters.formatGrams(uiState.settings.wasteBinTareGrams, uiState.settings.weightUnit),
                                        )
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = workshopColors.onWarningContainer.copy(alpha = 0.9f),
                                )
                            }
                            FilledTonalButton(
                                onClick = onOpenPlasticClick,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("weigh_in_banner_button"),
                            ) {
                                Text(stringResource(R.string.plastic_banner_action))
                            }
                        }
                    }
                }
            }

            item(key = "bottom_spacer") {
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
