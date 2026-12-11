package id.kasirzamrud.offline

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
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
    val kasir by viewModel.kasir.collectAsState()
    val isUnlocked by viewModel.isUnlocked.collectAsState()
    val snackbarMsg by viewModel.snackbarMessage.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMsg) {
        snackbarMsg?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    KasirZamrudTheme(darkTheme = state.settings.darkMode) {
        val needPin = state.settings.pinEnabled && !isUnlocked
        Crossfade(targetState = needPin, label = "pinCrossfade") { locked ->
            if (locked) {
                PinLockScreen(
                    storeName = state.settings.storeName,
                    onSubmitPin = { viewModel.unlockWithPin(it) }
                )
            } else {
                val navController = rememberNavController()
                val backStack by navController.currentBackStackEntryAsState()
                val currentRoute = backStack?.destination?.route

                val navigateTab: (PosDestination) -> Unit = { dest ->
                    if (currentRoute != dest.route) {
                        navController.navigate(dest.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                }

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        FloatingBottomNavBar(
                            currentRoute = currentRoute,
                            onSelect = navigateTab
                        )
                    }
                ) { innerPadding ->
                    val bottomSpace = innerPadding.calculateBottomPadding() + 14.dp
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = innerPadding.calculateTopPadding())
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = PosDestination.BERANDA.route,
                            enterTransition = { fadeIn(animationSpec = tween(90)) },
                            exitTransition = { fadeOut(animationSpec = tween(90)) },
                            popEnterTransition = { fadeIn(animationSpec = tween(90)) },
                            popExitTransition = { fadeOut(animationSpec = tween(90)) }
                        ) {
                            composable(PosDestination.BERANDA.route) {
                                DashboardScreen(
                                    state = state,
                                    bottomPadding = bottomSpace,
                                    onOpenKasir = { navigateTab(PosDestination.KASIR) },
                                    onOpenProduk = { navigateTab(PosDestination.PRODUK) },
                                    onLoadSeedDemo = { viewModel.loadDemoSeed() }
                                )
                            }
                            composable(PosDestination.KASIR.route) {
                                KasirScreen(
                                    viewModel = viewModel,
                                    state = state,
                                    kasir = kasir,
                                    bottomPadding = bottomSpace,
                                    onOpenProduk = { navigateTab(PosDestination.PRODUK) }
                                )
                            }
                            composable(PosDestination.PRODUK.route) {
                                ProdukStokScreen(
                                    viewModel = viewModel,
                                    state = state,
                                    bottomPadding = bottomSpace
                                )
                            }
                            composable(PosDestination.LAPORAN.route) {
                                LaporanPengeluaranScreen(
                                    viewModel = viewModel,
                                    state = state,
                                    bottomPadding = bottomSpace
                                )
                            }
                            composable(PosDestination.PENGATURAN.route) {
                                PengaturanScreen(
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
