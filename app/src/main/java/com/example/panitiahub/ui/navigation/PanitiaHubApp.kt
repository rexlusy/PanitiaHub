package com.example.panitiahub.ui.navigation

import java.util.UUID
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.panitiahub.data.PanitiaAccount
import com.example.panitiahub.data.featureError
import com.example.panitiahub.data.supabase
import com.example.panitiahub.data.toPanitiaAccount
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import androidx.lifecycle.withResumed
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.panitiahub.data.ContactItem
import com.example.panitiahub.data.LogisticsItem
import com.example.panitiahub.data.SampleContactData
import com.example.panitiahub.ui.screens.BorrowFormScreen
import com.example.panitiahub.ui.screens.ContactDetailScreen
import com.example.panitiahub.ui.screens.ContactFormScreen
import com.example.panitiahub.ui.screens.ContactListScreen
import com.example.panitiahub.ui.screens.EventCodeGateScreen
import com.example.panitiahub.ui.screens.ExpenseDetailScreen
import com.example.panitiahub.ui.screens.ExpenseFormScreen
import com.example.panitiahub.ui.screens.ExpenseListScreen
import com.example.panitiahub.ui.screens.HomeScreen
import com.example.panitiahub.ui.screens.LogisticsDetailScreen
import com.example.panitiahub.ui.screens.LogisticsPagerScreen
import com.example.panitiahub.ui.screens.LoginScreen
import com.example.panitiahub.ui.screens.NoticeBoardScreen
import com.example.panitiahub.ui.screens.NoticeDetailScreen
import com.example.panitiahub.ui.screens.NoticeFormScreen
import com.example.panitiahub.ui.screens.OnboardingScreen
import com.example.panitiahub.ui.screens.ProfileScreen
import com.example.panitiahub.ui.screens.RegisterScreen
import com.example.panitiahub.ui.screens.TaskDetailScreen
import com.example.panitiahub.ui.screens.TaskFormScreen
import com.example.panitiahub.ui.screens.TaskListScreen
import com.example.panitiahub.ui.viewmodel.AnnouncementViewModel
import com.example.panitiahub.ui.viewmodel.ContactViewModel
import com.example.panitiahub.ui.viewmodel.ExpenseViewModel
import com.example.panitiahub.ui.viewmodel.LogisticsViewModel
import com.example.panitiahub.ui.viewmodel.TaskViewModel

sealed class Screen(val route: String) {
    // Auth & Onboarding flow
    data object Onboarding : Screen("onboarding")
    data object EventCodeGate : Screen("event_code_gate")
    data object Login : Screen("login")
    data object Register : Screen("register")
    data object Profile : Screen("profile")

    // Home Dashboard Hub
    data object HomeDashboard : Screen("home_dashboard")

    // Modul 1: Contacts
    data object ContactList : Screen("contact_list")
    data object ContactDetail : Screen("contact_detail/{contactId}") {
        fun createRoute(contactId: String) = "contact_detail/$contactId"
    }
    data object ContactForm : Screen("contact_form")

    // Modul 2: Logistics
    data object LogisticsPager : Screen("logistics_pager")
    data object LogisticsDetail : Screen("logistics_detail/{itemId}") {
        fun createRoute(itemId: String) = "logistics_detail/$itemId"
    }
    data object BorrowForm : Screen("borrow_form")

    // Modul 3: Finance / Expense
    data object ExpenseList : Screen("expense_list")
    data object ExpenseDetail : Screen("expense_detail/{expenseId}") {
        fun createRoute(expenseId: String) = "expense_detail/$expenseId"
    }
    data object ExpenseForm : Screen("expense_form")

    // Modul 4: Tasks
    data object TaskList : Screen("task_list")
    data object TaskDetail : Screen("task_detail/{taskId}") {
        fun createRoute(taskId: String) = "task_detail/$taskId"
    }
    data object TaskForm : Screen("task_form")

    // Modul 5: Notice Board
    data object NoticeBoard : Screen("notice_board")
    data object NoticeDetail : Screen("notice_detail/{noticeId}") {
        fun createRoute(noticeId: String) = "notice_detail/$noticeId"
    }
    data object NoticeForm : Screen("notice_form")
}

@Composable
fun PanitiaHubApp() {
    val status by supabase.auth.sessionStatus.collectAsState()
    if (status is SessionStatus.Initializing) {
        Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
            CircularProgressIndicator()
        }
        return
    }
    val account = (status as? SessionStatus.Authenticated)?.session?.user?.toPanitiaAccount()
    var sessionGeneration by rememberSaveable { mutableStateOf(0) }
    key(sessionGeneration) {
        PanitiaNavigation(account, sessionGeneration) { sessionGeneration++ }
    }
}

@Composable
private fun PanitiaNavigation(account: PanitiaAccount?, generation: Int, onSessionChanged: () -> Unit) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var signingOut by remember { mutableStateOf(false) }
    val startRoute = rememberSaveable {
        if (supabase.auth.currentUserOrNull() == null) Screen.Onboarding.route else Screen.HomeDashboard.route
    }

    // Modul 1: Contact ViewModel backed by Supabase
    val contactViewModel: ContactViewModel = viewModel()
    val contactList by contactViewModel.contacts.collectAsState()
    val isContactLoading by contactViewModel.isLoading.collectAsState()
    var selectedContactToEdit by remember { mutableStateOf<ContactItem?>(null) }

    // Modul 2: Logistics ViewModel backed by Supabase
    val logisticsViewModel: LogisticsViewModel = viewModel(key = "logistics-${account?.id}-$generation")

    // Modul 3: Expense ViewModel backed by Supabase
    val expenseViewModel: ExpenseViewModel = viewModel(key = "expenses-${account?.id}-$generation")
    val expenseList by expenseViewModel.expenses.collectAsState()

    // Modul 5: Announcement ViewModel backed by Supabase
    val announcementViewModel: AnnouncementViewModel = viewModel(key = "announcements-${account?.id}-$generation")
    val noticeList by announcementViewModel.announcements.collectAsState()

    val taskViewModel: TaskViewModel = viewModel(key = "tasks-${account?.id}-$generation")
    val taskList by taskViewModel.tasks.collectAsState()

    NavHost(
        navController = navController,
        startDestination = startRoute
    ) {
        // --- AUTH & ONBOARDING ---
        composable(Screen.Onboarding.route) {
            OnboardingScreen(
                onGuestClick = {
                    navController.navigate(Screen.HomeDashboard.route) {
                        popUpTo(Screen.Onboarding.route) { inclusive = true }
                    }
                },
                onContinueClick = {
                    navController.navigate(Screen.EventCodeGate.route)
                },
                onLoginClick = {
                    navController.navigate(Screen.Login.route)
                }
            )
        }

        composable(Screen.EventCodeGate.route) {
            EventCodeGateScreen(
                onBackClick = { navController.popBackStack() },
                onSubmitCode = { _ ->
                    navController.navigate(Screen.HomeDashboard.route) {
                        popUpTo(Screen.Onboarding.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Login.route) {
            LoginScreen(
                onBackClick = { navController.popBackStack() },
                onLoginSuccess = onSessionChanged,
                onRegisterClick = {
                    navController.navigate(Screen.Register.route)
                }
            )
        }

        composable(Screen.Register.route) {
            RegisterScreen(
                onBackClick = { navController.popBackStack() },
                onRegisterSuccess = {
                    if (supabase.auth.currentUserOrNull() != null) {
                        onSessionChanged()
                    } else {
                        Toast.makeText(context, "Periksa email Anda untuk konfirmasi akun, lalu masuk.", Toast.LENGTH_LONG).show()
                        navController.navigate(Screen.Login.route) {
                            popUpTo(Screen.Register.route) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                },
                onLoginClick = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Register.route) { inclusive = true }
                    }
                }
            )
        }

        // --- HOME DASHBOARD HUB ---
        composable(Screen.HomeDashboard.route) {
            val borrowedCount = logisticsViewModel.items.count { !it.isReturned }
            val totalExpense = expenseList.sumOf { it.amount }
            val completedTasks = taskList.count { it.isCompleted }
            val totalTasks = taskList.size
            val noticeCount = noticeList.size

            HomeScreen(
                borrowedCount = borrowedCount,
                totalExpenseAmount = totalExpense,
                completedTaskCount = completedTasks,
                totalTaskCount = totalTasks,
                noticeCount = noticeCount,
                accountName = account?.name,
                accountRole = account?.role,
                onAccountClick = {
                    if (account == null) {
                        navController.navigate(Screen.Login.route) { launchSingleTop = true }
                    } else {
                        navController.navigate(Screen.Profile.route)
                    }
                },
                onNavigateRoute = { route -> navigateBottomBar(navController, route) },
                onNavigateModule = { module ->
                    when (module) {
                        "contacts" -> navController.navigate(Screen.ContactList.route)
                        "logistics" -> navController.navigate(Screen.LogisticsPager.route)
                        "finance" -> navController.navigate(Screen.ExpenseList.route)
                        "tasks" -> navController.navigate(Screen.TaskList.route)
                        "notices" -> navController.navigate(Screen.NoticeBoard.route)
                    }
                }
            )
        }

        composable(Screen.Profile.route) {
            if (account == null) {
                LaunchedEffect(Unit) { navController.navigate(Screen.Login.route) }
            } else {
                ProfileScreen(
                    account = account,
                    onBackClick = { navController.popBackStack() },
                    onSignOut = {
                        if (!signingOut) {
                            signingOut = true
                            scope.launch {
                                try {
                                    supabase.auth.signOut()
                                    onSessionChanged()
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    Toast.makeText(context, featureError(e), Toast.LENGTH_LONG).show()
                                } finally {
                                    signingOut = false
                                }
                            }
                        }
                    }
                )
            }
        }

        // --- MODUL 1: Contacts ---
        composable(Screen.ContactList.route) {
            ContactListScreen(
                contacts = contactList,
                isLoading = isContactLoading,
                onRefresh = { contactViewModel.loadContacts() },
                onContactClick = { contact ->
                    navController.navigate(Screen.ContactDetail.createRoute(contact.id))
                },
                onAddContactClick = {
                    selectedContactToEdit = null
                    navController.navigate(Screen.ContactForm.route)
                },
                onNavigateRoute = { route -> navigateBottomBar(navController, route) }
            )
        }

        composable(
            route = Screen.ContactDetail.route,
            arguments = listOf(navArgument("contactId") { type = NavType.StringType })
        ) { backStackEntry ->
            val contactId = backStackEntry.arguments?.getString("contactId") ?: ""
            val contact = contactList.find { it.id == contactId } ?: contactList.firstOrNull() ?: SampleContactData.initialContacts[0]

            ContactDetailScreen(
                contact = contact,
                onBackClick = { navController.popBackStack() },
                onEditClick = { contactItem ->
                    selectedContactToEdit = contactItem
                    navController.navigate(Screen.ContactForm.route)
                },
                onDeleteClick = { idToDelete ->
                    contactViewModel.deleteContact(idToDelete) {
                        navController.popBackStack()
                    }
                }
            )
        }

        composable(Screen.ContactForm.route) {
            val existingDivisions = contactList
                .filter { it.contactType == "Panitia Pelaksana" }
                .mapNotNull { it.division }
                .filter { it.isNotBlank() }
                .distinct()

            ContactFormScreen(
                onBackClick = {
                    selectedContactToEdit = null
                    navController.popBackStack()
                },
                contactToEdit = selectedContactToEdit,
                existingDivisions = existingDivisions.ifEmpty {
                    listOf("Sie Acara", "Sie Perlengkapan", "Sie Keamanan", "Sie Konsumsi", "Sie Humas")
                },
                onSubmit = { savedContact ->
                    if (selectedContactToEdit != null) {
                        contactViewModel.updateContact(savedContact) {
                            selectedContactToEdit = null
                            navController.popBackStack()
                        }
                    } else {
                        contactViewModel.addContact(savedContact) {
                            navController.popBackStack()
                        }
                    }
                }
            )
        }

        // --- MODUL 2: Logistics ---
        composable(Screen.LogisticsPager.route) {
            LogisticsPagerScreen(
                viewModel = logisticsViewModel,
                onItemClick = { navController.navigate(Screen.LogisticsDetail.createRoute(it.id)) },
                onAddClick = { navController.navigate(Screen.BorrowForm.route) },
                onNavigateRoute = { navigateBottomBar(navController, it) }
            )
        }

        composable(Screen.LogisticsDetail.route, arguments = listOf(navArgument("itemId") { type = NavType.StringType })) { entry ->
            LogisticsDetailScreen(
                viewModel = logisticsViewModel,
                itemId = entry.arguments?.getString("itemId").orEmpty(),
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(Screen.BorrowForm.route) {
            BorrowFormScreen(viewModel = logisticsViewModel, onBackClick = { navController.popBackStack() })
        }

        // --- MODUL 3: Finance / Expense ---
        composable(Screen.ExpenseList.route) {
            LaunchedEffect(expenseViewModel) { expenseViewModel.loadExpenses() }
            ExpenseListScreen(
                expenses = expenseList,
                isLoading = expenseViewModel.isLoading.collectAsState().value,
                errorMessage = expenseViewModel.errorMessage.collectAsState().value,
                onExpenseClick = {
                    expenseViewModel.clearError()
                    navController.navigate(Screen.ExpenseDetail.createRoute(it.id))
                },
                onAddExpenseClick = {
                    expenseViewModel.clearError()
                    navController.navigate(Screen.ExpenseForm.route)
                },
                onNavigateRoute = { navigateBottomBar(navController, it) }
            )
        }

        composable(Screen.ExpenseDetail.route, arguments = listOf(navArgument("expenseId") { type = NavType.StringType })) { entry ->
            val id = entry.arguments?.getString("expenseId")
            val deletedId by expenseViewModel.deletedExpenseId.collectAsState()
            LaunchedEffect(deletedId, id) {
                if (id != null && deletedId == id) entry.lifecycle.withResumed {
                    if (expenseViewModel.consumeDeletedExpense(id)) navController.popBackStack()
                }
            }
            val expense = expenseList.find { it.id == id }
            if (expense == null) {
                LaunchedEffect(id, expenseViewModel) { expenseViewModel.loadExpenses() }
                RecordStatus(expenseViewModel.isLoading.collectAsState().value, expenseViewModel.errorMessage.collectAsState().value) { navController.popBackStack() }
            } else {
                ExpenseDetailScreen(
                    item = expense,
                    errorMessage = expenseViewModel.errorMessage.collectAsState().value,
                    saving = expenseViewModel.isSaving.collectAsState().value,
                    loadPhoto = expenseViewModel::loadReceiptPhoto,
                    onBackClick = { navController.popBackStack() },
                    onEditClick = {
                        expenseViewModel.clearError()
                        navController.navigate("${Screen.ExpenseForm.route}?expenseId=${expense.id}")
                    },
                    onDeleteClick = { expenseViewModel.deleteExpense(expense.id) }
                )
            }
        }

        composable(
            route = "${Screen.ExpenseForm.route}?expenseId={expenseId}",
            arguments = listOf(navArgument("expenseId") { type = NavType.StringType; nullable = true; defaultValue = null })
        ) { entry ->
            val editId = entry.arguments?.getString("expenseId")
            val formId = rememberSaveable { UUID.randomUUID().toString() }
            val savedFormId by expenseViewModel.savedFormId.collectAsState()
            LaunchedEffect(savedFormId, formId) {
                if (savedFormId == formId) entry.lifecycle.withResumed {
                    if (expenseViewModel.consumeSavedForm(formId)) {
                        Toast.makeText(context, "Pengeluaran tersimpan.", Toast.LENGTH_SHORT).show()
                        navController.popBackStack()
                    }
                }
            }
            val original = expenseList.find { it.id == editId }
            if (editId != null && original == null) {
                LaunchedEffect(editId, expenseViewModel) { expenseViewModel.loadExpenses() }
                RecordStatus(expenseViewModel.isLoading.collectAsState().value, expenseViewModel.errorMessage.collectAsState().value) { navController.popBackStack() }
            } else {
                ExpenseFormScreen(
                    initialItem = original,
                    formId = formId,
                    saving = expenseViewModel.isSaving.collectAsState().value,
                    errorMessage = expenseViewModel.errorMessage.collectAsState().value,
                    onBackClick = { navController.popBackStack() },
                    onSubmit = expenseViewModel::saveExpense
                )
            }
        }

        // --- MODUL 4: Tasks ---
        composable(Screen.TaskList.route) {
            val taskError by taskViewModel.errorMessage.collectAsState()
            TaskListScreen(
                tasks = taskList,
                onTaskClick = { task ->
                    navController.navigate(Screen.TaskDetail.createRoute(task.id))
                },
                onToggleTaskCompleted = taskViewModel::toggleTask,
                onAddTaskClick = {
                    taskViewModel.clearError()
                    navController.navigate(Screen.TaskForm.route)
                },
                onNavigateRoute = { route -> navigateBottomBar(navController, route) },
                isLoading = taskViewModel.isLoading.collectAsState().value,
                isSaving = taskViewModel.isSaving.collectAsState().value,
                errorMessage = taskError,
                onRetry = taskViewModel::loadTasks,
                currentUserName = account?.name ?: "Panitia"
            )
        }

        composable(
            route = Screen.TaskDetail.route,
            arguments = listOf(navArgument("taskId") { type = NavType.StringType })
        ) { backStackEntry ->
            val taskId = backStackEntry.arguments?.getString("taskId") ?: ""
            val deletedTaskId by taskViewModel.deletedTaskId.collectAsState()
            LaunchedEffect(deletedTaskId, taskId) {
                if (deletedTaskId == taskId && taskViewModel.consumeDeletedTask(taskId)) {
                    navController.popBackStack()
                }
            }
            val task = taskList.find { it.id == taskId }

            if (task == null) {
                LaunchedEffect(taskId) { taskViewModel.loadTasks() }
                RecordStatus(taskViewModel.isLoading.collectAsState().value, taskViewModel.errorMessage.collectAsState().value) {
                    navController.popBackStack()
                }
            } else {
                TaskDetailScreen(
                    task = task,
                    isSaving = taskViewModel.isSaving.collectAsState().value,
                    errorMessage = taskViewModel.errorMessage.collectAsState().value,
                    onBackClick = { navController.popBackStack() },
                    onToggleCompleted = { taskViewModel.toggleTask(task) },
                    onDeleteClick = { taskViewModel.deleteTask(task.id) }
                )
            }
        }

        composable(Screen.TaskForm.route) {
            val savedTaskId by taskViewModel.savedTaskId.collectAsState()
            val formTaskId = rememberSaveable { UUID.randomUUID().toString() }
            LaunchedEffect(savedTaskId, formTaskId) {
                if (savedTaskId == formTaskId && taskViewModel.consumeSavedTask(formTaskId)) {
                    Toast.makeText(context, "Tugas tersimpan.", Toast.LENGTH_SHORT).show()
                    navController.popBackStack()
                }
            }
            val committeeMembers = contactList
                .filter { it.contactType == "Panitia Pelaksana" }
                .map { it.name }
                .distinct()
            val committeeDivisions = contactList
                .filter { it.contactType == "Panitia Pelaksana" }
                .mapNotNull { it.division }
                .filter { it.isNotBlank() }
                .distinct()

            TaskFormScreen(
                isSaving = taskViewModel.isSaving.collectAsState().value,
                errorMessage = taskViewModel.errorMessage.collectAsState().value,
                onBackClick = { navController.popBackStack() },
                availableCommitteeMembers = committeeMembers.ifEmpty {
                    listOf("Dimas Aditya", "Nadia Putri", "Hania Putri", "Rizky Ramadhan")
                },
                availableDivisions = committeeDivisions.ifEmpty {
                    listOf("Sie Acara", "Sie Perlengkapan", "Sie Keamanan", "Sie Konsumsi", "Sie Humas")
                },
                onSubmit = { newTask -> taskViewModel.saveTask(newTask.copy(id = formTaskId)) }
            )
        }

        // --- MODUL 5: Notice Board ---
        composable(Screen.NoticeBoard.route) {
            LaunchedEffect(announcementViewModel) { announcementViewModel.loadAnnouncements() }
            NoticeBoardScreen(
                notices = noticeList,
                isLoading = announcementViewModel.isLoading.collectAsState().value,
                errorMessage = announcementViewModel.listError.collectAsState().value,
                onRetry = announcementViewModel::loadAnnouncements,
                onNoticeClick = {
                    announcementViewModel.clearSaveError()
                    navController.navigate(Screen.NoticeDetail.createRoute(it.id))
                },
                onAddNoticeClick = {
                    announcementViewModel.clearSaveError()
                    navController.navigate(Screen.NoticeForm.route)
                },
                onNavigateRoute = { navigateBottomBar(navController, it) }
            )
        }

        composable(Screen.NoticeDetail.route, arguments = listOf(navArgument("noticeId") { type = NavType.StringType })) { entry ->
            val id = entry.arguments?.getString("noticeId")
            val deletedId by announcementViewModel.deletedId.collectAsState()
            LaunchedEffect(deletedId, id) {
                if (id != null && deletedId == id) entry.lifecycle.withResumed {
                    if (announcementViewModel.consumeDeleted(id)) {
                        Toast.makeText(context, "Pengumuman dihapus.", Toast.LENGTH_SHORT).show()
                        navController.popBackStack()
                    }
                }
            }
            val notice = noticeList.find { it.id == id }
            if (notice == null) {
                LaunchedEffect(id, announcementViewModel) { announcementViewModel.loadAnnouncements() }
                RecordStatus(announcementViewModel.isLoading.collectAsState().value, announcementViewModel.listError.collectAsState().value) { navController.popBackStack() }
            } else {
                NoticeDetailScreen(
                    notice = notice,
                    onBackClick = { navController.popBackStack() },
                    onEdit = {
                        announcementViewModel.clearSaveError()
                        navController.navigate("${Screen.NoticeForm.route}?noticeId=${notice.id}")
                    },
                    onDelete = { announcementViewModel.deleteAnnouncement(notice.id) },
                    saving = announcementViewModel.isSaving.collectAsState().value,
                    errorMessage = announcementViewModel.saveError.collectAsState().value
                )
            }
        }

        composable(
            route = "${Screen.NoticeForm.route}?noticeId={noticeId}",
            arguments = listOf(navArgument("noticeId") { type = NavType.StringType; nullable = true; defaultValue = null })
        ) { entry ->
            val editId = entry.arguments?.getString("noticeId")
            val original = noticeList.find { it.id == editId }
            if (editId != null && original == null) {
                LaunchedEffect(editId, announcementViewModel) { announcementViewModel.loadAnnouncements() }
                RecordStatus(announcementViewModel.isLoading.collectAsState().value, announcementViewModel.listError.collectAsState().value) { navController.popBackStack() }
                return@composable
            }
            NoticeFormScreen(
                initialItem = original,
                onBackClick = { navController.popBackStack() },
                isSaving = announcementViewModel.isSaving.collectAsState().value,
                errorMessage = announcementViewModel.saveError.collectAsState().value,
                onSubmit = { draft -> announcementViewModel.saveAnnouncement(draft, editId) },
                publishedId = announcementViewModel.publishedId.collectAsState().value,
                activeSenderName = account?.name.orEmpty(),
                activeSenderRole = account?.role.orEmpty(),
                onPublished = { id ->
                    if (navController.currentBackStackEntry == entry && announcementViewModel.consumePublished(id)) {
                        Toast.makeText(context, if (editId == null) "Pengumuman berhasil diterbitkan." else "Perubahan tersimpan.", Toast.LENGTH_SHORT).show()
                        navController.popBackStack()
                    }
                }
            )
        }
    }
}

@Composable
private fun RecordStatus(loading: Boolean, error: String?, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
        if (loading) CircularProgressIndicator() else Text(error ?: "Data tidak ditemukan atau tidak dapat diakses.")
        TextButton(onClick = onBack) { Text("Kembali") }
    }
}

private fun navigateBottomBar(navController: androidx.navigation.NavController, route: String) {
    val targetRoute = when (route) {
        "home" -> Screen.HomeDashboard.route
        "tasks" -> Screen.TaskList.route
        "logistics" -> Screen.LogisticsPager.route
        "finance" -> Screen.ExpenseList.route
        else -> Screen.HomeDashboard.route
    }
    navController.navigate(targetRoute) {
        popUpTo(navController.graph.startDestinationId) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
