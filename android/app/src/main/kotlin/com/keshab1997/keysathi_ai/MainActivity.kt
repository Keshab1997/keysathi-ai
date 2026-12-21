package com.keshab1997.keysathi_ai

import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel

class MainActivity : FlutterActivity() {
    private val channelName = "com.keshab1997.keysathi_ai/keyboard"

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)
        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, channelName)
            .setMethodCallHandler { call, result ->
                when (call.method) {
                    "openSettings" -> {
                        startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                        result.success(true)
                    }
                    "showPicker" -> {
                        val manager = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
                        manager.showInputMethodPicker()
                        result.success(true)
                    }
                    "status" -> {
                        val manager = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
                        val serviceId = "$packageName/${KeySathiImeService::class.java.name}"
                        val enabled = manager.enabledInputMethodList.any { it.id == serviceId }
                        val selected = Settings.Secure.getString(
                            contentResolver,
                            Settings.Secure.DEFAULT_INPUT_METHOD,
                        ) == serviceId
                        result.success(mapOf("enabled" to enabled, "selected" to selected))
                    }
                    "hubConfigStatus" -> {
                        val config = HubCredentialStore.read(this)
                        result.success(
                            mapOf(
                                "configured" to (config != null),
                                "hubUrl" to (config?.hubUrl ?: ""),
                                "appId" to (config?.appId ?: ""),
                            ),
                        )
                    }
                    "saveHubConfig" -> {
                        try {
                            HubCredentialStore.save(
                                this,
                                call.argument<String>("hubUrl").orEmpty(),
                                call.argument<String>("appId").orEmpty(),
                                call.argument<String>("appToken").orEmpty(),
                            )
                            result.success(true)
                        } catch (error: IllegalArgumentException) {
                            result.error("INVALID_HUB_CONFIG", error.message, null)
                        } catch (_: Exception) {
                            result.error("HUB_CONFIG_SAVE_FAILED", "Could not securely save Hub credentials.", null)
                        }
                    }
                    "clearHubConfig" -> {
                        HubCredentialStore.clear(this)
                        result.success(true)
                    }
                    else -> result.notImplemented()
                }
            }
    }
}
