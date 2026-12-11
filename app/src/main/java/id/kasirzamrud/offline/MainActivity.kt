package id.kasirzamrud.offline

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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

class KasirZamrudApp : Application(), ImageLoaderFactory {
    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.12)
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
                        AnimatedContent(
                            targetState = currentTab,
                            transitionSpec = {
                                (fadeIn(animationSpec = tween(85)))
                                    .togetherWith(fadeOut(animationSpec = tween(45)))
                                    .using(SizeTransform(clip = false))
                            },
                            label = "tabTransition"
                        ) { tab ->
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
