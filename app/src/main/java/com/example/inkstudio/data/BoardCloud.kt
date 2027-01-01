package com.example.inkstudio.data

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.example.inkstudio.R
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

enum class CloudSyncStatus {
    SIGNED_OUT,
    SYNCING,
    SYNCED,
    OFFLINE
}

data class CloudUiState(
    val account: CloudAccountSnapshot = CloudAccountSnapshot(),
    val status: CloudSyncStatus = CloudSyncStatus.SIGNED_OUT,
    val busy: Boolean = false,
    val revision: Int = 0
)

private enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write")
}

/**
 * Local-first cloud save and Google Sign-In manager for Ink Studio boards.
 *
 * - Signed-out users keep local-only behavior.
 * - Signed-in users sync boards under `users/{uid}/boards/{boardId}` using last-write-wins
 *   by `savedAt`. Local files stay the source of truth for the screen.
 * - All disk and network operations run off the main thread.
 */
object BoardCloud {
    private const val TAG = "BoardCloud"
    private const val TOMBSTONES_FILE = "boards_cloud_tombstones.json"
    private const val NETWORK_TIMEOUT_MS = 12_000L

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val uploadMutex = Mutex()
    private val pullMutex = Mutex()
    private val tombstoneLock = Any()
    private val deltaLock = Any()
    private val lastSentVersions = mutableMapOf<String, Long>()
    private var lastFullResyncMs = 0L
    private var resyncJob: Job? = null

    private val _uiState = MutableStateFlow(CloudUiState())
    val uiState: StateFlow<CloudUiState> = _uiState.asStateFlow()

    @Volatile
    private var initialized = false

    fun refreshAuthState(context: Context) {
        val appContext = context.applicationContext
        if (!ensureFirebase(appContext)) return
        val user = runCatching { Firebase.auth.currentUser }.getOrNull()
        if (user == null) {
            _uiState.update {
                it.copy(
                    account = BoardCloudMerge.clearAccountForSignOut(),
                    status = CloudSyncStatus.SIGNED_OUT,
                    busy = false
                )
            }
        } else {
            _uiState.update {
                val nextAccount = CloudAccountSnapshot(
                    uid = user.uid,
                    displayName = user.displayName,
                    email = user.email
                )
                val nextStatus = if (it.status == CloudSyncStatus.SIGNED_OUT) {
                    CloudSyncStatus.SYNCED
                } else {
                    it.status
                }
                it.copy(account = nextAccount, status = nextStatus)
            }
        }
    }

    /**
     * Interactive Google Sign-In via Jetpack Credential Manager.
     * On success, keeps all local boards and immediately pulls/merges remote boards.
     */
    suspend fun signInWithGoogle(context: Context): Boolean {
        val activity = context.findActivity()
        if (activity == null) {
            Log.e("Auth", "Cannot start Google Sign-In: Activity context not found.")
            return false
        }
        val appContext = context.applicationContext
        if (!ensureFirebase(appContext)) {
            _uiState.update { it.copy(status = CloudSyncStatus.OFFLINE, busy = false) }
            return false
        }

        _uiState.update { it.copy(busy = true) }
        return try {
            val serverClientId = appContext.getString(R.string.default_web_client_id)
            val option = GetSignInWithGoogleOption.Builder(serverClientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build()

            val credentialManager = CredentialManager.create(activity)
            val response = credentialManager.getCredential(
                request = request,
                context = activity
            )
            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val authCredential = GoogleAuthProvider.getCredential(
                    googleIdTokenCredential.idToken,
                    null
                )
                val authResult = withContext(Dispatchers.IO) {
                    Firebase.auth.signInWithCredential(authCredential).await()
                }
                val user = authResult.user
                if (user != null) {
                    _uiState.update {
                        it.copy(
                            account = CloudAccountSnapshot(
                                uid = user.uid,
                                displayName = user.displayName,
                                email = user.email
                            ),
                            status = CloudSyncStatus.SYNCING,
                            busy = false
                        )
                    }
                    pullAndMerge(appContext)
                    true
                } else {
                    _uiState.update { it.copy(busy = false) }
                    false
                }
            } else {
                Log.w("Auth", "Unexpected credential type returned by Credential Manager.")
                _uiState.update { it.copy(busy = false) }
                false
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "User cancelled Google Sign-In.", e)
            _uiState.update { it.copy(busy = false) }
            false
        } catch (e: GetCredentialException) {
            Log.w("Auth", "Credential Manager sign-in failed: ${e.type}", e)
            _uiState.update { it.copy(busy = false, status = CloudSyncStatus.OFFLINE) }
            false
        } catch (e: CancellationException) {
            _uiState.update { it.copy(busy = false) }
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed.", e)
            _uiState.update { it.copy(busy = false, status = CloudSyncStatus.OFFLINE) }
            false
        }
    }

    /**
     * Signs out of Firebase Auth and clears Credential Manager state.
     * Local boards on disk are never deleted or modified.
     */
    suspend fun signOut(context: Context) {
        val appContext = context.applicationContext
        _uiState.update { it.copy(busy = true) }
        try {
            withContext(NonCancellable) {
                runCatching {
                    CredentialManager.create(appContext)
                        .clearCredentialState(ClearCredentialStateRequest())
                }.onFailure { e ->
                    Log.w("Auth", "Failed to clear credential state on sign-out.", e)
                }
                if (ensureFirebase(appContext)) {
                    runCatching { Firebase.auth.signOut() }
                }
            }
        } finally {
            resyncJob?.cancel()
            resyncJob = null
            synchronized(deltaLock) {
                lastSentVersions.clear()
                lastFullResyncMs = 0L
            }
            _uiState.update {
                it.copy(
                    account = BoardCloudMerge.clearAccountForSignOut(),
                    status = CloudSyncStatus.SIGNED_OUT,
                    busy = false
                )
            }
        }
    }

    /**
     * Called by [BoardStore.saveBoard] after a local write succeeds.
     * Always clears any tombstone for [file.id] and, if signed in, queues a serialized upload.
     */
    fun onLocalBoardSaved(context: Context, file: BoardFile) {
        val appContext = context.applicationContext
        ioScope.launch {
            removeTombstone(appContext, file.id)
            if (!ensureFirebase(appContext)) return@launch
            val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull() ?: return@launch
            if (!BoardCloudMerge.isSafeId(file.id)) return@launch
            val uploaded = uploadSerialized(appContext, uid, file)
            if (uploaded) synchronized(deltaLock) { BoardCloudDelta.recordSent(lastSentVersions, file.id, file.savedAt) }
        }
    }

    /**
     * Called by [BoardStore.deleteBoard] after a local delete succeeds.
     * Records a local tombstone and, if signed in, deletes the remote document off the main thread.
     */
    fun onLocalBoardDeleted(context: Context, id: String) {
        val appContext = context.applicationContext
        ioScope.launch {
            addTombstone(appContext, id)
            synchronized(deltaLock) { lastSentVersions.remove(id) }
            if (!ensureFirebase(appContext)) return@launch
            val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull() ?: return@launch
            if (!BoardCloudMerge.isSafeId(id)) return@launch
            deleteSerialized(appContext, uid, id)
        }
    }

    /**
     * Pulls all remote board documents for the signed-in user and merges them with local boards.
     * Runs entirely off the main thread and never blocks or deletes local boards.
     */
    fun pullAndMergeAsync(context: Context) {
        val appContext = context.applicationContext
        ioScope.launch {
            pullAndMerge(appContext)
        }
    }

    suspend fun pullAndMerge(context: Context): Boolean {
        val appContext = context.applicationContext
        return withContext(Dispatchers.IO) {
            if (!ensureFirebase(appContext)) return@withContext false
            val user = runCatching { Firebase.auth.currentUser }.getOrNull() ?: run {
                _uiState.update {
                    it.copy(
                        account = BoardCloudMerge.clearAccountForSignOut(),
                        status = CloudSyncStatus.SIGNED_OUT
                    )
                }
                return@withContext false
            }

            pullMutex.withLock {
                _uiState.update {
                    it.copy(
                        account = CloudAccountSnapshot(user.uid, user.displayName, user.email),
                        status = CloudSyncStatus.SYNCING
                    )
                }

                val collectionPath = "users/${user.uid}/boards"
                val remoteDocs = try {
                    val snapshot = withTimeout(NETWORK_TIMEOUT_MS) {
                        firestore(appContext)
                            .collection(collectionPath)
                            .get(Source.SERVER)
                            .await()
                    }
                    snapshot.documents.mapNotNull { doc ->
                        val encoded = doc.getString("json") ?: return@mapNotNull null
                        val name = doc.getString("name").orEmpty()
                        val savedAt = doc.getLong("savedAt")
                            ?: doc.getDouble("savedAt")?.toLong()
                            ?: 0L
                        RemoteBoardDoc(
                            id = doc.id,
                            json = encoded,
                            name = name,
                            savedAt = savedAt
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    handleFirestoreError(appContext, e, OperationType.LIST, collectionPath)
                    _uiState.update { it.copy(status = CloudSyncStatus.OFFLINE) }
                    return@withLock false
                }

                val localIndex = BoardStore.readIndex(appContext)
                val localBoards = readAllLocalBoards(appContext, localIndex)
                val tombstones = readTombstones(appContext)

                val result = BoardCloudMerge.mergeBoards(
                    localIndex = localIndex,
                    localBoards = localBoards,
                    remoteDocs = remoteDocs,
                    tombstones = tombstones
                )

                var localChanged = false
                result.toSaveLocally.forEach { file ->
                    if (BoardStore.saveBoardFromCloud(appContext, file)) {
                        localChanged = true
                    }
                }
                if (localChanged || (localIndex != null && result.updatedIndex != localIndex)) {
                    BoardStore.writeIndex(appContext, result.updatedIndex)
                    _uiState.update { it.copy(revision = it.revision + 1) }
                }

                val now = System.currentTimeMillis()
                // Plan from the post-merge board set so remote-winning boards keep their saved version.
                val postMergeLocal = localBoards.toMutableMap()
                result.toSaveLocally.forEach { postMergeLocal[it.id] = it }
                val postMergeVersions = result.updatedIndex.boards.mapNotNull { meta ->
                    postMergeLocal[meta.id]?.let { meta.id to it.savedAt }
                }
                val plan = synchronized(deltaLock) {
                    BoardCloudDelta.plan(
                        files = postMergeVersions,
                        lastSent = lastSentVersions.toMap(),
                        nowMs = now,
                        lastFullResyncMs = lastFullResyncMs
                    )
                }
                val candidates = if (plan.fullResync) {
                    result.updatedIndex.boards.mapNotNull { postMergeLocal[it.id] }
                } else {
                    result.toUpload.filter { it.id in plan.ids }
                }
                var uploadSucceeded = true
                candidates.forEach { localFile ->
                    val ok = uploadSerialized(appContext, user.uid, localFile, updateStatus = false)
                    if (!ok) uploadSucceeded = false
                }
                if (uploadSucceeded || candidates.isEmpty()) {
                    synchronized(deltaLock) {
                        candidates.forEach { BoardCloudDelta.recordSent(lastSentVersions, it.id, it.savedAt) }
                        if (plan.fullResync) lastFullResyncMs = now
                    }
                }
                if (uploadSucceeded) ensureResyncLoop(appContext)

                _uiState.update {
                    it.copy(status = if (uploadSucceeded) CloudSyncStatus.SYNCED else CloudSyncStatus.OFFLINE)
                }
                uploadSucceeded
            }
        }
    }

    private fun ensureResyncLoop(context: Context) {
        if (resyncJob?.isActive == true) return
        resyncJob = ioScope.launch {
            while (isActive) {
                delay(BoardCloudDelta.FULL_RESYNC_INTERVAL_MS)
                val user = if (ensureFirebase(context)) {
                    runCatching { Firebase.auth.currentUser }.getOrNull()
                } else null
                if (user == null) break
                pullAndMerge(context)
            }
        }
    }

    private suspend fun uploadSerialized(
        context: Context,
        uid: String,
        file: BoardFile,
        updateStatus: Boolean = true
    ): Boolean = uploadMutex.withLock {
        if (updateStatus) {
            _uiState.update {
                if (it.account.isSignedIn) it.copy(status = CloudSyncStatus.SYNCING) else it
            }
        }
        val encoded = BoardStore.encodeBoard(file)
        if (!BoardCloudMerge.isWithinFirestoreLimit(encoded)) {
            Log.w(TAG, "Skipping cloud upload for board ${file.id}: exceeds Firestore 1 MB limit.")
            if (updateStatus) {
                _uiState.update {
                    if (it.account.isSignedIn) it.copy(status = CloudSyncStatus.OFFLINE) else it
                }
            }
            return@withLock false
        }

        val docPath = "users/$uid/boards/${file.id}"
        return@withLock try {
            val docRef = firestore(context).document(docPath)
            val remoteSavedAt = withTimeout(NETWORK_TIMEOUT_MS) {
                val existing = docRef.get(Source.SERVER).await()
                if (existing.exists()) {
                    existing.getLong("savedAt") ?: existing.getDouble("savedAt")?.toLong()
                } else {
                    null
                }
            }
            if (!BoardCloudMerge.shouldUploadLocal(file.savedAt, remoteSavedAt)) {
                if (updateStatus) {
                    _uiState.update {
                        if (it.account.isSignedIn) it.copy(status = CloudSyncStatus.SYNCED) else it
                    }
                }
                return@withLock true
            }

            val payload = hashMapOf<String, Any>(
                "json" to encoded,
                "name" to file.name.trim().ifBlank { "Untitled board" }.take(120),
                "savedAt" to file.savedAt.coerceAtLeast(0L)
            )
            withTimeout(NETWORK_TIMEOUT_MS) {
                docRef.set(payload).await()
            }
            if (updateStatus) {
                _uiState.update {
                    if (it.account.isSignedIn) it.copy(status = CloudSyncStatus.SYNCED) else it
                }
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(context, e, OperationType.WRITE, docPath)
            if (updateStatus) {
                _uiState.update {
                    if (it.account.isSignedIn) it.copy(status = CloudSyncStatus.OFFLINE) else it
                }
            }
            false
        }
    }

    private suspend fun deleteSerialized(context: Context, uid: String, id: String) {
        uploadMutex.withLock {
            val docPath = "users/$uid/boards/$id"
            try {
                withTimeout(NETWORK_TIMEOUT_MS) {
                    firestore(context).document(docPath).delete().await()
                }
                _uiState.update {
                    if (it.account.isSignedIn) it.copy(status = CloudSyncStatus.SYNCED) else it
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(context, e, OperationType.DELETE, docPath)
                _uiState.update {
                    if (it.account.isSignedIn) it.copy(status = CloudSyncStatus.OFFLINE) else it
                }
            }
        }
    }

    private fun readAllLocalBoards(context: Context, index: BoardIndex?): Map<String, BoardFile> {
        val result = linkedMapOf<String, BoardFile>()
        index?.boards?.forEach { meta ->
            BoardStore.loadBoard(context, meta.id)?.let { result[meta.id] = it }
        }
        val dir = File(context.filesDir, "boards")
        dir.listFiles()?.forEach { f ->
            if (f.isFile && f.extension == "json" && f.name != "index.json") {
                val id = f.nameWithoutExtension
                if (id !in result && BoardCloudMerge.isSafeId(id)) {
                    BoardStore.loadBoard(context, id)?.let { result[id] = it }
                }
            }
        }
        return result
    }

    private fun readTombstones(context: Context): Set<String> = synchronized(tombstoneLock) {
        val target = File(context.filesDir, TOMBSTONES_FILE)
        if (!target.exists()) return emptySet()
        return runCatching { BoardCloudMerge.decodeTombstones(target.readText()) }
            .getOrDefault(emptySet())
    }

    private fun writeTombstones(context: Context, tombstones: Set<String>) = synchronized(tombstoneLock) {
        val target = File(context.filesDir, TOMBSTONES_FILE)
        val tmp = File(context.filesDir, "$TOMBSTONES_FILE.tmp")
        runCatching {
            tmp.writeText(BoardCloudMerge.encodeTombstones(tombstones))
            if (target.exists()) target.delete()
            tmp.renameTo(target)
        }
    }

    private fun addTombstone(context: Context, id: String) = synchronized(tombstoneLock) {
        val next = BoardCloudMerge.addTombstone(readTombstones(context), id)
        writeTombstones(context, next)
    }

    private fun removeTombstone(context: Context, id: String) = synchronized(tombstoneLock) {
        val current = readTombstones(context)
        val next = BoardCloudMerge.removeTombstone(current, id)
        if (next != current) writeTombstones(context, next)
    }

    private fun ensureFirebase(context: Context): Boolean {
        if (initialized) return true
        val ok = runCatching {
            if (FirebaseApp.getApps(context).isNotEmpty()) {
                true
            } else {
                FirebaseApp.initializeApp(context) != null
            }
        }.getOrDefault(false)
        if (ok) initialized = true
        return ok
    }

    private fun firestore(context: Context): FirebaseFirestore =
        FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))

    private fun handleFirestoreError(
        context: Context,
        exception: Throwable,
        operationType: OperationType,
        path: String?
    ): String {
        val causes = generateSequence(exception) { it.cause }
        val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
            ?: causes.firstOrNull { it !is CancellationException }
            ?: exception

        val currentUser = if (ensureFirebase(context)) {
            runCatching { Firebase.auth.currentUser }.getOrNull()
        } else {
            null
        }

        val providerInfoList = currentUser?.providerData?.map { provider ->
            JSONObject().apply {
                put("providerId", provider.providerId)
                put("email", provider.email)
            }
        } ?: emptyList()

        val authInfoJson = JSONObject().apply {
            put("userId", currentUser?.uid)
            put("email", currentUser?.email)
            put("emailVerified", currentUser?.isEmailVerified)
            put("tenantId", currentUser?.tenantId)
            put("providerInfo", JSONArray(providerInfoList))
        }

        val errorInfoJson = JSONObject().apply {
            put("error", rootError.message ?: rootError.toString())
            put("operationType", operationType.value)
            put("path", path)
            put("authInfo", authInfoJson)
        }

        val jsonString = errorInfoJson.toString()
        Log.e("FirestoreError", "Firestore Error: $jsonString")
        return jsonString
    }

    private tailrec fun Context?.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
