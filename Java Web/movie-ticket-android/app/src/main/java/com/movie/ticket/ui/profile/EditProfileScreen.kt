package com.movie.ticket.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.movie.ticket.AppGraph
import com.movie.ticket.ui.components.ScreenScaffold
import com.movie.ticket.ui.components.SelectChip
import com.movie.ticket.ui.components.SurfaceCard
import com.movie.ticket.ui.theme.CinemaColors

@Composable
fun EditProfileScreen(onBack: () -> Unit, onLogin: () -> Unit) {
    if (!AppGraph.session.isLoggedIn) {
        ScreenScaffold(title = "编辑资料", onBack = onBack) { padding ->
            Column(Modifier.padding(padding)) {
                com.movie.ticket.ui.components.LoginRequired(onLogin = onLogin)
            }
        }
        return
    }
    val viewModel: EditProfileViewModel = viewModel(
        factory = viewModelFactory {
            initializer { EditProfileViewModel(AppGraph.authRepository, AppGraph.session) }
        }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val profile = state.profile

    var nickname by remember(profile?.id) { mutableStateOf(profile?.nickname.orEmpty()) }
    var phone by remember(profile?.id) { mutableStateOf(profile?.phone.orEmpty()) }
    var email by remember(profile?.id) { mutableStateOf(profile?.email.orEmpty()) }
    var gender by remember(profile?.id) { mutableStateOf(profile?.gender ?: 0) }

    var oldPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }

    ScreenScaffold(
        title = "编辑资料",
        subtitle = "修改个人信息与登录密码",
        onBack = onBack,
        message = state.message,
        onMessageShown = viewModel::consumeMessage
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SurfaceCard {
                Text("个人信息", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = CinemaColors.TextPrimary)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = profile?.username.orEmpty(),
                    onValueChange = {},
                    label = { Text("用户名") },
                    enabled = false,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = nickname,
                    onValueChange = { if (it.length <= 50) nickname = it },
                    label = { Text("昵称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = phone,
                    onValueChange = { if (it.length <= 11) phone = it },
                    label = { Text("手机号") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("邮箱") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Text("性别", fontSize = 11.sp, color = CinemaColors.TextMuted)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SelectChip("未知", gender == 0) { gender = 0 }
                    SelectChip("男", gender == 1) { gender = 1 }
                    SelectChip("女", gender == 2) { gender = 2 }
                }
                if (!state.error.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(state.error.orEmpty(), fontSize = 11.sp, color = CinemaColors.Danger)
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { viewModel.saveProfile(nickname, phone, email, gender) },
                    enabled = !state.savingProfile,
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaColors.Primary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (state.savingProfile) "保存中…" else "保存修改", fontSize = 13.sp)
                }
            }

            SurfaceCard {
                Text("修改密码", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = CinemaColors.TextPrimary)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = oldPassword,
                    onValueChange = { oldPassword = it },
                    label = { Text("原密码") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    label = { Text("新密码（6-64 位）") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { viewModel.savePassword(oldPassword, newPassword) },
                    enabled = !state.savingPassword,
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaColors.SurfaceAlt),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (state.savingPassword) "提交中…" else "修改密码", fontSize = 13.sp)
                }
            }
        }
    }
}
