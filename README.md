# 🔐 SyncVault

Offline first secure vault for small notes and records. Everything is saved to Room first, the note body is encrypted with an **Android Keystore** key, and a **WorkManager** job syncs pending changes to the backend in the background.

There is no real server, the backend is simulated inside OkHttp with an interceptor (random latency, server errors and record rejections) so you can see how the app behaves when sync fails and retries.

<table>
  <tr>
    <td align="center">
      <img width="250" alt="records_pending" src="screenshots/records_pending.png"/>
      <br><strong>Pending Records</strong>
    </td>
    <td align="center">
      <img width="250" alt="records_synced" src="screenshots/records_synced.png"/>
      <br><strong>After Sync</strong>
    </td>
    <td align="center">
      <img width="250" alt="editor" src="screenshots/editor_edit.png"/>
      <br><strong>Edit Record</strong>
    </td>
    <td align="center">
      <img width="250" alt="sync_settings" src="screenshots/sync_settings.png"/>
      <br><strong>Sync Settings</strong>
    </td>
  </tr>
</table>

🎥 [Watch demo](screenshots/syncvault_demo.mp4) - adding records, sync failing and retrying, swipe to delete

---

## 🚀 Features

### 💾 **Offline First (Room)**
- Create, edit and delete records (title, secret note, tag)
- Saves locally first, every record shows a **Pending / Synced / Failed** chip
- Delete is a soft delete first, row is removed locally once server confirms it
- List screen never decrypts the body, it only reads summary columns

### 🔑 **Keystore Encryption**
- AES-256-GCM key generated inside `AndroidKeyStore`, it never leaves the device
- Random IV for each value, stored together with the cipher text
- Auth token is also encrypted before going into SharedPreferences
- Database and prefs are excluded from backup and device transfer, since the key can't be restored on another device anyway

What actually ends up in the database:

```
title         | encryptedBody                                   | syncStatus
Wifi password | i2zU02SwQs4/K8ggFW602N1BJWEesPTIJoLfwVYmfgGwc... | SYNCED
```

### 🔄 **Background Sync (WorkManager)**
- `@HiltWorker` `CoroutineWorker` with `HiltWorkerFactory`
- Periodic sync every 15 min, only on **unmetered network** and while **charging**, with exponential backoff
- "Sync now" runs a one time request on any network
- Periodic sync can be turned off from settings
- `RecordSyncer` pushes pending changes, marks a record synced only if it wasn't edited during the push, and pulls server changes without overwriting unsynced local edits
- Live banner: Syncing…, Waiting for network…, Last synced x min ago, Last sync failed

### 🌐 **Retrofit + Mock Backend**
- Retrofit `VaultApi` with Gson converter
- `MockVaultInterceptor` returns fake responses with random delay, ~15% server errors and ~5% per record rejections
- `AuthInterceptor` adds the token, a 401 clears it and the next sync registers again

### 🎨 **UI**
- Records list with swipe to delete (also available as a TalkBack action)
- Editor with validation and character counters, delete confirmation
- Loading, empty and error states, snackbars for failures
- Material 3 light and dark theme

## 🛠️ Technologies Used

- **Kotlin**, **Jetpack Compose**, **Material 3**
- **Room** - local database with schema export
- **WorkManager** + **Hilt Work**
- **Retrofit** + **OkHttp**
- **Android Keystore** (AES/GCM/NoPadding)
- **Hilt**, **Navigation Compose** (type safe), **Coroutines + Flow**
- **Clean Architecture + MVVM**
- Min SDK 26, Target SDK 36

## 📁 Project Structure

```
app/src/main/java/com/developersphere/syncvault/
├── data/
│   ├── local/        # Room entity, dao, database, sync preferences
│   ├── remote/       # Retrofit api, dtos, auth + mock interceptor
│   ├── repository/   # RecordRepositoryImpl
│   ├── security/     # KeystoreCipher, SecureTokenStore
│   └── sync/         # RecordSyncer, SyncWorker, WorkManagerSyncScheduler
├── di/               # database, network, security, repository modules
├── domain/
│   ├── model/
│   ├── repository/
│   ├── sync/
│   └── usecase/
├── navigation/
├── presentation/
│   ├── records/      # list screen + components
│   ├── editor/       # add / edit record
│   ├── settings/     # sync settings
│   └── common/
└── ui/theme/
```

## 🧪 Tests

Unit tests use fakes (fake dao, api and cipher), no Robolectric needed.

- `RecordRepositoryImplTest` - save, encrypt, soft delete
- `RecordSyncerTest` - push, reject, edit during push, pull merge
- `MockVaultInterceptorTest` - fake backend responses
- `SaveRecordUseCaseTest` - validation
- `RecordsViewModelTest`, `RecordEditorViewModelTest`

```
./gradlew test
```

## 🔧 Setup & Installation

- Android Studio Ladybug or later, JDK 17+
- Clone, open in Android Studio and run `app`
- No API key or server needed

## 🔮 Future Enhancements

- [ ] Biometric unlock before opening a record
- [ ] Real backend with conflict resolution screen
- [ ] Search and filter by tag
- [ ] Sync right after saving when network is available
