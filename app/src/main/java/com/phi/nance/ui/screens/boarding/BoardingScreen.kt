package com.phi.nance.ui.screens.boarding

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutBack
import androidx.compose.animation.core.EaseOutQuart
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.phi.nance.data.datastore.SUPPORTED_CURRENCIES
import com.phi.nance.domain.model.AmountInput
import com.phi.nance.domain.model.errorOrNull
import com.phi.nance.ui.theme.CardBlack
import com.phi.nance.ui.theme.DeepBlack
import com.phi.nance.ui.theme.PhiBlue
import com.phi.nance.ui.theme.PhiBlueAccent
import com.phi.nance.ui.theme.PhiBlueDeep
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.graphics.lerp

private val ACCOUNT_COLORS = listOf(
    Color(0xFF1977D2),
    Color(0xFF00897B),
    Color(0xFFE53935),
    Color(0xFFF57C00),
    Color(0xFF8B1FA9),
    Color(0xFF2E7D32),
    Color(0xFF0277BD),
    Color(0xFF6D4C41),
)

private val bluePillBrush = Brush.linearGradient(
    colors = listOf(PhiBlueDeep, PhiBlue),
    start  = Offset(0f, 0f),
    end    = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
)

@Composable
fun BoardingScreen(
    onComplete: () -> Unit,
    viewModel: BoardingViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var introComplete by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().background(DeepBlack)) {
        Crossfade(targetState = introComplete, animationSpec = tween(400), label = "intro") { ready ->
            if (!ready) {
                IntroReveal(onComplete = { introComplete = true })
            } else {
                OnboardingContent(
                    state      = state,
                    onNext     = {
                        if (state.step == BoardingStep.READY) {
                            viewModel.finish(onComplete)
                        } else {
                            viewModel.nextStep()
                        }
                    },
                    onBack         = { viewModel.prevStep() },
                    onCurrency     = { viewModel.setCurrency(it) },
                    onAccountName  = { viewModel.setAccountName(it) },
                    onColorIndex   = { viewModel.setColorIndex(it) },
                    onDailyCap     = { viewModel.setDailyCap(it) },
                    onYearlyCap    = { viewModel.setYearlyCap(it) },
                    onMonthlyCap   = { viewModel.setMonthlyCap(it) }
                )
            }
        }
    }
}

@Composable
private fun IntroReveal(onComplete: () -> Unit) {
    val logoAlpha   = remember { Animatable(0f) }
    val logoScale   = remember { Animatable(0.8f) }
    val titleAlpha  = remember { Animatable(0f) }
    val titleOffset = remember { Animatable(48f) }

    LaunchedEffect(Unit) {
        launch { logoAlpha.animateTo(1f, tween(600)) }
        launch { logoScale.animateTo(1f, tween(600, easing = EaseOutBack)) }
        launch { titleAlpha.animateTo(1f, tween(600, delayMillis = 150)) }
        launch { titleOffset.animateTo(0f, tween(600, delayMillis = 150, easing = EaseOutQuart)) }
        delay(1600)
        launch { logoAlpha.animateTo(0f, tween(350)) }
        launch { titleAlpha.animateTo(0f, tween(350)) }
        delay(380)
        onComplete()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepBlack),
        contentAlignment = Alignment.Center
    ) {
        // Ambient blue glow at top
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(PhiBlueAccent.copy(alpha = 0.35f), Color.Transparent)
                    )
                )
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        alpha  = logoAlpha.value
                        scaleX = logoScale.value
                        scaleY = logoScale.value
                    }
                    .size(88.dp)
                    .shadow(24.dp, CircleShape, spotColor = PhiBlue)
                    .clip(CircleShape)
                    .background(bluePillBrush),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text       = "Φ",
                    color      = Color.White,
                    fontSize   = 42.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(28.dp))

            Text(
                text       = "Save.it",
                style      = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color      = Color.White,
                modifier   = Modifier.graphicsLayer {
                    alpha        = titleAlpha.value
                    translationY = titleOffset.value * density
                }
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text     = "Track what matters.",
                style    = MaterialTheme.typography.bodyLarge,
                color    = Color.White.copy(0.55f),
                modifier = Modifier.graphicsLayer { alpha = titleAlpha.value }
            )
        }
    }
}

@Composable
private fun OnboardingContent(
    state: BoardingState,
    onNext: () -> Unit,
    onBack: () -> Unit,
    onCurrency: (String) -> Unit,
    onAccountName: (String) -> Unit,
    onColorIndex: (Int) -> Unit,
    onDailyCap: (String) -> Unit,
    onYearlyCap: (String) -> Unit,
    onMonthlyCap: (String) -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { BoardingStep.entries.size })

    LaunchedEffect(state.step) {
        if (pagerState.currentPage != state.step.index) {
            pagerState.animateScrollToPage(state.step.index)
        }
    }

    val progressTarget = when (state.step) {
        BoardingStep.WELCOME  -> 0f
        BoardingStep.CURRENCY -> 0.25f
        BoardingStep.ACCOUNT  -> 0.5f
        BoardingStep.LIMITS   -> 0.75f
        BoardingStep.READY    -> 1f
    }
    val progressAnim by animateFloatAsState(
        targetValue    = progressTarget,
        animationSpec  = spring(stiffness = Spring.StiffnessMediumLow),
        label          = "progress"
    )

    val canContinue = when (state.step) {
        BoardingStep.ACCOUNT  -> state.accountName.isNotBlank()
        BoardingStep.LIMITS   -> listOf(state.dailyCap, state.yearlyCap, state.monthlyCap)
                                     .all { AmountInput.parseOptional(it) is AmountInput.Result.Valid }
        else                  -> true
    }

    Box(modifier = Modifier.fillMaxSize().background(DeepBlack)) {
        // Ambient
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(PhiBlueAccent.copy(0.30f), Color.Transparent)
                    )
                )
        )

        Column(modifier = Modifier.fillMaxSize()) {
            // Progress bar
            if (state.step != BoardingStep.WELCOME) {
                Spacer(Modifier.statusBarsPadding())
                Spacer(Modifier.height(16.dp))
                LinearProgressIndicator(
                    progress       = { progressAnim },
                    modifier       = Modifier.fillMaxWidth().padding(horizontal = 24.dp).height(3.dp).clip(CircleShape),
                    color          = PhiBlue,
                    trackColor     = Color.White.copy(0.12f)
                )
            } else {
                Spacer(Modifier.statusBarsPadding())
                Spacer(Modifier.height(19.dp))
            }

            Spacer(Modifier.height(8.dp))

            HorizontalPager(
                state              = pagerState,
                userScrollEnabled  = false,
                modifier           = Modifier.weight(1f)
            ) { page ->
                val stepAlpha by animateFloatAsState(
                    targetValue   = if (pagerState.currentPage == page) 1f else 0f,
                    animationSpec = tween(300),
                    label         = "pageAlpha"
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = stepAlpha }
                ) {
                    when (BoardingStep.entries[page]) {
                        BoardingStep.WELCOME  -> WelcomeStep(onStart = onNext)
                        BoardingStep.CURRENCY -> CurrencyStep(selected = state.currency, onSelect = onCurrency)
                        BoardingStep.ACCOUNT  -> AccountStep(
                            name        = state.accountName,
                            colorIndex  = state.accountColorIndex,
                            onName      = onAccountName,
                            onColor     = onColorIndex
                        )
                        BoardingStep.LIMITS   -> LimitsStep(
                            daily       = state.dailyCap,
                            yearly      = state.yearlyCap,
                            monthly     = state.monthlyCap,
                            onDaily     = onDailyCap,
                            onYearly    = onYearlyCap,
                            onMonthly   = onMonthlyCap
                        )
                        BoardingStep.READY    -> ReadyStep()
                    }
                }
            }

            if (state.step != BoardingStep.WELCOME) {
                OnboardingNavigation(
                    step       = state.step,
                    canContinue = canContinue,
                    onBack     = onBack,
                    onContinue = onNext
                )
            }
        }
    }
}

@Composable
private fun WelcomeStep(onStart: () -> Unit) {
    Column(
        modifier            = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text       = "Welcome to\nSave.it",
            style      = MaterialTheme.typography.displaySmall.copy(fontSize = 40.sp),
            fontWeight = FontWeight.Bold,
            color      = Color.White,
            textAlign  = TextAlign.Center,
            lineHeight = 48.sp
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text      = "Frictionless expense tracking.\nLet's get you set up in seconds.",
            style     = MaterialTheme.typography.bodyLarge,
            color     = Color.White.copy(0.60f),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(56.dp))
        OnboardingPrimaryButton(label = "Let's Start", onClick = onStart)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CurrencyStep(selected: String, onSelect: (String) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
    ) {
        Spacer(Modifier.height(24.dp))
        StepHeader(
            title    = "Home currency",
            subtitle = "All balances will be shown in this currency"
        )
        Spacer(Modifier.height(32.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement   = Arrangement.spacedBy(12.dp),
            modifier              = Modifier.fillMaxWidth()
        ) {
            SUPPORTED_CURRENCIES.forEach { currency ->
                val isSelected = currency == selected
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isSelected) bluePillBrush
                            else Brush.linearGradient(listOf(CardBlack, CardBlack))
                        )
                        .border(
                            width = 1.dp,
                            color = if (isSelected) Color.Transparent else Color.White.copy(0.12f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { onSelect(currency) }
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text       = currency,
                        style      = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color      = Color.White
                    )
                }
            }
        }
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun AccountStep(
    name: String,
    colorIndex: Int,
    onName: (String) -> Unit,
    onColor: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
    ) {
        Spacer(Modifier.height(24.dp))
        StepHeader(
            title    = "Create your first account",
            subtitle = "Give it a name and pick a color"
        )
        Spacer(Modifier.height(32.dp))

        // Preview card
        val baseColor = ACCOUNT_COLORS[colorIndex % ACCOUNT_COLORS.size]
        val cardBrush = Brush.linearGradient(
            colors = listOf(
                lerp(baseColor, Color.Black, 0.38f),
                baseColor,
                lerp(baseColor, Color.White, 0.18f)
            ),
            start = Offset(0f, 0f),
            end   = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(cardBrush)
                .padding(20.dp)
        ) {
            Text(
                text       = name.ifBlank { "My Account" },
                style      = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color      = Color.White
            )
        }

        Spacer(Modifier.height(24.dp))

        OutlinedTextField(
            value         = name,
            onValueChange = onName,
            label         = { Text("Account name") },
            shape         = RoundedCornerShape(14.dp),
            modifier      = Modifier.fillMaxWidth(),
            singleLine    = true,
            colors        = outlinedFieldColors()
        )

        Spacer(Modifier.height(24.dp))
        Text(
            "Color",
            style = MaterialTheme.typography.labelLarge,
            color = Color.White.copy(0.65f)
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ACCOUNT_COLORS.forEachIndexed { i, color ->
                val isSelected = i == colorIndex
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(color)
                        .then(
                            if (isSelected) Modifier.border(2.dp, Color.White, CircleShape)
                            else Modifier.border(2.dp, Color.Transparent, CircleShape)
                        )
                        .clickable { onColor(i) }
                )
            }
        }
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun LimitsStep(
    daily: String, yearly: String, monthly: String,
    onDaily: (String) -> Unit, onYearly: (String) -> Unit, onMonthly: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
    ) {
        Spacer(Modifier.height(24.dp))
        StepHeader(
            title    = "Spending limits",
            subtitle = "Optional — keep yourself in check. You can change these anytime."
        )
        Spacer(Modifier.height(32.dp))

        CapField(label = "Daily limit",   value = daily,   onValue = onDaily)
        Spacer(Modifier.height(16.dp))
        CapField(label = "Yearly limit",  value = yearly,  onValue = onYearly)
        Spacer(Modifier.height(16.dp))
        CapField(label = "Monthly limit", value = monthly, onValue = onMonthly)
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun CapField(label: String, value: String, onValue: (String) -> Unit) {
    val error = AmountInput.parseOptional(value).errorOrNull()
    OutlinedTextField(
        value         = value,
        onValueChange = { if (it.all { c -> c.isDigit() || c == '.' }) onValue(it) },
        label         = { Text(label) },
        placeholder   = { Text("0.00", color = Color.White.copy(0.3f)) },
        shape         = RoundedCornerShape(14.dp),
        modifier      = Modifier.fillMaxWidth(),
        singleLine    = true,
        isError       = error != null,
        supportingText = error?.let { msg -> { Text(msg) } },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        colors        = outlinedFieldColors()
    )
}

@Composable
private fun ReadyStep() {
    Column(
        modifier            = Modifier.fillMaxSize().padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AnimatedVisibility(
            visible      = true,
            enter        = scaleIn(tween(500, easing = EaseOutBack)) + fadeIn(tween(400))
        ) {
            SmoothCheckmark()
        }
        Spacer(Modifier.height(32.dp))
        Text(
            text       = "You're all set!",
            style      = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color      = Color.White,
            textAlign  = TextAlign.Center
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text      = "Save.it is ready.\nStart tracking your expenses.",
            style     = MaterialTheme.typography.bodyLarge,
            color     = Color.White.copy(0.60f),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun SmoothCheckmark(modifier: Modifier = Modifier) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(300)
        progress.animateTo(1f, tween(700, easing = EaseOutQuart))
    }
    Box(
        modifier         = modifier
            .size(88.dp)
            .shadow(24.dp, CircleShape, spotColor = PhiBlue)
            .clip(CircleShape)
            .background(bluePillBrush),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(44.dp)) {
            val p    = progress.value
            val sw   = 4.dp.toPx()
            val p1   = Offset(size.width * 0.12f, size.height * 0.52f)
            val p2   = Offset(size.width * 0.42f, size.height * 0.78f)
            val p3   = Offset(size.width * 0.88f, size.height * 0.22f)
            val seg1 = (p2 - p1).getDistance()
            val seg2 = (p3 - p2).getDistance()
            val frac = seg1 / (seg1 + seg2)
            val path = Path()
            path.moveTo(p1.x, p1.y)
            if (p <= frac) {
                val t = if (frac > 0f) p / frac else 0f
                path.lineTo(
                    p1.x + (p2.x - p1.x) * t,
                    p1.y + (p2.y - p1.y) * t
                )
            } else {
                path.lineTo(p2.x, p2.y)
                val t = (p - frac) / (1f - frac)
                path.lineTo(
                    p2.x + (p3.x - p2.x) * t,
                    p2.y + (p3.y - p2.y) * t
                )
            }
            drawPath(
                path  = path,
                color = Color.White,
                style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

@Composable
private fun StepHeader(title: String, subtitle: String) {
    Column {
        Text(
            text       = title,
            style      = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color      = Color.White
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text  = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(0.60f)
        )
    }
}

@Composable
private fun OnboardingPrimaryButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true
) {
    Button(
        onClick  = onClick,
        enabled  = enabled,
        shape    = CircleShape,
        colors   = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .shadow(8.dp, CircleShape, spotColor = PhiBlue)
            .clip(CircleShape)
            .background(if (enabled) bluePillBrush else Brush.linearGradient(listOf(Color.Gray, Color.Gray)))
    ) {
        Text(
            text       = label,
            style      = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            color      = Color.White
        )
    }
}

@Composable
private fun OnboardingNavigation(
    step: BoardingStep,
    canContinue: Boolean,
    onBack: () -> Unit,
    onContinue: () -> Unit
) {
    Row(
        modifier              = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment     = Alignment.CenterVertically
    ) {
        if (step != BoardingStep.CURRENCY) {
            TextButton(onClick = onBack) {
                Text("Back", color = Color.White.copy(0.65f))
            }
        } else {
            Spacer(Modifier.width(80.dp))
        }

        Button(
            onClick  = onContinue,
            enabled  = canContinue,
            shape    = RoundedCornerShape(14.dp),
            colors   = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            modifier = Modifier
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    if (canContinue) bluePillBrush
                    else Brush.linearGradient(listOf(Color.Gray.copy(0.4f), Color.Gray.copy(0.4f)))
                )
        ) {
            Text(
                text       = if (step == BoardingStep.READY) "Get Started" else "Continue",
                fontWeight = FontWeight.SemiBold,
                color      = Color.White
            )
        }
    }
}

@Composable
private fun outlinedFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor   = PhiBlue,
    unfocusedBorderColor = Color.White.copy(0.20f),
    focusedLabelColor    = PhiBlue,
    unfocusedLabelColor  = Color.White.copy(0.55f),
    focusedTextColor     = Color.White,
    unfocusedTextColor   = Color.White,
    cursorColor          = PhiBlue
)
