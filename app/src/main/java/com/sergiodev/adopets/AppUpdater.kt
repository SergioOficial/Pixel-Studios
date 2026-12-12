package com.sergiodev.adopets

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.TextView
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object AppUpdater {
    private const val RELEASE_API = "https://api.github.com/repos/SergioOficial/Pixel-Studios/releases/latest"
    private const val APK_NAME = "ADO-Pets.apk"

    fun check(activity: Activity, status: TextView? = null, silentIfCurrent: Boolean = true) {
        if (installCachedUpdate(activity, status)) return
        status?.text = "Buscando actualizaciones…"
        Thread {
            var connection: HttpURLConnection? = null
            try {
                connection = (URL(RELEASE_API).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 15000
                    readTimeout = 15000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "ADO-Pets-Android")
                }
                if (connection.responseCode !in 200..299) throw Exception("GitHub HTTP ${connection.responseCode}")
                val release = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                val latestTag = release.optString("tag_name").removePrefix("v")
                val current = activity.packageManager.getPackageInfo(activity.packageName, 0).versionName ?: "0.0.0"
                if (compareVersions(latestTag, current) <= 0) {
                    activity.runOnUiThread {
                        status?.text = "ADO Pets está actualizado (v$current)."
                        if (!silentIfCurrent && !activity.isFinishing) {
                            AlertDialog.Builder(activity).setTitle("ADO Pets está actualizado")
                                .setMessage("Ya tienes la versión más reciente: $current.")
                                .setPositiveButton("Aceptar", null).show()
                        }
                    }
                    return@Thread
                }
                val assets = release.optJSONArray("assets") ?: throw Exception("El lanzamiento no contiene archivos.")
                var apkUrl: String? = null
                for (i in 0 until assets.length()) {
                    val asset = assets.getJSONObject(i)
                    if (asset.optString("name") == APK_NAME) { apkUrl = asset.optString("browser_download_url"); break }
                }
                val downloadUrl = apkUrl?.takeIf { it.startsWith("https://") }
                    ?: throw Exception("No se encontró el APK oficial en el lanzamiento.")
                val notes = release.optString("body", "Mejoras y correcciones.")
                activity.runOnUiThread {
                    status?.text = "Nueva versión disponible: $latestTag"
                    if (!activity.isFinishing) {
                        AlertDialog.Builder(activity).setTitle("ADO Pets • Actualización $latestTag")
                            .setMessage("$notes\n\nTu versión: $current\nNueva versión: $latestTag\n\nPulsa «Descargar e instalar» para bajar el APK y abrir el instalador de Android.")
                            .setNegativeButton("Después", null)
                            .setPositiveButton("Descargar e instalar") { _, _ -> downloadAndInstall(activity, downloadUrl, status) }.show()
                    }
                }
            } catch (error: Exception) {
                activity.runOnUiThread {
                    status?.text = "No se pudo buscar actualizaciones. Comprueba tu conexión."
                    if (!silentIfCurrent && !activity.isFinishing) {
                        AlertDialog.Builder(activity).setTitle("Error de actualización")
                            .setMessage("No se pudo consultar GitHub. Inténtalo de nuevo cuando tengas conexión.")
                            .setPositiveButton("Aceptar", null).show()
                    }
                }
            } finally { connection?.disconnect() }
        }.start()
    }

    private fun updateFile(activity: Activity) =
        File(File(activity.cacheDir, "updates").apply { mkdirs() }, APK_NAME)

    private fun installCachedUpdate(activity: Activity, status: TextView?): Boolean {
        val apk = updateFile(activity)
        if (!apk.exists() || apk.length() < 100_000L) return false
        val archiveInfo = activity.packageManager.getPackageArchiveInfo(apk.absolutePath, 0)
        val currentVersion = activity.packageManager.getPackageInfo(activity.packageName, 0).versionName ?: "0.0.0"
        val cachedVersion = archiveInfo?.versionName ?: run { apk.delete(); return false }
        if (compareVersions(cachedVersion.removePrefix("v"), currentVersion) <= 0) {
            apk.delete()
            return false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !activity.packageManager.canRequestPackageInstalls()) {
            status?.text = "La actualización ya está descargada. Autoriza la instalación y vuelve a pulsar «Descargar e instalar»."
            activity.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${activity.packageName}")))
            return true
        }
        return openInstaller(activity, apk, status)
    }

    private fun downloadAndInstall(activity: Activity, url: String, status: TextView?) {
        status?.text = "Descargando actualización… no cierres ADO Pets."
        Thread {
            try {
                val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 20000; readTimeout = 30000; instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "ADO-Pets-Android")
                }
                if (connection.responseCode !in 200..299) throw Exception("Descarga HTTP ${connection.responseCode}")
                val apk = updateFile(activity)
                connection.inputStream.use { input -> apk.outputStream().use { output -> input.copyTo(output) } }
                connection.disconnect()
                if (!apk.exists() || apk.length() < 100_000L) throw Exception("El APK descargado está incompleto.")
                activity.runOnUiThread {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !activity.packageManager.canRequestPackageInstalls()) {
                        activity.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${activity.packageName}")))
                        status?.text = "Activa «Permitir desde esta fuente». Después vuelve y pulsa Buscar actualizaciones para instalar el APK descargado."
                    } else openInstaller(activity, apk, status)
                }
            } catch (error: Exception) {
                activity.runOnUiThread { status?.text = "Error al descargar la actualización. Inténtalo de nuevo." }
            }
        }.start()
    }

    private fun openInstaller(activity: Activity, apk: File, status: TextView?): Boolean = try {
        val uri = FileProvider.getUriForFile(activity, "${activity.packageName}.fileprovider", apk)
        val install = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        activity.startActivity(install)
        status?.text = "Abriendo el instalador oficial de Android…"
        true
    } catch (error: Exception) {
        status?.text = "No se pudo abrir el instalador. Inténtalo de nuevo."
        false
    }

    private fun compareVersions(first: String, second: String): Int {
        val a = first.split('.').map { it.toIntOrNull() ?: 0 }
        val b = second.split('.').map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(a.size, b.size)) {
            val difference = (a.getOrElse(i) { 0 }).compareTo(b.getOrElse(i) { 0 })
            if (difference != 0) return difference
        }
        return 0
    }
}
