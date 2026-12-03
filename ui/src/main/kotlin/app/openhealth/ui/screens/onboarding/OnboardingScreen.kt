package app.openhealth.ui.screens.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import app.openhealth.core.formula.ActivityLevel
import app.openhealth.core.formula.SexAtBirth
import app.openhealth.core.preferences.DietaryPattern
import app.openhealth.core.preferences.Equipment
import app.openhealth.core.preferences.ModulePreset
import app.openhealth.core.preferences.ProfileGoal
import app.openhealth.core.preferences.TrainingExperience
import app.openhealth.core.preferences.UnitSystem
import app.openhealth.ui.R
import app.openhealth.ui.components.OhButton
import app.openhealth.ui.components.OhButtonSize
import app.openhealth.ui.components.OhButtonVariant
import app.openhealth.ui.components.OhChip
import app.openhealth.ui.components.OhChipStrip
import app.openhealth.ui.components.OhIconButton
import app.openhealth.ui.components.OhInsetGroup
import app.openhealth.ui.components.OhRow
import app.openhealth.ui.components.rememberInteraction
import app.openhealth.ui.components.OhSwitch
import app.openhealth.ui.components.OhTextField
import app.openhealth.ui.icons.OhIcon
import app.openhealth.ui.icons.OhIcons
import app.openhealth.ui.screens.common.OhProgressLine
import app.openhealth.ui.screens.common.CalendarSheet
import app.openhealth.ui.screens.common.hourOf
import app.openhealth.ui.screens.common.observedLocale
import app.openhealth.ui.theme.OhTheme
import app.openhealth.ui.theme.OhWeight
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * The onboarding flow of `pr.md` §6.1. One question per screen, a quiet Skip that is
 * always visible, a 3 dp accent progress line (no dots, no percentages), and units and
 * locale pre-detected. Required tier-1 answers cannot be skipped; tapping Skip there
 * states why instead of advancing.
 */
@Composable
fun OnboardingScreen(
    step: OnboardingStep,
    answers: OnboardingAnswers,
    issue: OnboardingIssue?,
    ageBlocked: Boolean,
    weightLossAllowed: Boolean,
    saving: Boolean = false,
    onChange: (OnboardingAnswers) -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (ageBlocked) {
        AgeBlockedScreen(onBack = onBack, modifier = modifier)
        return
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(OhTheme.colors.bg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .imePadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = OhTheme.space.s7)
                .height(OhTheme.dims.touchTarget)
                .padding(horizontal = OhTheme.space.s6),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (step != OnboardingStep.Welcome) {
                OhIconButton(
                    icon = OhIcons.chevronLeft,
                    contentDescription = stringResource(R.string.oh_back),
                    onClick = onBack,
                )
            } else {
                Spacer(Modifier.width(OhTheme.dims.iconButton))
            }
            Spacer(Modifier.weight(1f))
            if (step != OnboardingStep.Welcome && step != OnboardingStep.Finish) {
                OhButton(
                    text = stringResource(R.string.onb_skip),
                    onClick = onSkip,
                    variant = OhButtonVariant.Quiet,
                    size = OhButtonSize.ExtraSmall,
                )
            }
        }
        OhProgressLine(fraction = step.progress())
        val motion = OhTheme.motion
        val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        AnimatedContent(
            targetState = step,
            modifier = Modifier.weight(1f),
            transitionSpec = {
                // Forward slides in from the inline end, back from the inline start; the
                // page that leaves drifts a third of the width the other way and fades.
                val forward = targetState.ordinal >= initialState.ordinal
                val sign = (if (forward) 1 else -1) * (if (rtl) -1 else 1)
                val spec = tween<IntOffset>(motion.duration(motion.pagePush), easing = motion.ease)
                val fade = tween<Float>(motion.duration(motion.pagePush), easing = motion.ease)
                (
                    slideInHorizontally(spec) { it * sign / STEP_DRIFT } + fadeIn(fade)
                    ).togetherWith(
                    slideOutHorizontally(spec) { -it * sign / STEP_DRIFT } + fadeOut(fade),
                )
            },
            label = "onboardingStep",
        ) { shown ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = OhTheme.space.s6)
                    .padding(bottom = OhTheme.dims.screenBottomReserve),
            ) {
                Spacer(Modifier.height(OhTheme.space.s7))
                when (shown) {
                    OnboardingStep.Welcome -> Welcome(onNext = onNext)
                    OnboardingStep.Name -> NameStep(answers, onChange, issue)
                    OnboardingStep.BirthDate -> BirthDateStep(answers, onChange, issue)
                    OnboardingStep.Sex -> SexStep(answers, onChange)
                    OnboardingStep.Height -> MeasureStep(
                        title = stringResource(R.string.onb_height_title),
                        subtitle = null,
                        value = answers.height,
                        unit = if (answers.units == UnitSystem.IMPERIAL) {
                            stringResource(R.string.unit_inches)
                        } else {
                            stringResource(R.string.unit_cm)
                        },
                        onChange = { onChange(answers.copy(height = it)) },
                        issue = issue,
                        header = true,
                    )
                    OnboardingStep.Weight -> MeasureStep(
                        title = stringResource(R.string.onb_weight_title),
                        subtitle = null,
                        value = answers.weight,
                        unit = if (answers.units == UnitSystem.IMPERIAL) {
                            stringResource(R.string.unit_pounds)
                        } else {
                            stringResource(R.string.unit_kg)
                        },
                        onChange = { onChange(answers.copy(weight = it)) },
                        issue = issue,
                        header = true,
                    )
                    OnboardingStep.Units -> UnitsStep(answers, onChange)
                    OnboardingStep.Goal -> GoalStep(answers, onChange, weightLossAllowed)
                    OnboardingStep.WeightNeutral -> WeightNeutralStep(answers, onChange)
                    OnboardingStep.TierTwoIntro -> TierIntro(
                        title = stringResource(R.string.onb_tier_two_title),
                        body = stringResource(R.string.onb_tier_two_body),
                    )
                    OnboardingStep.Activity -> ActivityStep(answers, onChange)
                    OnboardingStep.Experience -> ExperienceStep(answers, onChange)
                    OnboardingStep.Equipment -> EquipmentStep(answers, onChange)
                    OnboardingStep.Diet -> DietStep(answers, onChange)
                    OnboardingStep.Allergies -> TextStep(
                        title = stringResource(R.string.onb_allergies_title),
                        subtitle = null,
                        value = answers.allergies,
                        onChange = { onChange(answers.copy(allergies = it)) },
                    )
                    OnboardingStep.Sleep -> SleepStep(answers, onChange)
                    OnboardingStep.Modules -> ModulesStep(answers, onChange)
                    OnboardingStep.TierThreeIntro -> TierIntro(
                        title = stringResource(R.string.onb_tier_three_title),
                        body = stringResource(R.string.onb_tier_three_body),
                    )
                    OnboardingStep.BodyFat -> BodyFatStep(answers, onChange, issue)
                    OnboardingStep.RestingHeartRate -> MeasureStep(
                        title = stringResource(R.string.onb_rhr_title),
                        subtitle = null,
                        value = answers.restingHeartRate,
                        unit = stringResource(R.string.unit_bpm),
                        onChange = { onChange(answers.copy(restingHeartRate = it)) },
                        issue = issue,
                        header = true,
                    )
                    OnboardingStep.BloodPressure -> BloodPressureStep(answers, onChange, issue)
                    OnboardingStep.Measurements -> MeasurementsStep(answers, onChange, issue)
                    OnboardingStep.Injuries -> TextStep(
                        title = stringResource(R.string.onb_injuries_title),
                        subtitle = null,
                        value = answers.injuries,
                        onChange = { onChange(answers.copy(injuries = it)) },
                        multiline = true,
                    )
                    OnboardingStep.Medications -> TextStep(
                        title = stringResource(R.string.onb_medications_title),
                        subtitle = null,
                        value = answers.medications,
                        onChange = { onChange(answers.copy(medications = it)) },
                        multiline = true,
                    )
                    OnboardingStep.Cycle -> CycleStep(answers, onChange)
                    OnboardingStep.GoalWeight -> GoalWeightStep(answers, onChange, issue)
                    OnboardingStep.Finish -> FinishStep()
                }
                if (issue == OnboardingIssue.REQUIRED || issue == OnboardingIssue.GOAL_REQUIRED) {
                    Spacer(Modifier.height(OhTheme.space.s5))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OhIcon(
                            icon = OhIcons.warning,
                            contentDescription = null,
                            size = OhTheme.dims.glyphInline,
                            tint = OhTheme.colors.redInk,
                        )
                        Spacer(Modifier.width(OhTheme.space.s1))
                        Text(
                            text = stringResource(
                                if (issue == OnboardingIssue.GOAL_REQUIRED) {
                                    R.string.onb_goal_required
                                } else {
                                    R.string.onb_required
                                },
                            ),
                            style = OhTheme.type.footnote,
                            color = OhTheme.colors.redInk,
                            modifier = Modifier.semantics {
                                liveRegion = androidx.compose.ui.semantics.LiveRegionMode.Polite
                            },
                        )
                    }
                }
                Spacer(Modifier.height(OhTheme.space.s8))
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = OhTheme.space.s6, vertical = OhTheme.space.s5),
        ) {
            if (step != OnboardingStep.Welcome) {
                OhButton(
                    text = if (step == OnboardingStep.Finish) {
                        stringResource(R.string.onb_finish_action)
                    } else {
                        stringResource(R.string.onb_continue)
                    },
                    onClick = onNext,
                    enabled = !saving,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (step == OnboardingStep.TierTwoIntro || step == OnboardingStep.TierThreeIntro) {
                Spacer(Modifier.height(OhTheme.space.s2))
                OhButton(
                    text = stringResource(R.string.onb_fill_later),
                    onClick = onSkip,
                    variant = OhButtonVariant.Quiet,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun Welcome(onNext: () -> Unit) {
    QuestionHeader(
        title = stringResource(R.string.onb_welcome_title),
        body = stringResource(R.string.onb_welcome_body),
    )
    Spacer(Modifier.height(OhTheme.space.s7))
    OhButton(
        text = stringResource(R.string.onb_start),
        onClick = onNext,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(OhTheme.space.s7))
    Text(
        text = stringResource(R.string.onb_welcome_disclaimer),
        style = OhTheme.type.footnote,
        color = OhTheme.colors.label2,
    )
}

@Composable
private fun NameStep(
    answers: OnboardingAnswers,
    onChange: (OnboardingAnswers) -> Unit,
    issue: OnboardingIssue?,
) {
    QuestionHeader(
        title = stringResource(R.string.onb_name_title),
    )
    Spacer(Modifier.height(OhTheme.space.s7))
    OhTextField(
        value = answers.name,
        onValueChange = { onChange(answers.copy(name = it)) },
        placeholder = stringResource(R.string.onb_name_placeholder),
        contentDescription = stringResource(R.string.onb_name_title),
        error = if (issue == OnboardingIssue.NAME_REQUIRED) {
            stringResource(R.string.onb_name_required)
        } else {
            null
        },
    )
}

@Composable
private fun BirthDateStep(
    answers: OnboardingAnswers,
    onChange: (OnboardingAnswers) -> Unit,
    issue: OnboardingIssue?,
) {
    val locale = observedLocale()
    var open by remember { mutableStateOf(false) }
    val today = remember { LocalDate.now() }
    val picked = remember(answers.birthDate) {
        runCatching { LocalDate.parse(answers.birthDate) }.getOrNull()
    }
    QuestionHeader(
        title = stringResource(R.string.onb_birth_title),
    )
    Spacer(Modifier.height(OhTheme.space.s7))
    OhInsetGroup {
        OhRow(
            title = picked?.format(
                DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale),
            ) ?: stringResource(R.string.onb_birth_choose),
            showChevron = true,
            onClick = { open = true },
        )
    }
    val error = when (issue) {
        OnboardingIssue.DATE_INVALID -> stringResource(R.string.onb_birth_choose)
        OnboardingIssue.DATE_UNDER_SIXTEEN -> stringResource(R.string.onb_birth_under_sixteen)
        else -> null
    }
    if (error != null) {
        Spacer(Modifier.height(OhTheme.space.s2))
        Text(
            text = error,
            style = OhTheme.type.footnote,
            color = OhTheme.colors.redInk,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
    CalendarSheet(
        visible = open,
        title = stringResource(R.string.onb_birth_sheet_title),
        selected = picked,
        min = today.minusYears(MAX_AGE_YEARS),
        max = today,
        startAt = today.minusYears(DEFAULT_AGE_YEARS),
        onPick = {
            onChange(answers.copy(birthDate = it.toString()))
            open = false
        },
        onDismiss = { open = false },
    )
}

@Composable
private fun SexStep(answers: OnboardingAnswers, onChange: (OnboardingAnswers) -> Unit) {
    QuestionHeader(
        title = stringResource(R.string.onb_sex_title),
    )
    Spacer(Modifier.height(OhTheme.space.s7))
    ChoiceGroup(
        choices = listOf(
            Choice("female", stringResource(R.string.onb_sex_female), null),
            Choice("male", stringResource(R.string.onb_sex_male), null),
            Choice("unspecified", stringResource(R.string.onb_sex_not_saying), null),
        ),
        selectedKey = when {
            answers.preferNotToSay -> "unspecified"
            answers.sexAtBirth == SexAtBirth.FEMALE -> "female"
            answers.sexAtBirth == SexAtBirth.MALE -> "male"
            else -> null
        },
        onSelect = { key ->
            onChange(
                when (key) {
                    "female" -> answers.copy(
                        sexAtBirth = SexAtBirth.FEMALE,
                        preferNotToSay = false,
                    )
                    "male" -> answers.copy(sexAtBirth = SexAtBirth.MALE, preferNotToSay = false)
                    else -> answers.copy(sexAtBirth = null, preferNotToSay = true)
                },
            )
        },
    )
}

@Composable
private fun UnitsStep(answers: OnboardingAnswers, onChange: (OnboardingAnswers) -> Unit) {
    QuestionHeader(
        title = stringResource(R.string.onb_units_title),
    )
    Spacer(Modifier.height(OhTheme.space.s7))
    ChoiceGroup(
        choices = listOf(
            Choice(
                UnitSystem.METRIC.key,
                stringResource(R.string.onb_units_metric),
                stringResource(R.string.onb_units_metric_body),
            ),
            Choice(
                UnitSystem.IMPERIAL.key,
                stringResource(R.string.onb_units_imperial),
                stringResource(R.string.onb_units_imperial_body),
            ),
        ),
        selectedKey = answers.units.key,
        onSelect = { key ->
            UnitSystem.fromKey(key)?.let { onChange(answers.copy(units = it)) }
        },
    )
}

@Composable
private fun GoalStep(
    answers: OnboardingAnswers,
    onChange: (OnboardingAnswers) -> Unit,
    weightLossAllowed: Boolean,
) {
    QuestionHeader(
        title = stringResource(R.string.onb_goal_title),
    )
    Spacer(Modifier.height(OhTheme.space.s7))
    val goals = ProfileGoal.entries.filterNot { it == ProfileGoal.LOSE_FAT && !weightLossAllowed }
    ChoiceGroup(
        choices = goals.map { Choice(it.key, it.label(), null) },
        selectedKey = answers.goal?.key,
        onSelect = { key -> ProfileGoal.fromKey(key)?.let { onChange(answers.copy(goal = it)) } },
    )
    if (!weightLossAllowed) {
        Spacer(Modifier.height(OhTheme.space.s5))
        Text(
            text = stringResource(R.string.onb_goal_under_eighteen),
            style = OhTheme.type.footnote,
            color = OhTheme.colors.label2,
        )
    }
}

@Composable
private fun WeightNeutralStep(answers: OnboardingAnswers, onChange: (OnboardingAnswers) -> Unit) {
    QuestionHeader(
        title = stringResource(R.string.onb_weight_neutral_title),
        body = stringResource(R.string.onb_weight_neutral_body),
    )
    Spacer(Modifier.height(OhTheme.space.s7))
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.onb_weight_neutral_switch),
            style = OhTheme.type.body,
            color = OhTheme.colors.label,
            modifier = Modifier.weight(1f),
        )
        OhSwitch(
            checked = answers.weightNeutral,
            onCheckedChange = { onChange(answers.copy(weightNeutral = it)) },
            contentDescription = stringResource(R.string.onb_weight_neutral_switch),
        )
    }
}

@Composable
private fun TierIntro(title: String, body: String) {
    QuestionHeader(title = title, body = body)
}

@Composable
private fun ActivityStep(answers: OnboardingAnswers, onChange: (OnboardingAnswers) -> Unit) {
    QuestionHeader(
        title = stringResource(R.string.onb_activity_title),
    )
    Spacer(Modifier.height(OhTheme.space.s7))
    ChoiceGroup(
        choices = ActivityLevel.entries.map { Choice(it.name, it.label(), null) },
        selectedKey = answers.activity?.name,
        onSelect = { key ->
            ActivityLevel.entries.firstOrNull { it.name == key }?.let {
                onChange(answers.copy(activity = it))
            }
        },
    )
}

@Composable
private fun ExperienceStep(answers: OnboardingAnswers, onChange: (OnboardingAnswers) -> Unit) {
    QuestionHeader(
        title = stringResource(R.string.onb_experience_title),
    )
    Spacer(Modifier.height(OhTheme.space.s7))
    ChoiceGroup(
        choices = TrainingExperience.entries.map { Choice(it.key, it.label(), null) },
        selectedKey = answers.experience?.key,
        onSelect = { key ->
            TrainingExperience.fromKey(key)?.let { onChange(answers.copy(experience = it)) }
        },
    )
}

@Composable
private fun EquipmentStep(answers: OnboardingAnswers, onChange: (OnboardingAnswers) -> Unit) {
    QuestionHeader(
        title = stringResource(R.string.onb_equipment_title),
    )
    Spacer(Modifier.height(OhTheme.space.s7))
    OhChipStrip {
        Equipment.entries.forEach { equipment ->
            OhChip(
                text = equipment.label(),
                selected = equipment in answers.equipment,
                onClick = {
                    onChange(
                        answers.copy(
                            equipment = if (equipment in answers.equipment) {
                                answers.equipment - equipment
                            } else {
                                answers.equipment + equipment
                            },
                        ),
                    )
                },
            )
        }
    }
}

@Composable
private fun DietStep(answers: OnboardingAnswers, onChange: (OnboardingAnswers) -> Unit) {
    QuestionHeader(
        title = stringResource(R.string.onb_diet_title),
    )
    Spacer(Modifier.height(OhTheme.space.s7))
    ChoiceGroup(
        choices = DietaryPattern.entries.map { Choice(it.key, it.label(), null) },
        selectedKey = answers.diet?.key,
        onSelect = { key ->
            DietaryPattern.fromKey(key)?.let { onChange(answers.copy(diet = it)) }
        },
    )
}

@Composable
private fun SleepStep(answers: OnboardingAnswers, onChange: (OnboardingAnswers) -> Unit) {
    val wakeOptions = SleepWindow.wakeOptions(answers.sleepStartHour)
    QuestionHeader(
        title = stringResource(R.string.onb_sleep_title),
    )
    Spacer(Modifier.height(OhTheme.space.s7))
    HourChoices(
        label = stringResource(R.string.onb_sleep_bedtime),
        hours = SleepWindow.bedtimeHours,
        selected = answers.sleepStartHour,
        onSelect = {
            onChange(
                answers.copy(
                    sleepStartHour = it,
                    sleepEndHour = SleepWindow.coerceWake(it, answers.sleepEndHour),
                ),
            )
        },
    )
    Spacer(Modifier.height(OhTheme.space.s7))
    HourChoices(
        label = stringResource(R.string.onb_sleep_wake),
        hours = wakeOptions,
        selected = answers.sleepEndHour,
        onSelect = { onChange(answers.copy(sleepEndHour = it)) },
    )
    Spacer(Modifier.height(OhTheme.space.s7))
    Text(
        text = stringResource(
            R.string.onb_sleep_duration,
            SleepWindow.duration(answers.sleepStartHour, answers.sleepEndHour),
        ),
        style = OhTheme.type.subhead,
        color = OhTheme.colors.label2,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

/** A labelled grid of hours, three to a row; one tap sets one hour, nothing repeats. */
@Composable
private fun HourCell(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OhTheme.colors
    Box(
        modifier = modifier
            .height(OhTheme.dims.touchTarget)
            .clip(RoundedCornerShape(OhTheme.radius.full))
            .background(if (selected) colors.acc else colors.surface)
            .selectable(
                selected = selected,
                interactionSource = rememberInteraction(),
                indication = null,
                role = Role.RadioButton,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = OhTheme.type.subhead.copy(
                fontWeight = if (selected) OhWeight.medium else OhWeight.regular,
            ),
            color = if (selected) colors.onAcc else colors.label,
            maxLines = 1,
        )
    }
}

@Composable
private fun HourChoices(
    label: String,
    hours: List<Int>,
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    Text(text = label, style = OhTheme.type.subhead, color = OhTheme.colors.label2)
    Spacer(Modifier.height(OhTheme.space.s3))
    Column(
        modifier = Modifier.selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(OhTheme.space.s3),
    ) {
        hours.chunked(HOUR_COLUMNS).forEach { rowHours ->
            Row(horizontalArrangement = Arrangement.spacedBy(OhTheme.space.s3)) {
                rowHours.forEach { hour ->
                    HourCell(
                        text = hourOf(hour),
                        selected = hour == selected,
                        onClick = { onSelect(hour) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(HOUR_COLUMNS - rowHours.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun ModulesStep(answers: OnboardingAnswers, onChange: (OnboardingAnswers) -> Unit) {
    QuestionHeader(
        title = stringResource(R.string.onb_modules_title),
    )
    Spacer(Modifier.height(OhTheme.space.s7))
    ChoiceGroup(
        choices = ModulePreset.entries
            .filterNot { it == ModulePreset.CUSTOM }
            .map { Choice(it.key, it.label(), null) },
        selectedKey = answers.preset.key,
        onSelect = { key ->
            ModulePreset.fromKey(key)?.let { onChange(answers.copy(preset = it)) }
        },
    )
}

@Composable
private fun BodyFatStep(
    answers: OnboardingAnswers,
    onChange: (OnboardingAnswers) -> Unit,
    issue: OnboardingIssue?,
) {
    MeasureStep(
        title = stringResource(R.string.onb_body_fat_title),
        subtitle = null,
        value = answers.bodyFat,
        unit = stringResource(R.string.unit_percent),
        onChange = { onChange(answers.copy(bodyFat = it)) },
        issue = issue,
        header = true,
    )
    Spacer(Modifier.height(OhTheme.space.s5))
    Text(
        text = stringResource(R.string.onb_composition_source),
        style = OhTheme.type.footnote,
        color = OhTheme.colors.label2,
    )
    Spacer(Modifier.height(OhTheme.space.s1))
    OhChipStrip {
        CompositionSource.entries.forEach { source ->
            OhChip(
                text = source.label(),
                selected = answers.compositionSource == source,
                onClick = { onChange(answers.copy(compositionSource = source)) },
            )
        }
    }
}

@Composable
private fun CompositionSource.label(): String = stringResource(
    when (this) {
        CompositionSource.SCALE -> R.string.composition_scale
        CompositionSource.CALIPERS -> R.string.composition_calipers
        CompositionSource.BIA -> R.string.composition_bia
        CompositionSource.DEXA -> R.string.composition_dexa
        CompositionSource.OTHER -> R.string.composition_other
    },
)

@Composable
private fun BloodPressureStep(
    answers: OnboardingAnswers,
    onChange: (OnboardingAnswers) -> Unit,
    issue: OnboardingIssue?,
) {
    QuestionHeader(
        title = stringResource(R.string.onb_bp_title),
    )
    Spacer(Modifier.height(OhTheme.space.s7))
    MeasureStep(
        title = stringResource(R.string.onb_bp_systolic),
        subtitle = null,
        value = answers.systolic,
        unit = stringResource(R.string.unit_mmhg),
        onChange = { onChange(answers.copy(systolic = it)) },
        issue = issue,
    )
    Spacer(Modifier.height(OhTheme.space.s5))
    MeasureStep(
        title = stringResource(R.string.onb_bp_diastolic),
        subtitle = null,
        value = answers.diastolic,
        unit = stringResource(R.string.unit_mmhg),
        onChange = { onChange(answers.copy(diastolic = it)) },
        issue = issue,
    )
}

@Composable
private fun MeasurementsStep(
    answers: OnboardingAnswers,
    onChange: (OnboardingAnswers) -> Unit,
    issue: OnboardingIssue?,
) {
    QuestionHeader(
        title = stringResource(R.string.onb_tape_title),
    )
    Spacer(Modifier.height(OhTheme.space.s7))
    val unit = if (answers.units == UnitSystem.IMPERIAL) {
        stringResource(R.string.unit_inches)
    } else {
        stringResource(R.string.unit_cm)
    }
    listOf(
        Triple(stringResource(R.string.onb_tape_neck), answers.neck) { v: String ->
            onChange(answers.copy(neck = v))
        },
        Triple(stringResource(R.string.onb_tape_shoulders), answers.shoulders) { v: String ->
            onChange(answers.copy(shoulders = v))
        },
        Triple(stringResource(R.string.onb_tape_chest), answers.chest) { v: String ->
            onChange(answers.copy(chest = v))
        },
        Triple(stringResource(R.string.onb_tape_waist), answers.waist) { v: String ->
            onChange(answers.copy(waist = v))
        },
        Triple(stringResource(R.string.onb_tape_hips), answers.hips) { v: String ->
            onChange(answers.copy(hips = v))
        },
        Triple(stringResource(R.string.onb_tape_upper_arm), answers.upperArm) { v: String ->
            onChange(answers.copy(upperArm = v))
        },
        Triple(stringResource(R.string.onb_tape_forearm), answers.forearm) { v: String ->
            onChange(answers.copy(forearm = v))
        },
        Triple(stringResource(R.string.onb_tape_thigh), answers.thigh) { v: String ->
            onChange(answers.copy(thigh = v))
        },
        Triple(stringResource(R.string.onb_tape_calf), answers.calf) { v: String ->
            onChange(answers.copy(calf = v))
        },
        Triple(stringResource(R.string.onb_tape_wrist), answers.wrist) { v: String ->
            onChange(answers.copy(wrist = v))
        },
        Triple(stringResource(R.string.onb_tape_ankle), answers.ankle) { v: String ->
            onChange(answers.copy(ankle = v))
        },
    ).forEachIndexed { index, (label, value, setter) ->
        if (index > 0) Spacer(Modifier.height(OhTheme.space.s5))
        MeasureStep(
            title = label,
            subtitle = null,
            value = value,
            unit = unit,
            onChange = setter,
            issue = issue,
        )
    }
}

@Composable
private fun CycleStep(answers: OnboardingAnswers, onChange: (OnboardingAnswers) -> Unit) {
    QuestionHeader(
        title = stringResource(R.string.onb_cycle_title),
    )
    Spacer(Modifier.height(OhTheme.space.s7))
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(R.string.onb_cycle_switch),
            style = OhTheme.type.body,
            color = OhTheme.colors.label,
            modifier = Modifier.weight(1f),
        )
        OhSwitch(
            checked = answers.cycleTracking,
            onCheckedChange = { onChange(answers.copy(cycleTracking = it)) },
            contentDescription = stringResource(R.string.onb_cycle_switch),
        )
    }
}

@Composable
private fun GoalWeightStep(
    answers: OnboardingAnswers,
    onChange: (OnboardingAnswers) -> Unit,
    issue: OnboardingIssue?,
) {
    QuestionHeader(
        title = stringResource(R.string.onb_goal_weight_title),
    )
    Spacer(Modifier.height(OhTheme.space.s7))
    MeasureStep(
        title = stringResource(R.string.onb_goal_weight_value),
        subtitle = null,
        value = answers.goalWeight,
        unit = if (answers.units == UnitSystem.IMPERIAL) {
            stringResource(R.string.unit_pounds)
        } else {
            stringResource(R.string.unit_kg)
        },
        onChange = { onChange(answers.copy(goalWeight = it)) },
        issue = issue,
    )
}

@Composable
private fun FinishStep() {
    QuestionHeader(
        title = stringResource(R.string.onb_finish_title),
        body = stringResource(R.string.onb_finish_body),
    )
}

@Composable
private fun AgeBlockedScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(OhTheme.colors.bg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = OhTheme.space.s6),
    ) {
        Spacer(Modifier.height(OhTheme.space.s8))
        Text(
            text = stringResource(R.string.onb_age_blocked_title),
            style = OhTheme.type.large.copy(fontWeight = OhWeight.bold),
            color = OhTheme.colors.label,
        )
        Spacer(Modifier.height(OhTheme.space.s5))
        Text(
            text = stringResource(R.string.onb_age_blocked_body),
            style = OhTheme.type.body,
            color = OhTheme.colors.label2,
        )
        Spacer(Modifier.height(OhTheme.space.s8))
        OhButton(
            text = stringResource(R.string.onb_age_blocked_action),
            onClick = onBack,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun QuestionHeader(title: String, body: String? = null) {
    Text(
        text = title,
        style = OhTheme.type.large.copy(fontWeight = OhWeight.bold),
        color = OhTheme.colors.label,
        modifier = Modifier.semantics { heading() },
    )
    if (body != null) {
        Spacer(Modifier.height(OhTheme.space.s5))
        Text(text = body, style = OhTheme.type.subhead, color = OhTheme.colors.label2)
    }
}

private data class Choice(val key: String, val label: String, val body: String?)

@Composable
private fun ChoiceGroup(choices: List<Choice>, selectedKey: String?, onSelect: (String) -> Unit) {
    OhInsetGroup(modifier = Modifier.selectableGroup()) {
        choices.forEachIndexed { index, choice ->
            Box(modifier = Modifier.fillMaxWidth()) {
                OhRow(
                    title = choice.label,
                    subtitle = choice.body,
                    showDivider = index > 0,
                    modifier = Modifier.semantics {
                        selected = choice.key == selectedKey
                        role = androidx.compose.ui.semantics.Role.RadioButton
                    },
                    onClick = { onSelect(choice.key) },
                )
                if (choice.key == selectedKey) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .padding(horizontal = OhTheme.space.none),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(OhTheme.space.s0)
                                .fillMaxHeight()
                                .background(OhTheme.colors.acc),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MeasureStep(
    title: String,
    subtitle: String?,
    value: String,
    unit: String,
    onChange: (String) -> Unit,
    issue: OnboardingIssue?,
    header: Boolean = false,
) {
    Text(
        text = title,
        style = if (header) {
            OhTheme.type.large.copy(fontWeight = OhWeight.bold)
        } else {
            OhTheme.type.subhead
        },
        color = if (header) OhTheme.colors.label else OhTheme.colors.label2,
    )
    Spacer(Modifier.height(OhTheme.space.s1))
    OhTextField(
        value = value,
        onValueChange = onChange,
        placeholder = "",
        contentDescription = title,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        trailing = {
            Text(text = unit, style = OhTheme.type.footnote, color = OhTheme.colors.label2)
        },
        error = when (issue) {
            OnboardingIssue.VALUE_REQUIRED -> stringResource(R.string.onb_value_required)
            OnboardingIssue.VALUE_OUT_OF_RANGE -> stringResource(R.string.onb_value_range)
            else -> null
        },
    )
    if (subtitle != null) {
        Spacer(Modifier.height(OhTheme.space.s1))
        Text(text = subtitle, style = OhTheme.type.footnote, color = OhTheme.colors.label2)
    }
}

@Composable
private fun TextStep(
    title: String,
    subtitle: String?,
    value: String,
    onChange: (String) -> Unit,
    multiline: Boolean = false,
) {
    QuestionHeader(title = title, body = subtitle)
    Spacer(Modifier.height(OhTheme.space.s7))
    OhTextField(
        value = value,
        onValueChange = onChange,
        singleLine = !multiline,
        contentDescription = title,
    )
}

private fun OnboardingStep.progress(): Float {
    val index = ordinal.toFloat()
    val last = (OnboardingStep.entries.size - 1).toFloat()
    return if (last == 0f) 1f else index / last
}

@Composable
private fun ProfileGoal.label(): String = stringResource(
    when (this) {
        ProfileGoal.LOSE_FAT -> R.string.goal_lose_fat
        ProfileGoal.MAINTAIN -> R.string.goal_maintain
        ProfileGoal.GAIN_MUSCLE -> R.string.goal_gain_muscle
        ProfileGoal.IMPROVE_HEALTH -> R.string.goal_improve_health
        ProfileGoal.MANAGE_CONDITION -> R.string.goal_manage_condition
        ProfileGoal.JUST_TRACK -> R.string.goal_just_track
    },
)

@Composable
private fun ActivityLevel.label(): String = stringResource(
    when (this) {
        ActivityLevel.SEDENTARY -> R.string.activity_sedentary
        ActivityLevel.LIGHTLY_ACTIVE -> R.string.activity_light
        ActivityLevel.MODERATELY_ACTIVE -> R.string.activity_moderate
        ActivityLevel.VERY_ACTIVE -> R.string.activity_very
        ActivityLevel.EXTREMELY_ACTIVE -> R.string.activity_extremely
    },
)

@Composable
private fun TrainingExperience.label(): String = stringResource(
    when (this) {
        TrainingExperience.NONE -> R.string.experience_none
        TrainingExperience.BEGINNER -> R.string.experience_beginner
        TrainingExperience.INTERMEDIATE -> R.string.experience_intermediate
        TrainingExperience.ADVANCED -> R.string.experience_advanced
    },
)

@Composable
private fun Equipment.label(): String = stringResource(
    when (this) {
        Equipment.BODYWEIGHT -> R.string.equipment_bodyweight
        Equipment.DUMBBELLS -> R.string.equipment_dumbbells
        Equipment.BARBELL -> R.string.equipment_barbell
        Equipment.MACHINES -> R.string.equipment_machines
        Equipment.BANDS -> R.string.equipment_bands
        Equipment.CARDIO -> R.string.equipment_cardio
    },
)

@Composable
private fun DietaryPattern.label(): String = stringResource(
    when (this) {
        DietaryPattern.OMNIVORE -> R.string.diet_omnivore
        DietaryPattern.VEGETARIAN -> R.string.diet_vegetarian
        DietaryPattern.VEGAN -> R.string.diet_vegan
        DietaryPattern.PESCATARIAN -> R.string.diet_pescatarian
        DietaryPattern.HALAL -> R.string.diet_halal
        DietaryPattern.KOSHER -> R.string.diet_kosher
        DietaryPattern.OTHER -> R.string.diet_other
    },
)

@Composable
private fun ModulePreset.label(): String = stringResource(
    when (this) {
        ModulePreset.JUST_TRAINING -> R.string.preset_training
        ModulePreset.TRAINING_AND_BODY -> R.string.preset_training_body
        ModulePreset.EVERYTHING -> R.string.preset_everything
        ModulePreset.CUSTOM -> R.string.preset_custom
    },
)

private const val HOUR_COLUMNS = 3
private const val MAX_AGE_YEARS = 120L
private const val DEFAULT_AGE_YEARS = 30L
private const val STEP_DRIFT = 3
