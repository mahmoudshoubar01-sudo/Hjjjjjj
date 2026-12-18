# Virtual 17 — Build, SQLite3 & Virtualization Architecture

## 1. Honest Virtualization Architecture
Running a full **guest Android 17 (API 37) kernel** inside an unprivileged consumer Android app is restricted by the host Android OS:
- `android.permission.MANAGE_VIRTUAL_MACHINE` (Android Virtualization Framework / pVM) is a **signature/privileged system permission** unavailable to third-party APKs on standard non-rooted devices.
- `/dev/kvm` is typically not exposed to untrusted app UIDs.
- Downloading and executing external `.apk`, `.dex`, or `.so` binaries inside the host app process violates Android sandboxing and Google Play Dynamic Code Loading (DCL) policies.

Accordingly, **Virtual 17** implements three real, honest layers:
1. **Real AVF / Hypervisor Hardware Probe (`VirtualizationEngine.kt`)** — inspects `/dev/kvm`, `android.software.virtualization_framework`, `MANAGE_VIRTUAL_MACHINE`, CPU ABIs, host RAM, and free storage.
2. **Real Remote Cloud Android VM Streaming & Touch Client (`RemoteVmClient.kt` + `RemoteVmApp.kt`)** — connects over encrypted `https://` + `wss://` to your own Cuttlefish, QEMU, or Redroid streaming gateway:
   - `GET https://<host>/health` → HTTP 200 readiness check + measured latency.
   - `WSS wss://<host>/stream` → server sends binary JPEG/PNG/WebP frames rendered onto the viewport.
   - Touch events sent from client as JSON: `{"type":"touch","action":"tap","x":0.5,"y":0.5,"ts":...}`
   - Hardware navigation keys sent as JSON: `{"type":"key","key":"BACK|HOME|RECENTS|POWER","ts":...}`
3. **Real Isolated Local Android Workspace (Offline-First)** — complete multi-profile smartphone environment backed by **SQLite3 (Room v2)**, **DataStore**, **CameraX**, **WebView**, **MediaPlayer / VideoView**, **AlarmManager**, **ConnectivityManager**, **Android Photo Picker / SAF**, and **PackageManager** (`<queries>` launcher bridge + read-only APK archive inspection).

## 2. Local SQLite3 Database (No Firebase / No Supabase)
- Database file: `virtual_android_17.db` (WAL journaling mode enabled).
- Schema version: **v2** with explicit non-destructive `MIGRATION_1_2` (never wipes user data on upgrade).
- Indexes across device-scoped tables (`deviceId`, `timestamp`, `updatedAt`, `dateKey`, `relativeFolder`, `status`).
- Atomic `@Transaction` methods for factory reset (`purgeDeviceDataTransaction`), offline sync queue flushing (`flushSyncQueueTransaction`), and backup restore (`restoreBackupTransaction`).
- Dedicated `activity_logs` (transaction & activity history) and `system_images` (metadata & local paths for SAF-registered system images under `filesDir/vm_images/`).
- Backups stored persistently under `filesDir/vm_backups/<deviceId>/` so JSON and raw `.db` exports survive factory resets.

## 3. Infrastructure Required for Full Guest OS & Arbitrary APK Execution
To run an actual guest Android 17 kernel and install/execute arbitrary third-party APKs inside it:
- **Option A — Cloud-Hosted VM**: Deploy Cuttlefish, QEMU/KVM, or Redroid on a Linux host with nested virtualization or bare-metal KVM, expose a WebSocket gateway matching the wire protocol above behind TLS (`https://` / `wss://`), and connect from **Cloud VM Stream** inside Virtual 17.
- **Option B — Privileged Host Device**: On rooted/system-signed Android hardware with AVF/pKVM enabled, grant `android.permission.MANAGE_VIRTUAL_MACHINE` to integrate `VirtualMachineManager`.

## 4. Build, Test & Install Instructions
```bash
# Run local JVM & Robolectric test suite
./gradlew :app:testDebugUnitTest

# Build debug APK
./gradlew :app:assembleDebug

# Build release APK (requires keystore env vars: KEYSTORE_PATH, STORE_PASSWORD, KEY_PASSWORD)
./gradlew :app:assembleRelease
```
- **Application ID**: `com.aistudio.virtual17.kvrmqx`
- **Target / Compile SDK**: API 37 (Android 17)
- **Min SDK**: API 24
