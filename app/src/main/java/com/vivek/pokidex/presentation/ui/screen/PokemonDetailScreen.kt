package com.vivek.pokidex.presentation.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Badge
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.vivek.pokidex.data.remote.models.AbilitySlot
import com.vivek.pokidex.data.remote.models.NamedResource
import com.vivek.pokidex.data.remote.models.PokemonDetailResponse
import com.vivek.pokidex.data.remote.models.StatSlot
import com.vivek.pokidex.data.remote.models.TypeSlot
import com.vivek.pokidex.data.remote.models.spriteUrl
import com.vivek.pokidex.presentation.viewModel.PokemonDetailViewModel

private const val MAX_BASE_STAT = 255f

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun PokemonDetailScreen(
    id: String,
    name: String,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onBack: () -> Unit,
    viewModel: PokemonDetailViewModel = hiltViewModel()
) {
    val detail by viewModel.detail.collectAsState()
    PokemonDetailContent(id, name, detail, sharedTransitionScope, animatedVisibilityScope, onBack)
}

// Stateless: detail == null means loading; header uses id/name so it can animate in before the load finishes.
@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PokemonDetailContent(
    id: String,
    name: String,
    detail: Result<PokemonDetailResponse>?,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            with(sharedTransitionScope) {
                AsyncImage(
                    model = spriteUrl(id),
                    contentDescription = name,
                    modifier = Modifier
                        .sharedElement(rememberSharedContentState(key = "image-$id"), animatedVisibilityScope)
                        .size(200.dp)
                )
                Text(
                    text = name.replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.sharedBounds(
                        rememberSharedContentState(key = "name-$id"),
                        animatedVisibilityScope
                    )
                )
            }

            if (detail == null) {
                CircularProgressIndicator()
            } else {
                detail.fold(
                    onSuccess = { DetailBody(it) },
                    onFailure = {
                        Text(
                            text = "Couldn't load details: ${it.message}",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun DetailBody(detail: PokemonDetailResponse) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        detail.types.forEach { slot ->
            Badge {
                Text(
                    text = slot.type.name.replaceFirstChar { it.uppercase() },
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }

    // PokeAPI reports height in decimetres and weight in hectograms
    Text(text = "Height: ${detail.height / 10.0} m  ·  Weight: ${detail.weight / 10.0} kg")

    Text(text = "Base stats", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    detail.stats.forEach { stat ->
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(text = stat.stat.name, modifier = Modifier.width(120.dp))
            Text(text = stat.baseStat.toString(), modifier = Modifier.width(40.dp))
            LinearProgressIndicator(
                progress = { stat.baseStat / MAX_BASE_STAT },
                modifier = Modifier.weight(1f)
            )
        }
    }

    Text(text = "Abilities", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    Text(text = detail.abilities.joinToString { it.ability.name })
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Preview(showBackground = true)
@Composable
fun PokemonDetailContentPreview() {
    val sample = PokemonDetailResponse(
        id = 1,
        name = "bulbasaur",
        height = 7,
        weight = 69,
        types = listOf(
            TypeSlot(slot = 1, type = NamedResource(name = "grass", url = "")),
            TypeSlot(slot = 2, type = NamedResource(name = "poison", url = ""))
        ),
        stats = listOf(
            StatSlot(baseStat = 45, stat = NamedResource(name = "hp", url = "")),
            StatSlot(baseStat = 49, stat = NamedResource(name = "attack", url = ""))
        ),
        abilities = listOf(
            AbilitySlot(ability = NamedResource(name = "overgrow", url = ""), isHidden = false)
        )
    )
    SharedTransitionLayout {
        AnimatedVisibility(visible = true) {
            PokemonDetailContent(
                id = "1",
                name = "bulbasaur",
                detail = Result.success(sample),
                sharedTransitionScope = this@SharedTransitionLayout,
                animatedVisibilityScope = this,
                onBack = {}
            )
        }
    }
}
