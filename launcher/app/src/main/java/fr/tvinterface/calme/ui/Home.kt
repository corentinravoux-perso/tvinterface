package fr.tvinterface.calme.ui

import android.graphics.BitmapFactory
import android.util.Log
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import fr.tvinterface.calme.ENTRIES
import fr.tvinterface.calme.Entry
import fr.tvinterface.calme.InstalledApp
import fr.tvinterface.calme.PHOTO_MINUTES
import fr.tvinterface.calme.Photo
import fr.tvinterface.calme.appIcon
import fr.tvinterface.calme.jellyfinReady
import fr.tvinterface.calme.SETTINGS_ENTRY
import fr.tvinterface.calme.SOURCES_ENTRY
import fr.tvinterface.calme.TvRemote
import fr.tvinterface.calme.TvSource
import fr.tvinterface.calme.Target
import fr.tvinterface.calme.photoAt
import fr.tvinterface.calme.resolve
import fr.tvinterface.calme.wakeJellyfin
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val IDLE_MS = 120_000L
private const val WAKE_USUAL_MS = 70_000
private const val WAKE_REST_MS = 170_000
private val CLOCK = DateTimeFormatter.ofPattern("HH:mm", Locale.FRENCH)
private val DATE = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRENCH)

/** Height of one line of the list; the small lines below the gap are shorter. */
private val ROW = 46.dp
private val ICON = 30.dp
private val SMALL_ROW = 32.dp
private val SETTINGS_GAP = 18.dp

/**
 * The home screen: a photograph (nature, travel, animals) changing every few
 * minutes, the apps as a short list on the left, the clock on the right.
 *
 * [resumes] changes each time the screen comes back, so the clock and focus
 * refresh after the TV wakes or an app closes.
 */
@Composable
fun Home(installed: List<InstalledApp>, resumes: Int, onOpen: (Entry) -> Unit) {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(resumes) {
        while (true) {
            now = LocalDateTime.now()
            delay((60 - now.second) * 1000L)
        }
    }

    var lastInput by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var awake by remember { mutableStateOf(true) }
    LaunchedEffect(resumes) {
        lastInput = System.currentTimeMillis()
        awake = true
        while (true) {
            delay(5_000)
            if (System.currentTimeMillis() - lastInput > IDLE_MS) awake = false
        }
    }
    var swallowNextUp by remember { mutableStateOf(false) }
    val chrome by animateFloatAsState(if (awake) 1f else 0f, tween(1600), label = "chrome")

    val photo = photoAt(now)
    Box(
        Modifier
            .fillMaxSize()
            .background(Palette.Night)
            .onPreviewKeyEvent { event ->
                lastInput = System.currentTimeMillis()
                when {
                    // The first key after the screen went quiet only wakes it.
                    !awake && event.type == KeyEventType.KeyDown -> {
                        awake = true
                        swallowNextUp = true
                        true
                    }
                    swallowNextUp && event.type == KeyEventType.KeyUp -> {
                        swallowNextUp = false
                        true
                    }
                    else -> false
                }
            },
    ) {
        Landscape(photo)
        Shade(Modifier.alpha(chrome))

        Column(
            Modifier
                .align(Alignment.TopEnd)
                .padding(top = 40.dp, end = 60.dp)
                .alpha(chrome),
            horizontalAlignment = Alignment.End,
        ) {
            BasicText(now.format(CLOCK), style = Type.Clock)
            BasicText(now.format(DATE), style = Type.Date, modifier = Modifier.padding(end = 3.dp))
        }

        Menu(
            installed = installed,
            resumes = resumes,
            onOpen = onOpen,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 8.dp, top = 20.dp)
                .alpha(chrome),
        )

        Column(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 60.dp, bottom = 36.dp)
                .alpha(0.4f + 0.6f * chrome),
            horizontalAlignment = Alignment.End,
        ) {
            BasicText(photo.place, style = Type.Place)
        }
    }
}

/**
 * The photograph. Each one drifts slowly (a gentle zoom and pan) for as long
 * as it is shown, and the next fades in over it.
 */
@Composable
private fun Landscape(photo: Photo) {
    val context = LocalContext.current
    Crossfade(photo, animationSpec = tween(6000, easing = LinearEasing), label = "photo") { p ->
        val bitmap = remember(p) {
            context.assets.open(p.asset).use { BitmapFactory.decodeStream(it).asImageBitmap() }
        }
        val drift = remember(p) { Animatable(0f) }
        LaunchedEffect(p) { drift.animateTo(1f, tween(PHOTO_MINUTES * 60_000 + 12_000, easing = LinearEasing)) }
        // Alternate the direction of the pan from one photo to the next.
        val dir = if (p.slug.hashCode() % 2 == 0) 1f else -1f
        Image(
            bitmap, null,
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val t = drift.value
                    val s = 1.04f + 0.06f * t
                    scaleX = s
                    scaleY = s
                    translationX = size.width * 0.018f * (t - 0.5f) * dir
                    translationY = size.height * 0.008f * (0.5f - t)
                },
            contentScale = ContentScale.Crop,
        )
    }
}

/** Darkens the left, top and bottom edges just enough for light text. */
@Composable
private fun Shade(modifier: Modifier) {
    Box(modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.6f)
                .background(
                    Brush.horizontalGradient(
                        0f to Color.Black.copy(alpha = 0.55f),
                        0.5f to Color.Black.copy(alpha = 0.24f),
                        1f to Color.Transparent,
                    ),
                ),
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(200.dp)
                .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.42f), Color.Transparent))),
        )
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(120.dp)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.4f)))),
        )
    }
}

/** One line of the list on the left. Lines after [MenuList]'s `smallFrom` are set small, after a gap. */
private class MenuLine(val label: String, val note: String?, val icon: ImageBitmap? = null, val action: () -> Unit)

/** What the list on the left shows: the apps, the TV's inputs, how to cast, or the NAS starting. */
private sealed interface Panel {
    data object Apps : Panel
    data class Sources(val status: String?, val sources: List<TvSource>) : Panel
    data object Cast : Panel
    data class Waking(val entry: Entry) : Panel
}

@Composable
private fun Menu(
    installed: List<InstalledApp>,
    resumes: Int,
    onOpen: (Entry) -> Unit,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tv = remember { TvRemote(context) }
    var panel by remember { mutableStateOf<Panel>(Panel.Apps) }
    LaunchedEffect(resumes) { panel = Panel.Apps }
    val iconPx = with(LocalDensity.current) { (ICON * 2).roundToPx() }
    val icons = remember(installed) {
        ENTRIES.associateWith { e -> (e.target as? Target.App)?.let { t -> resolve(t, installed)?.let { appIcon(context, it, iconPx) } } }
    }

    fun showSources() {
        panel = Panel.Sources("Connexion à la TV…", emptyList())
        scope.launch {
            panel = try {
                Panel.Sources(null, withContext(Dispatchers.IO) { tv.sources() })
            } catch (e: Exception) {
                Log.w("Calme", "TV unreachable", e)
                Panel.Sources("TV injoignable. Si elle le demande, acceptez la connexion avec sa télécommande.", emptyList())
            }
        }
    }

    fun openOnNas(entry: Entry) {
        scope.launch { if (jellyfinReady()) onOpen(entry) else panel = Panel.Waking(entry) }
    }

    when (val p = panel) {
        Panel.Apps -> {
            val entries = ENTRIES + SOURCES_ENTRY + SETTINGS_ENTRY
            MenuList(
                key = "apps",
                lines = entries.map { entry ->
                    val missing = entry.target is Target.App && resolve(entry.target, installed) == null
                    MenuLine(entry.label, if (missing) "à installer" else null, icons[entry]) {
                        when {
                            entry.target == Target.Sources -> showSources()
                            entry.onNas && !missing -> openOnNas(entry)
                            else -> onOpen(entry)
                        }
                    }
                },
                smallFrom = ENTRIES.size,
                resumes = resumes,
                onBack = null,
                modifier = modifier,
            )
        }
        is Panel.Sources -> Column(modifier) {
            MenuList(
                key = "sources:" + p.sources.size,
                lines = listOf(MenuLine("Chromecast", "Freebox Player POP") { panel = Panel.Cast }) + p.sources.map { source ->
                    MenuLine(source.label, if (source.connected) null else "rien de branché") {
                        scope.launch {
                            runCatching { withContext(Dispatchers.IO) { tv.show(source) } }
                                .onFailure { panel = Panel.Sources("La TV n'a pas répondu.", p.sources) }
                        }
                    }
                } + MenuLine("Retour", null) { panel = Panel.Apps },
                smallFrom = p.sources.size + 1,
                resumes = resumes,
                onBack = { panel = Panel.Apps },
                modifier = Modifier,
            )
            if (p.status != null) {
                BasicText(
                    p.status,
                    style = Type.Note,
                    modifier = Modifier.padding(start = 30.dp, top = 18.dp).width(360.dp),
                )
            }
        }
        Panel.Cast -> Column(modifier) {
            Column(Modifier.padding(start = 30.dp, bottom = 22.dp).width(400.dp)) {
                BasicText("Prêt à diffuser", style = Type.Entry)
                BasicText(
                    "Sur votre téléphone, touchez l'icône Cast dans une app (YouTube, Netflix, photos…) " +
                        "puis choisissez « Freebox Player POP ». La TV passe d'elle-même sur la diffusion.",
                    style = Type.Date,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
            MenuList(
                key = "cast",
                lines = listOf(MenuLine("Retour", null) { showSources() }),
                smallFrom = 0,
                resumes = resumes,
                onBack = { showSources() },
                modifier = Modifier,
            )
        }
        is Panel.Waking -> Waking(p.entry, resumes, onOpen, onBack = { panel = Panel.Apps }, modifier)
    }
}

/**
 * The NAS was off: switches it on, then opens [entry] by itself. Leaving this
 * panel stops the wait, so nothing opens over what is watched next.
 */
@Composable
private fun Waking(entry: Entry, resumes: Int, onOpen: (Entry) -> Unit, onBack: () -> Unit, modifier: Modifier) {
    var attempt by remember { mutableIntStateOf(1) }
    var failed by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(attempt) {
        failed = false
        progress.snapTo(0f)
        // Quick for the usual minute, then slower and slower: it never claims to be done.
        launch {
            progress.animateTo(0.85f, tween(WAKE_USUAL_MS, easing = LinearEasing))
            progress.animateTo(1f, tween(WAKE_REST_MS, easing = LinearOutSlowInEasing))
        }
        if (wakeJellyfin()) onOpen(entry) else failed = true
    }

    Column(modifier) {
        Column(Modifier.padding(start = 30.dp, bottom = 22.dp).width(400.dp)) {
            BasicText(if (failed) "Le NAS ne répond pas" else "Le NAS démarre", style = Type.Entry)
            BasicText(
                if (failed) {
                    "Vérifiez qu'il est branché, ou appuyez sur son bouton."
                } else {
                    "${entry.label} s'ouvrira tout seul, dans une minute environ."
                },
                style = Type.Date,
                modifier = Modifier.padding(top = 12.dp),
            )
            if (!failed) {
                Box(
                    Modifier
                        .padding(top = 24.dp)
                        .width(280.dp)
                        .height(2.dp)
                        .background(Palette.Paper.copy(alpha = 0.22f), RoundedCornerShape(1.dp)),
                ) {
                    Box(
                        Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progress.value)
                            .background(Palette.Lichen, RoundedCornerShape(1.dp)),
                    )
                }
            }
        }
        MenuList(
            key = "waking:$failed",
            lines = if (failed) {
                listOf(MenuLine("Réessayer", null) { attempt++ }, MenuLine("Retour", null, action = onBack))
            } else {
                listOf(MenuLine("Annuler", null, action = onBack))
            },
            smallFrom = 0,
            resumes = resumes,
            onBack = onBack,
            modifier = Modifier,
        )
    }
}

@Composable
private fun MenuList(
    key: String,
    lines: List<MenuLine>,
    smallFrom: Int,
    resumes: Int,
    onBack: (() -> Unit)?,
    modifier: Modifier,
) = key(key) {
    val requesters = remember { List(lines.size) { FocusRequester() } }
    var focused by remember { mutableIntStateOf(0) }
    var hasFocus by remember { mutableStateOf(false) }

    LaunchedEffect(resumes) { requesters[focused].requestFocus() }

    Box(
        modifier
            .onFocusChanged { hasFocus = it.hasFocus }
            .onPreviewKeyEvent { event ->
                val back = onBack != null && event.key == Key.Back
                if (back && event.type == KeyEventType.KeyUp) onBack?.invoke()
                back
            },
    ) {
        // One short mark that glides to the focused line.
        val centre = if (focused < smallFrom) {
            ROW * focused + ROW / 2
        } else {
            ROW * smallFrom + SETTINGS_GAP + SMALL_ROW * (focused - smallFrom) + SMALL_ROW / 2
        }
        val y by animateDpAsState(
            centre - 1.dp,
            tween(300, easing = FastOutSlowInEasing),
            label = "mark-y",
        )
        val markAlpha by animateFloatAsState(if (hasFocus) 1f else 0f, tween(240), label = "mark")
        Box(
            Modifier
                .offset(y = y)
                .alpha(markAlpha)
                .width(16.dp)
                .height(2.dp)
                .background(Palette.Lichen, RoundedCornerShape(1.dp)),
        )
        Column(Modifier.padding(start = 30.dp)) {
            lines.forEachIndexed { i, line ->
                if (i == smallFrom) Spacer(Modifier.height(SETTINGS_GAP))
                Line(
                    line = line,
                    small = i >= smallFrom,
                    isFocused = hasFocus && focused == i,
                    modifier = Modifier
                        .focusRequester(requesters[i])
                        .onFocusChanged { if (it.isFocused) focused = i }
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                            line.action()
                        },
                )
            }
        }
    }
}

@Composable
private fun Line(line: MenuLine, small: Boolean, isFocused: Boolean, modifier: Modifier) {
    val strength by animateFloatAsState(if (isFocused) 1f else 0.68f, tween(260), label = "strength")
    val shift by animateDpAsState(
        if (isFocused) 6.dp else 0.dp, tween(300, easing = FastOutSlowInEasing), label = "shift",
    )
    Row(modifier.height(if (small) SMALL_ROW else ROW), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.offset(x = shift).alpha(strength), verticalAlignment = Alignment.CenterVertically) {
            if (!small) {
                if (line.icon != null) {
                    Image(
                        line.icon, null,
                        Modifier.size(ICON).clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop,
                    )
                } else {
                    Box(Modifier.size(ICON).background(Palette.Paper.copy(alpha = 0.12f), RoundedCornerShape(8.dp)))
                }
                Spacer(Modifier.width(16.dp))
            }
            BasicText(line.label, style = if (small) Type.Settings else Type.Entry)
            if (line.note != null) {
                BasicText(line.note, style = Type.Note, modifier = Modifier.padding(start = 14.dp).alpha(0.75f))
            }
        }
    }
}
