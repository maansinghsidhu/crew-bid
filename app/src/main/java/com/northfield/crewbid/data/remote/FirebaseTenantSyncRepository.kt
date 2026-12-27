package com.northfield.crewbid.data.remote

import android.app.Activity
import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.northfield.crewbid.BuildConfig
import com.northfield.crewbid.data.local.UserPreferencesRepository
import com.northfield.crewbid.domain.BuildingBid
import com.northfield.crewbid.domain.IssaProductionRates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

enum class CloudSyncAvailability {
    READY,
    UNPROVISIONED_OFFLINE,
}

data class CloudSyncState(
    val availability: CloudSyncAvailability = CloudSyncAvailability.UNPROVISIONED_OFFLINE,
    val signedInEmail: String? = null,
    val signedInUid: String? = null,
    val isSyncing: Boolean = false,
    val lastSyncEpochMs: Long = 0L,
    val statusMessage: String = "Local offline mode active. Sign in optionally for team Firestore sync.",
)

class FirebaseTenantSyncRepository(
    private val context: Context,
    private val prefsRepo: UserPreferencesRepository,
) {
    private val _state = MutableStateFlow(CloudSyncState())
    val state: StateFlow<CloudSyncState> = _state.asStateFlow()
    private val json = Json { ignoreUnknownKeys = true }

    fun refreshAvailability() {
        val hasFirebase = runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)
        if (!hasFirebase) {
            _state.update {
                it.copy(
                    availability = CloudSyncAvailability.UNPROVISIONED_OFFLINE,
                    statusMessage = "Offline-first storage active (cloud sync activates in Play build).",
                )
            }
            return
        }
        val auth = tenantAuth()
        val user = auth?.currentUser
        _state.update {
            it.copy(
                availability = CloudSyncAvailability.READY,
                signedInEmail = user?.email,
                signedInUid = user?.uid,
                statusMessage = if (user != null) {
                    "Signed in to CrewBid workspace (${user.email ?: user.uid})"
                } else {
                    "Firebase tenant ${BuildConfig.FIREBASE_TENANT_ID} ready. Optional Google Sign-In."
                },
            )
        }
    }

    suspend fun signInWithGoogle(activity: Activity) {
        val hasFirebase = runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)
        if (!hasFirebase) {
            _state.update {
                it.copy(statusMessage = "Cloud sync is unprovisioned in this build. Local mode remains 100% active.")
            }
            return
        }
        val webClientIdRes = context.resources.getIdentifier(
            "default_web_client_id",
            "string",
            context.packageName,
        )
        if (webClientIdRes == 0) {
            _state.update {
                it.copy(statusMessage = "Google OAuth client ID not configured in this build.")
            }
            return
        }
        val webClientId = context.getString(webClientIdRes)
        _state.update { it.copy(isSyncing = true, statusMessage = "Opening Google Credential Manager...") }

        runCatching {
            val credentialManager = CredentialManager.create(activity)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val result = credentialManager.getCredential(activity, request)
            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(result.credential.data)
            val credential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
            val auth = tenantAuth() ?: error("FirebaseAuth unavailable")
            auth.signInWithCredential(credential).await()
        }.onSuccess { authResult ->
            val user = authResult.user
            _state.update {
                it.copy(
                    isSyncing = false,
                    signedInEmail = user?.email,
                    signedInUid = user?.uid,
                    statusMessage = "Connected as ${user?.email ?: "CrewBid Estimator"}",
                )
            }
        }.onFailure { err ->
            _state.update {
                it.copy(
                    isSyncing = false,
                    statusMessage = "Sign-in skipped: ${err.localizedMessage ?: "Canceled"}",
                )
            }
        }
    }

    suspend fun syncBidsAndRates(
        bids: List<BuildingBid>,
        rates: IssaProductionRates,
    ): Result<List<BuildingBid>> =
        withContext(Dispatchers.IO) {
            val hasFirebase = runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)
            val auth = tenantAuth()
            val uid = auth?.currentUser?.uid
            if (!hasFirebase || uid == null) {
                return@withContext Result.failure(
                    IllegalStateException("Sign in with Google first to sync with cloud database."),
                )
            }

            _state.update { it.copy(isSyncing = true, statusMessage = "Syncing bids to Firestore...") }
            return@withContext runCatching {
                val db = FirebaseFirestore.getInstance(
                    FirebaseApp.getInstance(),
                    BuildConfig.FIRESTORE_DATABASE_ID,
                )
                val bidsCollection = db.collection("users")
                    .document(uid)
                    .collection("records")
                    .document("facility_bids")
                    .collection("items")

                for (bid in bids) {
                    val payload = mapOf(
                        "id" to bid.id,
                        "buildingName" to bid.buildingName,
                        "updatedAtEpochMs" to bid.updatedAtEpochMs,
                        "bidJson" to json.encodeToString(bid),
                    )
                    bidsCollection.document(bid.id).set(payload, SetOptions.merge()).await()
                }

                db.collection("users")
                    .document(uid)
                    .collection("records")
                    .document("issa_rate_profiles")
                    .collection("items")
                    .document("default")
                    .set(mapOf("ratesJson" to json.encodeToString(rates)), SetOptions.merge())
                    .await()

                val remoteSnapshot = bidsCollection.get().await()
                val remoteBids = remoteSnapshot.documents.mapNotNull { doc ->
                    doc.getString("bidJson")?.let { raw ->
                        runCatching { json.decodeFromString<BuildingBid>(raw) }.getOrNull()
                    }
                }
                val merged = mergeBidsByUpdatedTimestamp(bids, remoteBids)
                val now = System.currentTimeMillis()
                prefsRepo.recordSyncMetadata(auth.currentUser?.email, now)
                _state.update {
                    it.copy(
                        isSyncing = false,
                        lastSyncEpochMs = now,
                        statusMessage = "Synced ${merged.size} bids to ${BuildConfig.FIRESTORE_DATABASE_ID}.",
                    )
                }
                merged
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        isSyncing = false,
                        statusMessage = "Sync error: ${err.localizedMessage ?: "Offline"}",
                    )
                }
            }
        }

    fun signOut() {
        tenantAuth()?.signOut()
        _state.update {
            it.copy(
                signedInEmail = null,
                signedInUid = null,
                statusMessage = "Signed out. Local bids remain safely on device.",
            )
        }
    }

    private fun tenantAuth(): FirebaseAuth? =
        runCatching {
            FirebaseAuth.getInstance().apply {
                setTenantId(BuildConfig.FIREBASE_TENANT_ID)
            }
        }.getOrNull()

    private fun mergeBidsByUpdatedTimestamp(
        local: List<BuildingBid>,
        remote: List<BuildingBid>,
    ): List<BuildingBid> {
        val byId = LinkedHashMap<String, BuildingBid>()
        for (bid in local) {
            byId[bid.id] = bid
        }
        for (remoteBid in remote) {
            val existing = byId[remoteBid.id]
            if (existing == null || remoteBid.updatedAtEpochMs > existing.updatedAtEpochMs) {
                byId[remoteBid.id] = remoteBid
            }
        }
        return byId.values.sortedByDescending { it.updatedAtEpochMs }
    }
}
