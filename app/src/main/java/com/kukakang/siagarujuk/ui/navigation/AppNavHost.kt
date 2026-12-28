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
import com.kukakang.siagarujuk.domain.channel.ChannelType
import com.kukakang.siagarujuk.domain.model.AttachmentType
import com.kukakang.siagarujuk.domain.model.EmergencyCategory
import com.kukakang.siagarujuk.domain.model.UserRole
import com.kukakang.siagarujuk.ui.screens.CaptureExits
import com.kukakang.siagarujuk.ui.screens.CaptureScreen
import com.kukakang.siagarujuk.ui.screens.CaseDetailScreen
import com.kukakang.siagarujuk.ui.screens.CaseFormScreen
import com.kukakang.siagarujuk.ui.screens.CategorySelectScreen
import com.kukakang.siagarujuk.ui.screens.ContactChainScreen
import com.kukakang.siagarujuk.ui.screens.HomeScreen
import com.kukakang.siagarujuk.ui.screens.NotYetAvailableScreen
import com.kukakang.siagarujuk.ui.screens.RoleSelectScreen
import com.kukakang.siagarujuk.ui.screens.SettingsScreen
import com.kukakang.siagarujuk.util.PermissionHandler
import com.kukakang.siagarujuk.viewmodel.CaptureViewModel
import com.kukakang.siagarujuk.viewmodel.CaseDetailViewModel
import com.kukakang.siagarujuk.viewmodel.CaseFormViewModel
import com.kukakang.siagarujuk.viewmodel.CaseListEvent
import com.kukakang.siagarujuk.viewmodel.CaseListViewModel
import com.kukakang.siagarujuk.viewmodel.ContactChainEvent
import com.kukakang.siagarujuk.viewmodel.ContactChainViewModel
import com.kukakang.siagarujuk.viewmodel.RoleSelectEvent
import com.kukakang.siagarujuk.viewmodel.RoleSelectViewModel
import com.kukakang.siagarujuk.viewmodel.SettingsViewModel
import kotlinx.coroutines.flow.map

/**
 * Graf navigasi. Composable layar hanya menerima state + callback; ViewModel dibuat di sini
 * lewat factory dari [AppContainer] (UI → ViewModel → Domain → Data).
 */
@Composable
fun AppNavHost(
    container: AppContainer,
    /** Kasus dari notifikasi; dibuka di atas beranda. */
    caseToOpen: String? = null,
    onCaseOpened: () -> Unit = {},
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
                    networkStatus = container.networkCondition,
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
                onOpenCase = { navController.navigate(Routes.caseDetail(it)) { launchSingleTop = true } },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) { launchSingleTop = true } },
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
                onSaved = { caseId ->
                    navController.navigate(Routes.caseContact(caseId)) { popUpTo(Routes.HOME) }
                },
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            route = Routes.CASE_CONTACT,
            arguments = listOf(navArgument(Routes.ARG_CASE_ID) { type = NavType.StringType }),
        ) { entry ->
            val caseId = entry.arguments?.getString(Routes.ARG_CASE_ID).orEmpty()
            val vm: ContactChainViewModel = viewModel(
                factory = ContactChainViewModel.factory(
                    caseId = caseId,
                    repository = container.consultationRepository,
                    chain = container.contactChain,
                    networkStatus = container.networkCondition,
                ),
            )
            val state by vm.uiState.collectAsStateWithLifecycle()
            val skipTo by entry.savedStateHandle.getStateFlow<String?>(Routes.RESULT_SKIP_TO, null)
                .collectAsStateWithLifecycle()
            LaunchedEffect(skipTo) {
                val target = ChannelType.entries.firstOrNull { it.name == skipTo } ?: return@LaunchedEffect
                vm.onEvent(ContactChainEvent.SkipTo(target))
                entry.savedStateHandle[Routes.RESULT_SKIP_TO] = null
            }
            ContactChainScreen(
                state = state,
                onEvent = vm::onEvent,
                onCapture = { type -> navController.navigate(Routes.capture(caseId, type)) },
                // Kembali ke beranda atau detail kasus, tergantung dari mana dibuka.
                onDone = { navController.popBackStack(Routes.CASE_CONTACT, inclusive = true) },
            )
        }

        composable(
            route = Routes.CAPTURE,
            arguments = listOf(
                navArgument(Routes.ARG_CASE_ID) { type = NavType.StringType },
                navArgument(Routes.ARG_TYPE) { type = NavType.StringType },
            ),
        ) { entry ->
            val caseId = entry.arguments?.getString(Routes.ARG_CASE_ID)
            val type = entry.arguments?.getString(Routes.ARG_TYPE)
                ?.let { arg -> AttachmentType.entries.firstOrNull { it.name == arg } }
            if (caseId == null || type == null) {
                LaunchedEffect(Unit) { navController.popBackStack() }
                return@composable
            }
            val vm: CaptureViewModel = viewModel(
                factory = CaptureViewModel.factory(
                    caseId = caseId,
                    type = type,
                    repository = container.consultationRepository,
                    storage = container.attachmentStorage,
                    prefs = container.userPrefs.prefs,
                    requestSync = container::requestSync,
                ),
            )
            val state by vm.uiState.collectAsStateWithLifecycle()
            // Hanya menutup layar rekam ini; ketukan ganda tidak ikut menutup layar kontak.
            val close = { navController.popBackStack(Routes.CAPTURE, inclusive = true) }
            val skipTo = { target: ChannelType ->
                navController.previousBackStackEntry?.savedStateHandle?.set(Routes.RESULT_SKIP_TO, target.name)
                close()
            }
            CaptureScreen(
                state = state,
                onEvent = vm::onEvent,
                onSaved = { close() },
                exits = CaptureExits(
                    onBack = { close() },
                    onUseVoiceNote = { skipTo(ChannelType.VOICE_NOTE) },
                    onSkipToText = { skipTo(ChannelType.TEXT) },
                ),
            )
        }

        composable(
            route = Routes.CASE_DETAIL,
            arguments = listOf(navArgument(Routes.ARG_CASE_ID) { type = NavType.StringType }),
        ) { entry ->
            val caseId = entry.arguments?.getString(Routes.ARG_CASE_ID).orEmpty()
            val vm: CaseDetailViewModel = viewModel(
                factory = CaseDetailViewModel.factory(caseId, container.consultationRepository),
            )
            val state by vm.uiState.collectAsStateWithLifecycle()
            CaseDetailScreen(
                state = state,
                onContact = { navController.navigate(Routes.caseContact(caseId)) { launchSingleTop = true } },
                onBack = { navController.popBackStack(Routes.CASE_DETAIL, inclusive = true) },
            )
        }

        composable(Routes.SETTINGS) {
            val vm: SettingsViewModel = viewModel(
                factory = SettingsViewModel.factory(container.userPrefs.prefs, container.settingsActions),
            )
            val state by vm.uiState.collectAsStateWithLifecycle()
            SettingsScreen(
                state = state,
                onEvent = vm::onEvent,
                onChangeRole = { navController.navigate(Routes.ROLE) { popUpTo(Routes.ROLE) { inclusive = true } } },
                onBack = { navController.popBackStack(Routes.SETTINGS, inclusive = true) },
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

    // Setelah NavHost agar grafnya sudah siap. Tombol kembali dari detail menuju beranda.
    LaunchedEffect(caseToOpen) {
        if (caseToOpen != null) {
            navController.navigate(Routes.HOME) { popUpTo(Routes.ROLE) }
            navController.navigate(Routes.caseDetail(caseToOpen))
            onCaseOpened()
        }
    }
}
