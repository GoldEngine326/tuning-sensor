package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CarProjectRepository
import com.example.model.CarProject
import com.example.model.ComponentCategory
import com.example.model.TuningComponent
import com.example.ui.theme.BorderStroke
import com.example.ui.theme.CarbonBlack
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TunerAmber
import com.example.ui.theme.TunerCyan
import com.example.ui.theme.TuningRed

/** Kategorie, do których można przypisać części w projekcie (jak zakładki listy, bez „Wszystkie”). */
private val projectCategories = ComponentCategory.entries.filter { it != ComponentCategory.ALL }

/** Lista projektów aut użytkownika. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CarProjectsScreen(
  projects: List<CarProject>,
  onBack: () -> Unit,
  onOpenProject: (CarProject) -> Unit,
  onCreateProject: (String) -> Unit,
  onDeleteProject: (CarProject) -> Unit,
  modifier: Modifier = Modifier
) {
  BackHandler(onBack = onBack)

  var showCreateDialog by rememberSaveable { mutableStateOf(false) }
  var projectToDelete by remember { mutableStateOf<CarProject?>(null) }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = CarbonBlack,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkSurface, titleContentColor = TextPrimary),
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wróć", tint = TextPrimary)
          }
        },
        title = {
          Column {
            Text("Projekty aut", fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleMedium)
            Text("Części z bazy w Twoich samochodach", fontSize = 11.sp, color = TextSecondary)
          }
        }
      )
    },
    floatingActionButton = {
      ExtendedFloatingActionButton(
        onClick = { showCreateDialog = true },
        containerColor = TuningRed,
        contentColor = Color.White,
        icon = { Icon(Icons.Default.Add, contentDescription = null) },
        text = { Text("Nowy projekt", fontWeight = FontWeight.Bold) },
        modifier = Modifier.testTag("car_project_add")
      )
    }
  ) { inner ->
    if (projects.isEmpty()) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(inner)
          .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = TextMuted, modifier = Modifier.size(56.dp))
        Spacer(Modifier.size(12.dp))
        Text("Nie masz jeszcze projektów", color = TextPrimary, fontWeight = FontWeight.Bold)
        Spacer(Modifier.size(6.dp))
        Text(
          "Dodaj auto, wpisz jego nazwę i wybierz z bazy czujniki oraz części, które w nim siedzą.",
          color = TextSecondary,
          fontSize = 13.sp
        )
      }
    } else {
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .padding(inner),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        items(projects, key = { it.id }) { project ->
          ProjectCard(
            project = project,
            onClick = { onOpenProject(project) },
            onDelete = { projectToDelete = project }
          )
        }
      }
    }
  }

  if (showCreateDialog) {
    ProjectNameDialog(
      title = "Nowy projekt auta",
      initial = "",
      confirmLabel = "Utwórz",
      onDismiss = { showCreateDialog = false },
      onConfirm = { name ->
        showCreateDialog = false
        onCreateProject(name)
      }
    )
  }

  projectToDelete?.let { project ->
    AlertDialog(
      onDismissRequest = { projectToDelete = null },
      containerColor = DarkSurface,
      title = { Text("Usunąć projekt?", color = TextPrimary) },
      text = { Text("Projekt „${project.name}” zostanie usunięty. Części w bazie zostają bez zmian.", color = TextSecondary) },
      confirmButton = {
        TextButton(onClick = {
          projectToDelete = null
          onDeleteProject(project)
        }) { Text("Usuń", color = TuningRed, fontWeight = FontWeight.Bold) }
      },
      dismissButton = {
        TextButton(onClick = { projectToDelete = null }) { Text("Anuluj", color = TextSecondary) }
      }
    )
  }
}

@Composable
private fun ProjectCard(project: CarProject, onClick: () -> Unit, onDelete: () -> Unit) {
  val filledGroups = projectCategories.filter { project.partsIn(it).isNotEmpty() }
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .background(DarkSurface, RoundedCornerShape(12.dp))
      .border(1.dp, BorderStroke, RoundedCornerShape(12.dp))
      .clickable(onClick = onClick)
      .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp)
      .testTag("car_project_${project.id}"),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Box(
      modifier = Modifier
        .size(40.dp)
        .background(DarkSurfaceVariant, RoundedCornerShape(10.dp)),
      contentAlignment = Alignment.Center
    ) {
      Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = TunerCyan)
    }
    Spacer(Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        project.name.ifBlank { "Bez nazwy" },
        color = TextPrimary,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = when {
          project.partsCount == 0 -> "Brak wybranych części"
          else -> "${partsLabel(project.partsCount)} · " + filledGroups.joinToString(", ") { it.displayName }
        },
        color = TextSecondary,
        fontSize = 12.sp,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
      )
    }
    IconButton(onClick = onDelete) {
      Icon(Icons.Default.Delete, contentDescription = "Usuń projekt", tint = TextMuted)
    }
  }
}

/** Jeden projekt: nazwa auta i części przypisane do każdej grupy. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CarProjectScreen(
  project: CarProject,
  components: List<TuningComponent>,
  onBack: () -> Unit,
  onRename: (String) -> Unit,
  onSetParts: (ComponentCategory, List<String>) -> Unit,
  onRemovePart: (ComponentCategory, String) -> Unit,
  onOpenComponent: (TuningComponent) -> Unit,
  modifier: Modifier = Modifier
) {
  BackHandler(onBack = onBack)

  var showRename by rememberSaveable { mutableStateOf(false) }
  var pickerCategory by rememberSaveable { mutableStateOf<ComponentCategory?>(null) }
  val byId = remember(components) { components.associateBy { it.id } }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = CarbonBlack,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkSurface, titleContentColor = TextPrimary),
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wróć", tint = TextPrimary)
          }
        },
        title = {
          Column {
            Text(
              project.name.ifBlank { "Bez nazwy" },
              fontWeight = FontWeight.Black,
              style = MaterialTheme.typography.titleMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text("Projekt auta · ${partsLabel(project.partsCount)}", fontSize = 11.sp, color = TextSecondary)
          }
        },
        actions = {
          IconButton(onClick = { showRename = true }, modifier = Modifier.testTag("car_project_rename")) {
            Icon(Icons.Default.Edit, contentDescription = "Zmień nazwę", tint = TextPrimary)
          }
        }
      )
    }
  ) { inner ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(inner),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      items(projectCategories, key = { it.name }) { category ->
        val ids = project.partsIn(category)
        CategorySection(
          category = category,
          parts = ids.map { id -> id to byId[id] },
          onAdd = { pickerCategory = category },
          onOpen = onOpenComponent,
          onRemove = { id -> onRemovePart(category, id) }
        )
      }
    }
  }

  if (showRename) {
    ProjectNameDialog(
      title = "Nazwa pojazdu",
      initial = project.name,
      confirmLabel = "Zapisz",
      onDismiss = { showRename = false },
      onConfirm = { name ->
        showRename = false
        onRename(name)
      }
    )
  }

  pickerCategory?.let { category ->
    PartPickerDialog(
      category = category,
      candidates = components.filter { it.category == category },
      initiallySelected = project.partsIn(category),
      onDismiss = { pickerCategory = null },
      onConfirm = { ids ->
        pickerCategory = null
        onSetParts(category, ids)
      }
    )
  }
}

@Composable
private fun CategorySection(
  category: ComponentCategory,
  parts: List<Pair<String, TuningComponent?>>,
  onAdd: () -> Unit,
  onOpen: (TuningComponent) -> Unit,
  onRemove: (String) -> Unit
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .background(DarkSurface, RoundedCornerShape(12.dp))
      .border(1.dp, BorderStroke, RoundedCornerShape(12.dp))
      .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 8.dp)
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Text(
        category.displayName.uppercase(),
        color = TunerAmber,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.5.sp,
        modifier = Modifier.weight(1f)
      )
      TextButton(onClick = onAdd, modifier = Modifier.testTag("car_project_pick_${category.name}")) {
        Icon(
          if (parts.isEmpty()) Icons.Default.Add else Icons.Default.Edit,
          contentDescription = null,
          tint = TunerCyan,
          modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(if (parts.isEmpty()) "Wybierz" else "Zmień", color = TunerCyan, fontSize = 13.sp)
      }
    }
    if (parts.isEmpty()) {
      Text("Nie wybrano", color = TextMuted, fontSize = 12.sp, modifier = Modifier.padding(bottom = 4.dp))
    } else {
      parts.forEach { (id, comp) ->
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .background(DarkSurfaceVariant, RoundedCornerShape(8.dp))
            .clickable(enabled = comp != null) { comp?.let(onOpen) }
            .padding(start = 10.dp, top = 4.dp, bottom = 4.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              comp?.name ?: "Część usunięta z bazy",
              color = if (comp != null) TextPrimary else TextMuted,
              fontWeight = FontWeight.SemiBold,
              fontSize = 14.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            if (comp != null && comp.partNumber.isNotBlank()) {
              Text(
                comp.partNumber,
                color = TextSecondary,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
          if (comp != null) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TextMuted)
          }
          IconButton(onClick = { onRemove(id) }) {
            Icon(Icons.Default.Close, contentDescription = "Usuń z projektu", tint = TextMuted, modifier = Modifier.size(18.dp))
          }
        }
      }
    }
  }
}

/** Wybór części danej kategorii z bazy (wielokrotny, z wyszukiwaniem). */
@Composable
private fun PartPickerDialog(
  category: ComponentCategory,
  candidates: List<TuningComponent>,
  initiallySelected: List<String>,
  onDismiss: () -> Unit,
  onConfirm: (List<String>) -> Unit
) {
  // Zachowujemy kolejność: najpierw wcześniej wybrane, potem nowo zaznaczone.
  val selected = remember { mutableStateListOf<String>().apply { addAll(initiallySelected) } }
  var query by remember { mutableStateOf("") }

  val filtered = remember(candidates, query) {
    val q = query.trim().lowercase()
    val qCompact = compactForSearch(q)
    candidates
      .filter { c ->
        q.isEmpty() ||
          c.name.lowercase().contains(q) ||
          c.partNumber.lowercase().contains(q) ||
          (qCompact.isNotEmpty() && (
            compactForSearch(c.partNumber).contains(qCompact) ||
              compactForSearch(c.name).contains(qCompact)
            ))
      }
      .sortedBy { it.name.lowercase() }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = DarkSurface,
    title = {
      Column {
        Text(category.displayName, color = TextPrimary, fontWeight = FontWeight.Bold)
        Text("Zaznacz części, które masz w aucie", color = TextSecondary, fontSize = 12.sp)
      }
    },
    text = {
      Column {
        OutlinedTextField(
          value = query,
          onValueChange = { query = it },
          singleLine = true,
          placeholder = { Text("Szukaj nazwy lub numeru", color = TextMuted) },
          leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextMuted) },
          colors = fieldColors(),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("car_project_picker_search")
        )
        Spacer(Modifier.size(8.dp))
        if (candidates.isEmpty()) {
          Text("W bazie nie ma jeszcze części w tej kategorii.", color = TextSecondary, fontSize = 13.sp)
        } else if (filtered.isEmpty()) {
          Text("Brak wyników.", color = TextSecondary, fontSize = 13.sp)
        } else {
          LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
            items(filtered, key = { it.id }) { c ->
              val checked = c.id in selected
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable { if (checked) selected.remove(c.id) else selected.add(c.id) }
                  .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Checkbox(
                  checked = checked,
                  onCheckedChange = { if (it) selected.add(c.id) else selected.remove(c.id) },
                  colors = CheckboxDefaults.colors(checkedColor = TuningRed, uncheckedColor = TextMuted)
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(c.name, color = TextPrimary, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                  if (c.partNumber.isNotBlank()) {
                    Text(c.partNumber, color = TextSecondary, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                  }
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = { onConfirm(selected.toList()) },
        modifier = Modifier.testTag("car_project_picker_ok")
      ) {
        Text(if (selected.isEmpty()) "Zapisz" else "Zapisz (${selected.size})", color = TuningRed, fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Anuluj", color = TextSecondary) }
    }
  )
}

@Composable
private fun ProjectNameDialog(
  title: String,
  initial: String,
  confirmLabel: String,
  onDismiss: () -> Unit,
  onConfirm: (String) -> Unit
) {
  var name by rememberSaveable { mutableStateOf(initial) }
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = DarkSurface,
    title = { Text(title, color = TextPrimary) },
    text = {
      OutlinedTextField(
        value = name,
        onValueChange = { name = it.take(CarProjectRepository.MAX_NAME) },
        singleLine = true,
        label = { Text("Nazwa pojazdu") },
        placeholder = { Text("np. Golf IV 1.8T AUM", color = TextMuted) },
        colors = fieldColors(),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("car_project_name")
      )
    },
    confirmButton = {
      TextButton(
        onClick = { onConfirm(name.trim()) },
        enabled = name.isNotBlank(),
        modifier = Modifier.testTag("car_project_name_ok")
      ) {
        Text(confirmLabel, color = if (name.isNotBlank()) TuningRed else TextMuted, fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Anuluj", color = TextSecondary) }
    }
  )
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
  focusedTextColor = TextPrimary,
  unfocusedTextColor = TextPrimary,
  focusedBorderColor = TunerCyan,
  unfocusedBorderColor = BorderStroke,
  focusedLabelColor = TunerCyan,
  unfocusedLabelColor = TextSecondary,
  cursorColor = TunerCyan
)

private fun partsLabel(n: Int): String = if (n == 1) "1 część" else "$n części"
