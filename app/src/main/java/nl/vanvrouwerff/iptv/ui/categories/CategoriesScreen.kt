package nl.vanvrouwerff.iptv.ui.categories
import nl.vanvrouwerff.iptv.ui.theme.*

import nl.vanvrouwerff.iptv.data.LibrarySort
import nl.vanvrouwerff.iptv.data.OrderedLibrary
import nl.vanvrouwerff.iptv.data.DisplayNames
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import nl.vanvrouwerff.iptv.ui.channels.ChannelsUiState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import nl.vanvrouwerff.iptv.R
import nl.vanvrouwerff.iptv.data.Channel
import nl.vanvrouwerff.iptv.data.ContentType
import nl.vanvrouwerff.iptv.ui.channels.CategoryItem
import nl.vanvrouwerff.iptv.ui.channels.LogoCard
import nl.vanvrouwerff.iptv.ui.channels.PosterCard
import nl.vanvrouwerff.iptv.ui.theme.IptvPalette

/**
 * Browse every category of one content type: category list on the left, all of its items
 * in a lazy grid on the right. Unlike the home rails this has no per-rail or rail-count cap,
 * so nothing the provider offers is only reachable through search.
 */
@Composable
fun CategoriesScreen(
    type: ContentType,
    initialCategory: String?,
    onBack: () -> Unit,
    onOpen: (Channel, List<Channel>) -> Unit,
    library: ChannelsUiState? = null,
    autoFocus: Boolean = true,
    searching: Boolean = false,
    onDirect: (Channel) -> Unit = {},
    onContext: (Channel) -> Unit = {},
    onCardFocus: (Channel?) -> Unit = {},
    vm: CategoriesViewModel = viewModel(key = "categories-${type.name}"),
) {
    LaunchedEffect(type, initialCategory) { vm.load(type, initialCategory) }
    val state by vm.state.collectAsState()
    BackHandler(enabled = library == null, onBack = onBack)
    val shortcuts = remember(type, library?.favoriteChannels, library?.continueWatching,
        library?.recentlyAdded, library?.popularMovies, library?.popularSeries) {
        buildMap<String, List<Channel>> {
            fun addGroup(title: String, channels: List<Channel>) {
                val matches = channels.filter { it.type == type }.distinctBy { it.id }
                if (matches.isNotEmpty()) put(title, matches)
            }
            if (library != null) {
                addGroup(if (type == ContentType.TV) ChannelsUiState.FAVORITES else ChannelsUiState.MY_LIST, library.favoriteChannels)
                if (type != ContentType.TV) {
                    addGroup(ChannelsUiState.CONTINUE_WATCHING, library.continueWatching)
                    addGroup("Recently added", library.recentlyAdded)
                    addGroup(ChannelsUiState.POPULAR_NOW, if (type == ContentType.MOVIE) library.popularMovies else library.popularSeries)
                }
            }
        }
    }
    var shortcut by rememberSaveable(type.name) { mutableStateOf<String?>(null) }
    val active = shortcut?.takeIf { it in shortcuts }
    val query = if (searching) library?.searchQuery?.trim() else null
    val hits = remember(library?.searchResults) { library?.searchResults.orEmpty().groupBy { it.type } }
    var chosen by remember(query) { mutableStateOf(type) }
    val section = if (searching) chosen.takeIf { it in hits } ?: hits.keys.firstOrNull() ?: type else type
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("library_sort", 0) }
    val options = remember(section) {
        LibrarySort.values().filterNot { section == ContentType.TV && it.name.startsWith("RELEASE") }
    }
    var order by remember(section) {
        mutableStateOf(options.firstOrNull { it.name == prefs.getString(section.name, null) } ?: LibrarySort.DEFAULT)
    }
    val rows = if (searching) hits[section].orEmpty() else shortcuts[active] ?: state.items
    // Reset results on group/profile changes so old cards cannot be opened while sorting.
    val rowVersion = remember(rows) { Any() }
    val selectedOrder = order
    val result = if (selectedOrder == LibrarySort.DEFAULT) OrderedLibrary(rows) else androidx.compose.runtime.key(rowVersion, selectedOrder) {
        val sorted by androidx.compose.runtime.produceState(OrderedLibrary(emptyList())) {
            value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { selectedOrder.arrange(rows) }
        }
        sorted
    }
    val displayed = result.items
    val allowInitialFocus = remember { autoFocus }

    val selectedFocus = remember { FocusRequester() }
    val focusedOnce = remember { booleanArrayOf(false) }
    LaunchedEffect(state.selected, state.categories.isNotEmpty()) {
        if (allowInitialFocus && !focusedOnce[0] && state.selected != null) {
            androidx.compose.runtime.withFrameNanos { }
            if (runCatching { selectedFocus.requestFocus() }.isSuccess) focusedOnce[0] = true
        }
    }

    val titleRes = when (type) {
        ContentType.TV -> R.string.tab_tv
        ContentType.MOVIE -> R.string.tab_movies
        ContentType.SERIES -> R.string.tab_series
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(IptvPalette.BackgroundDeep)
            .padding(horizontal = gutter, vertical = 12.dp),
    ) {
        if (library == null) {
        Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically,horizontalArrangement=androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)){
        BackChip(onBack)
        Text(
            text = stringResource(R.string.categories_title, stringResource(titleRes)),
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                color = IptvPalette.TextPrimary,
            ),
        )
        }
        Spacer(Modifier.height(12.dp))
        }
        Row(modifier = Modifier.fillMaxSize()) {
            val selectedIndex = if (active != null) shortcuts.keys.indexOf(active) else shortcuts.size + state.categories.indexOf(state.selected).coerceAtLeast(0)
            val listState = remember(state.categories.isNotEmpty()) {
                androidx.compose.foundation.lazy.LazyListState(if (initialCategory == null && selectedIndex <= shortcuts.size) 0 else selectedIndex, 0)
            }
            Column(
                modifier = Modifier
                    .width(if(compactScreen)212.dp else 288.dp)
                    .fillMaxHeight()
                    .background(IptvPalette.SurfaceElevated, RoundedCornerShape(14.dp))
                    .padding(vertical = 8.dp),
            ) {
                CategoryItem("Sort · " + order.label, false) {
                    android.app.AlertDialog.Builder(context)
                        .setTitle("Sort by")
                        .setSingleChoiceItems(options.map { it.option }.toTypedArray(), options.indexOf(order)) { dialog, index ->
                            order = options[index]
                            prefs.edit().putString(section.name, order.name).apply()
                            dialog.dismiss()
                        }.setNegativeButton("Cancel", null).show()
                }
                result.note?.let {
                    Text(it, modifier = Modifier.padding(horizontal = 14.dp),
                        style = MaterialTheme.typography.labelSmall, color = IptvPalette.TextSecondary)
                }
                Spacer(Modifier.height(6.dp))
                if (searching) {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        ContentType.values().forEach { kind ->
                            val count = hits[kind]?.size ?: 0
                            if (count > 0) item(key = kind.name) {
                                val label = when (kind) {
                                    ContentType.TV -> R.string.search_section_tv
                                    ContentType.MOVIE -> R.string.search_section_movies
                                    ContentType.SERIES -> R.string.search_section_series
                                }
                                CategoryItem(stringResource(label, count), section == kind) { chosen = kind }
                            }
                        }
                    }
                } else LazyColumn(state = listState, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    shortcuts.keys.forEach { label ->
                        item(key = "shortcut:" + label) {
                            Box(if (active == label) Modifier.focusRequester(selectedFocus) else Modifier) {
                                CategoryItem(label, active == label) { shortcut = label }
                            }
                        }
                    }
                    itemsIndexed(state.categories, key = { _, c -> "group:" + c }) { _, cat ->
                        val isSelected = active == null && cat == state.selected
                        Box(
                            modifier = if (isSelected) Modifier.focusRequester(selectedFocus) else Modifier,
                        ) {
                            CategoryItem(
                                label = DisplayNames.clean(cat),
                                selected = isSelected,
                                onClick = { shortcut = null; vm.select(cat) },
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.width(24.dp))
            val browseGrid = remember(type, active, state.selected, selectedOrder) { androidx.compose.foundation.lazy.grid.LazyGridState() }
            val resultGrid = remember(query, section, order) { androidx.compose.foundation.lazy.grid.LazyGridState() }
            val playable = remember(displayed) { if (section == ContentType.TV) displayed.filter { it.streamUrl != null } else emptyList() }
            if (displayed.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                    Text(
                        text = when {
                            rows.isNotEmpty() || (searching && library?.searchPending == true) -> "Loading…"
                            searching -> stringResource(R.string.search_empty, query.orEmpty())
                            state.loading -> "Loading…"
                            else -> stringResource(R.string.categories_empty)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = IptvPalette.TextSecondary,
                    )
                }
            } else androidx.compose.runtime.key(type, active, state.selected, order) {
                LazyVerticalGrid(
                    state = if (searching) resultGrid else browseGrid,
                    columns = if (section == ContentType.TV) GridCells.Adaptive(if (compactScreen) 160.dp else 220.dp) else GridCells.Adaptive(if (compactScreen) 112.dp else 168.dp),
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 48.dp, start = 12.dp, end = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    items(displayed, key = { it.id }) { channel ->
                        when (section) {
                            ContentType.TV -> LogoCard(
                                channel = channel,
                                progressFraction = library?.progressById?.get(channel.id),
                                onFocused = { onCardFocus(channel) },
                                onBlurred = { onCardFocus(null) },
                                onLongClick = if (library != null) ({ onContext(channel) }) else null,
                                nowPlaying = channel.epgChannelId?.let { library?.nowPlayingByEpgId?.get(it) },
                                onClick = { if (channel.streamUrl != null) onOpen(channel, playable) },
                            )
                            ContentType.MOVIE, ContentType.SERIES -> PosterCard(
                                channel = channel,
                                progressFraction = library?.progressById?.get(channel.id),
                                onFocused = { onCardFocus(channel) },
                                onBlurred = { onCardFocus(null) },
                                onLongClick = if (library != null) ({ onContext(channel) }) else null,
                                onClick = { if (!searching && active == ChannelsUiState.CONTINUE_WATCHING) onDirect(channel) else onOpen(channel, playable) },
                            )
                        }
                    }
                }
            }
        }
    }
}
