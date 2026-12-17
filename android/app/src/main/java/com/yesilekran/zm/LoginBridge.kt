package com.yesilekran.zm

import android.content.Context
import android.content.Intent
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** Python (matriks_wrapper.login) <-> Android köprüsü: Matriks giriş penceresini açar, sonucu bekler. */
object LoginBridge {
    @Volatile var appContext: Context? = null
    @Volatile var url: String = ""
    @Volatile var script: String = ""
    @Volatile private var done: CountDownLatch? = null
    @Volatile private var started: CountDownLatch? = null
    @Volatile private var result: String? = null

    /** Python tarafından çağrılır (ayrı iş parçacığında). Başarılıysa {"session":..,"token":..} JSON'u, değilse null. */
    @JvmStatic
    @Synchronized
    fun startLogin(url: String, script: String): String? {
        val ctx = appContext ?: return null
        this.url = url
        this.script = script
        result = null
        val d = CountDownLatch(1)
        val s = CountDownLatch(1)
        done = d
        started = s
        val i = Intent(ctx, LoginActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        ctx.startActivity(i)
        // Uygulama arka plandaysa Android pencereyi açtırmaz: 20 sn içinde açılmazsa vazgeç (sonra tekrar denenir)
        if (!s.await(20, TimeUnit.SECONDS)) return null
        d.await(15, TimeUnit.MINUTES)
        return result
    }

    fun onStarted() { started?.countDown() }

    fun finish(json: String?) {
        result = json
        done?.countDown()
    }
}
