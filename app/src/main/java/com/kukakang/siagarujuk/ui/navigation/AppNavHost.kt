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
import com.kukakang.siagarujuk.SessionState
import com.kukakang.siagarujuk.domain.channel.ChannelType
import com.kukakang.siagarujuk.domain.model.AttachmentType
import com.kukakang.siagarujuk.domain.model.EmergencyCategory
import com.kukakang.siagarujuk.domain.model.UserRole
import com.kukakang.siagarujuk.ui.screens.AdminDashboardScreen
import com.kukakang.siagarujuk.ui.screens.CaptureExits
import com.kukakang.siagarujuk.ui.screens.CaptureScreen
import com.kukakang.siagarujuk.ui.screens.CaseDetailScreen
import com.kukakang.siagarujuk.ui.screens.CaseFormScreen
import com.kukakang.siagarujuk.ui.screens.CategorySelectScreen
import com.kukakang.siagarujuk.ui.screens.ContactChainScreen
import com.kukakang.siagarujuk.ui.screens.HomeScreen
import com.kukakang.siagarujuk.ui.screens.LoginScreen
import com.kukakang.siagarujuk.ui.screens.DoctorCaseScreen
import com.kukakang.siagarujuk.ui.screens.DoctorInboxScreen
import com.kukakang.siagarujuk.ui.screens.SettingsScreen
import com.kukakang.siagarujuk.util.PermissionHandler
import com.kukakang.siagarujuk.viewmodel.CaptureViewModel
import com.kukakang.siagarujuk.viewmodel.CaseDetailViewModel
import com.kukakang.siagarujuk.viewmodel.CaseFormViewModel
import com.kukakang.siagarujuk.viewmodel.CaseListEvent
import com.kukakang.siagarujuk.viewmodel.CaseListViewModel
import com.kukakang.siagarujuk.viewmodel.ContactChainEvent
import com.kukakang.siagarujuk.viewmodel.ContactChainViewModel
import com.kukakang.siagarujuk.viewmodel.DoctorCaseViewModel
import com.kukakang.siagarujuk.viewmodel.DoctorInboxViewModel
import com.kukakang.siagarujuk.viewmodel.LoginViewModel
import com.kukakang.siagarujuk.viewmodel.SettingsViewModel
import kotlinx.coroutines.flow.map

/**
 * Graf navigasi. Composable layar hanya menerima state + callback; ViewModel dibuat di sini
 * lewat factory dari [AppContainer] (UI → ViewModel → Domain → Data).
 */
@Composable
fun AppNavHost(
    container: AppContainer,
    /** Dari notifikasi; dibuka di atas beranda atau kotak masuk peran terkait. */
    target: NotificationTarget? = null,
    onTargetOpened: (NotificationTarget) -> Unit = {},
    navController: NavHostController = rememberNavController(),
) {
    val session by container.session.collectAsStateWithLifecycle(SessionState.Loading)

    NavHost(navController = navController, startDestination = Routes.LOGIN) {

        composable(Routes.LOGIN) {
            // Selama sesi belum diketahui atau masih ada, formulir tidak ditampilkan (tanpa kedip).
            if (session != SessionState.LoggedOut) return@composable
            val vm: LoginViewModel = viewModel(factory = LoginViewModel.factory(container::login))
            val state by vm.uiState.collectAsStateWithLifecycle()
            LoginScreen(state = state, onEvent = vm::onEvent)
        }

        composable(Routes.ADMIN_DASHBOARD) {
            AdminDashboardScreen(
                onOpenSettings = { navController.navigate(Routes.SETTINGS) { launchSingleTop = true } },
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
                factory = CaseFormViewModel.factory(
                    category, container.consultationRepository, container::requestSync,
                    currentUser = container::currentUser, onCreated = container::logCaseCreated,
                ),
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
                factory = SettingsViewModel.factory(container.userPrefs.prefs, container.settingsActions, container.profile),
            )
            val state by vm.uiState.collectAsStateWithLifecycle()
            SettingsScreen(
                state = state,
                onEvent = vm::onEvent,
                onBack = { navController.popBackStack(Routes.SETTINGS, inclusive = true) },
            )
        }

        composable(Routes.DOCTOR_INBOX) {
            val vm: DoctorInboxViewModel = viewModel(
                factory = DoctorInboxViewModel.factory(container.consultationRepository, container.networkCondition),
            )
            val state by vm.uiState.collectAsStateWithLifecycle()
            DoctorInboxScreen(
                state = state,
                onOpenCase = { navController.navigate(Routes.doctorCase(it)) { launchSingleTop = true } },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) { launchSingleTop = true } },
            )
        }

        composable(
            route = Routes.DOCTOR_CASE,
            arguments = listOf(navArgument(Routes.ARG_CASE_ID) { type = NavType.StringType }),
        ) { entry ->
            val vm: DoctorCaseViewModel = viewModel(
                factory = DoctorCaseViewModel.factory(
                    caseId = entry.arguments?.getString(Routes.ARG_CASE_ID).orEmpty(),
                    repository = container.consultationRepository,
                    sendReply = container.replySender::send,
                ),
            )
            val state by vm.uiState.collectAsStateWithLifecycle()
            DoctorCaseScreen(
                state = state,
                onEvent = vm::onEvent,
                onBack = { navController.popBackStack(Routes.DOCTOR_CASE, inclusive = true) },
            )
        }
    }

    // Setelah NavHost agar grafnya sudah siap. Sesi menentukan layar awal; riwayat akun lama dibuang.
    LaunchedEffect(session, target) {
        val current = session
        if (current == SessionState.Loading) return@LaunchedEffect
        val atLogin = navController.currentDestination?.route == Routes.LOGIN
        val opened = target?.takeIf { current is SessionState.LoggedIn && it.role == current.user.role }
        when (current) {
            SessionState.Loading -> Unit
            SessionState.LoggedOut -> if (!atLogin) navController.navigateAsRoot(Routes.LOGIN)
            is SessionState.LoggedIn ->
                if (atLogin || opened != null) navController.navigateAsRoot(startRouteOf(current.user.role))
        }
        opened?.caseId?.let {
            navController.navigate(if (opened.role == UserRole.DOKTER) Routes.doctorCase(it) else Routes.caseDetail(it))
        }
        target?.let(onTargetOpened)
    }
}

private fun NavHostController.navigateAsRoot(route: String) = navigate(route) { popUpTo(0) { inclusive = true } }

private fun startRouteOf(role: UserRole) = when (role) {
    UserRole.PETUGAS -> Routes.HOME
    UserRole.DOKTER -> Routes.DOCTOR_INBOX
    UserRole.ADMIN -> Routes.ADMIN_DASHBOARD
}
