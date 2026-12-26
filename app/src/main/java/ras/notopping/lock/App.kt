package ras.notopping.lock

import android.app.Application
import android.util.Log
import io.github.libxposed.service.XposedService
import io.github.libxposed.service.XposedServiceHelper
import java.util.concurrent.CopyOnWriteArraySet

/**
 * Keeps the settings UI connected to the LSPosed service, which exposes the
 * module's remote preferences. The provider used by [XposedServiceHelper] is
 * merged into the manifest by the libxposed `service` artifact.
 */
class App : Application(), XposedServiceHelper.OnServiceListener {

    interface ServiceListener {
        fun onServiceChanged(service: XposedService?)
    }

    companion object {
        private const val TAG = "FuckScrollTopLegacy-App"

        @Volatile
        var service: XposedService? = null
            private set

        private val listeners = CopyOnWriteArraySet<ServiceListener>()

        fun addServiceListener(listener: ServiceListener) {
            listeners.add(listener)
            listener.onServiceChanged(service)
        }

        fun removeServiceListener(listener: ServiceListener) {
            listeners.remove(listener)
        }

        private fun dispatch(service: XposedService?) {
            listeners.forEach { listener ->
                runCatching { listener.onServiceChanged(service) }
                    .onFailure { Log.w(TAG, "Service listener failed", it) }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        runCatching {
            XposedServiceHelper.registerListener(this)
        }.onFailure {
            Log.e(TAG, "Failed to register XposedService listener", it)
        }
    }

    override fun onServiceBind(service: XposedService) {
        App.service = service
        dispatch(service)
    }

    override fun onServiceDied(service: XposedService) {
        if (App.service === service) {
            App.service = null
            dispatch(null)
        }
    }
}
