package com.dsh.appmanager.v2

import android.os.Bundle
import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.dsh.appmanager.v2.data.PageOrderManager
import com.dsh.appmanager.v2.ui.components.HamburgerMenu
import com.dsh.appmanager.v2.ui.theme.*
import com.dsh.appmanager.v2.pages.*
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppManagerV2Theme {
                AppManagerApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun AppManagerApp() {
    val context = LocalContext.current

    // Read page order on app start
    val pageOrder = remember {
        PageOrderManager.getPageOrder(context).ifEmpty {
            PageOrderManager.defaultPages.sortedBy { it.defaultOrder }.map { it.id }
        }
    }

    // Build the page list with titles
    data class PageItem(val id: String, val title: String)
    val defaultItemMap = PageOrderManager.defaultPages.associate { it.id to it.title }

    val pages = remember(pageOrder) {
        pageOrder.map { id -> PageItem(id, defaultItemMap[id] ?: id) }
    }

    // Map page id to index
    val pageIndexMap = remember(pages) {
        pages.withIndex().associate { it.value.id to it.index }
    }

    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { pages.size }
    )

    val coroutineScope = rememberCoroutineScope()

    val currentPageId = pages.getOrNull(pagerState.currentPage)?.id ?: pages[0].id

    // Increment open count when page changes
    LaunchedEffect(pagerState.currentPage) {
        pages.getOrNull(pagerState.currentPage)?.let {
            PageOrderManager.incrementOpen(context, it.id)
        }
    }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(PageBg)
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { pageIndex ->
                val page = pages[pageIndex]
                PageContent(
                    pageId = page.id,
                    onNavigateToPage = { targetId ->
                        val targetIndex = pageIndexMap[targetId] ?: return@PageContent
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(targetIndex)
                        }
                    },
                    currentPageId = currentPageId,
                    pages = pages.map { it.id to it.title }
                )
            }

            // Bottom dot indicator
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PageBg)
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                repeat(pages.size) { index ->
                    val isSelected = index == pagerState.currentPage
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .size(if (isSelected) 8.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected)
                                    AppManagerBlue
                                else
                                    TextSecondary.copy(alpha = 0.4f)
                            )
                    )
                }
            }
        }
    }
}

@Composable
fun PageContent(
    pageId: String,
    onNavigateToPage: (String) -> Unit,
    currentPageId: String,
    pages: List<Pair<String, String>>
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Header row with title and hamburger menu
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(PageHeaderColor(pageId))
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Title
            val title = PageOrderManager.defaultPages.find { it.id == pageId }?.title ?: pageId
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = TextOnHeader,
                modifier = Modifier.align(Alignment.CenterStart)
            )

            // Hamburger menu
            Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                HamburgerMenu(
                    pages = pages,
                    currentPageId = currentPageId,
                    onPageSelected = onNavigateToPage
                )
            }
        }

        // Page content
        when (pageId) {
            "cleaner" -> CleanerPage()
            "appmanager" -> AppManagerPage()
            "quicksettings" -> QuickSettingsPage()
            "weather" -> WeatherPage()
            "filemanager" -> FileManagerPage()
            "clock" -> ClockPage()
            "freeze" -> FreezePage()
            "deviceinfo" -> DeviceInfoPage()
            "recorder" -> RecorderPage()
            "shell" -> ShellPage()
        }
    }
}

@Composable
fun PageHeaderColor(pageId: String) = when (pageId) {
    "cleaner" -> CleanerGreen
    "appmanager" -> AppManagerBlue
    "quicksettings" -> QuickSettingsCyan
    "weather" -> WeatherBlue
    "filemanager" -> FileManagerAmber
    "clock" -> ClockPink
    "freeze" -> FreezeIceDark
    "deviceinfo" -> DeviceInfoSlate
    "recorder" -> RecorderOrange
    "shell" -> ShellPurple
    else -> AppManagerBlue
}