package com.movie.ticket.ui.login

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
import com.movie.ticket.ui.components.SurfaceCard
import com.movie.ticket.ui.theme.CinemaColors

@Composable
fun LoginScreen(
    onBack: () -> Unit,
    onLoggedIn: () -> Unit,
    onRegister: () -> Unit
) {
    val viewModel: LoginViewModel = viewModel(
        factory = viewModelFactory {
            initializer { LoginViewModel(AppGraph.authRepository, AppGraph.session) }
        }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showServerDialog by remember { mutableStateOf(false) }
    var serverInput by remember { mutableStateOf(AppGraph.session.baseUrl) }

    LaunchedEffect(state.success) {
        if (state.success) onLoggedIn()
    }

    ScreenScaffold(
        title = "账号登录",
        subtitle = "星幕观影 · 在线选座 · 电子票入场",
        onBack = onBack,
        actions = {
            IconButton(onClick = {
                serverInput = AppGraph.session.baseUrl
                showServerDialog = true
            }) {
                Icon(Icons.Filled.Settings, contentDescription = "服务器设置", tint = CinemaColors.TextSecondary)
            }
        },
        message = state.message,
        onMessageShown = viewModel::consumeMessage
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "星幕",
                fontSize = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                color = CinemaColors.Primary
            )
            Text(
                text = "MOVIE TICKET · 安卓客户端",
                fontSize = 11.sp,
                color = CinemaColors.TextMuted
            )

            SurfaceCard {
                Text("登录账号", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = CinemaColors.TextPrimary)
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("用户名") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("密码") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                if (!state.error.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(state.error.orEmpty(), color = CinemaColors.Danger, fontSize = 12.sp)
                }
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = { viewModel.login(username, password) },
                    enabled = !state.loading,
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaColors.Primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(if (state.loading) "登录中…" else "登 录", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("还没有账号？", fontSize = 12.sp, color = CinemaColors.TextMuted)
                    TextButton(onClick = onRegister) {
                        Text("立即注册", color = CinemaColors.Info, fontSize = 12.sp)
                    }
                }
            }

            SurfaceCard {
                Text("演示账号", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = CinemaColors.TextPrimary)
                Spacer(Modifier.height(6.dp))
                Text(
                    "普通用户：zhangsan / 123456\n管理员：admin / Admin@123（管理端请使用 Web 端）",
                    fontSize = 11.sp,
                    color = CinemaColors.TextMuted,
                    lineHeight = 18.sp
                )
            }

            Text(
                text = "当前服务器：${AppGraph.session.baseUrl}\n模拟器默认 10.0.2.2，真机请改为电脑局域网 IP",
                fontSize = 10.sp,
                color = CinemaColors.TextDim,
                lineHeight = 16.sp
            )
        }
    }

    if (showServerDialog) {
        AlertDialog(
            onDismissRequest = { showServerDialog = false },
            containerColor = CinemaColors.Surface,
            title = { Text("服务器地址", color = CinemaColors.TextPrimary) },
            text = {
                OutlinedTextField(
                    value = serverInput,
                    onValueChange = { serverInput = it },
                    label = { Text("例如 http://192.168.1.10:8080/") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val saved = AppGraph.apiClient.updateBaseUrl(serverInput)
                    serverInput = saved
                    showServerDialog = false
                    viewModel.notify("服务器地址已保存：$saved")
                }) {
                    Text("保存")
                }
            },
            dismissButton = {
                TextButton(onClick = { showServerDialog = false }) {
                    Text("取消")
                }
            }
        )
    }
}
