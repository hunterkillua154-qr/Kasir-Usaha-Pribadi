package id.kasirzamrud.offline

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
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

class KasirZamrudApp : Application()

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

                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        FloatingBottomNavBar(
                            currentRoute = currentRoute,
                            onSelect = { dest ->
                                navController.navigate(dest.route) {
                                    popUpTo(PosDestination.BERANDA.route) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = innerPadding.calculateTopPadding())
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = PosDestination.BERANDA.route
                        ) {
                            composable(PosDestination.BERANDA.route) {
                                DashboardScreen(
                                    state = state,
                                    onOpenKasir = { navController.navigate(PosDestination.KASIR.route) },
                                    onOpenProduk = { navController.navigate(PosDestination.PRODUK.route) },
                                    onLoadSeedDemo = { viewModel.loadDemoSeed() }
                                )
                            }
                            composable(PosDestination.KASIR.route) {
                                KasirScreen(viewModel = viewModel, state = state, kasir = kasir)
                            }
                            composable(PosDestination.PRODUK.route) {
                                ProdukStokScreen(viewModel = viewModel, state = state)
                            }
                            composable(PosDestination.LAPORAN.route) {
                                LaporanPengeluaranScreen(viewModel = viewModel, state = state)
                            }
                            composable(PosDestination.PENGATURAN.route) {
                                PengaturanScreen(viewModel = viewModel, state = state)
                            }
                        }
                    }
                }
            }
        }
    }
}
