package com.example.ui.screens

import android.app.DatePickerDialog
import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.TavenIndigo
import com.example.ui.theme.TavenIndigoSoft
import com.example.ui.theme.TavenMutedText
import com.example.ui.theme.TavenObsidian
import com.example.ui.theme.TavenOutlineLight
import com.example.ui.theme.TavenSurfaceSoft
import com.example.ui.theme.TavenWhite
import com.example.util.isValidNamePart
import com.example.util.sanitizeNameInput
import com.example.util.splitFullName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar
import java.util.Locale

private fun copyAvatarToInternalStorage(context: Context, uid: String, uri: Uri): String? {
    return runCatching {
        val dir = File(context.filesDir, "avatars").apply { if (!exists()) mkdirs() }
        val safeUid = uid.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "user" }
        val target = File(dir, "avatar_$safeUid.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output ->
                input.copyTo(output)
            }
        } ?: return null
        target.absolutePath
    }.getOrNull()
}

private fun deleteLocalAvatar(path: String?) {
    if (path.isNullOrBlank()) return
    runCatching { File(path).takeIf { it.exists() }?.delete() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSettingsScreen(
    uid: String,
    strings: AppStrings,
    currentFullName: String,
    currentEmail: String,
    currentAvatarPath: String?,
    currentAvatarUrl: String? = null,
    currentBirthDate: String?,
    currentGenderCode: String?,
    isSuperAdmin: Boolean,
    onBack: () -> Unit,
    onSaveProfileDetails: (
        firstName: String,
        lastName: String,
        avatarPath: String?,
        birthDate: String?,
        genderCode: String?,
        onComplete: (Boolean) -> Unit
    ) -> Unit,
    onUploadAvatar: ((Context, Uri, String?, (Result<String>) -> Unit) -> Unit)? = null,
    onRemoveAvatar: (((Boolean) -> Unit) -> Unit)? = null,
    onRequestEmailUpdate: (newEmail: String, onComplete: (Result<Unit>) -> Unit) -> Unit,
    onSignOut: () -> Unit,
    onScheduleDeleteProfile: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val initialParts = remember(currentFullName) { splitFullName(currentFullName) }
    var firstName by remember(currentFullName) { mutableStateOf(sanitizeNameInput(initialParts.first)) }
    var lastName by remember(currentFullName) { mutableStateOf(sanitizeNameInput(initialParts.second)) }
    var avatarPath by remember(currentAvatarPath) { mutableStateOf(currentAvatarPath) }
    var birthDate by remember(currentBirthDate) { mutableStateOf(currentBirthDate.orEmpty()) }
    var genderCode by remember(currentGenderCode) { mutableStateOf(currentGenderCode.orEmpty()) }
    var newEmail by remember(currentEmail) { mutableStateOf(currentEmail) }

    var nameError by remember { mutableStateOf<String?>(null) }
    var saveMessage by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    var emailError by remember { mutableStateOf<String?>(null) }
    var emailInfo by remember { mutableStateOf<String?>(null) }
    var isSendingEmail by remember { mutableStateOf(false) }

    var showLogoutDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    var avatarUrl by remember(currentAvatarUrl) { mutableStateOf(currentAvatarUrl) }
    var isUploadingAvatar by remember { mutableStateOf(false) }
    var avatarStatusMessage by remember { mutableStateOf<String?>(null) }
    var avatarStatusIsError by remember { mutableStateOf(false) }

    val avatarPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isUploadingAvatar = true
            avatarStatusMessage = null
            avatarStatusIsError = false
            scope.launch {
                val savedPath = withContext(Dispatchers.IO) {
                    copyAvatarToInternalStorage(context, uid, uri)
                }
                if (savedPath != null) {
                    avatarPath = savedPath
                }
                if (onUploadAvatar != null) {
                    onUploadAvatar(context, uri, savedPath) { res ->
                        isUploadingAvatar = false
                        res.onSuccess { uploadedUrl ->
                            avatarUrl = uploadedUrl
                            avatarStatusIsError = false
                            avatarStatusMessage = "Фото профиля обновлено"
                        }.onFailure { err ->
                            avatarStatusIsError = true
                            avatarStatusMessage = err.localizedMessage ?: "Не удалось загрузить фото в облако"
                        }
                    }
                } else {
                    isUploadingAvatar = false
                    if (savedPath != null) {
                        onSaveProfileDetails(
                            firstName,
                            lastName,
                            savedPath,
                            birthDate.ifBlank { null },
                            genderCode.ifBlank { null }
                        ) {}
                    }
                }
            }
        }
    }

    val initials = remember(firstName, lastName, currentFullName) {
        val f = firstName.firstOrNull()?.uppercaseChar()?.toString().orEmpty()
        val l = lastName.firstOrNull()?.uppercaseChar()?.toString().orEmpty()
        (f + l).ifBlank {
            currentFullName.split(" ").filter { it.isNotBlank() }.take(2)
                .joinToString("") { it.first().uppercaseChar().toString() }
                .ifBlank { "TV" }
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = TavenIndigo,
        unfocusedBorderColor = TavenOutlineLight,
        focusedContainerColor = TavenWhite,
        unfocusedContainerColor = TavenWhite
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(strings.profileSettingsTitle) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("profile_settings_back")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Avatar Section
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = TavenSurfaceSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .clickable(enabled = !isUploadingAvatar) {
                                    avatarPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                .testTag("profile_settings_avatar"),
                            contentAlignment = Alignment.Center
                        ) {
                            com.example.ui.components.UserAvatar(
                                displayName = listOf(firstName, lastName).filter { it.isNotBlank() }.joinToString(" ").ifBlank { currentFullName },
                                avatarUrl = avatarUrl,
                                localAvatarPath = avatarPath,
                                size = 92.dp,
                                containerColor = TavenIndigo
                            )
                            if (isUploadingAvatar) {
                                Box(
                                    modifier = Modifier
                                        .size(92.dp)
                                        .clip(CircleShape)
                                        .background(TavenObsidian.copy(alpha = 0.45f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = TavenWhite,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    avatarPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = !isUploadingAvatar,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("profile_settings_upload_avatar")
                            ) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isUploadingAvatar) "Загрузка..." else strings.profileAvatarUpload)
                            }
                            if (!avatarPath.isNullOrBlank() || !avatarUrl.isNullOrBlank()) {
                                IconButton(
                                    enabled = !isUploadingAvatar,
                                    onClick = {
                                        deleteLocalAvatar(avatarPath)
                                        avatarPath = null
                                        avatarUrl = null
                                        avatarStatusMessage = null
                                        if (onRemoveAvatar != null) {
                                            onRemoveAvatar {}
                                        } else {
                                            onSaveProfileDetails(
                                                firstName,
                                                lastName,
                                                null,
                                                birthDate.ifBlank { null },
                                                genderCode.ifBlank { null }
                                            ) {}
                                        }
                                    },
                                    modifier = Modifier.testTag("profile_settings_remove_avatar")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = strings.profileAvatarRemove,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                        if (!avatarStatusMessage.isNullOrBlank()) {
                            Text(
                                text = avatarStatusMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (avatarStatusIsError) MaterialTheme.colorScheme.error else TavenIndigo
                            )
                        }
                    }
                }
            }

            // Personal Info: Name, Surname, Birth Date, Gender
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = TavenSurfaceSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = strings.profilePersonalInfoTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TavenObsidian
                        )

                        OutlinedTextField(
                            value = firstName,
                            onValueChange = {
                                firstName = sanitizeNameInput(it)
                                nameError = null
                                saveMessage = null
                            },
                            label = { Text(strings.firstNameLabel) },
                            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_settings_first_name")
                        )

                        OutlinedTextField(
                            value = lastName,
                            onValueChange = {
                                lastName = sanitizeNameInput(it)
                                nameError = null
                                saveMessage = null
                            },
                            label = { Text(strings.lastNameLabel) },
                            leadingIcon = { Icon(Icons.Rounded.PersonOutline, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_settings_last_name")
                        )

                        // Birth Date Selector (DatePickerDialog)
                        Surface(
                            onClick = {
                                val cal = Calendar.getInstance()
                                if (birthDate.matches(Regex("\\d{2}\\.\\d{2}\\.\\d{4}"))) {
                                    val parts = birthDate.split(".")
                                    cal.set(
                                        parts[2].toInt(),
                                        (parts[1].toInt() - 1).coerceIn(0, 11),
                                        parts[0].toInt().coerceIn(1, 31)
                                    )
                                } else {
                                    cal.set(2000, 0, 1)
                                }
                                DatePickerDialog(
                                    context,
                                    { _, year, month, day ->
                                        birthDate = String.format(
                                            Locale.US,
                                            "%02d.%02d.%04d",
                                            day,
                                            month + 1,
                                            year
                                        )
                                        saveMessage = null
                                    },
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH),
                                    cal.get(Calendar.DAY_OF_MONTH)
                                ).apply {
                                    datePicker.maxDate = System.currentTimeMillis()
                                }.show()
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = TavenWhite,
                            border = BorderStroke(1.dp, TavenOutlineLight),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .testTag("profile_settings_birthdate")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Rounded.Cake, contentDescription = null, tint = TavenIndigo)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.profileBirthDateLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TavenMutedText
                                    )
                                    Text(
                                        text = birthDate.ifBlank { strings.profileBirthDatePlaceholder },
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (birthDate.isBlank()) TavenMutedText else TavenObsidian
                                    )
                                }
                            }
                        }

                        // Gender Selector
                        Text(
                            text = strings.profileGenderLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = TavenObsidian
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "" to strings.profileGenderNotSpecified,
                                "male" to strings.profileGenderMale,
                                "female" to strings.profileGenderFemale
                            ).forEach { (code, label) ->
                                FilterChip(
                                    selected = genderCode == code,
                                    onClick = {
                                        genderCode = code
                                        saveMessage = null
                                    },
                                    label = { Text(label, maxLines = 1) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("profile_settings_gender_${code.ifBlank { "none" }}")
                                )
                            }
                        }

                        if (!nameError.isNullOrBlank()) {
                            Text(
                                text = nameError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.testTag("profile_settings_name_error")
                            )
                        }
                        if (!saveMessage.isNullOrBlank()) {
                            Text(
                                text = saveMessage!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = TavenIndigo
                            )
                        }

                        Button(
                            onClick = {
                                val f = firstName.trim()
                                val l = lastName.trim()
                                if (!isValidNamePart(f) || !isValidNamePart(l)) {
                                    nameError = strings.nameRequiredError
                                    return@Button
                                }
                                isSaving = true
                                nameError = null
                                saveMessage = null
                                onSaveProfileDetails(
                                    f,
                                    l,
                                    avatarPath,
                                    birthDate.ifBlank { null },
                                    genderCode.ifBlank { null }
                                ) { ok ->
                                    isSaving = false
                                    if (ok) saveMessage = strings.profileSavedSuccess
                                    else nameError = strings.nameRequiredError
                                }
                            },
                            enabled = !isSaving,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TavenIndigo,
                                contentColor = TavenWhite
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("profile_settings_save_button")
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = TavenWhite,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(strings.save)
                            }
                        }
                    }
                }
            }

            // Email Update Section
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = TavenSurfaceSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = strings.profileEmailSectionTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TavenObsidian
                        )
                        OutlinedTextField(
                            value = newEmail,
                            onValueChange = {
                                newEmail = it
                                emailError = null
                                emailInfo = null
                            },
                            label = { Text(strings.profileNewEmailLabel) },
                            leadingIcon = { Icon(Icons.Rounded.AlternateEmail, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_settings_email_input")
                        )
                        if (!emailError.isNullOrBlank()) {
                            Text(
                                text = emailError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        if (!emailInfo.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = TavenIndigoSoft,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = emailInfo!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TavenIndigo,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                val trimmed = newEmail.trim()
                                if (!trimmed.contains("@") || !trimmed.contains(".")) {
                                    emailError = strings.emailInvalidError
                                    return@OutlinedButton
                                }
                                isSendingEmail = true
                                emailError = null
                                emailInfo = null
                                onRequestEmailUpdate(trimmed) { res ->
                                    isSendingEmail = false
                                    res.onSuccess {
                                        emailInfo = strings.profileEmailVerifySent
                                    }.onFailure { err ->
                                        emailError = if (err.message?.contains("RECENT_LOGIN", true) == true ||
                                            err.javaClass.simpleName.contains("RecentLogin")
                                        ) {
                                            strings.profileEmailRecentLoginError
                                        } else {
                                            err.localizedMessage ?: strings.profileEmailRecentLoginError
                                        }
                                    }
                                }
                            },
                            enabled = !isSendingEmail,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("profile_settings_email_submit")
                        ) {
                            if (isSendingEmail) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Text(strings.profileSendEmailConfirmBtn)
                            }
                        }
                    }
                }
            }

            // Bottom Section: Profile Actions (Logout & Delete with 180-day window)
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = TavenSurfaceSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = strings.profileActionsTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TavenObsidian
                        )

                        OutlinedButton(
                            onClick = { showLogoutDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, TavenOutlineLight),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("profile_settings_logout_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                                contentDescription = null,
                                tint = TavenObsidian
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.profileLogoutAction, color = TavenObsidian)
                        }

                        HorizontalDivider(color = TavenOutlineLight)

                        Text(
                            text = strings.profileDeleteNotice,
                            style = MaterialTheme.typography.bodySmall,
                            color = TavenMutedText
                        )

                        Button(
                            onClick = { showDeleteDialog = true },
                            enabled = !isSuperAdmin,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("profile_settings_delete_button")
                        ) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.profileDeleteAction, fontWeight = FontWeight.SemiBold)
                        }
                        if (isSuperAdmin) {
                            Text(
                                text = strings.deleteAccountSuperAdminBlocked,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            containerColor = TavenWhite,
            title = { Text(strings.profileLogoutConfirmTitle) },
            text = { Text(strings.profileLogoutConfirmBody, color = TavenMutedText) },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        onSignOut()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("profile_logout_confirm_yes")
                ) {
                    Text(strings.yesBtn)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showLogoutDialog = false },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("profile_logout_confirm_no")
                ) {
                    Text(strings.noBtn)
                }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = TavenWhite,
            title = { Text(strings.profileDeleteConfirmTitle) },
            text = {
                Text(
                    text = strings.profileDeleteNotice,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TavenMutedText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onScheduleDeleteProfile()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = TavenWhite
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("profile_delete_confirm_yes")
                ) {
                    Text(strings.yesBtn)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteDialog = false },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("profile_delete_confirm_no")
                ) {
                    Text(strings.noBtn)
                }
            }
        )
    }
}
