package com.example.data

import android.content.Context
import com.example.R
import com.example.model.DayMenu
import com.example.model.DefaultMessData
import com.example.model.HOSTEL_ID
import com.example.model.MESS_CONFIG_DOC_ID
import com.example.model.MessTimings
import com.example.model.OWNER_ADMIN_EMAIL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MessRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun isCurrentUserOwner(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(OWNER_ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    fun observeIsAdmin(): Flow<Boolean> = flow {
        val user = auth.currentUser
        if (user == null) {
            emit(false)
            return@flow
        }
        if (user.email.equals(OWNER_ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified) {
            emit(true)
            return@flow
        }
        val uid = user.uid
        val path = "admins/$uid"
        emitAll(
            db.collection("admins").document(uid)
                .snapshots()
                .map { snapshot -> snapshot.exists() }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    }
                    emit(false)
                }
        )
    }

    fun observeWeeklyMenu(): Flow<List<DayMenu>> = flow {
        val uid = requireUserId()
        val path = "weeklyMenu"
        emitAll(
            db.collection(path)
                .whereEqualTo("hostelId", HOSTEL_ID)
                .snapshots()
                .map { snapshot ->
                    val remoteById = snapshot.toObjects(
                        DayMenu::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).associateBy { it.id }

                    DefaultMessData.weeklyMenu.map { defaultDay ->
                        remoteById[defaultDay.id] ?: defaultDay
                    }.sortedBy { it.dayOrder }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMessTimings(): Flow<MessTimings> = flow {
        val uid = requireUserId()
        val path = "messConfig/$MESS_CONFIG_DOC_ID"
        emitAll(
            db.collection("messConfig").document(MESS_CONFIG_DOC_ID)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            MessTimings::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: DefaultMessData.defaultTimings
                    } else {
                        DefaultMessData.defaultTimings
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveDayMenu(
        dayId: String,
        dayOfWeek: String,
        dayOrder: Long,
        breakfast: String,
        lunch: String,
        tea: String,
        dinner: String,
        specialNote: String?
    ): Result<Unit> {
        val docPath = "weeklyMenu/$dayId"
        return try {
            val uid = requireUserId()
            val cleanBreakfast = breakfast.trim()
            val cleanLunch = lunch.trim()
            val cleanTea = tea.trim()
            val cleanDinner = dinner.trim()
            val cleanNote = specialNote?.trim()?.takeIf { it.isNotEmpty() }

            require(dayId in listOf("monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday")) {
                "Invalid weekday id"
            }
            require(cleanBreakfast.length in 1..400) { "Breakfast must be 1–400 characters." }
            require(cleanLunch.length in 1..400) { "Lunch must be 1–400 characters." }
            require(cleanTea.length <= 300) { "Tea note must be at most 300 characters." }
            require(cleanDinner.length in 1..400) { "Dinner must be 1–400 characters." }
            if (cleanNote != null) {
                require(cleanNote.length <= 200) { "Special note must be at most 200 characters." }
            }

            val docRef = db.collection("weeklyMenu").document(dayId)
            val existing = docRef.get().await()

            if (!existing.exists()) {
                val createPayload = mutableMapOf<String, Any>(
                    "hostelId" to HOSTEL_ID,
                    "dayOfWeek" to dayOfWeek,
                    "dayOrder" to dayOrder,
                    "breakfast" to cleanBreakfast,
                    "lunch" to cleanLunch,
                    "tea" to cleanTea,
                    "dinner" to cleanDinner,
                    "updatedBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanNote != null) {
                    createPayload["specialNote"] = cleanNote
                }
                docRef.set(createPayload).await()
            } else {
                val updatePayload = mutableMapOf<String, Any>(
                    "breakfast" to cleanBreakfast,
                    "lunch" to cleanLunch,
                    "tea" to cleanTea,
                    "dinner" to cleanDinner,
                    "specialNote" to (cleanNote ?: ""),
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveMessTimings(timings: MessTimings): Result<Unit> {
        val docPath = "messConfig/$MESS_CONFIG_DOC_ID"
        return try {
            val uid = requireUserId()
            val name = timings.hostelName.trim().ifBlank { "Vrunda's Boys Hostel" }
            require(name.length in 2..80) { "Hostel name must be 2–80 characters." }
            require(timings.breakfastStartMin in 0..1438 && timings.breakfastEndMin in (timings.breakfastStartMin + 1)..1439) {
                "Invalid breakfast timing window."
            }
            require(timings.lunchStartMin in timings.breakfastEndMin..1438 && timings.lunchEndMin in (timings.lunchStartMin + 1)..1439) {
                "Lunch must start at or after breakfast ends."
            }
            require(timings.teaStartMin in timings.lunchEndMin..1438 && timings.teaEndMin in (timings.teaStartMin + 1)..1439) {
                "Tea must start at or after lunch ends."
            }
            require(timings.dinnerStartMin in timings.teaEndMin..1438 && timings.dinnerEndMin in (timings.dinnerStartMin + 1)..1439) {
                "Dinner must start at or after tea ends."
            }

            val docRef = db.collection("messConfig").document(MESS_CONFIG_DOC_ID)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val createPayload = mapOf(
                    "hostelName" to name,
                    "breakfastStartMin" to timings.breakfastStartMin,
                    "breakfastEndMin" to timings.breakfastEndMin,
                    "lunchStartMin" to timings.lunchStartMin,
                    "lunchEndMin" to timings.lunchEndMin,
                    "teaStartMin" to timings.teaStartMin,
                    "teaEndMin" to timings.teaEndMin,
                    "dinnerStartMin" to timings.dinnerStartMin,
                    "dinnerEndMin" to timings.dinnerEndMin,
                    "updatedBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            } else {
                val updatePayload = mapOf(
                    "hostelName" to name,
                    "breakfastStartMin" to timings.breakfastStartMin,
                    "breakfastEndMin" to timings.breakfastEndMin,
                    "lunchStartMin" to timings.lunchStartMin,
                    "lunchEndMin" to timings.lunchEndMin,
                    "teaStartMin" to timings.teaStartMin,
                    "teaEndMin" to timings.teaEndMin,
                    "dinnerStartMin" to timings.dinnerStartMin,
                    "dinnerEndMin" to timings.dinnerEndMin,
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncDefaultMenuToCloud(): Result<Unit> {
        return try {
            for (day in DefaultMessData.weeklyMenu) {
                saveDayMenu(
                    dayId = day.id,
                    dayOfWeek = day.dayOfWeek,
                    dayOrder = day.dayOrder,
                    breakfast = day.breakfast,
                    lunch = day.lunch,
                    tea = day.tea,
                    dinner = day.dinner,
                    specialNote = day.specialNote
                ).getOrThrow()
            }
            saveMessTimings(DefaultMessData.defaultTimings).getOrThrow()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
