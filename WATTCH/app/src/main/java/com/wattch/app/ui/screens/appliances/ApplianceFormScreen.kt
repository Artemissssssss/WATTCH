
package com.wattch.app.ui.screens.appliances

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wattch.app.model.ApplianceCategory
import com.wattch.app.model.ApplianceOwnership
import com.wattch.app.model.ApplianceSuggestion
import java.util.Locale

// Colors are unchanged.
private val FormPrimary = Color(0xFF16502E)
private val FormPrimaryDeep = Color(0xFF0F3D23)
private val FormSecondary = Color(0xFF2E8B34)
private val FormTertiaryContainer = Color(0xFFE3F1E1)
private val FormBackground = Color(0xFFF4F7F4)
private val FormSurface = Color(0xFFFFFFFF)
private val FormSurfaceVariant = Color(0xFFE8F0E9)
private val FormOutline = Color(0xFFE1E8E2)
private val FormSecondaryText = Color(0xFF5B6B61)
private val FormError = Color(0xFFC0392B)

private const val FORM_RATE_PER_KWH = 11.80

private val DisplayFont = FontFamily.SansSerif
private val BodyFont = FontFamily.SansSerif

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ApplianceFormScreen(
    onBack: () -> Unit,
    viewModel: ApplianceFormViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current

    LaunchedEffect(Unit) {
        viewModel.saved.collect {
            onBack()
        }
    }

    LaunchedEffect(state.isEdit, state.isLoading, state.name) {
        if (!state.isEdit && !state.isLoading && state.name.isBlank()) {
            viewModel.applySuggestion(
                ApplianceSuggestion(
                    name = "Electric Stand Fan",
                    category = ApplianceCategory.COOLING,
                    wattage = 65,
                    hoursPerDay = 10.0
                )
            )
            viewModel.onQuantityChange("1")
            viewModel.onDaysChange("30")
        }
    }

    val watts = state.wattage.toDoubleOrNull() ?: 0.0
    val quantity = state.quantity.toDoubleOrNull() ?: 0.0
    val hours = state.hours.toDoubleOrNull() ?: 0.0
    val days = state.days.toDoubleOrNull() ?: 0.0

    val monthlyKwh = watts * quantity * hours * days / 1000.0
    val monthlyCost = monthlyKwh * FORM_RATE_PER_KWH

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        FormTertiaryContainer.copy(alpha = 0.8f),
                        FormBackground,
                        FormBackground
                    )
                )
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 430.dp)
                .fillMaxWidth()
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 28.dp)
        ) {

            // HEADER
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 20.dp,
                        end = 20.dp,
                        top = 8.dp,
                        bottom = 16.dp
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(FormSurface)
                            .border(1.dp, FormOutline, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to appliances",
                            tint = FormPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (state.isEdit) "Edit appliance" else "Add appliance",
                        fontFamily = DisplayFont,
                        fontSize = 28.sp,
                        lineHeight = 34.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.6).sp,
                        color = FormPrimary,
                        modifier = Modifier.semantics { heading() }
                    )

                    Box(
                        modifier = Modifier
                            .width(32.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(FormSecondary)
                    )
                }
            }

            // MAIN CONTENT
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (state.isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = FormPrimary,
                            modifier = Modifier.semantics {
                                contentDescription = "Loading appliance"
                            }
                        )
                    }
                } else if (state.notFound) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(FormSurface)
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Appliance not found",
                            color = FormPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = "This appliance may have been removed.",
                            color = FormSecondaryText,
                            fontSize = 14.sp
                        )

                        Button(
                            onClick = onBack,
                            modifier = Modifier.heightIn(min = 48.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FormPrimary
                            )
                        ) {
                            Text("Go back")
                        }
                    }
                } else {

                    // QUICK FILL
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SectionHeading("Quick fill")

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(0.dp)
                        ) {
                            QuickFillChip(
                                label = "Stand Fan",
                                symbol = "fan",
                                selected = state.name == "Electric Stand Fan"
                            ) {
                                applyPreset(
                                    viewModel,
                                    "Electric Stand Fan",
                                    ApplianceCategory.COOLING,
                                    65,
                                    10.0
                                )
                            }

                            QuickFillChip(
                                label = "Laptop",
                                symbol = "laptop",
                                selected = state.name == "Laptop"
                            ) {
                                applyPreset(
                                    viewModel,
                                    "Laptop",
                                    ApplianceCategory.COMPUTING,
                                    65,
                                    8.0
                                )
                            }

                            QuickFillChip(
                                label = "Mini Fridge",
                                symbol = "fridge",
                                selected = state.name == "Mini Fridge"
                            ) {
                                applyPreset(
                                    viewModel,
                                    "Mini Fridge",
                                    ApplianceCategory.KITCHEN,
                                    100,
                                    8.0
                                )
                            }
                        }

                        Text(
                            text = "Typical values. Adjust to match your appliance label.",
                            fontFamily = BodyFont,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = FormSecondaryText
                        )
                    }

                    // FORM CARD
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(FormSurface)
                            .border(
                                1.dp,
                                FormOutline,
                                RoundedCornerShape(24.dp)
                            )
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {

                        // APPLIANCE NAME
                        LabeledField(
                            label = "Appliance name",
                            value = state.name,
                            onValueChange = viewModel::onNameChange,
                            placeholder = "Appliance name",
                            keyboardType = KeyboardType.Text,
                            capitalization = KeyboardCapitalization.Words,
                            error = state.nameError
                        )

                        // CATEGORY
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FieldLabel("Category")

                            FlowRow(
                                modifier = Modifier.selectableGroup(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(0.dp)
                            ) {
                                val categories = listOf(
                                    "Cooling" to ApplianceCategory.COOLING,
                                    "Kitchen" to ApplianceCategory.KITCHEN,
                                    "Electronics" to ApplianceCategory.COMPUTING,
                                    "Lighting" to ApplianceCategory.LIGHTING
                                )

                                categories.forEach { (label, category) ->
                                    CategoryChip(
                                        label = label,
                                        selected = state.category == category
                                    ) {
                                        viewModel.onCategoryChange(category)
                                    }
                                }
                            }

                            state.categoryError?.let { ErrorLabel(it) }
                        }

                        // OWNERSHIP
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FieldLabel("Appliance ownership")

                            Text(
                                text = if (state.isEdit) {
                                    "Ownership cannot be changed after an appliance is added."
                                } else {
                                    "Choose who this appliance belongs to."
                                },
                                fontFamily = BodyFont,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                color = FormSecondaryText
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                                    .selectableGroup(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OwnershipChip(
                                    label = "Shared",
                                    description = "Visible to all room members. Anyone can manage it.",
                                    selected = state.ownership == ApplianceOwnership.SHARED,
                                    enabled = !state.isEdit,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                ) {
                                    viewModel.onOwnershipChange(
                                        ApplianceOwnership.SHARED
                                    )
                                }

                                OwnershipChip(
                                    label = "Personal",
                                    description = "Visible to all, but only you can manage it.",
                                    selected = state.ownership == ApplianceOwnership.PERSONAL,
                                    enabled = !state.isEdit,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                ) {
                                    viewModel.onOwnershipChange(
                                        ApplianceOwnership.PERSONAL
                                    )
                                }
                            }

                            Text(
                                text = when (state.ownership) {
                                    ApplianceOwnership.SHARED ->
                                        if (state.isEdit) {
                                            "All room members can see, edit, and remove this appliance."
                                        } else {
                                            "This appliance will appear in the room list and can be managed by room members."
                                        }

                                    ApplianceOwnership.PERSONAL ->
                                        if (state.isEdit) {
                                            "All room members can see this appliance, but only you can edit or remove it."
                                        } else {
                                            "This appliance will appear in the room list, but only you can edit or remove it."
                                        }
                                },
                                fontFamily = BodyFont,
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                color = FormSecondaryText
                            )
                        }

                        // WATTAGE AND QUANTITY
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            LabeledField(
                                modifier = Modifier.weight(1f),
                                label = "Wattage (W)",
                                value = state.wattage,
                                onValueChange = viewModel::onWattageChange,
                                placeholder = "65",
                                keyboardType = KeyboardType.Number,
                                helper = "On the label",
                                error = state.wattageError
                            )

                            LabeledField(
                                modifier = Modifier.weight(1f),
                                label = "Quantity",
                                value = state.quantity,
                                onValueChange = viewModel::onQuantityChange,
                                placeholder = "1",
                                keyboardType = KeyboardType.Number,
                                error = state.quantityError
                            )
                        }

                        // HOURS AND DAYS
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            LabeledField(
                                modifier = Modifier.weight(1f),
                                label = "Hours per day",
                                value = state.hours,
                                onValueChange = viewModel::onHoursChange,
                                placeholder = "10",
                                keyboardType = KeyboardType.Decimal,
                                error = state.hoursError
                            )

                            LabeledField(
                                modifier = Modifier.weight(1f),
                                label = "Days per month",
                                value = state.days,
                                onValueChange = viewModel::onDaysChange,
                                placeholder = "30",
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done,
                                error = state.daysError
                            )
                        }

                        // LIVE MONTHLY ESTIMATE
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(FormSurfaceVariant.copy(alpha = 0.7f))
                                .padding(12.dp)
                                .semantics(mergeDescendants = true) {},
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Estimated monthly",
                                    fontFamily = BodyFont,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = FormSecondaryText
                                )

                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "%.1f kWh",
                                        monthlyKwh
                                    ),
                                    fontFamily = DisplayFont,
                                    fontSize = 16.sp,
                                    lineHeight = 22.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = FormPrimary
                                )
                            }

                            Text(
                                text = String.format(
                                    Locale.US,
                                    "₱%,.2f",
                                    monthlyCost
                                ),
                                fontFamily = DisplayFont,
                                fontSize = 20.sp,
                                lineHeight = 26.sp,
                                fontWeight = FontWeight.Bold,
                                color = FormPrimary,
                                textAlign = TextAlign.End
                            )
                        }
                    }

                    state.saveError?.let {
                        ErrorLabel(it)
                    }

                    // SAVE BUTTON
                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            viewModel.save()
                        },
                        enabled = !state.isSaving,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FormPrimary,
                            contentColor = Color.White,
                            disabledContainerColor = FormPrimary.copy(alpha = 0.6f)
                        ),
                        elevation = ButtonDefaults.buttonElevation(
                            defaultElevation = 2.dp
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp)
                    ) {
                        if (state.isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier
                                    .size(20.dp)
                                    .semantics {
                                        contentDescription = "Saving"
                                    },
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = if (state.isEdit) {
                                    "Save changes"
                                } else {
                                    "Save appliance"
                                },
                                fontFamily = BodyFont,
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun applyPreset(
    viewModel: ApplianceFormViewModel,
    name: String,
    category: ApplianceCategory,
    wattage: Int,
    hours: Double
) {
    viewModel.applySuggestion(
        ApplianceSuggestion(
            name = name,
            category = category,
            wattage = wattage,
            hoursPerDay = hours
        )
    )
    viewModel.onQuantityChange("1")
    viewModel.onDaysChange("30")
}

@Composable
private fun SectionHeading(text: String) {
    Row(
        modifier = Modifier.semantics { heading() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(16.dp)
                .clip(CircleShape)
                .background(FormSecondary)
        )

        Text(
            text = text,
            fontFamily = DisplayFont,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.2).sp,
            color = FormPrimary
        )
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(
        text = text,
        fontFamily = BodyFont,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        color = FormPrimary
    )
}

/** Label + field + optional helper + optional error, kept together. */
@Composable
private fun LabeledField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType,
    modifier: Modifier = Modifier,
    helper: String? = null,
    error: String? = null,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    imeAction: ImeAction = ImeAction.Next
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        FieldLabel(label)

        FormTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = placeholder,
            keyboardType = keyboardType,
            capitalization = capitalization,
            imeAction = imeAction,
            hasError = error != null,
            errorText = error
        )

        helper?.let {
            Text(
                text = it,
                fontFamily = BodyFont,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = FormSecondaryText
            )
        }

        error?.let { ErrorLabel(it) }
    }
}

@Composable
private fun FormTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    imeAction: ImeAction = ImeAction.Next,
    hasError: Boolean = false,
    errorText: String? = null
) {
    val focusManager = LocalFocusManager.current
    var focused by remember { mutableStateOf(false) }

    val borderColor = when {
        hasError -> FormError
        focused -> FormPrimary
        else -> FormOutline
    }

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            capitalization = capitalization,
            imeAction = imeAction
        ),
        keyboardActions = KeyboardActions(
            onNext = {
                focusManager.moveFocus(FocusDirection.Next)
            },
            onDone = {
                focusManager.clearFocus()
            }
        ),
        textStyle = TextStyle(
            fontFamily = BodyFont,
            fontSize = 14.sp,
            lineHeight = 21.sp,
            color = FormPrimary
        ),
        cursorBrush = Brush.verticalGradient(
            colors = listOf(FormPrimary, FormPrimary)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .onFocusChanged {
                focused = it.isFocused
            }
            .semantics {
                errorText?.let { error(it) }
            }
            .clip(RoundedCornerShape(8.dp))
            .background(FormBackground)
            .border(
                if (focused || hasError) 2.dp else 1.dp,
                borderColor,
                RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 12.dp),
        decorationBox = { innerTextField ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        fontFamily = BodyFont,
                        fontSize = 14.sp,
                        color = FormSecondaryText.copy(alpha = 0.65f)
                    )
                }
                innerTextField()
            }
        }
    )
}

@Composable
private fun OwnershipChip(
    label: String,
    description: String,
    selected: Boolean,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) FormTertiaryContainer else FormSurface
            )
            .border(
                1.dp,
                if (selected) FormPrimary else FormOutline,
                RoundedCornerShape(12.dp)
            )
            .selectable(
                selected = selected,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = onClick
            )
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            fontFamily = BodyFont,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = FormPrimary.copy(
                alpha = if (enabled) 1f else 0.7f
            )
        )

        Text(
            text = description,
            fontFamily = BodyFont,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            color = FormSecondaryText
        )
    }
}

@Composable
private fun QuickFillChip(
    label: String,
    symbol: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(36.dp)
            .clip(CircleShape)
            .background(if (selected) FormPrimary else FormSurface)
            .then(
                if (selected) Modifier
                else Modifier.border(1.dp, FormOutline, CircleShape)
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = when (symbol) {
                "fan" -> "✣"
                "laptop" -> "▣"
                else -> "▤"
            },
            color = if (selected) Color.White else FormPrimary,
            fontSize = 16.sp,
            modifier = Modifier.clearAndSetSemantics {}
        )

        Text(
            text = label,
            fontFamily = BodyFont,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
            color = if (selected) Color.White else FormPrimary
        )
    }
}

@Composable
private fun CategoryChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(36.dp)
            .clip(CircleShape)
            .background(
                if (selected) FormTertiaryContainer else FormSurface
            )
            .border(
                1.dp,
                if (selected) FormPrimary else FormOutline,
                CircleShape
            )
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick
            )
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = BodyFont,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
            color = FormPrimary
        )
    }
}

@Composable
private fun ErrorLabel(message: String) {
    Text(
        text = message,
        fontFamily = BodyFont,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = FormError
    )
}
