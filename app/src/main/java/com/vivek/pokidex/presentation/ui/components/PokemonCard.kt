package com.vivek.pokidex.presentation.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.vivek.pokidex.data.remote.models.PokemonItem

private val CardShape = RoundedCornerShape(16.dp)
private val NameShape = RoundedCornerShape(8.dp)

// gradient and nameBackground come from the grid so each lazy item skips theme lookups
@Composable
fun PokemonCard(
    pokemon: PokemonItem,
    gradient: Brush,
    nameBackground: Color,
    onClick: (String) -> Unit
) {
    Card(
        onClick = { onClick(pokemon.name) },
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f),
        shape = CardShape
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(brush = gradient),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Pokémon Image
            AsyncImage(
                model = pokemon.imageUrl,
                contentDescription = pokemon.name,
                modifier = Modifier
                    .size(100.dp)
                    .clip(CircleShape)
                    .padding(8.dp),
                contentScale = ContentScale.Fit
            )

            // Pokémon Name
            Text(
                text = pokemon.name.replaceFirstChar { it.uppercase() },
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .padding(top = 8.dp)
                    .background(nameBackground, NameShape)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                color = Color.White,
                textAlign = TextAlign.Center
            )
        }
    }
}




@Composable
@Preview(showBackground = true)
fun PokemonCardPreview() {
    // Sample data for the preview
    val pokemon = PokemonItem(
        name = "Bulbasaur",
        url = "https://pokeapi.co/api/v2/pokemon/1/"
    )
    PokemonCard(
        pokemon = pokemon,
        gradient = Brush.linearGradient(listOf(Color.DarkGray, Color.Gray)),
        nameBackground = Color.DarkGray
    ) {

    }
}
