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
        status?.text = "Buscando actualizaciones…"
        Thread {
            try {
                val connection = (URL(RELEASE_API).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15000
                    readTimeout = 15000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "ADO-Pets-Android")
                }
                val json = connection.inputStream.bufferedReader().use { it.readText() }
                connection.disconnect()
                val release = JSONObject(json)
                val latestTag = release.optString("tag_name").removePrefix("v")
                val current = activity.packageManager.getPackageInfo(activity.packageName, 0).versionName ?: "0.0.0"
                if (compareVersions(latestTag, current) <= 0) {
                    activity.runOnUiThread {
                        status?.text = "ADO Pets está actualizado (v$current)."
                        if (!silentIfCurrent && !activity.isFinishing) {
                            AlertDialog.Builder(activity)
                                .setTitle("ADO Pets está actualizado")
                                .setMessage("Ya tienes la versión más reciente: $current.")
                                .setPositiveButton("Aceptar", null)
                                .show()
                        }
                    }
                    return@Thread
                }

                val assets = release.optJSONArray("assets") ?: throw Exception("El lanzamiento no contiene archivos.")
                var apkUrl: String? = null
                for (i in 0 until assets.length()) {
                    val asset = assets.getJSONObject(i)
                    if (asset.optString("name") == APK_NAME) {
                        apkUrl = asset.optString("browser_download_url")
                        break
                    }
                }
                val downloadUrl = apkUrl?.takeIf { it.isNotBlank() }
                    ?: throw Exception("No se encontró ADO-Pets.apk en el lanzamiento.")
                activity.runOnUiThread {
                    status?.text = "Nueva versión disponible: $latestTag"
                    if (!activity.isFinishing) {
                        AlertDialog.Builder(activity)
                            .setTitle("Actualización disponible")
                            .setMessage("ADO Pets v$latestTag está lista. ¿Descargar e instalar ahora?")
                            .setNegativeButton("Después", null)
                            .setPositiveButton("Actualizar") { _, _ -> downloadAndInstall(activity, downloadUrl, status) }
                            .show()
                    }
                }
            } catch (error: Exception) {
                activity.runOnUiThread {
                    status?.text = "No se pudo buscar actualizaciones. Comprueba tu conexión."
                }
            }
        }.start()
    }

    private fun downloadAndInstall(activity: Activity, url: String, status: TextView?) {
        status?.text = "Descargando actualización…"
        Thread {
            try {
                val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 20000
                    readTimeout = 30000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "ADO-Pets-Android")
                }
                val directory = File(activity.cacheDir, "updates").apply { mkdirs() }
                val apk = File(directory, APK_NAME)
                connection.inputStream.use { input -> apk.outputStream().use { output -> input.copyTo(output) } }
                connection.disconnect()
                if (!apk.exists() || apk.length() < 100_000L) throw Exception("El APK descargado está incompleto.")
                activity.runOnUiThread {
                    try {
                        val uri = FileProvider.getUriForFile(activity, "${activity.packageName}.fileprovider", apk)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !activity.packageManager.canRequestPackageInstalls()) {
                            val settings = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${activity.packageName}"))
                            activity.startActivity(settings)
                            status?.text = "Permite instalar actualizaciones para ADO Pets y vuelve a abrir la app."
                            return@runOnUiThread
                        }
                        val install = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(uri, "application/vnd.android.package-archive")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        activity.startActivity(install)
                        status?.text = "Abriendo el instalador de Android…"
                    } catch (error: Exception) {
                        status?.text = "Descarga lista, pero Android no pudo abrir el instalador."
                    }
                }
            } catch (error: Exception) {
                activity.runOnUiThread { status?.text = "Error al descargar la actualización. Inténtalo de nuevo." }
            }
        }.start()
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
