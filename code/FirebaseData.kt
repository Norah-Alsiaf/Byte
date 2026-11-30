package com.example.abyte

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.Timestamp
import java.time.LocalDate
import java.time.ZoneId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class ByteRepository(
    val auth: FirebaseAuth,
    private val db: FirebaseFirestore,
) {
    fun user(uid: String) = db.collection("users").document(uid)
    fun applications(uid: String) = user(uid).collection("applications")

    fun opportunities() = db.collection("opportunities")

    fun readOpportunity(doc: DocumentSnapshot): Opportunity? {
        val company = (doc.get("company") as? String)?.trim().orEmpty()
        val title = (doc.get("title") as? String)?.trim().orEmpty()
        val type = (doc.get("type") as? String)?.trim().orEmpty()
        if (company.isBlank() || company.length > 120 || title.isBlank() || title.length > 120 ||
            type !in types) return null

        val registrationStart = registrationDate(doc.get("registrationStart"))
            ?: registrationDate(doc.get("registration openinig"))
        val registrationEnd = registrationDate(doc.get("registrationEnd"))
            ?: registrationDate(doc.get("registration deadline"))
            ?: registrationDate(doc.get("deadline"))

        val url = (doc.get("url") as? String)?.trim().orEmpty()
        return Opportunity(
            id = doc.id,
            company = company,
            title = title,
            type = type,
            deadline = registrationEnd?.toString().orEmpty(),
            featured = doc.get("featured") == true,
            description = (doc.get("description") as? String).orEmpty().take(4000),
            url = url.takeIf(::validUrl).orEmpty(),
            registrationStart = registrationStart,
        )
    }

    private fun registrationDate(value: Any?): LocalDate? = when (value) {
        is Timestamp -> value.toDate().toInstant().atZone(ZoneId.of("Asia/Riyadh")).toLocalDate()
        is String -> date(value.trim().replace('/', '-'))
        else -> null
    }

    fun readApplication(doc: DocumentSnapshot) = Application(
        id = doc.id,
        companyName = doc.getString("companyName").orEmpty(),
        positionTitle = doc.getString("positionTitle").orEmpty(),
        applicationType = doc.getString("applicationType") ?: "Job",
        status = doc.getString("status") ?: "Saved",
        applicationDate = doc.getString("applicationDate").orEmpty(),
        deadline = doc.getString("deadline").orEmpty(),
        notes = doc.getString("notes").orEmpty(),
        opportunityUrl = doc.getString("opportunityUrl").orEmpty(),
        isFavorite = doc.getBoolean("isFavorite") == true,
    )

    fun readProfile(doc: DocumentSnapshot) = Profile(
        name = doc.getString("name").orEmpty(),
        theme = doc.getString("theme") ?: "System",
        portfolio = (doc.get("portfolio") as? Map<*, *>)?.entries
            ?.mapNotNull { (key, value) -> if (key is String && value is String) key to value else null }
            ?.toMap().orEmpty(),
        xp = doc.getLong("xp") ?: 0,
        avatar = doc.getString("avatar") ?: "person",
    )

    suspend fun saveName(uid: String, name: String) {
        user(uid).set(mapOf("name" to name), com.google.firebase.firestore.SetOptions.merge()).await()
    }

    suspend fun save(uid: String, item: Application, edit: Boolean, statusOnly: Boolean = false) {
        val collection = applications(uid)
        val ref = if (item.id.isBlank()) collection.document() else collection.document(item.id)
        val owner = user(uid)
        db.runTransaction { transaction ->
            val existing = transaction.get(ref)
            if (edit && !existing.exists()) error("This application was removed.")
            if (!edit && existing.exists()) error("You already track this opportunity.")
            val rewardKey = if (edit) item.status else "created"
            val reward = owner.collection("rewards").document("${ref.id}-$rewardKey")
            val eligible = !edit || existing.getString("status") != item.status
            val award = eligible && !transaction.get(reward).exists()
            val data = mutableMapOf<String, Any>(
                "companyName" to item.companyName.trim(),
                "positionTitle" to item.positionTitle.trim(),
                "applicationType" to item.applicationType,
                "status" to item.status,
                "applicationDate" to item.applicationDate,
                "deadline" to item.deadline,
                "notes" to item.notes,
                "opportunityUrl" to item.opportunityUrl,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (edit) {
                if (statusOnly) {
                    transaction.update(ref, "status", item.status, "updatedAt", FieldValue.serverTimestamp())
                } else {
                    transaction.update(ref, data)
                }
            } else {
                data["createdAt"] = FieldValue.serverTimestamp()
                data["isFavorite"] = false
                transaction.set(ref, data)
            }
            if (award) {
                val points = if (edit) 10L else 20L
                transaction.set(reward, mapOf("points" to points))
                transaction.set(owner, mapOf("xp" to FieldValue.increment(points)),
                    com.google.firebase.firestore.SetOptions.merge())
            }
        }.await()
    }

    suspend fun saveTheme(uid: String, theme: String) {
        user(uid).set(mapOf("theme" to theme), com.google.firebase.firestore.SetOptions.merge()).await()
    }

    suspend fun favorite(uid: String, item: Application) {
        applications(uid).document(item.id).update(
            "isFavorite", !item.isFavorite, "updatedAt", FieldValue.serverTimestamp(),
        ).await()
    }

    suspend fun delete(uid: String, id: String) {
        applications(uid).document(id).delete().await()
    }
}

data class ByteState(
    val user: FirebaseUser? = null,
    val ready: Boolean = false,
    val loading: Boolean = false,
    val busy: Boolean = false,
    val entries: List<Application> = emptyList(),
    val opportunities: List<Opportunity> = emptyList(),
    val opportunitiesLoading: Boolean = true,
    val opportunitiesError: String? = null,
    val profile: Profile = Profile(),
    val error: String? = null,
    val readError: String? = null,
)

class ByteViewModel(
    private val repository: ByteRepository,
    private val avatars: android.content.SharedPreferences,
) : ViewModel() {
    private val mutable = MutableStateFlow(ByteState())
    val state = mutable.asStateFlow()
    private var entriesListener: ListenerRegistration? = null
    private var opportunitiesListener: ListenerRegistration? = null
    private var profileListener: ListenerRegistration? = null
    private val authListener = FirebaseAuth.AuthStateListener { auth ->
        val user = auth.currentUser
        if (!mutable.value.ready || mutable.value.user?.uid != user?.uid) {
            entriesListener?.remove()
            profileListener?.remove()
            mutable.update {
                it.copy(user = user, ready = true, loading = user != null,
                    entries = emptyList(), profile = Profile(), error = null, readError = null)
            }
            if (user != null) listen(user.uid)
        }
    }

    init {
        repository.auth.addAuthStateListener(authListener)
        retryOpportunities()
    }

    fun retryOpportunities() {
        opportunitiesListener?.remove()
        mutable.update { it.copy(opportunitiesLoading = true, opportunitiesError = null) }
        opportunitiesListener = repository.opportunities().addSnapshotListener { snapshot, error ->
            val records = snapshot?.documents?.mapNotNull(repository::readOpportunity)
                ?.sortedWith(compareByDescending<Opportunity> { it.featured }.thenBy { it.company.lowercase() })
            mutable.update {
                it.copy(opportunities = records ?: it.opportunities, opportunitiesLoading = false,
                    opportunitiesError = error?.let { "Could not load opportunities. Please try again." })
            }
        }
    }

    private fun listen(uid: String) {
        entriesListener = repository.applications(uid).addSnapshotListener { snapshot, error ->
            mutable.update {
                if (it.user?.uid != uid) it else it.copy(
                    entries = snapshot?.documents?.map(repository::readApplication) ?: it.entries,
                    loading = false,
                    readError = error?.let(::friendly),
                )
            }
        }
        profileListener = repository.user(uid).addSnapshotListener { doc, error ->
            mutable.update {
                if (it.user?.uid != uid) it else it.copy(
                    profile = doc?.let { snapshot ->
                        val profile = repository.readProfile(snapshot)
                        profile.copy(avatar = avatars.getString(uid, profile.avatar) ?: profile.avatar)
                    } ?: it.profile,
                    error = error?.let(::friendly) ?: it.error,
                )
            }
        }
    }

    fun retry() {
        val uid = mutable.value.user?.uid ?: return
        entriesListener?.remove()
        profileListener?.remove()
        mutable.update { it.copy(loading = true, readError = null) }
        listen(uid)
    }

    fun authenticate(email: String, password: String, signup: Boolean, name: String, onSignup: (String) -> Unit) {
        val displayName = name.trim()
        if (displayName.isEmpty() || displayName.length > 100) {
            fail("Enter your name (up to 100 characters).")
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
            fail("Enter a valid email address.")
            return
        }
        if (password.isBlank() || (signup && password.length < 6)) {
            fail(if (signup) "Use at least six password characters." else "Enter your password.")
            return
        }
        runAction {
            val result = if (signup) repository.auth.createUserWithEmailAndPassword(email.trim(), password).await()
            else repository.auth.signInWithEmailAndPassword(email.trim(), password).await()
            result.user?.let { account ->
                if (signup) onSignup(account.uid)
                repository.saveName(account.uid, displayName)
            }
        }
    }

    fun signOut() = repository.auth.signOut()
    fun clearError() = mutable.update { it.copy(error = null) }
    private fun fail(text: String) = mutable.update { it.copy(error = text) }

    fun save(item: Application, edit: Boolean, done: () -> Unit) {
        item.validationError()?.let { fail(it); return }
        withUser { uid -> repository.save(uid, item, edit); done() }
    }

    fun changeStatus(item: Application, status: String) = withUser { uid ->
        repository.save(uid, item.copy(status = status), edit = true, statusOnly = true)
    }

    fun theme(theme: String) = withUser { repository.saveTheme(it, theme) }

    fun favorite(item: Application) = withUser { repository.favorite(it, item) }
    fun delete(id: String, done: () -> Unit) = withUser { repository.delete(it, id); done() }

    fun profileIdentity(name: String, avatar: String, done: () -> Unit) {
        withUser { uid ->
            if (name != mutable.value.profile.name) repository.saveName(uid, name)
            avatars.edit().putString(uid, avatar).apply()
            mutable.update { state ->
                if (state.user?.uid == uid) state.copy(profile = state.profile.copy(name = name, avatar = avatar))
                else state
            }
            done()
        }
    }
    private fun withUser(action: suspend (String) -> Unit) {
        val uid = mutable.value.user?.uid ?: return fail("Log in to save your progress.")
        runAction { action(uid) }
    }

    private fun runAction(action: suspend () -> Unit) {
        if (mutable.value.busy) return
        mutable.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try {
                action()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                fail(friendly(error))
            } finally {
                mutable.update { it.copy(busy = false) }
            }
        }
    }

    private fun friendly(error: Throwable): String = when (error) {
        is FirebaseNetworkException -> "Check your internet connection and try again."
        is FirebaseAuthException -> when (error.errorCode) {
            "ERROR_EMAIL_ALREADY_IN_USE" -> "This email already has an account. Try logging in."
            "ERROR_WEAK_PASSWORD" -> "Choose a stronger password."
            "ERROR_OPERATION_NOT_ALLOWED" -> "Email sign-in is unavailable. Check the Firebase Authentication setup."
            "ERROR_TOO_MANY_REQUESTS" -> "Too many attempts. Try again later."
            else -> "Sign-in failed. Check your email and password and try again."
        }
        is FirebaseFirestoreException -> when (error.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED -> "Firestore denied access. Check that the byte rules are published."
            FirebaseFirestoreException.Code.UNAVAILABLE -> "Firestore is unavailable. Check your connection and try again."
            else -> "The cloud request failed. Try again."
        }
        is IllegalStateException -> error.message ?: "The request could not be completed."
        else -> "Something went wrong. Try again."
    }

    override fun onCleared() {
        opportunitiesListener?.remove()
        entriesListener?.remove()
        profileListener?.remove()
        repository.auth.removeAuthStateListener(authListener)
        super.onCleared()
    }
}
