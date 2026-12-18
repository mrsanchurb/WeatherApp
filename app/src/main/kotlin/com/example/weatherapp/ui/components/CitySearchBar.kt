package com.example.weatherapp.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.weatherapp.R
import com.example.weatherapp.domain.CityLocation
import com.example.weatherapp.ui.CitySearchUiState

@Composable
fun CitySearchBar(
  searchState: CitySearchUiState,
  onSearchQueryChange: (String) -> Unit,
  onClearSearch: () -> Unit,
  onCitySelected: (CityLocation) -> Unit,
  modifier: Modifier = Modifier,
) {
  val focusManager = LocalFocusManager.current
  val showDropdown = searchState.query.isNotBlank() && (
    searchState.results.isNotEmpty() ||
      searchState.noResultsFound ||
      searchState.errorMessage != null
    )

  Column(modifier = modifier.fillMaxWidth()) {
    OutlinedTextField(
      value = searchState.query,
      onValueChange = onSearchQueryChange,
      modifier = Modifier.fillMaxWidth(),
      singleLine = true,
      shape = RoundedCornerShape(16.dp),
      placeholder = {
        Text(
          text = "Search city (e.g., London, Tokyo)",
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      },
      leadingIcon = {
        Icon(
          painter = painterResource(id = R.drawable.ic_search),
          contentDescription = "Search city",
        )
      },
      trailingIcon = {
        when {
          searchState.isSearching -> {
            CircularProgressIndicator(
              modifier = Modifier.size(20.dp),
              strokeWidth = 2.dp,
            )
          }
          searchState.query.isNotEmpty() -> {
            IconButton(
              onClick = {
                onClearSearch()
                focusManager.clearFocus()
              },
            ) {
              Icon(
                painter = painterResource(id = R.drawable.ic_close),
                contentDescription = "Clear search",
              )
            }
          }
        }
      },
      keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
      keyboardActions = KeyboardActions(
        onSearch = {
          searchState.results.firstOrNull()?.let { firstCity ->
            onCitySelected(firstCity)
            focusManager.clearFocus()
          }
        },
      ),
    )

    if (showDropdown) {
      Spacer(modifier = Modifier.height(6.dp))
      ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
      ) {
        when {
          searchState.errorMessage != null -> {
            Text(
              text = searchState.errorMessage,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.error,
              modifier = Modifier.padding(16.dp),
            )
          }

          searchState.noResultsFound -> {
            Text(
              text = "No cities found for \"${searchState.query.trim()}\". Try another name.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(16.dp),
            )
          }

          else -> {
            LazyColumn(
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 260.dp),
            ) {
              itemsIndexed(
                items = searchState.results,
                key = { _, city -> city.id },
              ) { index, city ->
                CitySearchResultRow(
                  city = city,
                  onClick = {
                    focusManager.clearFocus()
                    onCitySelected(city)
                  },
                )
                if (index < searchState.results.lastIndex) {
                  HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CitySearchResultRow(
  city: CityLocation,
  onClick: () -> Unit,
) {
  val subtitle = listOfNotNull(
    city.admin1?.takeIf { it.isNotBlank() && !it.equals(city.name, ignoreCase = true) },
    city.country?.takeIf { it.isNotBlank() },
  ).joinToString(", ")

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = city.name,
        style = MaterialTheme.typography.bodyLarge,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (subtitle.isNotBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
    city.timezone?.takeIf { it.isNotBlank() }?.let { tz ->
      Text(
        text = tz,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(start = 12.dp),
      )
    }
  }
}
