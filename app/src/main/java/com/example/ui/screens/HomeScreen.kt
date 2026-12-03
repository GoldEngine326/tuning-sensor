package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ElectricalServices
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ComponentCategory
import com.example.model.TuningComponent
import com.example.ui.components.ComponentThumbnail
import com.example.ui.components.VectorIllustration
import com.example.ui.theme.BorderStroke
import com.example.ui.theme.CarbonBlack
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TunerAmber
import com.example.ui.theme.TunerCyan
import com.example.ui.theme.TuningRed
import java.util.Locale
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
  components: List<TuningComponent>,
  userNick: String,
  onComponentClick: (TuningComponent) -> Unit,
  onAddClick: () -> Unit,
  onOpenNickDialog: () -> Unit,
  onSignOut: () -> Unit = {},
  isAdmin: Boolean = false,
  pendingRequestsCount: Int = 0,
  onOpenModeration: () -> Unit = {},
  onOpenMySubmissions: () -> Unit = {},
  onOpenCrCalculator: () -> Unit = {},
  onOpenInjectorCalculator: () -> Unit = {},
  onOpenTurboCalculator: () -> Unit = {},
  onOpenWireCalculator: () -> Unit = {},
  onOpenWiringSchematics: () -> Unit = {},
  onOpenCarProjects: () -> Unit = {},
  // Search text, selected category tab and list scroll position are hoisted to the caller,
  // so they survive opening a component's detail screen and coming back to the list.
  searchQuery: String = "",
  onSearchQueryChange: (String) -> Unit = {},
  selectedCategory: ComponentCategory = ComponentCategory.ALL,
  onCategoryChange: (ComponentCategory) -> Unit = {},
  listState: LazyListState = rememberLazyListState(),
  modifier: Modifier = Modifier
) {
  // Filter components based on search query (name or part number) and category
  val filteredComponents = remember(components, searchQuery, selectedCategory) {
    val q = searchQuery.trim().lowercase()
    val qCompact = compactForSearch(q)
    components.filter { comp ->
      val matchesCategory = selectedCategory == ComponentCategory.ALL || comp.category == selectedCategory
      val matchesQuery = q.isEmpty() ||
        comp.name.lowercase().contains(q) ||
        comp.partNumber.lowercase().contains(q) ||
        comp.shortDescription.lowercase().contains(q) ||
        comp.authorNick.lowercase().contains(q) ||
        // Part numbers are often stored with spaces/dashes ("0 221 503 407", "06E-905-115"),
        // so also compare with those separators removed on both sides ("0221" -> match).
        (qCompact.isNotEmpty() && (
          compactForSearch(comp.partNumber).contains(qCompact) ||
          compactForSearch(comp.name).contains(qCompact)
        ))
      matchesCategory && matchesQuery
    }
  }

  val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
  val drawerScope = rememberCoroutineScope()

  ModalNavigationDrawer(
    drawerState = drawerState,
    gesturesEnabled = drawerState.isOpen,
    drawerContent = {
      AppDrawerContent(
        userNick = userNick,
        isAdmin = isAdmin,
        onOpenNickDialog = {
          drawerScope.launch { drawerState.close() }
          onOpenNickDialog()
        },
        onOpenCrCalculator = {
          drawerScope.launch { drawerState.close() }
          onOpenCrCalculator()
        },
        onOpenInjectorCalculator = {
          drawerScope.launch { drawerState.close() }
          onOpenInjectorCalculator()
        },
        onOpenTurboCalculator = {
          drawerScope.launch { drawerState.close() }
          onOpenTurboCalculator()
        },
        onOpenWireCalculator = {
          drawerScope.launch { drawerState.close() }
          onOpenWireCalculator()
        },
        onOpenWiringSchematics = {
          drawerScope.launch { drawerState.close() }
          onOpenWiringSchematics()
        },
        onOpenCarProjects = {
          drawerScope.launch { drawerState.close() }
          onOpenCarProjects()
        }
      )
    }
  ) {
  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = CarbonBlack,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = DarkSurface,
          titleContentColor = TextPrimary
        ),
        navigationIcon = {
          IconButton(
            onClick = { drawerScope.launch { drawerState.open() } },
            modifier = Modifier.testTag("menu_button")
          ) {
            Icon(
              imageVector = Icons.Default.Menu,
              contentDescription = "Menu",
              tint = TextPrimary
            )
          }
        },
        title = {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(34.dp)
                .background(TuningRed, RoundedCornerShape(8.dp)),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.Speed,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
              )
            }
            Spacer(Modifier.width(10.dp))
            Column {
              Text(
                text = "TUNING SENSOR",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp,
                color = TextPrimary
              )
              Text(
                text = if (isAdmin) "Administrator (yetigiusz)" else "Baza wiedzy & pinoutów ECU",
                fontSize = 11.sp,
                color = if (isAdmin) TunerAmber else TextSecondary,
                fontWeight = if (isAdmin) FontWeight.Bold else FontWeight.Normal
              )
            }
          }
        },
        actions = {
          if (isAdmin) {
            IconButton(
              onClick = onOpenModeration,
              modifier = Modifier
                .size(40.dp)
                .testTag("admin_moderation_button")
            ) {
              BadgedBox(
                badge = {
                  if (pendingRequestsCount > 0) {
                    Badge(
                      containerColor = TuningRed,
                      contentColor = Color.White
                    ) {
                      Text("$pendingRequestsCount", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                  }
                }
              ) {
                Icon(
                  imageVector = Icons.Default.Shield,
                  contentDescription = "Panel Moderacji",
                  tint = if (pendingRequestsCount > 0) TunerAmber else TextPrimary,
                  modifier = Modifier.size(22.dp)
                )
              }
            }
          } else {
            IconButton(
              onClick = onOpenMySubmissions,
              modifier = Modifier
                .size(36.dp)
                .testTag("my_submissions_button")
            ) {
              Icon(
                imageVector = Icons.Default.Assignment,
                contentDescription = "Moje zgłoszenia",
                tint = TunerCyan,
                modifier = Modifier.size(20.dp)
              )
            }
          }

          Spacer(Modifier.width(4.dp))

          IconButton(
            onClick = onSignOut,
            modifier = Modifier.size(36.dp)
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Logout,
              contentDescription = "Wyloguj",
              tint = TextMuted,
              modifier = Modifier.size(18.dp)
            )
          }
        }
      )
    },
    floatingActionButton = {
      FloatingActionButton(
        onClick = onAddClick,
        containerColor = TuningRed,
        contentColor = Color.White,
        modifier = Modifier.testTag("fab_add_sensor")
      ) {
        Icon(Icons.Default.Add, contentDescription = "Dodaj czujnik lub sterownik")
      }
    }
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
    ) {
      if (isAdmin && pendingRequestsCount > 0) {
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clickable { onOpenModeration() }
            .testTag("admin_pending_banner"),
          colors = CardDefaults.cardColors(containerColor = Color(0xFF2E2005)),
          border = androidx.compose.foundation.BorderStroke(1.dp, TunerAmber),
          shape = RoundedCornerShape(12.dp)
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Box(
              modifier = Modifier
                .size(38.dp)
                .background(TunerAmber, RoundedCornerShape(8.dp)),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                Icons.Default.NotificationsActive,
                contentDescription = null,
                tint = Color.Black,
                modifier = Modifier.size(22.dp)
              )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Zgłoszenia do akceptacji: $pendingRequestsCount",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = Color.White
              )
              Text(
                text = "Użytkownicy przesłali propozycje (dodanie, edycja lub usunięcie czujników). Dotknij, aby zatwierdzić.",
                fontSize = 11.sp,
                color = Color(0xFFE5C58B)
              )
            }
            Icon(
              Icons.AutoMirrored.Filled.ArrowForward,
              contentDescription = null,
              tint = TunerAmber,
              modifier = Modifier.size(18.dp)
            )
          }
        }
      }
      // 1. TOP SEARCH BAR
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(DarkSurface)
          .padding(horizontal = 16.dp, vertical = 8.dp)
      ) {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = onSearchQueryChange,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("sensor_search_field"),
          placeholder = {
            Text(
              text = "Wpisz numer (np. 06E 905 115, 0 281 002) lub nazwę...",
              fontSize = 13.sp,
              color = TextMuted
            )
          },
          leadingIcon = {
            Icon(Icons.Default.Search, contentDescription = "Szukaj", tint = TunerCyan)
          },
          trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
              if (searchQuery.isNotEmpty()) {
                IconButton(onClick = { onSearchQueryChange("") }) {
                  Icon(Icons.Default.Clear, contentDescription = "Wyczyść", tint = TextSecondary)
                }
              }
              // Skaner numeru czujnika: zdjęcie -> odczyt numeru -> wpisanie do wyszukiwarki
              com.example.ui.components.PartNumberScanButton(
                components = components,
                onNumber = onSearchQueryChange,
                modifier = Modifier.padding(end = 4.dp)
              )
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = TuningRed,
            unfocusedBorderColor = BorderStroke,
            focusedContainerColor = DarkSurfaceElevated,
            unfocusedContainerColor = DarkSurfaceElevated,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary
          )
        )

        Spacer(Modifier.height(10.dp))

        // Category filter chips row
        val categories = remember { ComponentCategory.values() }
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          categories.forEach { cat ->
            val isSelected = selectedCategory == cat
            FilterChip(
              selected = isSelected,
              onClick = { onCategoryChange(cat) },
              label = {
                Text(
                  text = cat.displayName,
                  fontSize = 12.sp,
                  fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                )
              },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = TuningRed,
                selectedLabelColor = Color.White,
                containerColor = DarkSurfaceElevated,
                labelColor = TextSecondary
              ),
              border = FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = isSelected,
                borderColor = BorderStroke,
                selectedBorderColor = TuningRed
              )
            )
          }
        }
      }

      // 2. Results Header / Counter
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = if (searchQuery.isBlank()) "Dostępne pozycje w bazie (${filteredComponents.size})" else "Znalezione wyniki (${filteredComponents.size})",
          fontSize = 13.sp,
          fontWeight = FontWeight.SemiBold,
          color = TextSecondary
        )

        if (filteredComponents.size > 1 && searchQuery.isNotBlank()) {
          Text(
            text = "Wybierz podzespół z listy poniżej",
            fontSize = 12.sp,
            color = TunerCyan
          )
        }
      }

      // 3. Components List
      if (filteredComponents.isEmpty()) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
          contentAlignment = Alignment.Center
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
              imageVector = Icons.Default.Search,
              contentDescription = null,
              tint = TextMuted,
              modifier = Modifier.size(54.dp)
            )
            Spacer(Modifier.height(12.dp))
            Text(
              text = "Nie znaleziono takiego czujnika ani sterownika",
              fontWeight = FontWeight.Bold,
              color = TextPrimary,
              fontSize = 16.sp
            )
            Spacer(Modifier.height(6.dp))
            Text(
              text = "Sprawdź wpisany numer części lub dodaj własny wpis do bazy klikając '+' w prawym górnym rogu!",
              color = TextSecondary,
              fontSize = 13.sp,
              textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
          }
        }
      } else {
        LazyColumn(
          state = listState,
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          items(
            items = filteredComponents,
            key = { it.id },
            contentType = { "component_card" }
          ) { component ->
            ComponentListCard(
              component = component,
              onComponentClick = onComponentClick
            )
          }
          item(key = "bottom_fab_spacer", contentType = "bottom_spacer") {
            Spacer(Modifier.height(72.dp)) // padding for FAB
          }
        }
      }
    }
  }
  }
}

/** Lowercase text with whitespace, dashes and dots removed, for separator-insensitive matching. */
internal fun compactForSearch(text: String): String =
  text.lowercase().filterNot { it.isWhitespace() || it == '-' || it == '.' }

private val ComponentCardBorder = androidx.compose.foundation.BorderStroke(1.dp, BorderStroke)
private val CardShape = RoundedCornerShape(14.dp)
private val BadgeShape = RoundedCornerShape(4.dp)
private val RedBadgeBg = TuningRed.copy(alpha = 0.15f)
private val CyanBadgeBg = TunerCyan.copy(alpha = 0.15f)
private val AmberBadgeBg = TunerAmber.copy(alpha = 0.15f)
private val PhotoCountBg = Color.Black.copy(alpha = 0.75f)

@Composable
fun ComponentListCard(
  component: TuningComponent,
  onComponentClick: (TuningComponent) -> Unit
) {
  val totalImages = component.totalImagesCount
  val pinCount = component.pinout.size
  val pinText = remember(pinCount) {
    "$pinCount pin${if (pinCount == 1) "" else if (pinCount in 2..4) "y" else "ów"}"
  }

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clickable { onComponentClick(component) }
      .testTag("component_card_${component.id}"),
    shape = CardShape,
    colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
    border = ComponentCardBorder
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      // Mini visual thumbnail using the first photo from images (or imageUrl)
      Box(modifier = Modifier.size(76.dp)) {
        ComponentThumbnail(
          imageUrl = component.primaryImage,
          vectorKey = component.vectorIllustrationKey,
          modifier = Modifier.size(76.dp)
        )
        if (totalImages > 1) {
          Box(
            modifier = Modifier
              .align(Alignment.BottomEnd)
              .padding(3.dp)
              .background(PhotoCountBg, BadgeShape)
              .padding(horizontal = 4.dp, vertical = 1.dp)
          ) {
            Text(
              text = "📷 $totalImages",
              fontSize = 9.sp,
              color = Color.White,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }

      Spacer(Modifier.width(14.dp))

      Column(modifier = Modifier.weight(1f)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          // Category badge
          Box(
            modifier = Modifier
              .background(RedBadgeBg, BadgeShape)
              .padding(horizontal = 6.dp, vertical = 2.dp)
          ) {
            Text(
              text = component.category.displayName,
              color = TuningRed,
              fontWeight = FontWeight.Bold,
              fontSize = 10.sp
            )
          }
        }

        Spacer(Modifier.height(4.dp))

        // Component Name
        Text(
          text = component.name,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = TextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )

        // Part Number (Monospace)
        if (component.partNumber.isNotBlank()) {
          Text(
            text = component.partNumber,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            color = TunerCyan,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }

        Spacer(Modifier.height(6.dp))

        // Meta info chips
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically
        ) {
          // Number of pins
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.ElectricalServices, contentDescription = null, tint = TextMuted, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(3.dp))
            Text(
              text = pinText,
              fontSize = 11.sp,
              color = TextSecondary
            )
          }

          // Injector flow rate badge
          if (component.flowRateCc != null) {
            Spacer(Modifier.width(8.dp))
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .background(CyanBadgeBg, BadgeShape)
                .padding(horizontal = 5.dp, vertical = 1.dp)
            ) {
              Icon(Icons.Default.Speed, contentDescription = null, tint = TunerCyan, modifier = Modifier.size(11.dp))
              Spacer(Modifier.width(3.dp))
              val flowText = if (component.flowRateCc % 1.0 == 0.0) component.flowRateCc.toInt().toString() else component.flowRateCc.toString()
              Text("$flowText cc", fontSize = 10.sp, color = TunerCyan, fontWeight = FontWeight.Bold)
            }
          }

          // Throttle diameter badge
          if (component.innerDiameterMm != null) {
            Spacer(Modifier.width(8.dp))
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .background(CyanBadgeBg, BadgeShape)
                .padding(horizontal = 5.dp, vertical = 1.dp)
            ) {
              Icon(Icons.Default.Architecture, contentDescription = null, tint = TunerCyan, modifier = Modifier.size(11.dp))
              Spacer(Modifier.width(3.dp))
              val diaText = if (component.innerDiameterMm % 1.0 == 0.0) component.innerDiameterMm.toInt().toString() else component.innerDiameterMm.toString()
              Text("Ø $diaText mm", fontSize = 10.sp, color = TunerCyan, fontWeight = FontWeight.Bold)
            }
          }

          // Pullup badge if required
          if (component.pullupRequired) {
            Spacer(Modifier.width(8.dp))
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .background(AmberBadgeBg, BadgeShape)
                .padding(horizontal = 5.dp, vertical = 1.dp)
            ) {
              Icon(Icons.Default.Warning, contentDescription = null, tint = TunerAmber, modifier = Modifier.size(11.dp))
              Spacer(Modifier.width(3.dp))
              Text("Pull-up", fontSize = 10.sp, color = TunerAmber, fontWeight = FontWeight.SemiBold)
            }
          }

          Spacer(Modifier.weight(1f))

          // Author Nick
          Text(
            text = "@${component.authorNick}",
            fontSize = 11.sp,
            color = TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }
    }
  }
}

/** Zawartość bocznego menu (trzy paski przy logo). */
@Composable
private fun AppDrawerContent(
  userNick: String,
  isAdmin: Boolean,
  onOpenNickDialog: () -> Unit,
  onOpenCrCalculator: () -> Unit,
  onOpenInjectorCalculator: () -> Unit,
  onOpenTurboCalculator: () -> Unit,
  onOpenWireCalculator: () -> Unit,
  onOpenWiringSchematics: () -> Unit,
  onOpenCarProjects: () -> Unit
) {
  val itemColors = NavigationDrawerItemDefaults.colors(
    unselectedContainerColor = Color.Transparent,
    unselectedTextColor = TextPrimary,
    unselectedIconColor = TunerCyan
  )
  ModalDrawerSheet(
    drawerContainerColor = DarkSurface,
    drawerContentColor = TextPrimary
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Box(
        modifier = Modifier
          .size(34.dp)
          .background(TuningRed, RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center
      ) {
        Icon(Icons.Default.Speed, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
      }
      Spacer(Modifier.width(10.dp))
      Text(
        text = "TUNING SENSOR",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Black,
        letterSpacing = 1.sp,
        color = TextPrimary
      )
    }
    HorizontalDivider(color = BorderStroke)

    Text(
      text = "NARZĘDZIA",
      fontSize = 11.sp,
      fontWeight = FontWeight.Bold,
      color = TunerAmber,
      letterSpacing = 0.5.sp,
      modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 6.dp)
    )
    NavigationDrawerItem(
      label = { Text("Kalkulator stopnia sprężania (CR)") },
      icon = { Icon(Icons.Default.Calculate, contentDescription = null) },
      selected = false,
      onClick = onOpenCrCalculator,
      colors = itemColors,
      modifier = Modifier
        .padding(horizontal = 12.dp)
        .testTag("drawer_cr_calculator")
    )
    NavigationDrawerItem(
      label = { Text("Kalkulator doboru wtryskiwaczy") },
      icon = { Icon(Icons.Default.LocalGasStation, contentDescription = null) },
      selected = false,
      onClick = onOpenInjectorCalculator,
      colors = itemColors,
      modifier = Modifier
        .padding(horizontal = 12.dp)
        .testTag("drawer_injector_calculator")
    )
    NavigationDrawerItem(
      label = { Text("Kalkulator doboru turbiny") },
      icon = { Icon(Icons.Default.Air, contentDescription = null) },
      selected = false,
      onClick = onOpenTurboCalculator,
      colors = itemColors,
      modifier = Modifier
        .padding(horizontal = 12.dp)
        .testTag("drawer_turbo_calculator")
    )
    NavigationDrawerItem(
      label = { Text("Kalkulator doboru przewodów") },
      icon = { Icon(Icons.Default.Cable, contentDescription = null) },
      selected = false,
      onClick = onOpenWireCalculator,
      colors = itemColors,
      modifier = Modifier
        .padding(horizontal = 12.dp)
        .testTag("drawer_wire_calculator")
    )
    NavigationDrawerItem(
      label = { Text("Schematy elektryczne") },
      icon = { Icon(Icons.Default.ElectricalServices, contentDescription = null) },
      selected = false,
      onClick = onOpenWiringSchematics,
      colors = itemColors,
      modifier = Modifier
        .padding(horizontal = 12.dp)
        .testTag("drawer_wiring_schematics")
    )
    NavigationDrawerItem(
      label = { Text("Projekt auta") },
      icon = { Icon(Icons.Default.DirectionsCar, contentDescription = null) },
      selected = false,
      onClick = onOpenCarProjects,
      colors = itemColors,
      modifier = Modifier
        .padding(horizontal = 12.dp)
        .testTag("drawer_car_projects")
    )

    Text(
      text = "USTAWIENIA",
      fontSize = 11.sp,
      fontWeight = FontWeight.Bold,
      color = TunerAmber,
      letterSpacing = 0.5.sp,
      modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 6.dp)
    )
    NavigationDrawerItem(
      label = {
        Column {
          Text("Twój nick")
          Text(
            text = userNick,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (isAdmin) TunerAmber else TunerCyan,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      },
      icon = { Icon(Icons.Default.Person, contentDescription = null) },
      badge = { Icon(Icons.Default.Edit, contentDescription = "Zmień nick", tint = TextMuted, modifier = Modifier.size(18.dp)) },
      selected = false,
      onClick = onOpenNickDialog,
      colors = itemColors,
      modifier = Modifier
        .padding(horizontal = 12.dp)
        .testTag("nick_button")
    )
  }
}
