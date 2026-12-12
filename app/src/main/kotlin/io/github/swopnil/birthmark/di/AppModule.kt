package io.github.swopnil.birthmark.di

import androidx.room.Room
import io.github.swopnil.birthmark.core.data.PersonRepository
import io.github.swopnil.birthmark.core.data.SettingsRepository
import io.github.swopnil.birthmark.core.data.UndoDeleteStore
import io.github.swopnil.birthmark.core.data.contacts.ContactRepository
import io.github.swopnil.birthmark.core.data.contacts.ContactsImporter
import io.github.swopnil.birthmark.core.data.backup.BackupManager
import io.github.swopnil.birthmark.core.data.interop.CalendarImporter
import io.github.swopnil.birthmark.core.data.local.BirthMarkDatabase
import io.github.swopnil.birthmark.core.reminder.ReminderScheduler
import io.github.swopnil.birthmark.core.update.AppUpdater
import io.github.swopnil.birthmark.feature.addedit.AddEventViewModel
import io.github.swopnil.birthmark.feature.calendar.CalendarViewModel
import io.github.swopnil.birthmark.feature.event.EventEditorViewModel
import io.github.swopnil.birthmark.feature.onboarding.StartupViewModel
import io.github.swopnil.birthmark.feature.people.PeopleViewModel
import io.github.swopnil.birthmark.feature.persondetail.PersonDetailViewModel
import io.github.swopnil.birthmark.feature.settings.SettingsViewModel
import io.github.swopnil.birthmark.feature.today.TodayViewModel
import io.github.swopnil.birthmark.feature.trash.TrashViewModel
import io.github.swopnil.birthmark.feature.update.UpdateViewModel
import io.github.swopnil.birthmark.widget.WidgetUpdateObserver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    single { CoroutineScope(SupervisorJob() + Dispatchers.Default) }
    single {
        Room.databaseBuilder(
            androidContext(),
            BirthMarkDatabase::class.java,
            "birthmark.db",
        ).addMigrations(
            BirthMarkDatabase.MIGRATION_1_2,
            BirthMarkDatabase.MIGRATION_2_3,
            BirthMarkDatabase.MIGRATION_3_4,
            BirthMarkDatabase.MIGRATION_4_5,
            BirthMarkDatabase.MIGRATION_5_6,
            BirthMarkDatabase.MIGRATION_6_7,
            BirthMarkDatabase.MIGRATION_7_8,
            BirthMarkDatabase.MIGRATION_8_9,
        ).build()
    }
    single { get<BirthMarkDatabase>().personDao() }
    single { PersonRepository(get(), get()) }
    single { UndoDeleteStore() }
    single { SettingsRepository(androidContext(), get()) }
    single { ContactRepository(androidContext()) }
    single { ContactsImporter(get(), get(), get()) }
    single { BackupManager(get()) }
    single { CalendarImporter(get(), get()) }
    single { ReminderScheduler(androidContext()) }
    single { AppUpdater(androidContext()) }
    single { WidgetUpdateObserver(androidContext(), get(), get(), get()) }

    viewModel { StartupViewModel(get(), get()) }
    viewModel { TodayViewModel(get(), get()) }
    viewModel { PeopleViewModel(get(), get()) }
    viewModel { CalendarViewModel(get(), get()) }
    viewModel { SettingsViewModel(androidContext(), get(), get(), get(), get()) }
    viewModel { PersonDetailViewModel(get(), get(), get(), get()) }
    viewModel { AddEventViewModel(get(), get(), get()) }
    viewModel { EventEditorViewModel(get(), get(), get()) }
    viewModel { UpdateViewModel(get(), get()) }
    viewModel { TrashViewModel(get()) }
}
