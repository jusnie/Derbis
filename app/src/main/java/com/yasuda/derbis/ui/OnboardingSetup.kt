package com.yasuda.derbis.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.yasuda.derbis.data.youtubemusic.YoutubeMusicAccount
import com.yasuda.derbis.domain.DerbisContentLocales
import com.yasuda.derbis.domain.DerbisLanguageCatalog
import com.yasuda.derbis.domain.MoodEngine
import com.yasuda.derbis.domain.Taste
import com.yasuda.derbis.feature.collab.CollabAvatarIcon
import com.yasuda.derbis.ui.components.derbisPressable
import com.yasuda.derbis.ui.i18n.DerbisStrings
import com.yasuda.derbis.ui.i18n.YoutubeMusicCopy
import com.yasuda.derbis.ui.i18n.youtubeMusicCopy
import com.yasuda.derbis.ui.youtubemusic.YoutubeMusicLoginScreen
import com.yasuda.derbis.viewmodel.youtubemusic.YoutubeMusicAccountError
import com.yasuda.derbis.viewmodel.youtubemusic.YoutubeMusicAccountUiState
import java.util.Locale

private val SetupContentMaxWidth = 560.dp

@Immutable
private data class OnboardingCountryOption(
    val code: String,
    val region: String,
    val name: String,
    val vibe: String,
    val artists: String
)

private val OnboardingCountries: List<OnboardingCountryOption> = listOf(
    OnboardingCountryOption("PH", "Asia", "Philippines", "OPM · P-Pop · Pinoy Rap", "Cup of Joe · BINI · SB19 · Dionela"),
    OnboardingCountryOption("US", "Americas", "United States", "Pop · Hip-Hop · R&B", "The Weeknd · SZA · Kendrick Lamar"),
    OnboardingCountryOption("JP", "Asia", "Japan", "J-Pop · Anime · City Pop", "YOASOBI · Ado · Mrs. GREEN APPLE"),
    OnboardingCountryOption("KR", "Asia", "South Korea", "K-Pop · K-R&B · Ballad", "NewJeans · aespa · IU · BTS"),
    OnboardingCountryOption("GB", "Europe", "United Kingdom", "UK Rap · Indie · Pop", "Central Cee · Dua Lipa · Fred again.."),
    OnboardingCountryOption("ID", "Asia", "Indonesia", "Indo Pop · Indie · Dangdut", "Tulus · Mahalini · Bernadya · Hindia"),
    OnboardingCountryOption("IT", "Europe", "Italy", "ItPop · Rap Italiano", "Geolier · Lazza · Sfera Ebbasta"),
    OnboardingCountryOption("BR", "Americas", "Brazil", "Funk · Sertanejo · MPB", "Anitta · Matuê · Luísa Sonza"),
    OnboardingCountryOption("ES", "Europe", "Spain", "Urbano · Pop Español", "Quevedo · Rosalía · Aitana"),
    OnboardingCountryOption("MX", "Americas", "Mexico", "Corridos · Latin Pop", "Peso Pluma · Natanael Cano · Junior H"),
    OnboardingCountryOption("FR", "Europe", "France", "Rap Français · French Pop", "Gazo · Aya Nakamura · Damso"),
    OnboardingCountryOption("DE", "Europe", "Germany", "Deutschrap · Electronic", "Apache 207 · Ayliva · Luciano"),
    OnboardingCountryOption("IN", "Asia", "India", "Bollywood · Punjabi · Indie", "Arijit Singh · Diljit Dosanjh · Shreya Ghoshal"),
    OnboardingCountryOption("TH", "Asia", "Thailand", "T-Pop · Thai Indie", "Jeff Satur · Tilly Birds · 4EVE"),
    OnboardingCountryOption("VN", "Asia", "Vietnam", "V-Pop · Rap Việt", "Sơn Tùng M-TP · HIEUTHUHAI · tlinh"),
    OnboardingCountryOption("CA", "Americas", "Canada", "Pop · R&B · Rap", "Drake · Tate McRae · The Weeknd"),
    OnboardingCountryOption("AU", "Oceania", "Australia", "Alt Pop · Electronic · Indie", "Tame Impala · The Kid LAROI · Troye Sivan"),
    OnboardingCountryOption("MY", "Asia", "Malaysia", "Malay Pop · Indie · Rap", "Siti Nurhaliza · Aina Abdul · Hael Husaini")
)

private val RegionTabs = listOf("All", "Asia", "Americas", "Europe", "Oceania")

@Composable
internal fun OnboardingOverlay(
    selectedLanguageCode: String,
    artwork: Map<String, List<String>>,
    youtubeMusic: YoutubeMusicAccountUiState,
    onTasteLanguage: (String) -> Unit,
    onCountrySelected: (String) -> Unit = {},
    onConnectYoutubeMusic: (String) -> Unit,
    onYoutubeMusicCookie: (String) -> Unit,
    onCancelYoutubeMusicLogin: () -> Unit,
    onAppearance: (Boolean) -> Unit,
    onDone: (String, Set<String>, String, String, String) -> Unit
) {
    val currentLocale = LocalLocale.current.platformLocale
    val deviceCountry = remember(currentLocale) {
        val raw = currentLocale.country.trim().uppercase(Locale.ROOT)
        OnboardingCountries.firstOrNull { it.code == raw }?.code ?: "PH"
    }
    val deviceLanguageCode = remember(currentLocale, selectedLanguageCode) {
        DerbisLanguageCatalog.normalize(currentLocale.toLanguageTag().ifBlank { selectedLanguageCode })
    }

    var step by remember { mutableStateOf(OnboardingStep.Intro) }
    var selectedCountryCode by remember(deviceCountry) { mutableStateOf(deviceCountry) }
    var lightMode by remember { mutableStateOf(DerbisIsLight) }
    var name by remember { mutableStateOf("") }
    var selectedAvatarIcon by remember { mutableStateOf(CollabAvatarIcon.Cat) }
    var selectedTastes by remember { mutableStateOf(setOf<String>()) }

    val animated = LocalAnimationsEnabled.current
    val moodEngine = remember { MoodEngine() }
    val tastes = remember(deviceLanguageCode) { moodEngine.tastesForLanguage(deviceLanguageCode) }
    val strings = DerbisStrings.forCode(deviceLanguageCode)
    val ytmCopy = youtubeMusicCopy(deviceLanguageCode)
    val youtubeMusicAccount = youtubeMusic.active
    val youtubeMusicErrorText = youtubeMusic.error?.toOnboardingErrorText(ytmCopy)
    val youtubeMusicError = youtubeMusicErrorText?.takeIf { youtubeMusicAccount == null && !youtubeMusic.restoring }

    LaunchedEffect(selectedCountryCode) {
        onCountrySelected(selectedCountryCode)
        onTasteLanguage(deviceLanguageCode)
    }

    val lightProgress by animateFloatAsState(
        targetValue = if (step == OnboardingStep.Intro) 0f else if (lightMode) 1f else 0f,
        animationSpec = if (animated) {
            spring(stiffness = Spring.StiffnessLow, dampingRatio = Spring.DampingRatioNoBouncy)
        } else {
            snap()
        },
        label = "onboarding-light-progress"
    )
    val tokens = rememberOnboardingGlassTokens(lightProgress)

    val finish: () -> Unit = {
        onDone(name, selectedTastes, deviceLanguageCode, selectedCountryCode, selectedAvatarIcon.id)
    }

    BackHandler(enabled = step != OnboardingStep.Intro) {
        step = step.previous()
    }

    val layoutDirection = if (DerbisLanguageCatalog.isRtl(deviceLanguageCode)) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.bg)
                .drawBehind {
                    if (size.width > 1f && size.height > 1f) {
                        val sheenColor = if (lightProgress > 0.5f) {
                            Color.White.copy(alpha = 0.85f * lightProgress)
                        } else {
                            Color.White.copy(alpha = 0.09f * (1f - lightProgress))
                        }
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(sheenColor, Color.Transparent),
                                center = Offset(size.width * 0.24f, size.height * 0.08f),
                                radius = (size.maxDimension * 0.48f).coerceAtLeast(1f)
                            )
                        )
                    }
                }
        ) {
            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    val forward = targetState.ordinal >= initialState.ordinal
                    if (!animated) {
                        fadeIn(snap()) togetherWith fadeOut(snap())
                    } else {
                        (slideInHorizontally(tween(340, easing = FastOutSlowInEasing)) { if (forward) it / 4 else -it / 4 } + fadeIn(tween(260))) togetherWith
                            (slideOutHorizontally(tween(260, easing = FastOutSlowInEasing)) { if (forward) -it / 6 else it / 6 } + fadeOut(tween(180)))
                    }
                },
                label = "onboarding-step-content"
            ) { currentStep ->
                when (currentStep) {
                    OnboardingStep.Intro -> {
                        OnboardingIntroFullStage(
                            artwork = artwork,
                            continueLabel = strings.introStart.ifBlank { "Continue" },
                            onContinue = { step = OnboardingStep.Language }
                        )
                    }
                    OnboardingStep.Language -> {
                        OnboardingCountryStep(
                            tokens = tokens,
                            selectedCountryCode = selectedCountryCode,
                            detectedCountryCode = deviceCountry,
                            artwork = artwork,
                            onSelectCountry = { selectedCountryCode = it },
                            onBack = { step = step.previous() },
                            onContinue = { step = step.next() }
                        )
                    }
                    OnboardingStep.Appearance -> {
                        OnboardingAppearanceStep(
                            tokens = tokens,
                            lightMode = lightMode,
                            artwork = artwork,
                            onSelectLightMode = { nextLight ->
                                lightMode = nextLight
                                onAppearance(nextLight)
                            },
                            onBack = { step = step.previous() },
                            onContinue = { step = step.next() }
                        )
                    }
                    OnboardingStep.Profile -> {
                        OnboardingProfileStep(
                            tokens = tokens,
                            name = name,
                            selectedIcon = selectedAvatarIcon,
                            onNameChange = { name = it.take(24) },
                            onSelectIcon = { selectedAvatarIcon = it },
                            onBack = { step = step.previous() },
                            onSkip = {
                                name = ""
                                step = step.next()
                            },
                            onContinue = { step = step.next() }
                        )
                    }
                    OnboardingStep.Taste -> {
                        OnboardingTasteStep(
                            tokens = tokens,
                            tastes = tastes,
                            artwork = artwork,
                            selected = selectedTastes,
                            onToggle = { id ->
                                selectedTastes = if (id in selectedTastes) selectedTastes - id else selectedTastes + id
                            },
                            onBack = { step = step.previous() },
                            onSkip = { step = step.next() },
                            onContinue = { step = step.next() }
                        )
                    }
                    OnboardingStep.YoutubeMusic -> {
                        OnboardingYoutubeMusicStep(
                            tokens = tokens,
                            account = youtubeMusicAccount,
                            error = youtubeMusicError,
                            restoring = youtubeMusic.restoring,
                            onBack = { step = step.previous() },
                            onConnect = { onConnectYoutubeMusic(deviceLanguageCode) },
                            onFinish = finish
                        )
                    }
                }
            }

            if (youtubeMusic.showLogin) {
                YoutubeMusicLoginScreen(
                    copy = ytmCopy,
                    checking = youtubeMusic.checkingLogin,
                    error = youtubeMusicErrorText,
                    onCookie = onYoutubeMusicCookie,
                    onClose = onCancelYoutubeMusicLogin
                )
            }
        }
    }
}

private fun YoutubeMusicAccountError.toOnboardingErrorText(copy: YoutubeMusicCopy): String = when (this) {
    YoutubeMusicAccountError.Network -> copy.networkError
    YoutubeMusicAccountError.SignIn -> copy.signInError
    YoutubeMusicAccountError.Protocol -> copy.protocolError
    YoutubeMusicAccountError.Storage -> copy.storageError
    YoutubeMusicAccountError.Limit -> copy.limitError
}

@Composable
private fun OnboardingStepChrome(
    tokens: OnboardingGlassTokens,
    activeSegments: Int,
    onBack: () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OpticalLiquidGlassIconOrb(tokens = tokens, onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = "Back",
                tint = tokens.ink,
                modifier = Modifier.size(20.dp)
            )
        }
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            repeat(5) { idx ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(3.5.dp)
                        .clip(CircleShape)
                        .background(if (idx < activeSegments) tokens.segOn else tokens.segOff)
                )
            }
        }
        if (trailing != null) {
            trailing()
        } else {
            Spacer(modifier = Modifier.size(38.dp))
        }
    }
}

@Composable
private fun OnboardingCountryStep(
    tokens: OnboardingGlassTokens,
    selectedCountryCode: String,
    detectedCountryCode: String,
    artwork: Map<String, List<String>>,
    onSelectCountry: (String) -> Unit,
    onBack: () -> Unit,
    onContinue: () -> Unit
) {
    var searchOpen by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var activeRegion by remember { mutableStateOf("All") }

    val selectedCountry = remember(selectedCountryCode) {
        OnboardingCountries.firstOrNull { it.code == selectedCountryCode } ?: OnboardingCountries.first()
    }
    val filteredCountries = remember(activeRegion, query) {
        val q = query.trim().lowercase(Locale.ROOT)
        OnboardingCountries.filter { c ->
            val matchRegion = activeRegion == "All" || c.region == activeRegion
            val matchQuery = q.isEmpty() ||
                c.name.lowercase(Locale.ROOT).contains(q) ||
                c.code.lowercase(Locale.ROOT).contains(q) ||
                c.vibe.lowercase(Locale.ROOT).contains(q) ||
                c.artists.lowercase(Locale.ROOT).contains(q)
            matchRegion && matchQuery
        }
    }
    val heroArtworkUrls = remember(artwork) {
        artwork.values.flatten().filter { it.isNotBlank() }.distinct().take(3)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .derbisSafeTopPadding()
            .navigationBarsPadding()
            .imePadding()
            .windowInsetsPadding(DerbisHorizontalSafeInsets)
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = SetupContentMaxWidth)
                .fillMaxSize()
        ) {
            OnboardingStepChrome(
                tokens = tokens,
                activeSegments = 1,
                onBack = onBack,
                trailing = {
                    OpticalLiquidGlassIconOrb(
                        tokens = tokens,
                        active = searchOpen,
                        onClick = {
                            searchOpen = !searchOpen
                            if (!searchOpen) query = ""
                        }
                    ) {
                        Icon(
                            imageVector = if (searchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = "Search countries",
                            tint = if (searchOpen) tokens.pillInvInk else tokens.ink,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            )

            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                Text(
                    text = "STEP 1 · MUSIC REGION",
                    color = tokens.inkSubtle,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.15.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Where do you tune in?",
                    color = tokens.ink,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.7).sp
                )
            }

            AnimatedVisibility(
                visible = searchOpen,
                enter = expandVertically(tween(240)) + fadeIn(tween(200)),
                exit = shrinkVertically(tween(200)) + fadeOut(tween(160))
            ) {
                OpticalLiquidGlassSurface(
                    tokens = tokens,
                    shape = RoundedCornerShape(16.dp),
                    rimWidth = 1.2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                        .height(44.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = tokens.inkSubtle,
                            modifier = Modifier.size(17.dp)
                        )
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = TextStyle(color = tokens.ink, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                            cursorBrush = SolidColor(tokens.ink),
                            modifier = Modifier.weight(1f),
                            decorationBox = { inner ->
                                if (query.isEmpty()) {
                                    Text("Search country, OPM, K-Pop, J-Pop…", color = tokens.inkSubtle, fontSize = 14.sp)
                                }
                                inner()
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            OpticalLiquidGlassSurface(
                tokens = tokens,
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(tokens.cardFill)
                                        .border(1.dp, tokens.cardBorder, CircleShape)
                                        .padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = "FEED TUNED",
                                        color = tokens.ink,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.4.sp
                                    )
                                }
                                if (selectedCountry.code == detectedCountryCode) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(tokens.pillInvBg)
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "DETECTED",
                                            color = tokens.pillInvInk,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.4.sp
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(tokens.cardFill)
                                        .border(1.dp, tokens.cardBorder, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = selectedCountry.code,
                                        color = tokens.ink,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                                Text(
                                    text = selectedCountry.name,
                                    color = tokens.ink,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = selectedCountry.vibe,
                                color = tokens.inkMuted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        CountryArtistCoverFan(artworkUrls = heroArtworkUrls)
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(tokens.divider)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = selectedCountry.artists,
                            color = tokens.inkMuted,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(tokens.cardFill)
                                .border(1.dp, tokens.cardBorder, CircleShape)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "Top 50 ${selectedCountry.code}",
                                color = tokens.ink,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                RegionTabs.forEach { region ->
                    val active = activeRegion == region
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (active) tokens.pillInvBg else tokens.cardFill)
                            .border(
                                width = 1.dp,
                                color = if (active) tokens.pillInvBg else tokens.cardBorder,
                                shape = CircleShape
                            )
                            .derbisPressable(onClick = { activeRegion = region })
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = region,
                            color = if (active) tokens.pillInvInk else tokens.inkMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                contentPadding = PaddingValues(bottom = 96.dp)
            ) {
                item(key = "country-group-box") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(tokens.cardFill)
                            .border(1.dp, tokens.cardBorder, RoundedCornerShape(22.dp))
                    ) {
                        filteredCountries.forEachIndexed { idx, country ->
                            val isSelected = country.code == selectedCountryCode
                            if (idx > 0) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 66.dp, end = 14.dp)
                                        .height(1.dp)
                                        .background(tokens.divider)
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (isSelected) tokens.cardFill else Color.Transparent)
                                    .clickable { onSelectCountry(country.code) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(13.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) tokens.pillInvBg else tokens.cardFill)
                                        .border(
                                            width = 1.dp,
                                            color = if (isSelected) tokens.pillInvBg else tokens.cardBorder,
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = country.code,
                                        color = if (isSelected) tokens.pillInvInk else tokens.ink,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = country.name,
                                        color = tokens.ink,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = country.vibe,
                                        color = tokens.inkMuted,
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) tokens.pillInvBg else Color.Transparent)
                                        .border(
                                            width = 1.5.dp,
                                            color = if (isSelected) tokens.pillInvBg else tokens.inkSubtle,
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = tokens.pillInvInk,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = SetupContentMaxWidth)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.45f to tokens.bg.copy(alpha = 0.88f),
                        1f to tokens.bg
                    )
                )
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            OpticalLiquidGlassButton(
                text = "Continue with ${selectedCountry.name}",
                tokens = tokens,
                onClick = onContinue
            )
        }
    }
}

@Composable
private fun CountryArtistCoverFan(artworkUrls: List<String>) {
    val fallbacks = listOf(
        Color(0xFF2563EB) to Color(0xFFEC4899),
        Color(0xFFF97316) to Color(0xFFBE123C),
        Color(0xFF7C3AED) to Color(0xFF06B6D4)
    )
    Box(modifier = Modifier.size(width = 84.dp, height = 62.dp)) {
        listOf(-10f to Offset(0f, 10f), 2f to Offset(18f, 4f), 12f to Offset(36f, 10f)).forEachIndexed { idx, (rot, pos) ->
            val (c1, c2) = fallbacks[idx % fallbacks.size]
            val url = artworkUrls.getOrNull(idx)
            Box(
                modifier = Modifier
                    .offset(x = pos.x.dp, y = pos.y.dp)
                    .size(46.dp)
                    .graphicsLayer { rotationZ = rot }
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(listOf(c1, c2)))
                    .border(1.4.dp, Color.White.copy(alpha = 0.36f), RoundedCornerShape(12.dp))
            ) {
                if (!url.isNullOrBlank()) {
                    AsyncImage(
                        model = url,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingAppearanceStep(
    tokens: OnboardingGlassTokens,
    lightMode: Boolean,
    artwork: Map<String, List<String>>,
    onSelectLightMode: (Boolean) -> Unit,
    onBack: () -> Unit,
    onContinue: () -> Unit
) {
    val sampleCover = remember(artwork) {
        artwork.values.flatten().firstOrNull { it.isNotBlank() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .derbisSafeTopPadding()
            .navigationBarsPadding()
            .windowInsetsPadding(DerbisHorizontalSafeInsets)
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = SetupContentMaxWidth)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 96.dp)
        ) {
            OnboardingStepChrome(tokens = tokens, activeSegments = 2, onBack = onBack)

            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                Text(
                    text = "STEP 2 · APPEARANCE",
                    color = tokens.inkSubtle,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.15.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Set your atmosphere",
                    color = tokens.ink,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.7).sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Tap Dark or Light to feel the entire Derbis interface transform live.",
                    color = tokens.inkMuted,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            OpticalLiquidGlassSurface(
                tokens = tokens,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(
                                Brush.linearGradient(listOf(Color(0xFF2563EB), Color(0xFFA855F7), Color(0xFFEC4899)))
                            )
                    ) {
                        if (!sampleCover.isNullOrBlank()) {
                            AsyncImage(
                                model = sampleCover,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (lightMode) "NOW PLAYING · LIGHT" else "NOW PLAYING · DARK",
                            color = tokens.inkSubtle,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.7.sp
                        )
                        Text(
                            text = "Multo",
                            color = tokens.ink,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Cup of Joe",
                            color = tokens.inkMuted,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(tokens.segOff)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.62f)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(tokens.ink)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(tokens.pillInvBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = tokens.pillInvInk,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppearanceModeTile(
                    tokens = tokens,
                    title = "Dark",
                    subtitle = "Deep OLED black & obsidian glass.",
                    icon = Icons.Rounded.DarkMode,
                    swatchDark = true,
                    selected = !lightMode,
                    onClick = { onSelectLightMode(false) },
                    modifier = Modifier.weight(1f)
                )
                AppearanceModeTile(
                    tokens = tokens,
                    title = "Light",
                    subtitle = "Clean alabaster & frost crystal glass.",
                    icon = Icons.Rounded.LightMode,
                    swatchDark = false,
                    selected = lightMode,
                    onClick = { onSelectLightMode(true) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(tokens.cardFill)
                    .border(1.dp, tokens.cardBorder, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = tokens.inkMuted,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = "7 Player Skins & Liquid Glass mode are ready anytime in Settings.",
                    color = tokens.inkMuted,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = SetupContentMaxWidth)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.45f to tokens.bg.copy(alpha = 0.88f),
                        1f to tokens.bg
                    )
                )
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            OpticalLiquidGlassButton(
                text = if (lightMode) "Continue with Light Mode" else "Continue with Dark Mode",
                tokens = tokens,
                onClick = onContinue
            )
        }
    }
}

@Composable
private fun AppearanceModeTile(
    tokens: OnboardingGlassTokens,
    title: String,
    subtitle: String,
    icon: ImageVector,
    swatchDark: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val content: @Composable BoxScope.() -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(if (selected) tokens.pillInvBg else tokens.cardFill)
                        .border(1.dp, if (selected) tokens.pillInvBg else tokens.cardBorder, RoundedCornerShape(13.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) tokens.pillInvInk else tokens.ink,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (selected) tokens.pillInvBg else Color.Transparent)
                        .border(1.5.dp, if (selected) tokens.pillInvBg else tokens.inkSubtle, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = tokens.pillInvInk,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(if (swatchDark) Color(0xFF08080A) else Color.White)
                    .border(
                        width = 1.dp,
                        color = if (swatchDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(15.dp)
                    )
                    .padding(10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.6f)
                            .height(7.dp)
                            .clip(CircleShape)
                            .background(if (swatchDark) Color.White else Color(0xFF09090B))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.38f)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background((if (swatchDark) Color.White else Color(0xFF09090B)).copy(alpha = 0.42f))
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(2) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(15.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (swatchDark) Color.White.copy(alpha = 0.13f) else Color.Black.copy(alpha = 0.09f))
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = title, color = tokens.ink, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                Text(text = subtitle, color = tokens.inkMuted, fontSize = 11.5.sp, lineHeight = 15.sp)
            }
        }
    }

    if (selected) {
        OpticalLiquidGlassSurface(
            tokens = tokens,
            shape = RoundedCornerShape(24.dp),
            modifier = modifier.derbisPressable(onClick = onClick),
            content = content
        )
    } else {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(24.dp))
                .background(tokens.cardFill)
                .border(1.dp, tokens.cardBorder, RoundedCornerShape(24.dp))
                .derbisPressable(onClick = onClick),
            content = content
        )
    }
}

@Composable
private fun OnboardingProfileStep(
    tokens: OnboardingGlassTokens,
    name: String,
    selectedIcon: CollabAvatarIcon,
    onNameChange: (String) -> Unit,
    onSelectIcon: (CollabAvatarIcon) -> Unit,
    onBack: () -> Unit,
    onSkip: () -> Unit,
    onContinue: () -> Unit
) {
    val trimmed = name.trim()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .derbisSafeTopPadding()
            .navigationBarsPadding()
            .imePadding()
            .windowInsetsPadding(DerbisHorizontalSafeInsets)
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = SetupContentMaxWidth)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 96.dp)
        ) {
            OnboardingStepChrome(
                tokens = tokens,
                activeSegments = 3,
                onBack = onBack,
                trailing = {
                    Text(
                        text = "Skip",
                        color = tokens.inkMuted,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .derbisPressable(onClick = onSkip)
                            .padding(horizontal = 4.dp, vertical = 6.dp)
                    )
                }
            )

            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                Text(
                    text = "STEP 3 · PROFILE",
                    color = tokens.inkSubtle,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.15.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Make it yours",
                    color = tokens.ink,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.7).sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            OpticalLiquidGlassSurface(
                tokens = tokens,
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, tokens.ink.copy(alpha = 0.24f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedDerbisUserIcon(
                            icon = selectedIcon,
                            size = 78.dp,
                            active = true
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(tokens.cardFill)
                                .border(1.dp, tokens.cardBorder, CircleShape)
                                .padding(horizontal = 9.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = avatarCategoryLabelIcon(selectedIcon.category),
                                contentDescription = null,
                                tint = tokens.ink.copy(alpha = 0.88f),
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = "${selectedIcon.category.uppercase()} · ${selectedIcon.label.uppercase()}",
                                color = tokens.ink.copy(alpha = 0.88f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.6.sp
                            )
                        }
                        Text(
                            text = trimmed.ifEmpty { "Listener" },
                            color = tokens.ink,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(tokens.cardFill)
                            .border(1.dp, tokens.cardBorder, RoundedCornerShape(15.dp))
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicTextField(
                            value = name,
                            onValueChange = onNameChange,
                            singleLine = true,
                            textStyle = TextStyle(color = tokens.ink, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold),
                            cursorBrush = SolidColor(tokens.ink),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { onContinue() }),
                            modifier = Modifier.weight(1f),
                            decorationBox = { inner ->
                                if (name.isEmpty()) {
                                    Text("Enter your name or handle…", color = tokens.inkSubtle, fontSize = 14.5.sp)
                                }
                                inner()
                            }
                        )
                        Text(
                            text = "${name.length}/24",
                            color = tokens.inkSubtle,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            var activeCategoryFilter by remember { mutableStateOf("All") }
            val categories = remember { listOf("All" to "All", "Pet" to "Pets", "Human" to "Humans", "Species" to "Species") }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                categories.forEach { (catKey, catLabel) ->
                    val isCatActive = activeCategoryFilter == catKey
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(32.dp)
                            .clip(CircleShape)
                            .background(if (isCatActive) tokens.pillInvBg else tokens.cardFill)
                            .border(
                                width = 1.dp,
                                color = if (isCatActive) tokens.pillInvBg else tokens.cardBorder,
                                shape = CircleShape
                            )
                            .derbisPressable(onClick = { activeCategoryFilter = catKey }),
                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = avatarCategoryLabelIcon(catKey),
                            contentDescription = null,
                            tint = if (isCatActive) tokens.pillInvInk else tokens.inkMuted,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = catLabel,
                            color = if (isCatActive) tokens.pillInvInk else tokens.inkMuted,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val visibleIcons = remember(activeCategoryFilter) {
                if (activeCategoryFilter == "All") {
                    CollabAvatarIcon.entries
                } else {
                    CollabAvatarIcon.entries.filter { it.category == activeCategoryFilter }
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                visibleIcons.chunked(4).forEach { rowIcons ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        rowIcons.forEach { ic ->
                            val isSel = ic == selectedIcon
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(78.dp)
                                    .clip(RoundedCornerShape(19.dp))
                                    .background(if (isSel) tokens.pillInvBg else tokens.cardFill)
                                    .border(
                                        width = if (isSel) 1.5.dp else 1.dp,
                                        color = if (isSel) tokens.pillInvBg else tokens.cardBorder,
                                        shape = RoundedCornerShape(19.dp)
                                    )
                                    .derbisPressable(onClick = { onSelectIcon(ic) }),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                AnimatedDerbisUserIcon(
                                    icon = ic,
                                    size = 40.dp,
                                    active = isSel
                                )
                                Spacer(modifier = Modifier.height(5.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = avatarCategoryLabelIcon(ic.category),
                                        contentDescription = null,
                                        tint = (if (isSel) tokens.pillInvInk else tokens.ink).copy(alpha = if (isSel) 0.85f else 0.62f),
                                        modifier = Modifier.size(10.dp)
                                    )
                                    Text(
                                        text = ic.label,
                                        color = (if (isSel) tokens.pillInvInk else tokens.ink).copy(alpha = if (isSel) 0.94f else 0.78f),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = SetupContentMaxWidth)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.45f to tokens.bg.copy(alpha = 0.88f),
                        1f to tokens.bg
                    )
                )
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            OpticalLiquidGlassButton(
                text = if (trimmed.isNotEmpty()) "Continue as $trimmed" else "Continue",
                tokens = tokens,
                onClick = onContinue
            )
        }
    }
}

@Composable
private fun OnboardingTasteStep(
    tokens: OnboardingGlassTokens,
    tastes: List<Taste>,
    artwork: Map<String, List<String>>,
    selected: Set<String>,
    onToggle: (String) -> Unit,
    onBack: () -> Unit,
    onSkip: () -> Unit,
    onContinue: () -> Unit
) {
    val count = selected.size
    val ready = count >= 3
    val fallbackGradients = remember {
        listOf(
            Color(0xFF1D4ED8) to Color(0xFFBE185D),
            Color(0xFFDC2626) to Color(0xFF7C3AED),
            Color(0xFF4C1D95) to Color(0xFF0F766E),
            Color(0xFF9A3412) to Color(0xFF1E1B4B),
            Color(0xFFDB2777) to Color(0xFF2563EB),
            Color(0xFF065F46) to Color(0xFF1D4ED8),
            Color(0xFFB91C1C) to Color(0xFFCA8A04),
            Color(0xFF3730A3) to Color(0xFF9D174D)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .derbisSafeTopPadding()
            .navigationBarsPadding()
            .windowInsetsPadding(DerbisHorizontalSafeInsets)
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = SetupContentMaxWidth)
                .fillMaxSize()
        ) {
            OnboardingStepChrome(
                tokens = tokens,
                activeSegments = 4,
                onBack = onBack,
                trailing = {
                    Text(
                        text = "Skip",
                        color = tokens.inkMuted,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .derbisPressable(onClick = onSkip)
                            .padding(horizontal = 4.dp, vertical = 6.dp)
                    )
                }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "STEP 4 · MUSIC TASTE",
                        color = tokens.inkSubtle,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.15.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Pick your sound",
                        color = tokens.ink,
                        fontSize = 27.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.7).sp
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (ready) tokens.pillInvBg else tokens.cardFill)
                        .border(1.dp, if (ready) tokens.pillInvBg else tokens.cardBorder, CircleShape)
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(3.5.dp)) {
                            repeat(3) { i ->
                                val filled = count > i
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                ready -> tokens.pillInvInk
                                                filled -> tokens.ink
                                                else -> tokens.segOff
                                            }
                                        )
                                )
                            }
                        }
                        Text(
                            text = if (ready) "$count Ready" else "$count / 3",
                            color = if (ready) tokens.pillInvInk else tokens.ink,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            val uniqueArtByTasteId = remember(tastes, artwork) {
                val usedKeys = mutableSetOf<String>()
                val allFallbackPool = artwork.values
                    .flatten()
                    .map(::optimizeIntroArtworkUrl540p)
                    .filter { it.isNotBlank() }
                val assigned = mutableMapOf<String, String>()
                tastes.forEach { taste ->
                    val ownCandidates = artwork[taste.id]
                        .orEmpty()
                        .map(::optimizeIntroArtworkUrl540p)
                        .filter { it.isNotBlank() }
                    val picked = ownCandidates.firstOrNull { url ->
                        val key = url.substringBefore('?').substringBefore('=').lowercase()
                        usedKeys.add(key)
                    } ?: allFallbackPool.firstOrNull { url ->
                        val key = url.substringBefore('?').substringBefore('=').lowercase()
                        usedKeys.add(key)
                    }
                    if (!picked.isNullOrBlank()) {
                        assigned[taste.id] = picked
                    }
                }
                assigned
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 142.dp),
                horizontalArrangement = Arrangement.spacedBy(11.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                items(tastes, key = { it.id }) { taste ->
                    val isSelected = taste.id in selected
                    val idx = tastes.indexOf(taste).coerceAtLeast(0)
                    val (c1, c2) = fallbackGradients[idx % fallbackGradients.size]
                    val artUrl = uniqueArtByTasteId[taste.id]

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(122.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Brush.linearGradient(listOf(c1, c2)))
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) tokens.ink else tokens.cardBorder,
                                shape = RoundedCornerShape(22.dp)
                            )
                            .derbisPressable(onClick = { onToggle(taste.id) })
                    ) {
                        if (!artUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = artUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        val s = if (isSelected) 1.06f else 1f
                                        scaleX = s
                                        scaleY = s
                                    }
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0f to Color.Black.copy(alpha = 0.08f),
                                        0.45f to Color.Black.copy(alpha = 0.24f),
                                        1f to Color.Black.copy(alpha = 0.84f)
                                    )
                                )
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) Color.White else Color.Black.copy(alpha = 0.42f))
                                .border(
                                    width = 1.5.dp,
                                    color = if (isSelected) Color.White else Color.White.copy(alpha = 0.52f),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.Black,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(horizontal = 12.dp, vertical = 11.dp)
                        ) {
                            Text(
                                text = taste.label,
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = SetupContentMaxWidth)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.38f to tokens.bg.copy(alpha = 0.90f),
                        1f to tokens.bg
                    )
                )
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OpticalLiquidGlassButton(
                text = if (ready) "Continue ($count selected)" else "Pick ${3 - count} more to tune",
                tokens = tokens,
                enabled = ready,
                trailingArrow = ready,
                onClick = onContinue
            )
            Text(
                text = "Skip for now",
                color = tokens.inkMuted,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(CircleShape)
                    .derbisPressable(onClick = onSkip)
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun OnboardingYoutubeMusicStep(
    tokens: OnboardingGlassTokens,
    account: YoutubeMusicAccount?,
    error: String?,
    restoring: Boolean,
    onBack: () -> Unit,
    onConnect: () -> Unit,
    onFinish: () -> Unit
) {
    val connected = account != null
    val animated = LocalAnimationsEnabled.current
    val pulseTransition = rememberInfiniteTransition(label = "ytm-sync-dots")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .derbisSafeTopPadding()
            .navigationBarsPadding()
            .windowInsetsPadding(DerbisHorizontalSafeInsets)
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = SetupContentMaxWidth)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 136.dp)
        ) {
            OnboardingStepChrome(
                tokens = tokens,
                activeSegments = 5,
                onBack = onBack,
                trailing = {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(tokens.cardFill)
                            .border(1.dp, tokens.cardBorder, CircleShape)
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "OPTIONAL",
                            color = tokens.inkMuted,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
            )

            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                Text(
                    text = "STEP 5 · SYNC LIBRARY",
                    color = tokens.inkSubtle,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.15.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Bring your playlists",
                    color = tokens.ink,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.7).sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Connect YouTube Music to sync your library & likes, or skip and start listening right away.",
                    color = tokens.inkMuted,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            OpticalLiquidGlassSurface(
                tokens = tokens,
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        DerbisPrismaticLogo(size = 68.dp)

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            repeat(4) { i ->
                                val dotAlpha by if (animated && !connected) {
                                    pulseTransition.animateFloat(
                                        initialValue = 0.22f,
                                        targetValue = 0.95f,
                                        animationSpec = infiniteRepeatable(
                                            animation = tween(800, delayMillis = i * 180, easing = FastOutSlowInEasing),
                                            repeatMode = RepeatMode.Reverse
                                        ),
                                        label = "sync-dot-$i"
                                    )
                                } else {
                                    remember(connected) { mutableStateOf(if (connected) 0.92f else 0.45f) }
                                }
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(tokens.ink.copy(alpha = dotAlpha))
                                )
                            }
                        }

                        YoutubeMusicAuthenticIcon(size = 68.dp)
                    }

                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (connected) tokens.pillInvBg else tokens.cardFill)
                            .border(1.dp, if (connected) tokens.pillInvBg else tokens.cardBorder, CircleShape)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (connected) "✓ Connected · Ready to listen" else "Ready to link · No account required",
                            color = if (connected) tokens.pillInvInk else tokens.inkMuted,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (account != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(tokens.cardFill)
                        .border(1.dp, tokens.cardBorder, RoundedCornerShape(22.dp))
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(13.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(tokens.pillInvBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = account.name.trim().take(1).uppercase(Locale.ROOT).ifEmpty { "Y" },
                            color = tokens.pillInvInk,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = account.name.ifBlank { "YouTube Music" },
                            color = tokens.ink,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "YouTube Music · Library synced",
                            color = tokens.inkMuted,
                            fontSize = 12.sp
                        )
                    }
                }
            } else {
                OpticalLiquidGlassSurface(
                    tokens = tokens,
                    shape = RoundedCornerShape(22.dp),
                    rimWidth = 1.2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        YtmFeatureRow(
                            tokens = tokens,
                            icon = Icons.Rounded.Schedule,
                            title = "Optional anytime",
                            subtitle = "Skip now and connect later from Settings whenever you want.",
                            showTopDivider = false
                        )
                        YtmFeatureRow(
                            tokens = tokens,
                            icon = Icons.Rounded.Lock,
                            title = "Private on-device session",
                            subtitle = "Your session stays local with zero tracking or third-party analytics.",
                            showTopDivider = true
                        )
                        YtmFeatureRow(
                            tokens = tokens,
                            icon = Icons.Rounded.MusicNote,
                            title = "Instant library & mixes",
                            subtitle = "Sync liked tracks, playlists, and personal recommendations.",
                            showTopDivider = true
                        )
                    }
                }
            }

            if (!error.isNullOrBlank() && account == null) {
                Text(
                    text = error,
                    color = Color(0xFFFF6B6B),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 12.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = SetupContentMaxWidth)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.38f to tokens.bg.copy(alpha = 0.88f),
                        1f to tokens.bg
                    )
                )
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OpticalLiquidGlassButton(
                text = if (connected) "Start Listening" else "Connect YouTube Music",
                tokens = tokens,
                enabled = connected || !restoring,
                onClick = if (connected) onFinish else onConnect
            )
            if (!connected) {
                TextButton(onClick = onFinish) {
                    Text(
                        text = "Skip & Start Listening",
                        color = tokens.inkMuted,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun YtmFeatureRow(
    tokens: OnboardingGlassTokens,
    icon: ImageVector,
    title: String,
    subtitle: String,
    showTopDivider: Boolean
) {
    if (showTopDivider) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 62.dp, end = 15.dp)
                .height(1.dp)
                .background(tokens.divider)
        )
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 15.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(tokens.cardFill)
                .border(1.dp, tokens.cardBorder, RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tokens.ink,
                modifier = Modifier.size(17.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = tokens.ink, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
            Text(text = subtitle, color = tokens.inkMuted, fontSize = 11.5.sp, lineHeight = 15.5.sp)
        }
    }
}
