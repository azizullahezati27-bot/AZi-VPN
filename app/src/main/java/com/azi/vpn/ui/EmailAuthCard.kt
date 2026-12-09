package com.azi.vpn.ui

import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azi.vpn.backend.AziAuthSession
import com.azi.vpn.backend.SecureSessionStore
import com.azi.vpn.backend.SupabaseClientConfig
import com.azi.vpn.backend.SupabaseEmailAuth
import java.util.concurrent.Executors

@Composable
fun EmailAuthCard() {
    val context = LocalContext.current
    val store = remember(context) { SecureSessionStore(context) }
    val executor = remember { Executors.newSingleThreadExecutor() }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    var email by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var codeSent by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf(SupabaseClientConfig.statusMessage()) }
    var session by remember { mutableStateOf<AziAuthSession?>(null) }

    DisposableEffect(Unit) {
        executor.execute {
            val cached = store.load()
            if (cached != null) {
                mainHandler.post {
                    session = cached
                    email = cached.email
                    status = "نشست رمزگذاری‌شده از دستگاه بازیابی شد؛ در حال تازه‌سازی..."
                    busy = true
                }
                try {
                    val refreshed = SupabaseEmailAuth.refreshSession(cached.refreshToken, cached.email)
                    store.save(refreshed)
                    mainHandler.post {
                        session = refreshed
                        busy = false
                        status = "نشست امن بازیابی و تازه‌سازی شد."
                    }
                } catch (error: Exception) {
                    mainHandler.post {
                        busy = false
                        status = "نشست رمزگذاری‌شده موجود است، اما تازه‌سازی آنلاین انجام نشد. اتصال شبکه و تنظیمات حساب را بررسی کنید."
                    }
                }
            }
        }
        onDispose { executor.shutdown() }
    }

    fun runAuth(action: () -> Unit, onSuccess: () -> Unit) {
        busy = true
        status = "در حال ارتباط با سرویس حساب..."
        executor.execute {
            try {
                action()
                mainHandler.post {
                    busy = false
                    onSuccess()
                }
            } catch (error: Exception) {
                mainHandler.post {
                    busy = false
                    status = error.message ?: "عملیات ورود انجام نشد."
                }
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFF1B293B),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("حساب مشترک AZi", color = Color(0xFFE5ECF4), fontSize = 18.sp)
            if (session != null) {
                Text("ایمیل تأییدشده: ${session!!.email}", color = Color(0xFF91D9B2))
                Text(
                    "توکن نشست به‌صورت رمزگذاری‌شده روی همین دستگاه ذخیره شده است.",
                    color = Color(0xFFB7C3D0),
                    fontSize = 12.sp
                )
                OutlinedButton(
                    onClick = {
                        runAuth(
                            action = { store.clear() },
                            onSuccess = {
                                session = null
                                email = ""
                                code = ""
                                codeSent = false
                                status = "از حساب خارج شدید و نشست ذخیره‌شده پاک شد."
                            }
                        )
                    },
                    enabled = !busy
                ) { Text("خروج امن از حساب") }
            } else {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it; codeSent = false },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("ایمیل") },
                    singleLine = true,
                    enabled = !busy
                )
                if (codeSent) {
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it.filter(Char::isDigit).take(6) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("کد شش‌رقمی ایمیل") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        enabled = !busy
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            runAuth(
                                action = { SupabaseEmailAuth.requestEmailCode(email) },
                                onSuccess = {
                                    codeSent = true
                                    status = "کد تأیید به ایمیل فرستاده شد."
                                }
                            )
                        },
                        enabled = !busy && SupabaseClientConfig.isConfigured && !codeSent
                    ) { Text("ارسال کد") }

                    if (codeSent) {
                        Button(
                            onClick = {
                                runAuth(
                                    action = {
                                        val verified = SupabaseEmailAuth.verifyEmailCode(email, code)
                                        store.save(verified)
                                        mainHandler.post { session = verified }
                                    },
                                    onSuccess = {
                                        status = "ورود تأیید شد و نشست به‌صورت امن ذخیره گردید."
                                    }
                                )
                            },
                            enabled = !busy && code.length == 6
                        ) { Text("تأیید و ورود") }
                    }
                }
            }
            if (busy) CircularProgressIndicator()
            Text(status, color = Color(0xFFB7C3D0), fontSize = 12.sp)
        }
    }
}
