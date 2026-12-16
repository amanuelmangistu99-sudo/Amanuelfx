package com.example.data.firebase

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.model.AdminRecord
import com.example.data.model.AffiliateClick
import com.example.data.model.Article
import com.example.data.model.Broker
import com.example.data.model.CalendarEvent
import com.example.data.model.MarketInstrument
import com.example.data.model.NewsItem
import com.example.data.model.PropFirm
import com.example.data.model.SavedArticle
import com.example.data.model.SiteSettings
import com.example.data.model.UserProfile
import com.example.data.model.WatchlistItem
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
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

class FirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        private const val TAG = "FirestoreRepo"
        const val BOOTSTRAP_ADMIN_EMAIL = "amanuelmangistu99@gmail.com"
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun sanitizeId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        return cleaned.ifBlank { "id_${System.currentTimeMillis()}" }
    }

    // --- USER PROFILE & ADMIN CHECK ---

    private fun resolvedEmail(user: FirebaseUser): String =
        user.email?.takeIf { it.isNotBlank() }
            ?: user.providerData.firstOrNull { !it.email.isNullOrBlank() }?.email
            ?: ""

    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val path = "users/${user.uid}"
        return try {
            val email = resolvedEmail(user)
            val docRef = db.collection("users").document(user.uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to user.uid,
                    "email" to email,
                    "displayName" to (user.displayName?.takeIf { it.isNotBlank() } ?: "Trader").take(80),
                    "photoUrl" to user.photoUrl?.toString()?.take(1000),
                    "role" to "member",
                    "preferredTimezone" to java.util.TimeZone.getDefault().id.take(80),
                    "accountCurrency" to "USD",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else if (email.isNotBlank() && snap.getString("email").isNullOrBlank()) {
                docRef.update(mapOf("email" to email, "updatedAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeIsAdmin(userId: String): Flow<Boolean> = flow {
        val currentUser = auth.currentUser
        if (currentUser == null || currentUser.uid != userId || userId.isBlank()) {
            emit(false)
            return@flow
        }
        val email = resolvedEmail(currentUser)
        val verifiedOrGoogle = currentUser.isEmailVerified ||
            currentUser.providerData.any { it.providerId == "google.com" }
        val isBootstrap = verifiedOrGoogle && email.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)
        if (isBootstrap) {
            emit(true)
            return@flow
        }
        val path = "admins/$userId"
        emitAll(
            db.collection("admins").document(userId)
                .snapshots()
                .map { it.exists() }
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    }
                    emit(false)
                }
        )
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        if (userId.isBlank() || auth.currentUser?.uid != userId) {
            emit(null)
            return@flow
        }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun updateUserProfile(
        displayName: String,
        preferredTimezone: String,
        accountCurrency: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        val path = "users/$uid"
        return try {
            require(displayName.trim().length in 1..80) { "Display name must be 1 to 80 characters" }
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to displayName.trim(),
                    "preferredTimezone" to preferredTimezone.trim().take(80),
                    "accountCurrency" to accountCurrency.trim().take(16),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- WATCHLIST ---

    fun observeWatchlist(userId: String): Flow<List<WatchlistItem>> = flow {
        if (userId.isBlank() || auth.currentUser?.uid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/watchlist"
        emitAll(
            db.collection("users").document(userId).collection("watchlist")
                .snapshots()
                .map { snap ->
                    snap.toObjects(WatchlistItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun toggleWatchlist(instrument: MarketInstrument, currentlySaved: Boolean): Result<Boolean> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docId = sanitizeId(instrument.symbolKey)
        val path = "users/$uid/watchlist/$docId"
        return try {
            val ref = db.collection("users").document(uid).collection("watchlist").document(docId)
            if (currentlySaved) {
                ref.delete().await()
                Result.success(false)
            } else {
                val payload = mapOf(
                    "symbol" to instrument.symbol.take(32),
                    "displayName" to instrument.displayName.take(80),
                    "category" to instrument.category.name.take(40),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- SAVED ARTICLES ---

    fun observeSavedArticles(userId: String): Flow<List<SavedArticle>> = flow {
        if (userId.isBlank() || auth.currentUser?.uid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/saved_articles"
        emitAll(
            db.collection("users").document(userId).collection("saved_articles")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SavedArticle::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun toggleSaveArticle(article: NewsItem, currentlySaved: Boolean): Result<Boolean> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docId = sanitizeId(article.id)
        val path = "users/$uid/saved_articles/$docId"
        return try {
            val ref = db.collection("users").document(uid).collection("saved_articles").document(docId)
            if (currentlySaved) {
                ref.delete().await()
                Result.success(false)
            } else {
                val payload = mapOf(
                    "articleKey" to docId,
                    "title" to article.title.take(300),
                    "source" to article.sourceName.take(100),
                    "category" to article.category.firestoreKey.take(60),
                    "summary" to article.summary.take(2000),
                    "url" to article.externalUrl?.take(1000),
                    "imageUrl" to article.imageUrl?.take(1500),
                    "publishedAtText" to article.publishedAtText.take(80),
                    "createdAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- SITE SETTINGS ---

    fun observeSiteSettings(): Flow<SiteSettings> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(SiteSettings())
            return@flow
        }
        val path = "site_settings/main"
        emitAll(
            db.collection("site_settings").document("main")
                .snapshots()
                .map { snap ->
                    snap.toObject(SiteSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: SiteSettings()
                }
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    }
                    emit(SiteSettings())
                }
        )
    }

    suspend fun saveSiteSettings(settings: SiteSettings): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "site_settings/main"
        return try {
            require(settings.siteName.isNotBlank()) { "Site name required" }
            require(settings.heroHeadline.isNotBlank()) { "Hero headline required" }
            val payload = mapOf(
                "siteName" to settings.siteName.trim().take(80),
                "heroHeadline" to settings.heroHeadline.trim().take(200),
                "heroSubtitle" to settings.heroSubtitle.trim().take(500),
                "marketStatusBanner" to settings.marketStatusBanner?.trim()?.take(300),
                "showHeroSection" to settings.showHeroSection,
                "showMarketTicker" to settings.showMarketTicker,
                "showNewsSection" to settings.showNewsSection,
                "showCalendarSection" to settings.showCalendarSection,
                "showFeaturedPartners" to settings.showFeaturedPartners,
                "calendarSourceMode" to settings.calendarSourceMode,
                "newsSourceMode" to settings.newsSourceMode,
                "disclaimerText" to settings.disclaimerText?.trim()?.take(1000),
                "contactEmail" to settings.contactEmail?.trim()?.take(200),
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("site_settings").document("main").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- BROKERS ---

    fun observePublishedBrokers(): Flow<List<Broker>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "brokers"
        emitAll(
            db.collection("brokers")
                .whereEqualTo("published", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Broker::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.featured }
                }
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllBrokersAdmin(): Flow<List<Broker>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "brokers"
        emitAll(
            db.collection("brokers")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Broker::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.clickCount }
                }
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveBroker(broker: Broker): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val isNew = broker.id.isBlank()
        val docRef = if (isNew) db.collection("brokers").document() else db.collection("brokers").document(sanitizeId(broker.id))
        val path = docRef.path
        return try {
            require(broker.name.isNotBlank()) { "Broker name is required" }
            require(broker.description.isNotBlank()) { "Broker description is required" }
            if (isNew) {
                val payload = mapOf(
                    "name" to broker.name.trim().take(100),
                    "description" to broker.description.trim().take(2500),
                    "logoUrl" to broker.logoUrl?.trim()?.takeIf { it.isNotBlank() }?.take(1500),
                    "regulation" to broker.regulation.trim().take(300),
                    "platforms" to broker.platforms.trim().take(300),
                    "instruments" to broker.instruments.trim().take(400),
                    "minDeposit" to broker.minDeposit?.trim()?.takeIf { it.isNotBlank() }?.take(80),
                    "spreadsFrom" to broker.spreadsFrom?.trim()?.takeIf { it.isNotBlank() }?.take(80),
                    "maxLeverage" to broker.maxLeverage?.trim()?.takeIf { it.isNotBlank() }?.take(80),
                    "rating" to broker.rating?.trim()?.takeIf { it.isNotBlank() }?.take(40),
                    "pros" to broker.pros?.trim()?.takeIf { it.isNotBlank() }?.take(1500),
                    "cons" to broker.cons?.trim()?.takeIf { it.isNotBlank() }?.take(1500),
                    "websiteUrl" to broker.websiteUrl.trim().take(1000),
                    "affiliateUrl" to broker.affiliateUrl.trim().take(1500),
                    "featured" to broker.featured,
                    "published" to broker.published,
                    "clickCount" to 0L,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "name" to broker.name.trim().take(100),
                    "description" to broker.description.trim().take(2500),
                    "regulation" to broker.regulation.trim().take(300),
                    "platforms" to broker.platforms.trim().take(300),
                    "instruments" to broker.instruments.trim().take(400),
                    "websiteUrl" to broker.websiteUrl.trim().take(1000),
                    "affiliateUrl" to broker.affiliateUrl.trim().take(1500),
                    "featured" to broker.featured,
                    "published" to broker.published,
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "logoUrl" to (broker.logoUrl?.trim()?.takeIf { it.isNotBlank() }?.take(1500) ?: FieldValue.delete()),
                    "minDeposit" to (broker.minDeposit?.trim()?.takeIf { it.isNotBlank() }?.take(80) ?: FieldValue.delete()),
                    "spreadsFrom" to (broker.spreadsFrom?.trim()?.takeIf { it.isNotBlank() }?.take(80) ?: FieldValue.delete()),
                    "maxLeverage" to (broker.maxLeverage?.trim()?.takeIf { it.isNotBlank() }?.take(80) ?: FieldValue.delete()),
                    "rating" to (broker.rating?.trim()?.takeIf { it.isNotBlank() }?.take(40) ?: FieldValue.delete()),
                    "pros" to (broker.pros?.trim()?.takeIf { it.isNotBlank() }?.take(1500) ?: FieldValue.delete()),
                    "cons" to (broker.cons?.trim()?.takeIf { it.isNotBlank() }?.take(1500) ?: FieldValue.delete())
                )
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun setBrokerPublished(brokerId: String, published: Boolean): Result<Unit> {
        val path = "brokers/$brokerId"
        return try {
            requireUserId()
            db.collection("brokers").document(sanitizeId(brokerId)).update(
                mapOf("published" to published, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBroker(brokerId: String): Result<Unit> {
        val path = "brokers/$brokerId"
        return try {
            requireUserId()
            db.collection("brokers").document(sanitizeId(brokerId)).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- PROP FIRMS ---

    fun observePublishedPropFirms(): Flow<List<PropFirm>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "prop_firms"
        emitAll(
            db.collection("prop_firms")
                .whereEqualTo("published", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PropFirm::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.featured }
                }
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllPropFirmsAdmin(): Flow<List<PropFirm>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "prop_firms"
        emitAll(
            db.collection("prop_firms")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PropFirm::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.clickCount }
                }
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun savePropFirm(firm: PropFirm): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val isNew = firm.id.isBlank()
        val docRef = if (isNew) db.collection("prop_firms").document() else db.collection("prop_firms").document(sanitizeId(firm.id))
        val path = docRef.path
        return try {
            require(firm.name.isNotBlank()) { "Prop firm name is required" }
            require(firm.description.isNotBlank()) { "Prop firm description is required" }
            if (isNew) {
                val payload = mapOf(
                    "name" to firm.name.trim().take(100),
                    "description" to firm.description.trim().take(2500),
                    "logoUrl" to firm.logoUrl?.trim()?.takeIf { it.isNotBlank() }?.take(1500),
                    "challengeTypes" to firm.challengeTypes.trim().take(300),
                    "challengePrice" to firm.challengePrice?.trim()?.takeIf { it.isNotBlank() }?.take(160),
                    "rating" to firm.rating?.trim()?.takeIf { it.isNotBlank() }?.take(40),
                    "profitTarget" to firm.profitTarget.trim().take(120),
                    "maxDailyDrawdown" to firm.maxDailyDrawdown.trim().take(120),
                    "maxOverallDrawdown" to firm.maxOverallDrawdown.trim().take(120),
                    "profitSplit" to firm.profitSplit.trim().take(120),
                    "accountSizes" to firm.accountSizes.trim().take(300),
                    "payoutFrequency" to firm.payoutFrequency?.trim()?.takeIf { it.isNotBlank() }?.take(120),
                    "minTradingDays" to firm.minTradingDays?.trim()?.takeIf { it.isNotBlank() }?.take(80),
                    "maxAllocation" to firm.maxAllocation?.trim()?.takeIf { it.isNotBlank() }?.take(160),
                    "platforms" to firm.platforms?.trim()?.takeIf { it.isNotBlank() }?.take(250),
                    "tradingRules" to firm.tradingRules?.trim()?.takeIf { it.isNotBlank() }?.take(600),
                    "pros" to firm.pros?.trim()?.takeIf { it.isNotBlank() }?.take(1500),
                    "cons" to firm.cons?.trim()?.takeIf { it.isNotBlank() }?.take(1500),
                    "websiteUrl" to firm.websiteUrl?.trim()?.takeIf { it.isNotBlank() }?.take(1000),
                    "affiliateUrl" to firm.affiliateUrl.trim().take(1500),
                    "featured" to firm.featured,
                    "published" to firm.published,
                    "clickCount" to 0L,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "name" to firm.name.trim().take(100),
                    "description" to firm.description.trim().take(2500),
                    "challengeTypes" to firm.challengeTypes.trim().take(300),
                    "profitTarget" to firm.profitTarget.trim().take(120),
                    "maxDailyDrawdown" to firm.maxDailyDrawdown.trim().take(120),
                    "maxOverallDrawdown" to firm.maxOverallDrawdown.trim().take(120),
                    "profitSplit" to firm.profitSplit.trim().take(120),
                    "accountSizes" to firm.accountSizes.trim().take(300),
                    "affiliateUrl" to firm.affiliateUrl.trim().take(1500),
                    "featured" to firm.featured,
                    "published" to firm.published,
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "logoUrl" to (firm.logoUrl?.trim()?.takeIf { it.isNotBlank() }?.take(1500) ?: FieldValue.delete()),
                    "challengePrice" to (firm.challengePrice?.trim()?.takeIf { it.isNotBlank() }?.take(160) ?: FieldValue.delete()),
                    "rating" to (firm.rating?.trim()?.takeIf { it.isNotBlank() }?.take(40) ?: FieldValue.delete()),
                    "payoutFrequency" to (firm.payoutFrequency?.trim()?.takeIf { it.isNotBlank() }?.take(120) ?: FieldValue.delete()),
                    "minTradingDays" to (firm.minTradingDays?.trim()?.takeIf { it.isNotBlank() }?.take(80) ?: FieldValue.delete()),
                    "maxAllocation" to (firm.maxAllocation?.trim()?.takeIf { it.isNotBlank() }?.take(160) ?: FieldValue.delete()),
                    "platforms" to (firm.platforms?.trim()?.takeIf { it.isNotBlank() }?.take(250) ?: FieldValue.delete()),
                    "tradingRules" to (firm.tradingRules?.trim()?.takeIf { it.isNotBlank() }?.take(600) ?: FieldValue.delete()),
                    "pros" to (firm.pros?.trim()?.takeIf { it.isNotBlank() }?.take(1500) ?: FieldValue.delete()),
                    "cons" to (firm.cons?.trim()?.takeIf { it.isNotBlank() }?.take(1500) ?: FieldValue.delete()),
                    "websiteUrl" to (firm.websiteUrl?.trim()?.takeIf { it.isNotBlank() }?.take(1000) ?: FieldValue.delete())
                )
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun setPropFirmPublished(firmId: String, published: Boolean): Result<Unit> {
        val path = "prop_firms/$firmId"
        return try {
            requireUserId()
            db.collection("prop_firms").document(sanitizeId(firmId)).update(
                mapOf("published" to published, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePropFirm(firmId: String): Result<Unit> {
        val path = "prop_firms/$firmId"
        return try {
            requireUserId()
            db.collection("prop_firms").document(sanitizeId(firmId)).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- AFFILIATE CLICK TRACKING ---

    suspend fun recordAffiliateClick(
        partnerId: String,
        partnerType: String,
        partnerName: String,
        referralUrl: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val collectionName = if (partnerType == "BROKER") "brokers" else "prop_firms"
        val cleanPartnerId = sanitizeId(partnerId)
        val clickRef = db.collection("affiliate_clicks").document()
        return try {
            val clickPayload = mapOf(
                "partnerId" to cleanPartnerId,
                "partnerType" to partnerType,
                "partnerName" to partnerName.take(120),
                "referralUrl" to referralUrl.take(1500),
                "userId" to uid,
                "createdAt" to FieldValue.serverTimestamp()
            )
            clickRef.set(clickPayload).await()

            db.collection(collectionName).document(cleanPartnerId).update(
                mapOf(
                    "clickCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "affiliate_clicks/${clickRef.id}")
            Result.failure(e)
        }
    }

    fun observeAffiliateClicksAdmin(): Flow<List<AffiliateClick>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "affiliate_clicks"
        emitAll(
            db.collection("affiliate_clicks")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AffiliateClick::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // --- ARTICLES (NEWS & EDUCATION) ---

    fun observePublishedArticles(): Flow<List<Article>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "articles"
        emitAll(
            db.collection("articles")
                .whereEqualTo("published", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Article::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllArticlesAdmin(): Flow<List<Article>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "articles"
        emitAll(
            db.collection("articles")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Article::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveArticle(article: Article): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val isNew = article.id.isBlank()
        val docRef = if (isNew) db.collection("articles").document() else db.collection("articles").document(sanitizeId(article.id))
        val path = docRef.path
        return try {
            require(article.title.isNotBlank()) { "Article title is required" }
            require(article.summary.isNotBlank()) { "Summary is required" }
            require(article.body.isNotBlank()) { "Article body is required" }
            val cleanBias = article.marketBias?.trim()?.uppercase()?.takeIf { it in listOf("BULLISH", "BEARISH", "NEUTRAL") }
            if (isNew) {
                val payload = mapOf(
                    "title" to article.title.trim().take(240),
                    "summary" to article.summary.trim().take(1000),
                    "body" to article.body.trim().take(20000),
                    "category" to article.category,
                    "sourceName" to article.sourceName.trim().ifBlank { "Xsychofx Research" }.take(100),
                    "pairTag" to article.pairTag?.trim()?.takeIf { it.isNotBlank() }?.take(32),
                    "marketBias" to cleanBias,
                    "imageUrl" to article.imageUrl?.trim()?.takeIf { it.isNotBlank() }?.take(1500),
                    "externalUrl" to article.externalUrl?.trim()?.takeIf { it.isNotBlank() }?.take(1000),
                    "published" to article.published,
                    "featured" to article.featured,
                    "authorId" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "title" to article.title.trim().take(240),
                    "summary" to article.summary.trim().take(1000),
                    "body" to article.body.trim().take(20000),
                    "category" to article.category,
                    "sourceName" to article.sourceName.trim().ifBlank { "Xsychofx Research" }.take(100),
                    "published" to article.published,
                    "featured" to article.featured,
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "pairTag" to (article.pairTag?.trim()?.takeIf { it.isNotBlank() }?.take(32) ?: FieldValue.delete()),
                    "marketBias" to (cleanBias ?: FieldValue.delete()),
                    "imageUrl" to (article.imageUrl?.trim()?.takeIf { it.isNotBlank() }?.take(1500) ?: FieldValue.delete()),
                    "externalUrl" to (article.externalUrl?.trim()?.takeIf { it.isNotBlank() }?.take(1000) ?: FieldValue.delete())
                )
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteArticle(articleId: String): Result<Unit> {
        val path = "articles/$articleId"
        return try {
            requireUserId()
            db.collection("articles").document(sanitizeId(articleId)).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- CALENDAR EVENTS ---

    fun observePublishedCalendarEvents(): Flow<List<CalendarEvent>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "calendar_events"
        emitAll(
            db.collection("calendar_events")
                .whereEqualTo("published", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CalendarEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.eventEpochMillis }
                }
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllCalendarEventsAdmin(): Flow<List<CalendarEvent>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "calendar_events"
        emitAll(
            db.collection("calendar_events")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CalendarEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.eventEpochMillis }
                }
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveCalendarEvent(event: CalendarEvent): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val isNew = event.id.isBlank()
        val docRef = if (isNew) db.collection("calendar_events").document() else db.collection("calendar_events").document(sanitizeId(event.id))
        val path = docRef.path
        return try {
            require(event.title.isNotBlank()) { "Event title is required" }
            require(event.country.isNotBlank()) { "Country is required" }
            require(event.currency.length in 2..10) { "Currency code required" }
            val epoch = if (event.eventEpochMillis > 0L) event.eventEpochMillis else System.currentTimeMillis()
            if (isNew) {
                val payload = mapOf(
                    "title" to event.title.trim().take(200),
                    "country" to event.country.trim().take(80),
                    "currency" to event.currency.trim().uppercase().take(10),
                    "impact" to event.impact,
                    "eventEpochMillis" to epoch,
                    "previousValue" to event.previousValue?.trim()?.take(60),
                    "forecastValue" to event.forecastValue?.trim()?.take(60),
                    "actualValue" to event.actualValue?.trim()?.take(60),
                    "details" to event.details?.trim()?.take(2000),
                    "sourceName" to event.sourceName.trim().ifBlank { "Admin Desk" }.take(100),
                    "published" to event.published,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "title" to event.title.trim().take(200),
                    "country" to event.country.trim().take(80),
                    "currency" to event.currency.trim().uppercase().take(10),
                    "impact" to event.impact,
                    "eventEpochMillis" to epoch,
                    "sourceName" to event.sourceName.trim().ifBlank { "Admin Desk" }.take(100),
                    "published" to event.published,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                event.previousValue?.trim()?.take(60)?.let { updates["previousValue"] = it }
                event.forecastValue?.trim()?.take(60)?.let { updates["forecastValue"] = it }
                event.actualValue?.trim()?.take(60)?.let { updates["actualValue"] = it }
                event.details?.trim()?.take(2000)?.let { updates["details"] = it }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCalendarEvent(eventId: String): Result<Unit> {
        val path = "calendar_events/$eventId"
        return try {
            requireUserId()
            db.collection("calendar_events").document(sanitizeId(eventId)).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- USER & ADMIN MANAGEMENT ---

    fun observeAllUsersAdmin(): Flow<List<UserProfile>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users"
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllAdmins(): Flow<List<AdminRecord>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "admins"
        emitAll(
            db.collection("admins")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AdminRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun setAdminPermission(targetUid: String, targetEmail: String, grant: Boolean): Result<Unit> {
        val actorUid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanUid = sanitizeId(targetUid)
        val path = "admins/$cleanUid"
        return try {
            val adminDoc = db.collection("admins").document(cleanUid)
            if (grant) {
                adminDoc.set(
                    mapOf(
                        "uid" to cleanUid,
                        "email" to targetEmail.trim().take(200),
                        "grantedBy" to actorUid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                db.collection("users").document(cleanUid).update(
                    mapOf("role" to "admin", "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            } else {
                adminDoc.delete().await()
                db.collection("users").document(cleanUid).update(
                    mapOf("role" to "member", "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateUserPreferences(
        targetUid: String,
        displayName: String,
        preferredTimezone: String,
        accountCurrency: String
    ): Result<Unit> {
        val cleanUid = sanitizeId(targetUid)
        val path = "users/$cleanUid"
        return try {
            requireUserId()
            require(displayName.trim().length in 1..80) { "Display name must be 1 to 80 characters" }
            db.collection("users").document(cleanUid).update(
                mapOf(
                    "displayName" to displayName.trim(),
                    "preferredTimezone" to preferredTimezone.trim().ifBlank { "UTC" }.take(80),
                    "accountCurrency" to accountCurrency.trim().ifBlank { "USD" }.uppercase().take(16),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteUserProfile(targetUid: String): Result<Unit> {
        val cleanUid = sanitizeId(targetUid)
        val path = "users/$cleanUid"
        return try {
            requireUserId()
            runCatching { db.collection("admins").document(cleanUid).delete().await() }
            db.collection("users").document(cleanUid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
}
