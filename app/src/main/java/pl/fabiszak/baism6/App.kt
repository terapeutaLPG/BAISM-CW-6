package pl.fabiszak.baism6

import android.app.Application
import dev.lokksmith.Lokksmith
import dev.lokksmith.SingletonLokksmithProvider
import dev.lokksmith.createLokksmith

class App : Application() {

    lateinit var lokksmith: Lokksmith
        private set

    override fun onCreate() {
        super.onCreate()
        // jedna instancja na cala aplikacje, lokksmith-compose i activity redirect z niej korzystaja
        lokksmith = createLokksmith(this)
        SingletonLokksmithProvider.set(lokksmith)
    }
}
