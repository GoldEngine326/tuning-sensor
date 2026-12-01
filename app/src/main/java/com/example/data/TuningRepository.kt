package com.example.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.R
import com.example.model.CalibrationPoint
import com.example.model.CharType
import com.example.model.CharacteristicInfo
import com.example.model.ComponentCategory
import com.example.model.DeadTimePoint
import com.example.model.DeadTimeTable
import com.example.model.PinInfo
import com.example.model.PinType
import com.example.model.TuningComponent
import com.example.model.ModerationRequest
import com.example.model.ModerationStatus
import com.example.model.ModerationType
import com.example.util.NotificationHelper
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import com.example.util.ImageUtils
import java.util.UUID

/** Pola dokumentu czujnika zapisywane tylko wtedy, gdy mają wartość. */
private const val PREF_SEEDED_DEFAULT_IDS = "seeded_default_component_ids"

/** Domyślne części z pierwszej wersji bazy – są już w Firestore, nie dosiewamy ich ponownie. */
private val LEGACY_DEFAULT_IDS = setOf(
  "vw_red_coils_r8", "vw_mapsensor_3bar", "ecu_uaefi_standalone", "bosch_iat_0280130085",
  "bosch_clt_0280130026", "bosch_lsu_49_lambda", "bosch_ev14_630cc", "bosch_fuel_press_10bar",
  "bosch_throttle_68mm_dbw"
)

private val OPTIONAL_SENSOR_FIELDS = listOf(
  "resistanceCharacteristic", "deadTimeTables", "flowRateCc", "flowPressureBar",
  "innerDiameterMm", "outerDiameterMm", "boltSpacingWidthMm", "boltSpacingHeightMm",
  "boltDiagonal1Mm", "boltDiagonal2Mm", "injectorImpedance", "ecuOutputsCount", "ecuBoardDimensions"
)

class TuningRepository(
  private val db: FirebaseFirestore,
  private val context: Context
) {

  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    ),
    context.applicationContext
  )

  private val prefs: SharedPreferences =
    context.getSharedPreferences("tuning_sensor_prefs", Context.MODE_PRIVATE)

  private val auth: FirebaseAuth = FirebaseAuth.getInstance()

  // Osobny wątek w tle dla nasłuchu Firestore. Domyślnie Firestore wywołuje nasłuch na wątku UI,
  // a tutaj każda aktualizacja rozbiera wszystkie dokumenty i przygotowuje zdjęcia Base64
  // (dekodowanie, skróty SHA-256, zapis plików), co zamrażało przewijanie listy.
  private val listenerExecutor = java.util.concurrent.Executors.newSingleThreadExecutor()

  private val _components = MutableStateFlow<List<TuningComponent>>(emptyList())
  val components: StateFlow<List<TuningComponent>> = _components.asStateFlow()

  private val _userNick = MutableStateFlow(getUserNickInternal())
  val userNick: StateFlow<String> = _userNick.asStateFlow()

  val currentUserEmail: String?
    get() = auth.currentUser?.email

  fun isAdmin(): Boolean {
    val email = auth.currentUser?.email?.trim()?.lowercase() ?: return false
    return email == "yetigiusz@gmail.com"
  }

  private val _moderationRequests = MutableStateFlow<List<ModerationRequest>>(emptyList())
  val moderationRequests: StateFlow<List<ModerationRequest>> = _moderationRequests.asStateFlow()

  private val _pendingRequestsCount = MutableStateFlow<Int>(0)
  val pendingRequestsCount: StateFlow<Int> = _pendingRequestsCount.asStateFlow()

  private var snapshotListener: ListenerRegistration? = null
  private var moderationListener: ListenerRegistration? = null
  private val notifiedRequestIds = mutableSetOf<String>()

  init {
    startListeningToSensors()
    startListeningToModerationRequests()
  }

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
  }

  fun startListeningToSensors() {
    snapshotListener?.remove()
    val uid = auth.currentUser?.uid
    if (uid != null) {
      syncUserNickFromCloud(uid)
    }

    val sensorsPath = "sensors"
    snapshotListener = db.collection(sensorsPath)
      .addSnapshotListener(listenerExecutor) { snapshot, error ->
        if (error != null) {
          handleFirestoreError(error, OperationType.LIST, sensorsPath)
          return@addSnapshotListener
        }

        if (snapshot != null) {
          if (snapshot.isEmpty) {
            // First time seeding default tuning components
            seedInitialComponentsIfEmpty()
          } else {
            seedNewDefaultComponentsForAdmin(snapshot.documents.map { it.id }.toSet())
            val list = snapshot.documents.mapNotNull { doc ->
              try {
                val data = doc.data ?: return@mapNotNull null
                parseComponentFromFirestore(doc.id, data)
              } catch (e: Exception) {
                Log.e("TuningRepository", "Error parsing sensor ${doc.id}", e)
                null
              }
            }
            _components.value = list
          }
        }
      }
  }

  fun stopListening() {
    snapshotListener?.remove()
    snapshotListener = null
  }

  private fun seedInitialComponentsIfEmpty() {
    val uid = auth.currentUser?.uid ?: return
    val initialList = DefaultTuningData.getInitialComponents()
    val sensorsRef = db.collection("sensors")

    for (comp in initialList) {
      val payload = createFirestorePayload(
        component = comp.copy(authorId = uid),
        authorId = uid,
        isCreate = true
      )
      sensorsRef.document(comp.id).set(payload)
        .addOnFailureListener { e ->
          handleFirestoreError(e, OperationType.CREATE, "sensors/${comp.id}")
        }
    }
  }

  private var newDefaultsSeedAttempted = false

  /**
   * Dodaje do istniejącej bazy nowe domyślne części (np. wtryskiwacze dopisane w nowej wersji aplikacji).
   * Działa tylko u administratora (tylko on może zapisywać do /sensors) i tylko raz na pozycję:
   * id raz dodane zapamiętujemy, więc część usunięta później przez admina nie wraca.
   * Istniejących dokumentów nigdy nie nadpisuje.
   */
  private fun seedNewDefaultComponentsForAdmin(existingIds: Set<String>) {
    if (newDefaultsSeedAttempted || !isAdmin()) return
    newDefaultsSeedAttempted = true
    val uid = auth.currentUser?.uid ?: return

    val handled = (prefs.getStringSet(PREF_SEEDED_DEFAULT_IDS, null) ?: LEGACY_DEFAULT_IDS).toMutableSet()
    handled.addAll(existingIds)

    val toAdd = DefaultTuningData.getInitialComponents().filter { it.id !in handled }
    for (comp in toAdd) {
      val payload = createFirestorePayload(
        component = comp.copy(authorId = uid),
        authorId = uid,
        isCreate = true
      )
      db.collection("sensors").document(comp.id).set(payload)
        .addOnSuccessListener {
          synchronized(prefs) {
            val saved = (prefs.getStringSet(PREF_SEEDED_DEFAULT_IDS, null) ?: LEGACY_DEFAULT_IDS).toMutableSet()
            saved.add(comp.id)
            prefs.edit().putStringSet(PREF_SEEDED_DEFAULT_IDS, saved).apply()
          }
        }
        .addOnFailureListener { e ->
          handleFirestoreError(e, OperationType.CREATE, "sensors/${comp.id}")
        }
    }
    // Zapamiętaj też pozycje, które już są w bazie
    synchronized(prefs) {
      val saved = (prefs.getStringSet(PREF_SEEDED_DEFAULT_IDS, null) ?: LEGACY_DEFAULT_IDS).toMutableSet()
      saved.addAll(handled)
      prefs.edit().putStringSet(PREF_SEEDED_DEFAULT_IDS, saved).apply()
    }
  }

  private fun getUserNickInternal(): String {
    val saved = prefs.getString("user_nick", "") ?: ""
    if (saved.isNotBlank()) return saved
    val defaultNick = "Tuner_${(100..999).random()}"
    prefs.edit().putString("user_nick", defaultNick).apply()
    return defaultNick
  }

  /**
   * Fetches the user's custom nickname from Firestore users/{uid}.
   * If found, sets it locally so that upon logging in with Google,
   * changing devices, or reinstalling the app, the nickname is always preserved.
   */
  fun syncUserNickFromCloud(uid: String) {
    db.collection("users").document(uid).get()
      .addOnSuccessListener { doc ->
        if (doc != null && doc.exists()) {
          val cloudNick = doc.getString("nick")
          if (!cloudNick.isNullOrBlank()) {
            _userNick.value = cloudNick
            prefs.edit().putString("user_nick", cloudNick).apply()
            Log.d("TuningRepository", "Synchronized nick from cloud: $cloudNick")
            return@addOnSuccessListener
          }
        }
        // If not in cloud yet, persist current nick or Google display name to cloud
        val current = _userNick.value.ifBlank {
          auth.currentUser?.displayName?.take(24)?.trim() ?: getUserNickInternal()
        }
        setUserNick(current)
      }
      .addOnFailureListener { e ->
        Log.w("TuningRepository", "Failed to sync user nick from cloud", e)
      }
  }

  /**
   * Sets user nickname locally in SharedPreferences AND saves it in Firestore under users/{uid}.
   */
  fun setUserNick(newNick: String) {
    val cleaned = newNick.trim().take(24).ifBlank { "Tuner_${(100..999).random()}" }
    prefs.edit().putString("user_nick", cleaned).apply()
    _userNick.value = cleaned

    val uid = auth.currentUser?.uid
    if (uid != null) {
      val userPayload = mapOf(
        "userId" to uid,
        "nick" to cleaned,
        "email" to (auth.currentUser?.email ?: ""),
        "updatedAt" to FieldValue.serverTimestamp()
      )
      db.collection("users").document(uid).set(userPayload, SetOptions.merge())
        .addOnSuccessListener {
          Log.d("TuningRepository", "Successfully persisted nickname @$cleaned to users/$uid in Firestore")
        }
        .addOnFailureListener { e ->
          Log.w("TuningRepository", "Failed to persist nick to Firestore users/$uid", e)
        }
    }
  }

  fun addComponent(
    name: String,
    partNumber: String,
    category: ComponentCategory,
    shortDescription: String,
    imageUrl: String = "",
    images: List<String> = emptyList(),
    pinout: List<PinInfo>,
    characteristic: CharacteristicInfo,
    resistanceCharacteristic: CharacteristicInfo? = null,
    pullupRequired: Boolean,
    pullupRecommendedValue: String,
    pullupNote: String,
    importantNotes: String,
    connectorImageUrl: String = "",
    deadTimeTables: List<DeadTimeTable> = emptyList(),
    flowRateCc: Double? = null,
    flowPressureBar: Double? = null,
    innerDiameterMm: Double? = null,
    outerDiameterMm: Double? = null,
    boltSpacingWidthMm: Double? = null,
    boltSpacingHeightMm: Double? = null,
    boltDiagonal1Mm: Double? = null,
    boltDiagonal2Mm: Double? = null,
    injectorImpedance: String = "",
    ecuOutputsCount: String = "",
    ecuBoardDimensions: String = ""
  ): TuningComponent {
    val uid = requireUserId()
    val newId = "sensor_" + UUID.randomUUID().toString().replace("-", "").take(12)
    val author = _userNick.value

    val finalImages = if (images.isNotEmpty()) images else if (imageUrl.isNotBlank()) listOf(imageUrl) else emptyList()
    val finalPrimaryImage = finalImages.firstOrNull() ?: imageUrl.trim()

    val newComp = TuningComponent(
      id = newId,
      name = name.trim(),
      partNumber = partNumber.trim(),
      category = category,
      shortDescription = shortDescription.trim(),
      imageUrl = finalPrimaryImage,
      images = finalImages,
      connectorImageUrl = connectorImageUrl.trim(),
      vectorIllustrationKey = when (category) {
        ComponentCategory.COILS -> "vw_coils"
        ComponentCategory.MAP_SENSOR -> "map_3b"
        ComponentCategory.ECU -> "uaefi"
        ComponentCategory.MODULES -> "uaefi"
        ComponentCategory.INJECTORS -> "vw_coils"
        ComponentCategory.TEMP_SENSOR -> "bosch_iat"
        ComponentCategory.LAMBDA -> "lsu_49"
        ComponentCategory.THROTTLE -> "throttle"
        ComponentCategory.FUEL_PRESSURE -> "map_3b"
        ComponentCategory.OIL_PRESSURE -> "map_3b"
        else -> "map_3b"
      },
      pinout = pinout,
      characteristic = characteristic,
      resistanceCharacteristic = resistanceCharacteristic,
      pullupRequired = pullupRequired,
      pullupRecommendedValue = pullupRecommendedValue.trim(),
      pullupNote = pullupNote.trim(),
      importantNotes = importantNotes.trim(),
      authorNick = author,
      authorId = uid,
      createdAtMillis = System.currentTimeMillis(),
      isUserAdded = true,
      deadTimeTables = deadTimeTables,
      flowRateCc = flowRateCc,
      flowPressureBar = flowPressureBar,
      innerDiameterMm = innerDiameterMm,
      outerDiameterMm = outerDiameterMm,
      boltSpacingWidthMm = boltSpacingWidthMm,
      boltSpacingHeightMm = boltSpacingHeightMm,
      boltDiagonal1Mm = boltDiagonal1Mm,
      boltDiagonal2Mm = boltDiagonal2Mm,
      injectorImpedance = injectorImpedance.trim(),
      ecuOutputsCount = ecuOutputsCount.trim(),
      ecuBoardDimensions = ecuBoardDimensions.trim()
    )

    val payload = createFirestorePayload(newComp, uid, isCreate = true)
    val path = "sensors/$newId"

    db.collection("sensors").document(newId).set(payload)
      .addOnFailureListener { exception ->
        handleFirestoreError(exception, OperationType.CREATE, path)
      }

    _components.value = listOf(newComp) + _components.value.filter { it.id != newId }
    return newComp
  }

  fun updateComponent(
    id: String,
    name: String,
    partNumber: String,
    category: ComponentCategory,
    shortDescription: String,
    imageUrl: String = "",
    images: List<String> = emptyList(),
    pinout: List<PinInfo>,
    characteristic: CharacteristicInfo,
    resistanceCharacteristic: CharacteristicInfo? = null,
    pullupRequired: Boolean,
    pullupRecommendedValue: String,
    pullupNote: String,
    importantNotes: String,
    connectorImageUrl: String = "",
    deadTimeTables: List<DeadTimeTable> = emptyList(),
    flowRateCc: Double? = null,
    flowPressureBar: Double? = null,
    innerDiameterMm: Double? = null,
    outerDiameterMm: Double? = null,
    boltSpacingWidthMm: Double? = null,
    boltSpacingHeightMm: Double? = null,
    boltDiagonal1Mm: Double? = null,
    boltDiagonal2Mm: Double? = null,
    injectorImpedance: String = "",
    ecuOutputsCount: String = "",
    ecuBoardDimensions: String = ""
  ): TuningComponent? {
    requireUserId()
    val existing = _components.value.find { it.id == id } ?: return null
    val editorNick = _userNick.value

    val finalImages = if (images.isNotEmpty()) images else if (imageUrl.isNotBlank()) listOf(imageUrl) else emptyList()
    val finalPrimaryImage = finalImages.firstOrNull() ?: imageUrl.trim()

    val updatedComp = existing.copy(
      name = name.trim(),
      partNumber = partNumber.trim(),
      category = category,
      shortDescription = shortDescription.trim(),
      imageUrl = finalPrimaryImage,
      images = finalImages,
      connectorImageUrl = connectorImageUrl.trim(),
      pinout = pinout,
      characteristic = characteristic,
      resistanceCharacteristic = resistanceCharacteristic,
      pullupRequired = pullupRequired,
      pullupRecommendedValue = pullupRecommendedValue.trim(),
      pullupNote = pullupNote.trim(),
      importantNotes = importantNotes.trim(),
      lastEditedByNick = editorNick,
      lastEditedAtMillis = System.currentTimeMillis(),
      deadTimeTables = deadTimeTables,
      flowRateCc = flowRateCc,
      flowPressureBar = flowPressureBar,
      innerDiameterMm = innerDiameterMm,
      outerDiameterMm = outerDiameterMm,
      boltSpacingWidthMm = boltSpacingWidthMm,
      boltSpacingHeightMm = boltSpacingHeightMm,
      boltDiagonal1Mm = boltDiagonal1Mm,
      boltDiagonal2Mm = boltDiagonal2Mm,
      injectorImpedance = injectorImpedance.trim(),
      ecuOutputsCount = ecuOutputsCount.trim(),
      ecuBoardDimensions = ecuBoardDimensions.trim()
    )

    _components.value = _components.value.map {
      if (it.id == id) updatedComp else it
    }

    val path = "sensors/$id"
    val updatePayload = mutableMapOf<String, Any>(
      "name" to updatedComp.name,
      "partNumber" to updatedComp.partNumber,
      "category" to updatedComp.category.name,
      "shortDescription" to updatedComp.shortDescription,
      "imageUrl" to updatedComp.imageUrl,
      "images" to updatedComp.images,
      "connectorImageUrl" to updatedComp.connectorImageUrl,
      "vectorIllustrationKey" to updatedComp.vectorIllustrationKey,
      "pins" to serializePins(updatedComp.pinout),
      "characteristic" to serializeCharacteristic(updatedComp.characteristic),
      "pullupRequired" to updatedComp.pullupRequired,
      "pullupRecommendedValue" to updatedComp.pullupRecommendedValue,
      "pullupNote" to updatedComp.pullupNote,
      "importantNotes" to updatedComp.importantNotes,
      "authorNick" to updatedComp.authorNick,
      "lastEditedByNick" to editorNick,
      "lastEditedAt" to FieldValue.serverTimestamp(),
      "updatedAt" to FieldValue.serverTimestamp(),
      "isUserAdded" to updatedComp.isUserAdded
    )

    if (resistanceCharacteristic != null) {
      updatePayload["resistanceCharacteristic"] = serializeCharacteristic(resistanceCharacteristic)
    }

    if (deadTimeTables.isNotEmpty()) {
      updatePayload["deadTimeTables"] = serializeDeadTimeTables(deadTimeTables)
    }

    if (updatedComp.flowRateCc != null) {
      updatePayload["flowRateCc"] = updatedComp.flowRateCc
    }
    if (updatedComp.flowPressureBar != null) {
      updatePayload["flowPressureBar"] = updatedComp.flowPressureBar
    }
    if (updatedComp.innerDiameterMm != null) {
      updatePayload["innerDiameterMm"] = updatedComp.innerDiameterMm
    }
    if (updatedComp.outerDiameterMm != null) {
      updatePayload["outerDiameterMm"] = updatedComp.outerDiameterMm
    }
    if (updatedComp.boltSpacingWidthMm != null) {
      updatePayload["boltSpacingWidthMm"] = updatedComp.boltSpacingWidthMm
    }
    if (updatedComp.boltSpacingHeightMm != null) {
      updatePayload["boltSpacingHeightMm"] = updatedComp.boltSpacingHeightMm
    }
    if (updatedComp.boltDiagonal1Mm != null) {
      updatePayload["boltDiagonal1Mm"] = updatedComp.boltDiagonal1Mm
    }
    if (updatedComp.boltDiagonal2Mm != null) {
      updatePayload["boltDiagonal2Mm"] = updatedComp.boltDiagonal2Mm
    }
    if (updatedComp.injectorImpedance.isNotBlank()) {
      updatePayload["injectorImpedance"] = updatedComp.injectorImpedance
    }
    if (updatedComp.ecuOutputsCount.isNotBlank()) {
      updatePayload["ecuOutputsCount"] = updatedComp.ecuOutputsCount
    }
    if (updatedComp.ecuBoardDimensions.isNotBlank()) {
      updatePayload["ecuBoardDimensions"] = updatedComp.ecuBoardDimensions
    }

    // Usuń z dokumentu pola opcjonalne, które użytkownik wyczyścił w edytorze
    // (np. odznaczony czujnik kombi albo zmiana kategorii), żeby nie zostawały stare dane.
    OPTIONAL_SENSOR_FIELDS.forEach { key ->
      if (!updatePayload.containsKey(key)) updatePayload[key] = FieldValue.delete()
    }

    db.collection("sensors").document(id).update(updatePayload)
      .addOnFailureListener { exception ->
        handleFirestoreError(exception, OperationType.UPDATE, path)
      }

    return updatedComp
  }

  fun deleteComponent(id: String): Boolean {
    requireUserId()
    val path = "sensors/$id"
    _components.value = _components.value.filter { it.id != id }
    db.collection("sensors").document(id).delete()
      .addOnFailureListener { exception ->
        handleFirestoreError(exception, OperationType.DELETE, path)
      }
    return true
  }

  private fun createFirestorePayload(
    component: TuningComponent,
    authorId: String,
    isCreate: Boolean
  ): Map<String, Any> {
    val allImagesList = if (component.images.isNotEmpty()) {
      component.images
    } else if (component.imageUrl.isNotBlank()) {
      listOf(component.imageUrl)
    } else {
      emptyList()
    }

    val primaryImg = allImagesList.firstOrNull() ?: component.imageUrl

    val map = mutableMapOf<String, Any>(
      "id" to component.id,
      "name" to component.name,
      "partNumber" to component.partNumber,
      "category" to component.category.name,
      "shortDescription" to component.shortDescription,
      "imageUrl" to primaryImg,
      "images" to allImagesList,
      "vectorIllustrationKey" to component.vectorIllustrationKey,
      "authorNick" to component.authorNick,
      "authorId" to authorId,
      "pullupRequired" to component.pullupRequired,
      "pullupRecommendedValue" to component.pullupRecommendedValue,
      "pullupNote" to component.pullupNote,
      "importantNotes" to component.importantNotes,
      "connectorImageUrl" to component.connectorImageUrl,
      "pins" to serializePins(component.pinout),
      "characteristic" to serializeCharacteristic(component.characteristic),
      "isUserAdded" to component.isUserAdded,
      "updatedAt" to FieldValue.serverTimestamp()
    )

    if (isCreate) {
      map["createdAt"] = FieldValue.serverTimestamp()
    }

    if (component.resistanceCharacteristic != null) {
      map["resistanceCharacteristic"] = serializeCharacteristic(component.resistanceCharacteristic)
    }

    if (component.deadTimeTables.isNotEmpty()) {
      map["deadTimeTables"] = serializeDeadTimeTables(component.deadTimeTables)
    }

    if (component.flowRateCc != null) {
      map["flowRateCc"] = component.flowRateCc
    }
    if (component.flowPressureBar != null) {
      map["flowPressureBar"] = component.flowPressureBar
    }
    if (component.innerDiameterMm != null) {
      map["innerDiameterMm"] = component.innerDiameterMm
    }
    if (component.outerDiameterMm != null) {
      map["outerDiameterMm"] = component.outerDiameterMm
    }
    if (component.boltSpacingWidthMm != null) {
      map["boltSpacingWidthMm"] = component.boltSpacingWidthMm
    }
    if (component.boltSpacingHeightMm != null) {
      map["boltSpacingHeightMm"] = component.boltSpacingHeightMm
    }
    if (component.boltDiagonal1Mm != null) {
      map["boltDiagonal1Mm"] = component.boltDiagonal1Mm
    }
    if (component.boltDiagonal2Mm != null) {
      map["boltDiagonal2Mm"] = component.boltDiagonal2Mm
    }
    if (component.injectorImpedance.isNotBlank()) {
      map["injectorImpedance"] = component.injectorImpedance
    }
    if (component.ecuOutputsCount.isNotBlank()) {
      map["ecuOutputsCount"] = component.ecuOutputsCount
    }
    if (component.ecuBoardDimensions.isNotBlank()) {
      map["ecuBoardDimensions"] = component.ecuBoardDimensions
    }

    return map
  }

  private fun serializeDeadTimeTables(tables: List<DeadTimeTable>): List<Map<String, Any>> {
    return tables.map { tbl ->
      mapOf(
        "tableName" to tbl.tableName,
        "pressureUnit" to tbl.pressureUnit,
        "notes" to tbl.notes,
        "points" to tbl.points.map { pt ->
          mapOf(
            "voltage" to pt.voltage,
            "timeMs" to pt.timeMs
          )
        }
      )
    }
  }

  private fun serializePins(pins: List<PinInfo>): List<Map<String, Any>> {
    return pins.map { pin ->
      mapOf(
        "pinNumber" to pin.pinNumber,
        "name" to pin.name,
        "description" to pin.description,
        "wireColor" to pin.wireColor,
        "type" to pin.type.name,
        "connectorName" to pin.connectorName
      )
    }
  }

  private fun serializeCharacteristic(char: CharacteristicInfo): Map<String, Any> {
    return mapOf(
      "type" to char.type.name,
      "title" to char.title,
      "inputLabel" to char.inputLabel,
      "outputLabel" to char.outputLabel,
      "formulaOrNotes" to char.formulaOrNotes,
      "points" to char.points.map { pt ->
        mapOf(
          "inVal" to pt.inputValue,
          "inUnit" to pt.inputUnit,
          "outVal" to pt.outputValue,
          "outUnit" to pt.outputUnit
        )
      }
    )
  }

  @Suppress("UNCHECKED_CAST")
  private fun parseComponentFromFirestore(
    docId: String,
    data: Map<String, Any>
  ): TuningComponent {
    val pinsRaw = data["pins"] as? List<Map<String, Any>> ?: emptyList()
    val pins = pinsRaw.map { pMap ->
      PinInfo(
        pinNumber = pMap["pinNumber"] as? String ?: "",
        name = pMap["name"] as? String ?: "",
        description = pMap["description"] as? String ?: "",
        wireColor = pMap["wireColor"] as? String ?: "",
        type = try {
          PinType.valueOf(pMap["type"] as? String ?: "OTHER")
        } catch (_: Exception) {
          PinType.OTHER
        },
        connectorName = pMap["connectorName"] as? String ?: ""
      )
    }

    val charRaw = data["characteristic"] as? Map<String, Any>
    val characteristic = parseCharacteristicFromMap(charRaw)

    val resCharRaw = data["resistanceCharacteristic"] as? Map<String, Any>
    val resistanceCharacteristic = if (resCharRaw != null) parseCharacteristicFromMap(resCharRaw) else null

    val createdAtTimestamp = data["createdAt"] as? Timestamp
    val lastEditedAtTimestamp = data["lastEditedAt"] as? Timestamp

    val docImageUrlRaw = data["imageUrl"] as? String ?: ""
    val imagesRaw = data["images"] as? List<*> ?: emptyList<Any>()
    val imagesListRaw = imagesRaw.filterIsInstance<String>()

    val docImageUrl = ImageUtils.preCacheBase64Image(context, docImageUrlRaw)
    val imagesList = imagesListRaw.map { ImageUtils.preCacheBase64Image(context, it) }

    val finalImages = if (imagesList.isNotEmpty()) {
      imagesList
    } else if (docImageUrl.isNotBlank()) {
      listOf(docImageUrl)
    } else {
      emptyList()
    }
    val finalPrimaryImage = finalImages.firstOrNull() ?: docImageUrl

    return TuningComponent(
      id = data["id"] as? String ?: docId,
      name = data["name"] as? String ?: "",
      partNumber = data["partNumber"] as? String ?: "",
      category = try {
        val catStr = data["category"] as? String ?: "OTHER"
        when (catStr) {
          "PRESSURE_TEMP" -> ComponentCategory.OIL_PRESSURE
          else -> ComponentCategory.valueOf(catStr)
        }
      } catch (_: Exception) {
        ComponentCategory.OTHER
      },
      shortDescription = data["shortDescription"] as? String ?: "",
      imageUrl = finalPrimaryImage,
      images = finalImages,
      vectorIllustrationKey = data["vectorIllustrationKey"] as? String ?: "map_3b",
      pinout = pins,
      characteristic = characteristic,
      resistanceCharacteristic = resistanceCharacteristic,
      pullupRequired = data["pullupRequired"] as? Boolean ?: false,
      pullupRecommendedValue = data["pullupRecommendedValue"] as? String ?: "",
      pullupNote = data["pullupNote"] as? String ?: "",
      importantNotes = data["importantNotes"] as? String ?: "",
      authorNick = data["authorNick"] as? String ?: "Tuner",
      authorId = data["authorId"] as? String ?: "community",
      connectorImageUrl = ImageUtils.preCacheBase64Image(context, data["connectorImageUrl"] as? String ?: ""),
      createdAtMillis = createdAtTimestamp?.toDate()?.time ?: System.currentTimeMillis(),
      lastEditedByNick = data["lastEditedByNick"] as? String,
      lastEditedAtMillis = lastEditedAtTimestamp?.toDate()?.time,
      isUserAdded = data["isUserAdded"] as? Boolean ?: false,
      deadTimeTables = parseDeadTimeTables(data["deadTimeTables"]),
      flowRateCc = (data["flowRateCc"] as? Number)?.toDouble(),
      flowPressureBar = (data["flowPressureBar"] as? Number)?.toDouble(),
      innerDiameterMm = (data["innerDiameterMm"] as? Number)?.toDouble(),
      outerDiameterMm = (data["outerDiameterMm"] as? Number)?.toDouble(),
      boltSpacingWidthMm = (data["boltSpacingWidthMm"] as? Number)?.toDouble(),
      boltSpacingHeightMm = (data["boltSpacingHeightMm"] as? Number)?.toDouble(),
      boltDiagonal1Mm = (data["boltDiagonal1Mm"] as? Number)?.toDouble(),
      boltDiagonal2Mm = (data["boltDiagonal2Mm"] as? Number)?.toDouble(),
      injectorImpedance = data["injectorImpedance"] as? String ?: "",
      ecuOutputsCount = data["ecuOutputsCount"] as? String ?: "",
      ecuBoardDimensions = data["ecuBoardDimensions"] as? String ?: ""
    )
  }

  @Suppress("UNCHECKED_CAST")
  private fun parseDeadTimeTables(raw: Any?): List<DeadTimeTable> {
    val list = raw as? List<Map<String, Any>> ?: return emptyList()
    return list.map { tblMap ->
      val pointsRaw = tblMap["points"] as? List<Map<String, Any>> ?: emptyList()
      val points = pointsRaw.map { ptMap ->
        DeadTimePoint(
          voltage = ptMap["voltage"] as? String ?: "",
          timeMs = ptMap["timeMs"] as? String ?: ""
        )
      }
      DeadTimeTable(
        tableName = tblMap["tableName"] as? String ?: "Tabela Dead Time",
        pressureUnit = tblMap["pressureUnit"] as? String ?: "bar",
        points = points,
        notes = tblMap["notes"] as? String ?: ""
      )
    }
  }

  @Suppress("UNCHECKED_CAST")
  private fun parseCharacteristicFromMap(map: Map<String, Any>?): CharacteristicInfo {
    if (map == null) {
      return CharacteristicInfo(
        type = CharType.OTHER,
        title = "Charakterystyka",
        inputLabel = "Wejście",
        outputLabel = "Wyjście",
        points = emptyList()
      )
    }

    val ptsRaw = map["points"] as? List<Map<String, Any>> ?: emptyList()
    val points = ptsRaw.map { pt ->
      CalibrationPoint(
        inputValue = pt["inVal"] as? String ?: "",
        inputUnit = pt["inUnit"] as? String ?: "",
        outputValue = pt["outVal"] as? String ?: "",
        outputUnit = pt["outUnit"] as? String ?: ""
      )
    }

    return CharacteristicInfo(
      type = try {
        CharType.valueOf(map["type"] as? String ?: "OTHER")
      } catch (_: Exception) {
        CharType.OTHER
      },
      title = map["title"] as? String ?: "Charakterystyka",
      inputLabel = map["inputLabel"] as? String ?: "Wejście",
      outputLabel = map["outputLabel"] as? String ?: "Wyjście",
      points = points,
      formulaOrNotes = map["formulaOrNotes"] as? String ?: ""
    )
  }

  fun startListeningToModerationRequests() {
    moderationListener?.remove()
    val uid = auth.currentUser?.uid ?: return
    val query = if (isAdmin()) {
      db.collection("moderation_requests")
    } else {
      db.collection("moderation_requests").whereEqualTo("requesterId", uid)
    }

    moderationListener = query.addSnapshotListener(listenerExecutor) { snapshot, error ->
      if (error != null) {
        Log.w("TuningRepository", "Błąd pobierania wniosków moderacji: ${error.message}")
        return@addSnapshotListener
      }
        if (snapshot != null) {
          val list = snapshot.documents.mapNotNull { doc ->
            try {
              val data = doc.data ?: return@mapNotNull null
              parseModerationRequest(doc.id, data)
            } catch (e: Exception) {
              Log.e("TuningRepository", "Błąd parsowania wniosku moderacji ${doc.id}", e)
              null
            }
          }.sortedByDescending { it.createdAtMillis }

          _moderationRequests.value = list
          val pendingCount = list.count { it.status == ModerationStatus.PENDING }
          _pendingRequestsCount.value = pendingCount

          // Asynchronously precache photos from moderation requests so they load instantly
          for (req in list) {
            val sImg = req.sensorData["imageUrl"] as? String
            if (!sImg.isNullOrBlank()) ImageUtils.preCacheBase64Image(context, sImg)
            val sImgs = (req.sensorData["images"] as? List<*>)?.filterIsInstance<String>()
            sImgs?.forEach { ImageUtils.preCacheBase64Image(context, it) }
            val cImg = req.sensorData["connectorImageUrl"] as? String
            if (!cImg.isNullOrBlank()) ImageUtils.preCacheBase64Image(context, cImg)
          }

          if (isAdmin()) {
            val pendingList = list.filter { it.status == ModerationStatus.PENDING }
            for (req in pendingList) {
              if (!notifiedRequestIds.contains(req.id)) {
                notifiedRequestIds.add(req.id)
                NotificationHelper.showModerationNotification(context, req)
              }
            }
          }
        }
      }
  }

  fun submitAddProposal(
    name: String,
    partNumber: String,
    category: ComponentCategory,
    shortDescription: String,
    imageUrl: String,
    images: List<String> = emptyList(),
    pins: List<PinInfo>,
    characteristic: CharacteristicInfo,
    resistanceCharacteristic: CharacteristicInfo?,
    pullupRequired: Boolean,
    pullupRecommendedValue: String,
    pullupNote: String,
    importantNotes: String,
    connectorImageUrl: String = "",
    deadTimeTables: List<DeadTimeTable> = emptyList(),
    flowRateCc: Double? = null,
    flowPressureBar: Double? = null,
    innerDiameterMm: Double? = null,
    outerDiameterMm: Double? = null,
    boltSpacingWidthMm: Double? = null,
    boltSpacingHeightMm: Double? = null,
    boltDiagonal1Mm: Double? = null,
    boltDiagonal2Mm: Double? = null,
    injectorImpedance: String = "",
    ecuOutputsCount: String = "",
    ecuBoardDimensions: String = ""
  ): String {
    val uid = requireUserId()
    val newId = "sensor_" + UUID.randomUUID().toString().replace("-", "").take(12)
    val author = _userNick.value

    val finalImages = if (images.isNotEmpty()) images else if (imageUrl.isNotBlank()) listOf(imageUrl) else emptyList()
    val finalPrimaryImage = finalImages.firstOrNull() ?: imageUrl.trim()

    val draftComp = TuningComponent(
      id = newId,
      name = name.trim(),
      partNumber = partNumber.trim(),
      category = category,
      shortDescription = shortDescription.trim(),
      imageUrl = finalPrimaryImage,
      images = finalImages,
      connectorImageUrl = connectorImageUrl.trim(),
      vectorIllustrationKey = when (category) {
        ComponentCategory.COILS -> "vw_coils"
        ComponentCategory.MAP_SENSOR -> "map_3b"
        ComponentCategory.ECU -> "uaefi"
        ComponentCategory.MODULES -> "uaefi"
        ComponentCategory.INJECTORS -> "vw_coils"
        ComponentCategory.TEMP_SENSOR -> "bosch_iat"
        ComponentCategory.LAMBDA -> "lsu_49"
        ComponentCategory.THROTTLE -> "throttle"
        ComponentCategory.FUEL_PRESSURE -> "map_3b"
        ComponentCategory.OIL_PRESSURE -> "map_3b"
        else -> "map_3b"
      },
      pinout = pins,
      characteristic = characteristic,
      resistanceCharacteristic = resistanceCharacteristic,
      pullupRequired = pullupRequired,
      pullupRecommendedValue = pullupRecommendedValue.trim(),
      pullupNote = pullupNote.trim(),
      importantNotes = importantNotes.trim(),
      authorNick = author,
      authorId = uid,
      createdAtMillis = System.currentTimeMillis(),
      isUserAdded = true,
      deadTimeTables = deadTimeTables,
      flowRateCc = flowRateCc,
      flowPressureBar = flowPressureBar,
      innerDiameterMm = innerDiameterMm,
      outerDiameterMm = outerDiameterMm,
      boltSpacingWidthMm = boltSpacingWidthMm,
      boltSpacingHeightMm = boltSpacingHeightMm,
      boltDiagonal1Mm = boltDiagonal1Mm,
      boltDiagonal2Mm = boltDiagonal2Mm,
      injectorImpedance = injectorImpedance.trim(),
      ecuOutputsCount = ecuOutputsCount.trim(),
      ecuBoardDimensions = ecuBoardDimensions.trim()
    )

    val reqId = "req_" + UUID.randomUUID().toString().replace("-", "").take(12)
    val payload = createFirestorePayload(draftComp, uid, isCreate = true).toMutableMap()
    payload.remove("createdAt")
    payload.remove("updatedAt")

    val reqPayload = hashMapOf<String, Any>(
      "id" to reqId,
      "type" to ModerationType.ADD.name,
      "status" to ModerationStatus.PENDING.name,
      "targetSensorId" to newId,
      "targetSensorName" to draftComp.name,
      "requesterId" to uid,
      "requesterNick" to author,
      "requesterEmail" to (auth.currentUser?.email ?: ""),
      "requestReason" to "Propozycja dodania nowego czujnika do bazy",
      "sensorData" to payload,
      "createdAt" to FieldValue.serverTimestamp()
    )

    db.collection("moderation_requests").document(reqId).set(reqPayload)
      .addOnFailureListener { exception ->
        handleFirestoreError(exception, OperationType.CREATE, "moderation_requests/$reqId")
      }

    return reqId
  }

  fun submitEditProposal(
    id: String,
    name: String,
    partNumber: String,
    category: ComponentCategory,
    shortDescription: String,
    imageUrl: String = "",
    images: List<String> = emptyList(),
    pinout: List<PinInfo>,
    characteristic: CharacteristicInfo,
    resistanceCharacteristic: CharacteristicInfo? = null,
    pullupRequired: Boolean,
    pullupRecommendedValue: String,
    pullupNote: String,
    importantNotes: String,
    connectorImageUrl: String = "",
    deadTimeTables: List<DeadTimeTable> = emptyList(),
    flowRateCc: Double? = null,
    flowPressureBar: Double? = null,
    innerDiameterMm: Double? = null,
    outerDiameterMm: Double? = null,
    boltSpacingWidthMm: Double? = null,
    boltSpacingHeightMm: Double? = null,
    boltDiagonal1Mm: Double? = null,
    boltDiagonal2Mm: Double? = null,
    injectorImpedance: String = "",
    ecuOutputsCount: String = "",
    ecuBoardDimensions: String = "",
    editReason: String = ""
  ): String {
    val uid = requireUserId()
    val author = _userNick.value
    val original = _components.value.find { it.id == id }

    val finalImages = if (images.isNotEmpty()) images else if (imageUrl.isNotBlank()) listOf(imageUrl) else emptyList()
    val finalPrimaryImage = finalImages.firstOrNull() ?: imageUrl.trim()

    val updatedComp = TuningComponent(
      id = id,
      name = name.trim(),
      partNumber = partNumber.trim(),
      category = category,
      shortDescription = shortDescription.trim(),
      imageUrl = finalPrimaryImage,
      images = finalImages,
      connectorImageUrl = connectorImageUrl.trim(),
      vectorIllustrationKey = original?.vectorIllustrationKey ?: "map_3b",
      pinout = pinout,
      characteristic = characteristic,
      resistanceCharacteristic = resistanceCharacteristic,
      pullupRequired = pullupRequired,
      pullupRecommendedValue = pullupRecommendedValue.trim(),
      pullupNote = pullupNote.trim(),
      importantNotes = importantNotes.trim(),
      authorNick = original?.authorNick ?: author,
      authorId = original?.authorId ?: uid,
      createdAtMillis = original?.createdAtMillis ?: System.currentTimeMillis(),
      isUserAdded = original?.isUserAdded ?: true,
      deadTimeTables = deadTimeTables,
      flowRateCc = flowRateCc,
      flowPressureBar = flowPressureBar,
      innerDiameterMm = innerDiameterMm,
      outerDiameterMm = outerDiameterMm,
      boltSpacingWidthMm = boltSpacingWidthMm,
      boltSpacingHeightMm = boltSpacingHeightMm,
      boltDiagonal1Mm = boltDiagonal1Mm,
      boltDiagonal2Mm = boltDiagonal2Mm,
      injectorImpedance = injectorImpedance.trim(),
      ecuOutputsCount = ecuOutputsCount.trim(),
      ecuBoardDimensions = ecuBoardDimensions.trim()
    )

    val reqId = "req_" + UUID.randomUUID().toString().replace("-", "").take(12)
    val updatedPayload = createFirestorePayload(updatedComp, updatedComp.authorId, isCreate = false).toMutableMap()
    updatedPayload.remove("createdAt")
    updatedPayload.remove("updatedAt")

    val reqPayload = hashMapOf<String, Any>(
      "id" to reqId,
      "type" to ModerationType.EDIT.name,
      "status" to ModerationStatus.PENDING.name,
      "targetSensorId" to id,
      "targetSensorName" to updatedComp.name,
      "requesterId" to uid,
      "requesterNick" to author,
      "requesterEmail" to (auth.currentUser?.email ?: ""),
      "requestReason" to editReason.ifBlank { "Propozycja aktualizacji danych czujnika" },
      "sensorData" to updatedPayload,
      "createdAt" to FieldValue.serverTimestamp()
    )

    db.collection("moderation_requests").document(reqId).set(reqPayload)
      .addOnFailureListener { exception ->
        handleFirestoreError(exception, OperationType.CREATE, "moderation_requests/$reqId")
      }

    return reqId
  }

  fun submitDeleteProposal(
    component: TuningComponent,
    deleteReason: String
  ): String {
    val uid = requireUserId()
    val author = _userNick.value
    val reqId = "req_" + UUID.randomUUID().toString().replace("-", "").take(12)

    val reqPayload = hashMapOf<String, Any>(
      "id" to reqId,
      "type" to ModerationType.DELETE.name,
      "status" to ModerationStatus.PENDING.name,
      "targetSensorId" to component.id,
      "targetSensorName" to component.name,
      "requesterId" to uid,
      "requesterNick" to author,
      "requesterEmail" to (auth.currentUser?.email ?: ""),
      "requestReason" to deleteReason.ifBlank { "Prośba o usunięcie z bazy" },
      "createdAt" to FieldValue.serverTimestamp()
    )

    db.collection("moderation_requests").document(reqId).set(reqPayload)
      .addOnFailureListener { exception ->
        handleFirestoreError(exception, OperationType.CREATE, "moderation_requests/$reqId")
      }

    return reqId
  }

  fun approveModerationRequest(
    request: ModerationRequest,
    adminNick: String,
    onComplete: ((Boolean) -> Unit)? = null
  ) {
    if (!isAdmin()) {
      onComplete?.invoke(false)
      return
    }

    val targetId = request.targetSensorId
    when (request.type) {
      ModerationType.ADD -> {
        val sensorMap = HashMap<String, Any>()
        request.sensorData.forEach { (k, v) ->
          if (v != null) sensorMap[k] = v
        }

        // Normalize images lists and precache
        val rawImgs = (sensorMap["images"] as? List<*>)?.filterIsInstance<String>() ?: emptyList()
        val primaryImg = (sensorMap["imageUrl"] as? String)?.ifBlank { null } ?: rawImgs.firstOrNull() ?: ""
        val finalImgs = if (rawImgs.isNotEmpty()) rawImgs else if (primaryImg.isNotBlank()) listOf(primaryImg) else emptyList()
        sensorMap["imageUrl"] = primaryImg
        sensorMap["images"] = finalImgs
        val connImg = sensorMap["connectorImageUrl"] as? String ?: ""
        sensorMap["connectorImageUrl"] = connImg

        if (primaryImg.isNotBlank()) ImageUtils.preCacheBase64Image(context, primaryImg)
        finalImgs.forEach { ImageUtils.preCacheBase64Image(context, it) }
        if (connImg.isNotBlank()) ImageUtils.preCacheBase64Image(context, connImg)

        sensorMap["id"] = targetId
        sensorMap["createdAt"] = FieldValue.serverTimestamp()
        sensorMap["updatedAt"] = FieldValue.serverTimestamp()
        sensorMap["lastEditedByNick"] = "Zatwierdzone przez Admina ($adminNick)"
        sensorMap["lastEditedAt"] = FieldValue.serverTimestamp()

        db.collection("sensors").document(targetId).set(sensorMap)
          .addOnSuccessListener {
            markRequestStatus(request.id, ModerationStatus.APPROVED, adminNick, "Zatwierdzono i dodano do bazy", onComplete)
          }
          .addOnFailureListener {
            onComplete?.invoke(false)
          }
      }
      ModerationType.EDIT -> {
        val sensorMap = HashMap<String, Any>()
        request.sensorData.forEach { (k, v) ->
          if (v != null) sensorMap[k] = v
        }

        // Normalize images lists and precache
        val rawImgs = (sensorMap["images"] as? List<*>)?.filterIsInstance<String>() ?: emptyList()
        val primaryImg = (sensorMap["imageUrl"] as? String)?.ifBlank { null } ?: rawImgs.firstOrNull() ?: ""
        val finalImgs = if (rawImgs.isNotEmpty()) rawImgs else if (primaryImg.isNotBlank()) listOf(primaryImg) else emptyList()
        sensorMap["imageUrl"] = primaryImg
        sensorMap["images"] = finalImgs
        val connImg = sensorMap["connectorImageUrl"] as? String ?: ""
        sensorMap["connectorImageUrl"] = connImg

        if (primaryImg.isNotBlank()) ImageUtils.preCacheBase64Image(context, primaryImg)
        finalImgs.forEach { ImageUtils.preCacheBase64Image(context, it) }
        if (connImg.isNotBlank()) ImageUtils.preCacheBase64Image(context, connImg)

        sensorMap["id"] = targetId
        sensorMap["updatedAt"] = FieldValue.serverTimestamp()
        sensorMap["lastEditedByNick"] = "Zatwierdzone przez Admina ($adminNick)"
        sensorMap["lastEditedAt"] = FieldValue.serverTimestamp()

        // Pola opcjonalne nieobecne w propozycji zostały usunięte przez autora zmiany.
        OPTIONAL_SENSOR_FIELDS.forEach { key ->
          if (!sensorMap.containsKey(key)) sensorMap[key] = FieldValue.delete()
        }

        db.collection("sensors").document(targetId).update(sensorMap)
          .addOnSuccessListener {
            markRequestStatus(request.id, ModerationStatus.APPROVED, adminNick, "Zatwierdzono modyfikację", onComplete)
          }
          .addOnFailureListener {
            onComplete?.invoke(false)
          }
      }
      ModerationType.DELETE -> {
        db.collection("sensors").document(targetId).delete()
          .addOnSuccessListener {
            markRequestStatus(request.id, ModerationStatus.APPROVED, adminNick, "Zatwierdzono usunięcie", onComplete)
          }
          .addOnFailureListener {
            onComplete?.invoke(false)
          }
      }
    }
  }

  fun rejectModerationRequest(
    request: ModerationRequest,
    adminNick: String,
    reason: String,
    onComplete: ((Boolean) -> Unit)? = null
  ) {
    if (!isAdmin()) {
      onComplete?.invoke(false)
      return
    }
    markRequestStatus(request.id, ModerationStatus.REJECTED, adminNick, reason, onComplete)
  }

  private fun markRequestStatus(
    requestId: String,
    status: ModerationStatus,
    reviewerNick: String,
    reviewNotes: String,
    onComplete: ((Boolean) -> Unit)?
  ) {
    val updateData = mapOf(
      "status" to status.name,
      "reviewedAt" to FieldValue.serverTimestamp(),
      "reviewerNick" to reviewerNick,
      "reviewerEmail" to (auth.currentUser?.email ?: ""),
      "reviewNotes" to reviewNotes
    )
    db.collection("moderation_requests").document(requestId).update(updateData)
      .addOnSuccessListener {
        onComplete?.invoke(true)
      }
      .addOnFailureListener {
        onComplete?.invoke(false)
      }
  }

  @Suppress("UNCHECKED_CAST")
  private fun parseModerationRequest(docId: String, data: Map<String, Any>): ModerationRequest? {
    val typeStr = data["type"] as? String ?: return null
    val statusStr = data["status"] as? String ?: "PENDING"
    val type = try { ModerationType.valueOf(typeStr) } catch (_: Exception) { ModerationType.ADD }
    val status = try { ModerationStatus.valueOf(statusStr) } catch (_: Exception) { ModerationStatus.PENDING }
    val createdAtTimestamp = data["createdAt"] as? Timestamp
    val reviewedAtTimestamp = data["reviewedAt"] as? Timestamp

    return ModerationRequest(
      id = docId,
      type = type,
      status = status,
      targetSensorId = data["targetSensorId"] as? String ?: "",
      targetSensorName = data["targetSensorName"] as? String ?: "",
      requesterId = data["requesterId"] as? String ?: "",
      requesterNick = data["requesterNick"] as? String ?: "Tuner",
      requesterEmail = data["requesterEmail"] as? String ?: "",
      requestReason = data["requestReason"] as? String ?: "",
      sensorData = (data["sensorData"] as? Map<*, *>)?.filterKeys { it is String } as? Map<String, Any?> ?: emptyMap(),
      originalSensorData = (data["originalSensorData"] as? Map<*, *>)?.filterKeys { it is String } as? Map<String, Any?> ?: emptyMap(),
      createdAtMillis = createdAtTimestamp?.toDate()?.time ?: System.currentTimeMillis(),
      reviewedAtMillis = reviewedAtTimestamp?.toDate()?.time,
      reviewerNick = data["reviewerNick"] as? String,
      reviewerEmail = data["reviewerEmail"] as? String,
      reviewNotes = data["reviewNotes"] as? String
    )
  }
}
