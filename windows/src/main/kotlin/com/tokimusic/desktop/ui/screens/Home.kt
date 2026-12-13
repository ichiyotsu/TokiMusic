package com.tokimusic.desktop.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tokimusic.desktop.AppState
import com.tokimusic.desktop.MixKind
import com.tokimusic.desktop.MixPlaylist
import com.tokimusic.desktop.Page
import com.tokimusic.desktop.PlaylistOrigin
import com.tokimusic.desktop.data.Song
import com.tokimusic.desktop.player.Retrospective
import com.tokimusic.desktop.ui.components.AsyncCover
import com.tokimusic.desktop.ui.components.TokiText
import com.tokimusic.desktop.ui.theme.tokiPageColor

/**
 * 主页（2026-12-11 大改版第 3 项；Android HomeScreen 同结构）：
 * 四入口（每日推荐/私人雷达/Daily 30/For You，宽窗四列、窄窗
 * 2×2 大卡）→ Mix 推荐组合（常听/最近/喜欢本地生成，斜椭圆
 * 三封面 + 独立播放钮）→ 音乐回忆（回顾卡）。推荐歌单/推荐新歌
 * 已迁探索页。显示规则与 Android 一致：网易云两卡源开且（未登录
 * 或有数据）时显示，QQ 两卡源开且有数据时显示；无数据不造假卡。
 */
@Composable
fun HomeScreen(
    state: AppState,
    topPadding: Dp,
    bottomPadding: Dp,
    pad: Boolean,
) {
    val loggedIn = state.profile != null
    val entries = buildList {
        if (state.neteaseEnabled && (!loggedIn || state.dailySongs.isNotEmpty())) {
            add(HomeEntry("每日推荐", "NeteaseMusic", state.dailySongs, -1L))
        }
        if (state.neteaseEnabled && (!loggedIn || state.radarSongs.isNotEmpty())) {
            add(HomeEntry("私人雷达", "NeteaseMusic", state.radarSongs, -2L))
        }
        if (state.qqEnabled && state.qqDailySongs.isNotEmpty()) {
            add(HomeEntry("Daily 30", "QQMusic", state.qqDailySongs, -3L))
        }
        if (state.qqEnabled && state.qqRadarSongs.isNotEmpty()) {
            add(HomeEntry("For You", "QQMusic", state.qqRadarSongs, -4L))
        }
    }
    Box(Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val columns = if (maxWidth >= 900.dp) 4 else 2
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = topPadding + 8.dp, bottom = bottomPadding),
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                if (entries.isNotEmpty()) {
                    item {
                        Column(
                            Modifier.padding(horizontal = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            // 批次 D Pad 3：Pad 卡宽封顶 200dp、整行居左
                            // （每日推荐/私人雷达从左页边距起排）；紧凑
                            // 档 2×2 权重满宽不变。
                            entries.chunked(columns).forEach { rowEntries ->
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                ) {
                                    rowEntries.forEach { entry ->
                                        HomeEntryCard(
                                            entry,
                                            if (pad) Modifier.width(200.dp) else Modifier.weight(1f),
                                        ) {
                                            if (entry.songs.isEmpty() && !loggedIn) {
                                                state.openMine()
                                            } else {
                                                state.page = Page.PlaylistDetail(entry.virtualId, PlaylistOrigin.Home)
                                            }
                                        }
                                    }
                                    if (!pad) {
                                        repeat(columns - rowEntries.size) { Spacer(Modifier.weight(1f)) }
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    Column {
                        TokiText(
                            "Mix 推荐",
                            Modifier.padding(horizontal = 24.dp),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Spacer(Modifier.height(14.dp))
                        val mixes = state.mixes
                        if (mixes.isEmpty()) {
                            TokiText(
                                "播放记录还不够，多听几首后这里会生成你的 Mix",
                                Modifier.padding(horizontal = 24.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 24.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                items(mixes, key = { it.kind }) { mix ->
                                    MixCard(mix, pad) { name ->
                                        state.playSongs(mix.songs, 0, "mix:${mix.kind}", name)
                                    }
                                }
                            }
                        }
                    }
                }
                if (state.retrospectiveMonths.isNotEmpty()) {
                    item {
                        Column {
                            TokiText(
                                "音乐回忆",
                                Modifier.padding(horizontal = 24.dp),
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Spacer(Modifier.height(14.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 24.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                items(state.retrospectiveMonths, key = { it.first }) { (monthKey, _) ->
                                    RetrospectiveCard(monthKey) {
                                        state.page = Page.PlaylistDetail(
                                            Retrospective.playlistId(monthKey),
                                            PlaylistOrigin.Home,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        Box(
            Modifier.fillMaxWidth().height(32.dp).align(Alignment.TopCenter).background(
                Brush.verticalGradient(listOf(tokiPageColor(), Color.Transparent)),
            ),
        )
        Box(
            Modifier.fillMaxWidth().height(32.dp).align(Alignment.BottomCenter).background(
                Brush.verticalGradient(listOf(Color.Transparent, tokiPageColor())),
            ),
        )
    }
}

private data class HomeEntry(
    val title: String,
    val sourceLabel: String,
    val songs: List<Song>,
    val virtualId: Long,
)

/** 四入口大卡：首曲封面铺底 + 底部渐变 + 标题/来源/首数。 */
@Composable
private fun HomeEntryCard(entry: HomeEntry, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.aspectRatio(0.78f).clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(onClick = onClick),
    ) {
        val cover = entry.songs.firstOrNull()?.picUrl ?: ""
        if (cover.isNotBlank()) {
            AsyncCover(cover, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
        }
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)),
                ),
            ),
        )
        // 批次 D Pad 3：卡内标题/副文恒居左（显式写死防漂移）。
        Column(
            Modifier.align(Alignment.BottomStart).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            TokiText(
                entry.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            TokiText(
                if (entry.songs.isEmpty()) "${entry.sourceLabel} · 登录后查看"
                else "${entry.sourceLabel} · ${entry.songs.size} 首",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

fun mixName(kind: MixKind): String = when (kind) {
    MixKind.Frequent -> "常听 Mix"
    MixKind.Recent -> "最近 Mix"
    MixKind.Liked -> "喜欢 Mix"
}

/**
 * Mix 卡（Android MixCard 逐值）：Pad 352×256 / 窄窗 312×236，
 * 圆角 24；三封面斜椭圆拼贴（大椭圆左、方封面右上、小椭圆下，
 * 2dp surface 描边）；标题/艺人/首数左上；独立白色圆形播放钮
 * 右下 58dp。点卡或播放钮都以整组队列从首曲播放。
 */
@Composable
private fun MixCard(mix: MixPlaylist, pad: Boolean, onPlay: (String) -> Unit) {
    val name = mixName(mix.kind)
    val cardWidth = if (pad) 352.dp else 312.dp
    val cardHeight = if (pad) 256.dp else 236.dp
    val covers = mix.songs.map { it.picUrl }.filter { it.isNotBlank() }.distinct()
    Box(
        Modifier.size(width = cardWidth, height = cardHeight)
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable { onPlay(name) },
    ) {
        // 大斜椭圆（左）。
        covers.getOrNull(0)?.let { url ->
            AsyncCover(
                url,
                Modifier.offset(x = 64.dp, y = 52.dp)
                    .size(width = 196.dp, height = 152.dp)
                    .rotate(-32f)
                    .clip(RoundedCornerShape(percent = 50))
                    .border(2.dp, MaterialTheme.colorScheme.surface, RoundedCornerShape(percent = 50)),
                contentScale = ContentScale.Crop,
            )
        }
        // 方封面（右上）。
        covers.getOrNull(1)?.let { url ->
            AsyncCover(
                url,
                Modifier.offset(x = cardWidth - 128.dp, y = 18.dp)
                    .size(112.dp)
                    .rotate(4f)
                    .clip(RoundedCornerShape(20.dp))
                    .border(2.dp, MaterialTheme.colorScheme.surface, RoundedCornerShape(20.dp)),
                contentScale = ContentScale.Crop,
            )
        }
        // 小斜椭圆（下）。
        covers.getOrNull(2)?.let { url ->
            AsyncCover(
                url,
                Modifier.offset(x = 92.dp, y = cardHeight - 98.dp)
                    .size(width = 140.dp, height = 96.dp)
                    .rotate(-14f)
                    .clip(RoundedCornerShape(percent = 50))
                    .border(2.dp, MaterialTheme.colorScheme.surface, RoundedCornerShape(percent = 50)),
                contentScale = ContentScale.Crop,
            )
        }
        Column(
            Modifier.align(Alignment.TopStart).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            TokiText(name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            val artists = mix.songs.flatMap { s -> s.artists.map { it.name } }.distinct().take(3)
            if (artists.isNotEmpty()) {
                TokiText(
                    artists.joinToString(" / "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(cardWidth - 160.dp),
                )
            }
            TokiText(
                "${mix.songs.size} 首",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        // 独立播放钮。
        Box(
            Modifier.align(Alignment.BottomEnd).padding(18.dp)
                .size(58.dp).clip(CircleShape).background(Color.White)
                .clickable { onPlay(name) },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.PlayArrow,
                contentDescription = "播放$name",
                tint = Color.Black,
                modifier = Modifier.size(30.dp),
            )
        }
    }
}

/** 音乐回忆卡：月份大字 + 「回顾 · M月」副标（生成封面形态）。 */
@Composable
private fun RetrospectiveCard(monthKey: Int, onClick: () -> Unit) {
    val year = Retrospective.yearOf(monthKey)
    val month = Retrospective.monthOf(monthKey)
    Box(
        Modifier.size(width = 200.dp, height = 260.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.surfaceContainer,
                    ),
                ),
            )
            .clickable(onClick = onClick)
            .padding(20.dp),
    ) {
        Column(Modifier.align(Alignment.BottomStart), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            TokiText(
                "$month 月",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
            )
            TokiText(
                "回顾 · ${year}年${month}月",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
