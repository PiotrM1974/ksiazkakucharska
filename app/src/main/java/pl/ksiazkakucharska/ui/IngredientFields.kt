package pl.ksiazkakucharska.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import pl.ksiazkakucharska.domain.catalog.IngredientUnit
import pl.ksiazkakucharska.domain.catalog.RecipeIngredient

internal data class IngredientDraft(
    val old: RecipeIngredient? = null,
    val name: String = old?.name.orEmpty(),
    val quantity: String = old?.quantity?.stripTrailingZeros()?.toPlainString()?.replace('.', ',').orEmpty(),
    val unit: IngredientUnit = old?.unit ?: IngredientUnit.GRAM,
) {
    val valid get() = name.isNotBlank() && (quantity.isBlank() || positiveQuantity(quantity) != null)
    fun ingredient(): RecipeIngredient {
        require(valid)
        return RecipeIngredient(name.trim(), positiveQuantity(quantity), unit, old?.preparation, old?.optional ?: false)
    }
}

@Composable
internal fun IngredientFields(index: Int, item: IngredientDraft, removable: Boolean, change: (IngredientDraft) -> Unit, remove: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    val number = index + 1
    Column {
        OutlinedTextField(item.name, { change(item.copy(name = it)) }, Modifier.fillMaxWidth(),
            label = { Text("Składnik $number") }, singleLine = true)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(item.quantity, { change(item.copy(quantity = it)) }, Modifier.weight(1f),
                isError = item.quantity.isNotBlank() && positiveQuantity(item.quantity) == null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), label = { Text("Ilość") }, singleLine = true)
            Box {
                OutlinedButton({ menu = true }, Modifier.semantics { contentDescription = "Jednostka składnika $number" }) {
                    Text(item.unit.label.ifBlank { "Bez miary" } + " ▾")
                }
                DropdownMenu(menu, { menu = false }) {
                    IngredientUnit.entries.forEach { unit ->
                        DropdownMenuItem(text = { Text(unit.label.ifBlank { "Bez miary" }) },
                            onClick = { change(item.copy(unit = unit)); menu = false })
                    }
                }
            }
            if (removable) IconButton(remove, Modifier.semantics { contentDescription = "Usuń składnik $number ${item.name}" }) {
                Glyph(Mark.Close)
            }
        }
    }
}
