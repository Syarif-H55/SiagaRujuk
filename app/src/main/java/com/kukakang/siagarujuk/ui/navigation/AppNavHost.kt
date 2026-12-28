package com.kukakang.siagarujuk.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.kukakang.siagarujuk.AppContainer
import com.kukakang.siagarujuk.domain.model.EmergencyCategory
import com.kukakang.siagarujuk.domain.model.UserRole
import com.kukakang.siagarujuk.ui.screens.CaseFormScreen
import com.kukakang.siagarujuk.ui.screens.CategorySelectScreen
import com.kukakang.siagarujuk.ui.screens.HomeScreen
import com.kukakang.siagarujuk.ui.screens.NotYetAvailableScreen
import com.kukakang.siagarujuk.ui.screens.RoleSelectScreen
import com.kukakang.siagarujuk.viewmodel.CaseFormViewModel
import com.kukakang.siagarujuk.util.PermissionHandler
import com.kukakang.siagarujuk.viewmodel.CaseListEvent
import com.kukakang.siagarujuk.viewmodel.CaseListViewModel
import com.kukakang.siagarujuk.viewmodel.RoleSelectEvent
import com.kukakang.siagarujuk.viewmodel.RoleSelectViewModel
import kotlinx.coroutines.flow.map

/**
 * Graf navigasi. Composable layar hanya menerima state + callback; ViewModel dibuat di sini
 * lewat factory dari [AppContainer] (UI → ViewModel → Domain → Data).
 */
@Composable
fun AppNavHost(
    container: AppContainer,
    navController: NavHostController = rememberNavController(),
) {
    NavHost(navController = navController, startDestination = Routes.ROLE) {

        composable(Routes.ROLE) {
            val vm: RoleSelectViewModel = viewModel(factory = RoleSelectViewModel.factory(container.userPrefs::setRole))
            RoleSelectScreen(
                onRoleChosen = { role ->
                    vm.onEvent(RoleSelectEvent.RoleChosen(role))
                    navController.navigate(if (role == UserRole.PETUGAS) Routes.HOME else Routes.DOCTOR_INBOX)
                },
            )
        }

        composable(Routes.HOME) {
            val vm: CaseListViewModel = viewModel(
                factory = CaseListViewModel.factory(
                    repository = container.consultationRepository,
                    networkStatus = container.networkMonitor.status,
                    notificationAsked = container.userPrefs.prefs.map { it.notificationAsked },
                    saveNotificationAsked = container.userPrefs::setNotificationAsked,
                ),
            )
            val state by vm.uiState.collectAsStateWithLifecycle()
            PermissionHandler.RequestNotificationPermission(
                shouldAsk = state.shouldAskNotification,
                onAsked = { vm.onEvent(CaseListEvent.NotificationAsked) },
            )
            HomeScreen(
                state = state,
                onNewCase = { navController.navigate(Routes.NEW_CATEGORY) },
                onBack = { navController.popBackStack() },
            )
        }

        composable(Routes.NEW_CATEGORY) {
            CategorySelectScreen(
                onCategorySelected = { navController.navigate(Routes.newForm(it)) },
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            route = Routes.NEW_FORM,
            arguments = listOf(navArgument(Routes.ARG_CATEGORY) { type = NavType.StringType }),
        ) { entry ->
            val category = entry.arguments?.getString(Routes.ARG_CATEGORY)
                ?.let { arg -> EmergencyCategory.entries.firstOrNull { it.name == arg } }
            if (category == null) {
                // Argumen rusak: kembali, jangan crash.
                LaunchedEffect(Unit) { navController.popBackStack() }
                return@composable
            }
            val vm: CaseFormViewModel = viewModel(
                factory = CaseFormViewModel.factory(category, container.consultationRepository, container::requestSync),
            )
            val state by vm.uiState.collectAsStateWithLifecycle()
            CaseFormScreen(
                state = state,
                onEvent = vm::onEvent,
                // Rantai kontak (case/{id}/contact) baru ada di M5; untuk M3 kembali ke beranda.
                onSaved = { navController.popBackStack(Routes.HOME, inclusive = false) },
                onBack = { navController.popBackStack() },
            )
        }

        composable(Routes.DOCTOR_INBOX) {
            NotYetAvailableScreen(
                title = "Kotak masuk",
                message = "Kotak masuk dokter belum tersedia (milestone M6).",
                onBack = { navController.popBackStack() },
            )
        }
    }
}
