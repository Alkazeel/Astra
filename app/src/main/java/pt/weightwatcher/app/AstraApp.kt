package pt.weightwatcher.app

import android.app.Application
import pt.weightwatcher.app.data.AppDatabase
import pt.weightwatcher.app.data.Repository
import pt.weightwatcher.app.data.SettingsStore

class AstraApp : Application() {
    lateinit var repository: Repository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = Repository(this, AppDatabase.create(this), SettingsStore(this))
        pt.weightwatcher.app.notify.Reminders.ensureChannel(this)
        pt.weightwatcher.app.notify.Reminders.scheduleAll(this, repository.reminders.state.value, keepLate = true)
    }
}
