package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.example.model.CarProject
import com.example.model.ComponentCategory
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Projekty aut zalogowanego użytkownika.
 *
 * Zapis jest podwójny: lokalnie (SharedPreferences, od razu i bez sieci) oraz w polu
 * `carProjects` dokumentu `users/{uid}` w Firestore, żeby projekty były dostępne po
 * reinstalacji i na innym telefonie. Obecne reguły Firestore już pozwalają użytkownikowi
 * zapisywać własny dokument `users/{uid}`, więc nie trzeba ich zmieniać.
 */
class CarProjectRepository(
  private val db: FirebaseFirestore,
  context: Context
) {

  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    ),
    context.applicationContext
  )

  private val prefs = context.getSharedPreferences("tuning_sensor_prefs", Context.MODE_PRIVATE)
  private val auth: FirebaseAuth = FirebaseAuth.getInstance()
  private val uid: String? = auth.currentUser?.uid
  private val localKey = "car_projects_${uid ?: "local"}"

  private val _projects = MutableStateFlow(loadLocal())
  val projects: StateFlow<List<CarProject>> = _projects.asStateFlow()

  // Dopóki nie przyjdzie odpowiedź z chmury, nie nadpisujemy jej lokalnym stanem.
  private var localChangedBeforeSync = false

  init {
    syncFromCloud()
  }

  private fun syncFromCloud() {
    val userId = uid ?: return
    db.collection("users").document(userId).get()
      .addOnSuccessListener { doc ->
        @Suppress("UNCHECKED_CAST")
        val raw = doc?.get(FIELD) as? List<Map<String, Any?>>
        if (raw != null && !localChangedBeforeSync) {
          val cloud = raw.mapNotNull { fromMap(it) }
          _projects.value = sorted(cloud)
          saveLocal(_projects.value)
        } else if (_projects.value.isNotEmpty()) {
          // Brak projektów w chmurze (albo zmiany zrobione w międzyczasie) – wyślij lokalne.
          pushToCloud(_projects.value)
        }
      }
      .addOnFailureListener { e ->
        Log.w(TAG, "Nie udało się pobrać projektów aut z Firestore", e)
      }
  }

  fun createProject(name: String): CarProject {
    val now = System.currentTimeMillis()
    val project = CarProject(
      id = UUID.randomUUID().toString(),
      name = name.trim().take(MAX_NAME).ifBlank { "Mój projekt" },
      createdAtMillis = now,
      updatedAtMillis = now
    )
    commit(_projects.value + project)
    return project
  }

  fun renameProject(id: String, name: String) {
    val cleaned = name.trim().take(MAX_NAME)
    if (cleaned.isBlank()) return
    update(id) { it.copy(name = cleaned) }
  }

  fun deleteProject(id: String) {
    commit(_projects.value.filterNot { it.id == id })
  }

  /** Ustawia listę części danej kategorii w projekcie (kolejność wyboru jest zachowana). */
  fun setParts(id: String, category: ComponentCategory, componentIds: List<String>) {
    update(id) { project ->
      val newParts = project.parts.toMutableMap()
      val cleaned = componentIds.distinct()
      if (cleaned.isEmpty()) newParts.remove(category) else newParts[category] = cleaned
      project.copy(parts = newParts)
    }
  }

  fun removePart(id: String, category: ComponentCategory, componentId: String) {
    val current = _projects.value.find { it.id == id }?.partsIn(category) ?: return
    setParts(id, category, current - componentId)
  }

  private fun update(id: String, change: (CarProject) -> CarProject) {
    commit(_projects.value.map {
      if (it.id == id) change(it).copy(updatedAtMillis = System.currentTimeMillis()) else it
    })
  }

  private fun commit(list: List<CarProject>) {
    localChangedBeforeSync = true
    val s = sorted(list)
    _projects.value = s
    saveLocal(s)
    pushToCloud(s)
  }

  private fun pushToCloud(list: List<CarProject>) {
    val userId = uid ?: return
    val payload = mapOf(
      "userId" to userId,
      FIELD to list.map { toMap(it) },
      "updatedAt" to FieldValue.serverTimestamp()
    )
    db.collection("users").document(userId).set(payload, SetOptions.merge())
      .addOnFailureListener { e -> Log.w(TAG, "Nie udało się zapisać projektów aut w Firestore", e) }
  }

  private fun sorted(list: List<CarProject>) = list.sortedByDescending { it.updatedAtMillis }

  // --- Zapis lokalny (JSON) ---

  private fun loadLocal(): List<CarProject> {
    val json = prefs.getString(localKey, null) ?: return emptyList()
    return try {
      val arr = JSONArray(json)
      sorted((0 until arr.length()).mapNotNull { i -> fromJson(arr.getJSONObject(i)) })
    } catch (e: Exception) {
      Log.w(TAG, "Uszkodzony lokalny zapis projektów aut", e)
      emptyList()
    }
  }

  private fun saveLocal(list: List<CarProject>) {
    val arr = JSONArray()
    list.forEach { arr.put(toJson(it)) }
    prefs.edit().putString(localKey, arr.toString()).apply()
  }

  private fun toJson(p: CarProject): JSONObject {
    val parts = JSONObject()
    p.parts.forEach { (cat, ids) -> parts.put(cat.name, JSONArray(ids)) }
    return JSONObject()
      .put("id", p.id)
      .put("name", p.name)
      .put("createdAt", p.createdAtMillis)
      .put("updatedAt", p.updatedAtMillis)
      .put("parts", parts)
  }

  private fun fromJson(o: JSONObject): CarProject? {
    val id = o.optString("id").ifBlank { return null }
    val partsObj = o.optJSONObject("parts")
    val parts = mutableMapOf<ComponentCategory, List<String>>()
    partsObj?.keys()?.forEach { key ->
      val cat = categoryOf(key) ?: return@forEach
      val arr = partsObj.optJSONArray(key) ?: return@forEach
      parts[cat] = (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
    }
    return CarProject(
      id = id,
      name = o.optString("name"),
      parts = parts,
      createdAtMillis = o.optLong("createdAt", System.currentTimeMillis()),
      updatedAtMillis = o.optLong("updatedAt", System.currentTimeMillis())
    )
  }

  // --- Zapis w Firestore (lista map) ---

  private fun toMap(p: CarProject): Map<String, Any> = mapOf(
    "id" to p.id,
    "name" to p.name,
    "createdAt" to p.createdAtMillis,
    "updatedAt" to p.updatedAtMillis,
    "parts" to p.parts.mapKeys { it.key.name }
  )

  private fun fromMap(m: Map<String, Any?>): CarProject? {
    val id = (m["id"] as? String)?.ifBlank { null } ?: return null
    val parts = mutableMapOf<ComponentCategory, List<String>>()
    (m["parts"] as? Map<*, *>)?.forEach { (key, value) ->
      val cat = categoryOf(key as? String ?: return@forEach) ?: return@forEach
      val ids = (value as? List<*>)?.mapNotNull { it as? String }?.filter { it.isNotBlank() }.orEmpty()
      if (ids.isNotEmpty()) parts[cat] = ids
    }
    return CarProject(
      id = id,
      name = m["name"] as? String ?: "",
      parts = parts,
      createdAtMillis = (m["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
      updatedAtMillis = (m["updatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
    )
  }

  private fun categoryOf(name: String): ComponentCategory? =
    ComponentCategory.entries.find { it.name == name }?.takeIf { it != ComponentCategory.ALL }

  companion object {
    private const val TAG = "CarProjectRepository"
    private const val FIELD = "carProjects"
    const val MAX_NAME = 60
  }
}
