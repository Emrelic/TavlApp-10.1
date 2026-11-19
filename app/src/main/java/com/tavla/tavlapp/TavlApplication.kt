package com.tavla.tavlapp

import android.app.Activity
import android.app.Application
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/**
 * Uygulama genelinde tam ekran (immersive) modu saglar.
 *
 * Her Activity olusturuldugunda / one geldiginde durum cubugu (bildirim cubugu) ve
 * navigasyon cubugu (geri - ana ekran - menu tuslari) gizlenir.
 * Boylece yeni telefonlarda (Android 15 / One UI) Samsung sistem cubuklari
 * uygulamanin uzerinde gorunmez.
 */
class TavlApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
                activity.applyImmersiveMode()
            }

            override fun onActivityStarted(activity: Activity) {
                activity.applyImmersiveMode()
            }

            override fun onActivityResumed(activity: Activity) {
                activity.applyImmersiveMode()
            }

            override fun onActivityPaused(activity: Activity) {}
            override fun onActivityStopped(activity: Activity) {}
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
            override fun onActivityDestroyed(activity: Activity) {}
        })
    }
}

/**
 * Bu Activity icin sistem cubuklarini gizler ve ekranin tamamini uygulamaya verir.
 * Kullanici kenardan kaydirirsa cubuklar gecici olarak gorunur, sonra kendiliginden kaybolur.
 */
fun Activity.applyImmersiveMode() {
    val win = window ?: return

    // Uygulama icerigi sistem cubuklarinin altina kadar uzansin (edge-to-edge)
    WindowCompat.setDecorFitsSystemWindows(win, false)

    // Centik / kamera deligi olan telefonlarda da tam ekran kullan
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        win.attributes = win.attributes.apply {
            layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
    }

    val controller = WindowInsetsControllerCompat(win, win.decorView)
    controller.systemBarsBehavior =
        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    controller.hide(WindowInsetsCompat.Type.systemBars())
}
