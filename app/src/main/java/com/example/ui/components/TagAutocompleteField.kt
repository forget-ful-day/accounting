package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.R

internal fun normalizeTagsText(raw: String): String =
    raw.split(',', ';')
        .map { it.trim().removePrefix("#") }
        .filter { it.isNotEmpty() }
        .distinctBy { it.lowercase() }
        .joinToString(", ")

@Composable
fun TagAutocompleteField(
    tagsText: String,
    existingTags: List<String>,
    onTagsTextChange: (String) -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier,
) {
    var fieldValue by remember {
        mutableStateOf(
            TextFieldValue(
                text = tagsText,
                selection = TextRange(tagsText.length),
            )
        )
    }

    LaunchedEffect(tagsText) {
        if (fieldValue.text != tagsText) {
            fieldValue = TextFieldValue(
                text = tagsText,
                selection = TextRange(tagsText.length),
            )
        }
    }

    val lastSeparatorIndex = maxOf(tagsText.lastIndexOf(','), tagsText.lastIndexOf(';'))
    val committedTags = remember(tagsText, lastSeparatorIndex) {
        val prefix = if (lastSeparatorIndex >= 0) tagsText.substring(0, lastSeparatorIndex) else ""
        prefix.split(',', ';')
            .map { it.trim().removePrefix("#") }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
    }
    val committedLowerSet = remember(committedTags) {
        committedTags.mapTo(mutableSetOf()) { it.lowercase() }
    }
    val activeQuery = remember(tagsText, lastSeparatorIndex) {
        val rawActive = if (lastSeparatorIndex >= 0) tagsText.substring(lastSeparatorIndex + 1) else tagsText
        rawActive.trim().removePrefix("#")
    }

    val unusedTags = remember(existingTags, committedLowerSet) {
        existingTags
            .map { it.trim().removePrefix("#") }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .filter { it.lowercase() !in committedLowerSet }
    }

    val prefixMatches = remember(unusedTags, activeQuery) {
        if (activeQuery.isEmpty()) {
            emptyList()
        } else {
            unusedTags
                .filter { it.startsWith(activeQuery, ignoreCase = true) }
                .sortedWith(
                    compareByDescending<String> { it.equals(activeQuery, ignoreCase = true) }
                        .thenBy { it.length }
                        .thenBy { it.lowercase() }
                )
        }
    }

    val selectTag: (String) -> Unit = { chosenTag ->
        val cleanChosen = chosenTag.trim().removePrefix("#")
        val updatedTags = committedTags + cleanChosen
        val nextText = updatedTags.joinToString(", ") + ", "
        fieldValue = TextFieldValue(
            text = nextText,
            selection = TextRange(nextText.length),
        )
        onTagsTextChange(nextText)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = fieldValue,
            onValueChange = { next ->
                fieldValue = next
                if (next.text != tagsText) {
                    onTagsTextChange(next.text)
                }
            },
            label = { Text(stringResource(R.string.label_tags)) },
            placeholder = { Text(stringResource(R.string.hint_tags)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.LocalOffer,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            },
            trailingIcon = if (tagsText.isNotEmpty()) {
                {
                    IconButton(
                        onClick = {
                            fieldValue = TextFieldValue("", TextRange(0))
                            onTagsTextChange("")
                        },
                        modifier = Modifier.testTag("${testTagPrefix}_tags_clear_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_clear_tags),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            } else {
                null
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                imeAction = ImeAction.Done,
            ),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("${testTagPrefix}_tags_input"),
        )

        // Inline prefix-matched suggestions dropdown when the user starts typing a tag
        AnimatedVisibility(
            visible = activeQuery.isNotEmpty(),
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            if (prefixMatches.isNotEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("${testTagPrefix}_tags_suggestions_box"),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        prefixMatches.take(6).forEachIndexed { index, tag ->
                            val selectCd = stringResource(R.string.cd_select_tag, tag)
                            val matchLen = activeQuery.length.coerceAtMost(tag.length)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable { selectTag(tag) }
                                    .semantics { contentDescription = selectCd }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                    .testTag("${testTagPrefix}_tag_suggestion_$tag"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalOffer,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = buildAnnotatedString {
                                        withStyle(
                                            SpanStyle(
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        ) {
                                            append("#")
                                            append(tag.substring(0, matchLen))
                                        }
                                        withStyle(
                                            SpanStyle(
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontWeight = FontWeight.Normal,
                                            )
                                        ) {
                                            append(tag.substring(matchLen))
                                        }
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            if (index < prefixMatches.take(6).lastIndex) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                )
                            }
                        }
                    }
                }
            } else {
                Text(
                    text = stringResource(R.string.tags_new_hint, activeQuery),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .testTag("${testTagPrefix}_tags_new_hint"),
                )
            }
        }

        // Quick-pick chips from all remaining existing tags when not currently typing a prefix
        if (activeQuery.isEmpty() && unusedTags.isNotEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.tags_existing_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("${testTagPrefix}_tags_existing_row"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    unusedTags.take(20).forEach { tag ->
                        SuggestionChip(
                            onClick = { selectTag(tag) },
                            label = { Text("#$tag") },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("${testTagPrefix}_tag_chip_$tag"),
                        )
                    }
                }
            }
        }
    }
}
