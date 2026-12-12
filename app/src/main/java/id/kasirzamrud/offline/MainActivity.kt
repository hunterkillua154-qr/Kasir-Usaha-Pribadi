package id.kasirzamrud.offline

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.viewmodel.compose.viewModel
import id.kasirzamrud.offline.ui.components.FloatingBottomNavBar
import id.kasirzamrud.offline.ui.components.PosDestination
import id.kasirzamrud.offline.ui.screens.DashboardScreen
import id.kasirzamrud.offline.ui.screens.KasirScreen
import id.kasirzamrud.offline.ui.screens.LaporanPengeluaranScreen
import id.kasirzamrud.offline.ui.screens.PengaturanScreen
import id.kasirzamrud.offline.ui.screens.PinLockScreen
import id.kasirzamrud.offline.ui.screens.ProdukStokScreen
import id.kasirzamrud.offline.ui.theme.KasirZamrudTheme
import id.kasirzamrud.offline.ui.viewmodel.PosViewModel
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.memory.MemoryCache
import coil.request.CachePolicy
import kotlinx.coroutines.delay

class KasirZamrudApp : Application(), ImageLoaderFactory {
    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.14)
                    .build()
            }
            .diskCachePolicy(CachePolicy.DISABLED)
            .allowRgb565(true)
            .crossfade(false)
            .build()
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: PosViewModel = viewModel()
            KasirZamrudRoot(viewModel)
        }
    }
}

@Composable
fun KasirZamrudRoot(viewModel: PosViewModel) {
    val state by viewModel.mainState.collectAsState()
    val isUnlocked by viewModel.isUnlocked.collectAsState()
    val snackbarMsg by viewModel.snackbarMessage.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMsg) {
        snackbarMsg?.let { msg ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            viewModel.clearMessage()
        }
    }

    KasirZamrudTheme(darkTheme = state.settings.darkMode) {
        val needPin = state.settings.pinEnabled && !isUnlocked
        Crossfade(
            targetState = needPin,
            animationSpec = tween(120),
            label = "pinCrossfade"
        ) { locked ->
            if (locked) {
                PinLockScreen(
                    storeName = state.settings.storeName,
                    onSubmitPin = { viewModel.unlockWithPin(it) }
                )
            } else {
                var currentTab by rememberSaveable { mutableStateOf(PosDestination.BERANDA) }
                var warmedTabs by remember { mutableStateOf(setOf(PosDestination.BERANDA)) }

                LaunchedEffect(currentTab) {
                    if (currentTab !in warmedTabs) {
                        warmedTabs = warmedTabs + currentTab
                    }
                }

                // Pre-warm seluruh tab di latar belakang agar perpindahan tab langsung mulus tanpa cold composition
                LaunchedEffect(Unit) {
                    for (dest in PosDestination.entries) {
                        if (dest !in warmedTabs) {
                            delay(110)
                            withFrameNanos { }
                            warmedTabs = warmedTabs + dest
                        }
                    }
                }

                BackHandler(enabled = currentTab != PosDestination.BERANDA) {
                    currentTab = PosDestination.BERANDA
                }

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        FloatingBottomNavBar(
                            currentRoute = currentTab.route,
                            onSelect = { dest -> currentTab = dest }
                        )
                    }
                ) { innerPadding ->
                    val bottomSpace = innerPadding.calculateBottomPadding() + 14.dp
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = innerPadding.calculateTopPadding())
                    ) {
                        PosDestination.entries.forEach { tab ->
                            if (tab in warmedTabs) {
                                val isSelected = currentTab == tab
                                val progressState = animateFloatAsState(
                                    targetValue = if (isSelected) 1f else 0f,
                                    animationSpec = tween(durationMillis = 135, easing = FastOutSlowInEasing),
                                    label = "tabTransition_${tab.route}"
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .zIndex(if (isSelected) 1f else 0f)
                                        .layout { measurable, constraints ->
                                            if (!isSelected && progressState.value == 0f) {
                                                layout(constraints.maxWidth, constraints.maxHeight) {}
                                            } else {
                                                val placeable = measurable.measure(constraints)
                                                layout(placeable.width, placeable.height) {
                                                    placeable.placeRelative(0, 0)
                                                }
                                            }
                                        }
                                        .graphicsLayer {
                                            val p = progressState.value
                                            alpha = p
                                            translationX = if (isSelected) (1f - p) * 24f else -(1f - p) * 14f
                                        }
                                        .then(
                                            if (!isSelected) {
                                                Modifier.pointerInput(Unit) {
                                                    awaitPointerEventScope {
                                                        while (true) {
                                                            awaitPointerEvent(PointerEventPass.Initial)
                                                                .changes.forEach { it.consume() }
                                                        }
                                                    }
                                                }
                                            } else Modifier
                                        )
                                ) {
                                    when (tab) {
                                        PosDestination.BERANDA -> DashboardScreen(
                                            state = state,
                                            bottomPadding = bottomSpace,
                                            onOpenKasir = { currentTab = PosDestination.KASIR },
                                            onOpenProduk = { currentTab = PosDestination.PRODUK },
                                            onLoadSeedDemo = { viewModel.loadDemoSeed() }
                                        )
                                        PosDestination.KASIR -> KasirScreen(
                                            viewModel = viewModel,
                                            state = state,
                                            bottomPadding = bottomSpace,
                                            onOpenProduk = { currentTab = PosDestination.PRODUK }
                                        )
                                        PosDestination.PRODUK -> ProdukStokScreen(
                                            viewModel = viewModel,
                                            state = state,
                                            bottomPadding = bottomSpace
                                        )
                                        PosDestination.LAPORAN -> LaporanPengeluaranScreen(
                                            viewModel = viewModel,
                                            state = state,
                                            bottomPadding = bottomSpace
                                        )
                                        PosDestination.PENGATURAN -> PengaturanScreen(
                                            viewModel = viewModel,
                                            state = state,
                                            bottomPadding = bottomSpace
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
