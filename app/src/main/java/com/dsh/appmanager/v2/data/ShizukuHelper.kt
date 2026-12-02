package com.dsh.appmanager.v2.data

import android.content.Context
import android.content.pm.PackageManager
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader

object ShizukuHelper {
    private var process: Process? = null

    fun isRunning(): Boolean {
        return try {
            Shizuku.pingBinder()
        } catch (e: Exception) {
            false
        }
    }

    fun checkPermission(): Int {
        return if (isRunning()) {
            try {
                Shizuku.checkSelfPermission()
            } catch (e: Exception) {
                -1
            }
        } else {
            -1
        }
    }

    fun getUid(): Int {
        return if (isRunning()) {
            try {
                Shizuku.getUid()
            } catch (e: Exception) {
                -1
            }
        } else {
            -1
        }
    }

    fun requestPermission(activity: android.app.Activity) {
        if (!isRunning()) return
        try {
            Shizuku.requestPermission(0)
        } catch (_: Exception) {}
    }

    private fun newProcess(cmd: Array<String>, env: Array<String>?, dir: String?): Process {
        val method = Shizuku::class.java.getDeclaredMethod(
            "newProcess",
            Array<String>::class.java,
            Array<String>::class.java,
            String::class.java
        )
        method.isAccessible = true
        return method.invoke(null, cmd, env, dir) as Process
    }

    fun exec(command: String): String {
        if (!isRunning() || checkPermission() != 0) return "Stellar 未运行或未授权"
        return try {
            process?.destroy()
            process = newProcess(arrayOf("sh"), null, null)
            val outputStream = process?.outputStream
            val inputStream = process?.inputStream
            val errorStream = process?.errorStream

            outputStream?.write("$command\n".toByteArray())
            outputStream?.flush()
            outputStream?.write("exit\n".toByteArray())
            outputStream?.flush()

            val reader = BufferedReader(InputStreamReader(inputStream ?: return "无输出"))
            val errorReader = BufferedReader(InputStreamReader(errorStream ?: return "无输出"))
            val sb = StringBuilder()
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                sb.append(line).append("\n")
            }
            while (errorReader.readLine().also { line = it } != null) {
                sb.append(line).append("\n")
            }
            process?.waitFor()
            sb.toString().trim()
        } catch (e: Exception) {
            "执行失败: ${e.message}"
        }
    }

    fun isStellarInstalled(context: Context): Boolean {
        return try {
            val pm = context.packageManager
            val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
            apps.any { app ->
                val label = pm.getApplicationLabel(app).toString()
                label == "Stellar"
            }
        } catch (_: Exception) {
            false
        }
    }

    fun findStellarPackage(context: Context): String? {
        return try {
            val pm = context.packageManager
            val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
            apps.firstOrNull { app ->
                val label = pm.getApplicationLabel(app).toString()
                label == "Stellar"
            }?.packageName
        } catch (_: Exception) {
            null
        }
    }

    fun openStellar(context: Context) {
        val stellarPkg = findStellarPackage(context)
        if (stellarPkg != null) {
            val intent = context.packageManager.getLaunchIntentForPackage(stellarPkg)
            if (intent != null) {
                context.startActivity(intent)
                return
            }
        }
        try {
            val intent = context.packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
            if (intent != null) context.startActivity(intent)
        } catch (_: Exception) {}
    }

    fun destroy() {
        try { process?.destroy() } catch (_: Exception) {}
    }

    fun executeShell(command: String): String {
        return exec(command)
    }
}