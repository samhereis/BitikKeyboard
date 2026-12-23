import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface as VideoSurface
import android.view.TextureView
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.viewinterop.AndroidView
import android.content.Context
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalWindowInfo
import kotlinx.coroutines.delay
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Settings
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shoktuk.shoktukkeyboard.R
import com.shoktuk.shoktukkeyboard.project.data.NavBarPaddingSolution
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.navBarPaddingSolution
import com.shoktuk.shoktukkeyboard.project.screens.settings.CenteredDropdownPopup
import com.shoktuk.shoktukkeyboard.project.systems.localization.Loc_HowToEnable
import com.shoktuk.shoktukkeyboard.ui.theme.ShoktukKeyboardTheme

/**
 * "How to enable": a 4:5 video that is always on screen, the button to the keyboard settings, "Change language" (ticked
 * once this keyboard is the chosen one), and the fix for a gap under the keyboard.
 */
@Composable
fun HowToEnable_Screen() {
    val context = LocalContext.current
    val keyboard = rememberKeyboardState()

    val openSettings = { context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) }
    val chooseKeyboard = { context.getSystemService(InputMethodManager::class.java).showInputMethodPicker() }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HowToEnableVideo()

        Button(onClick = openSettings, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
            Text(text = Loc_HowToEnable.openSettings.localizedTitle(context), fontSize = 20.sp, textAlign = TextAlign.Center)
        }

        ChangeLanguageRow(
            done = keyboard.enabled && keyboard.selected,
            current = keyboard.enabled && !keyboard.selected,
            onClick = chooseKeyboard
        )

        NavBarPaddingSolutionView()
    }
}

private data class KeyboardState(val enabled: Boolean, val selected: Boolean)

private fun readKeyboardState(context: Context): KeyboardState {
    val manager = context.getSystemService(InputMethodManager::class.java)
    val chosen = Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
    return KeyboardState(
        enabled = manager.enabledInputMethodList.any { it.packageName == context.packageName },
        selected = chosen?.startsWith(context.packageName + "/") == true
    )
}

/** Whether the keyboard is turned on and chosen. Read again while the window has focus: the picker reports nothing. */
@Composable
private fun rememberKeyboardState(): KeyboardState {
    val context = LocalContext.current
    val focused = LocalWindowInfo.current.isWindowFocused
    val state by produceState(initialValue = readKeyboardState(context), focused) {
        do {
            value = readKeyboardState(context)
            delay(500)
        } while (focused)
    }
    return state
}

@Composable
private fun ChangeLanguageRow(done: Boolean, current: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .border(if (current) 2.dp else 1.dp, if (current) colors.primary else colors.outlineVariant, shape)
            .clickable(onClick = onClick)
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .background(
                    when {
                        done -> Color(0xFF2E9E4F)
                        current -> colors.primary
                        else -> colors.surfaceVariant
                    }, CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (done) Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            else Icon(Icons.Default.Language, contentDescription = null, tint = if (current) colors.onPrimary else colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
        }
        Text(Loc_HowToEnable.changeLanguage.localizedTitle(LocalContext.current), style = MaterialTheme.typography.titleMedium, color = colors.onBackground)
    }
}

/**
 * The 4:5 place of the video. The video itself is a phone over a blurred copy of what it shows, made as wide as the
 * screen and reaching 16 dp above and 64 dp below the place (720 x 970 for a 411 dp screen); here only its upper and
 * lower edges are faded into the page.
 */
@Composable
private fun HowToEnableVideo() {
    val screenWidth = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }

    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(4f / 5f)) {
        HowToEnableScreenRecording(
            Modifier
                .align(Alignment.Center)
                .offset(y = 24.dp)
                .requiredSize(screenWidth, maxHeight + 80.dp)
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithContent {
                    drawContent()
                    drawRect(
                        Brush.verticalGradient(0f to Color.Transparent, 0.08f to Color.Black, 0.83f to Color.Black, 1f to Color.Transparent),
                        blendMode = BlendMode.DstIn
                    )
                }
        )
    }
}

/**
 * The screen recording, silent and looping, over its first frame so that the place is never empty. Drawn on a
 * TextureView, so that it scrolls and is clipped like the rest of the page (a VideoView is a surface of its own), and
 * played without asking for audio focus, so that music goes on.
 */
@Composable
private fun HowToEnableScreenRecording(modifier: Modifier) {
    val context = LocalContext.current
    val player = remember { MediaPlayer() }
    DisposableEffect(player) { onDispose { player.release() } }

    Box(modifier) {
        Image(
            painter = painterResource(id = R.drawable.hte_poster),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize()
        )
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { viewContext ->
                TextureView(viewContext).apply {
                    isOpaque = false
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(texture: SurfaceTexture, width: Int, height: Int) {
                            player.reset()
                            context.resources.openRawResourceFd(R.raw.hte_enable).use {
                                player.setDataSource(it.fileDescriptor, it.startOffset, it.length)
                            }
                            player.setSurface(VideoSurface(texture))
                            player.isLooping = true
                            player.setOnPreparedListener { it.start() }
                            player.prepareAsync()
                        }

                        override fun onSurfaceTextureSizeChanged(texture: SurfaceTexture, width: Int, height: Int) = Unit
                        override fun onSurfaceTextureUpdated(texture: SurfaceTexture) = Unit
                        override fun onSurfaceTextureDestroyed(texture: SurfaceTexture): Boolean {
                            player.setSurface(null)
                            return true
                        }
                    }
                }
            }
        )
    }
}

@Composable
fun NavBarPaddingSolutionView() {
    val context = LocalContext.current
    var selected by remember { mutableStateOf(context.navBarPaddingSolution) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        color = MaterialTheme.colorScheme.secondaryContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(36.dp)
                )
            }

            Text(
                text = Loc_HowToEnable.freeSpaceTitle.localizedTitle(context),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Start,
                color = MaterialTheme.colorScheme.secondary
            )

            CenteredDropdownPopup(
                label = Loc_HowToEnable.freeSpaceSetting.localizedTitle(context),
                options = NavBarPaddingSolution.entries,
                selected = selected,
                onSelect = { alpha ->
                    selected = alpha
                    context.navBarPaddingSolution = selected
                },
                optionLabel = { it.id },
                modifier = Modifier.fillMaxWidth()
            )

            Image(
                painter = painterResource(id = R.drawable.navbar_freespace), contentDescription = "Screenshot of the keyboard", modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(25.dp))
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun HowToEnable_ScreenPreview() {
    ShoktukKeyboardTheme {
        HowToEnable_Screen()
    }
}
