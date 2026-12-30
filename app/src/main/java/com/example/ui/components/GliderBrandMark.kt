package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.GLIDER_DOMAIN
import com.example.data.model.GliderAccount
import com.example.data.model.StoreApp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OutfitFontFamily

@Composable
fun GliderLogoMark(
  modifier: Modifier = Modifier,
  size: Dp = 36.dp,
  showBadgeBackground: Boolean = true,
) {
  val desc = stringResource(R.string.content_desc_glider_logo)
  val primary = MaterialTheme.colorScheme.primary
  val secondary = MaterialTheme.colorScheme.secondary

  Box(
    modifier =
      modifier
        .size(size)
        .semantics { contentDescription = desc }
        .then(
          if (showBadgeBackground) {
            Modifier.clip(RoundedCornerShape(size * 0.28f))
              .background(Brush.linearGradient(listOf(primary, secondary)))
          } else {
            Modifier
          }
        ),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.size(size * 0.62f)) {
      val w = this.size.width
      val h = this.size.height
      val wing =
        Path().apply {
          moveTo(w * 0.94f, h * 0.08f)
          lineTo(w * 0.04f, h * 0.44f)
          lineTo(w * 0.44f, h * 0.56f)
          lineTo(w * 0.56f, h * 0.96f)
          close()
        }
      drawPath(path = wing, color = if (showBadgeBackground) Color.White else primary)

      val fold =
        Path().apply {
          moveTo(w * 0.94f, h * 0.08f)
          lineTo(w * 0.38f, h * 0.54f)
          lineTo(w * 0.52f, h * 0.62f)
          close()
        }
      drawPath(
        path = fold,
        color = if (showBadgeBackground) Color.White.copy(alpha = 0.55f) else secondary.copy(alpha = 0.5f),
      )
    }
  }
}

@Composable
fun GliderDomainPill(modifier: Modifier = Modifier, compact: Boolean = false) {
  Surface(
    modifier = modifier,
    shape = CircleShape,
    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = if (compact) 8.dp else 10.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = Icons.Rounded.VerifiedUser,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(if (compact) 12.dp else 14.dp),
      )
      Spacer(modifier = Modifier.width(4.dp))
      Text(
        text = GLIDER_DOMAIN,
        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
      )
    }
  }
}

@Composable
fun UserAvatar(
  account: GliderAccount,
  modifier: Modifier = Modifier,
  size: Dp = 40.dp,
  showRing: Boolean = false,
) {
  val bg = Color(account.avatarColorHex)
  Box(
    modifier =
      modifier
        .size(size)
        .clip(CircleShape)
        .background(Brush.linearGradient(listOf(bg, bg.copy(alpha = 0.78f))))
        .then(
          if (showRing) {
            Modifier.border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), CircleShape)
          } else {
            Modifier
          }
        ),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = account.initials,
      style =
        (if (size >= 52.dp) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleSmall)
          .copy(fontFamily = OutfitFontFamily),
      fontWeight = FontWeight.Bold,
      color = Color.White,
    )
  }
}

@Composable
fun AppIconTile(
  app: StoreApp,
  modifier: Modifier = Modifier,
  size: Dp = 56.dp,
) {
  Box(
    modifier =
      modifier
        .size(size)
        .clip(RoundedCornerShape(size * 0.27f))
        .background(Brush.linearGradient(listOf(app.accentColor, app.secondaryColor))),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = app.icon,
      contentDescription = null,
      tint = Color.White,
      modifier = Modifier.size(size * 0.52f),
    )
  }
}
