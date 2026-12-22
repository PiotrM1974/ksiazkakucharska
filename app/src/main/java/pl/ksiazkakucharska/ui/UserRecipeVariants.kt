package pl.ksiazkakucharska.ui

import java.util.UUID
import pl.ksiazkakucharska.domain.catalog.PreparationDevice
import pl.ksiazkakucharska.domain.catalog.PreparationVariant
import pl.ksiazkakucharska.domain.catalog.PreparationVerification
import pl.ksiazkakucharska.domain.catalog.RecipeStep

internal data class UserRecipeVariantDraft(
    val existing: PreparationVariant?,
    val device: PreparationDevice,
    val stepsText: String,
)

internal fun buildUserRecipeVariants(drafts: List<UserRecipeVariantDraft>): List<PreparationVariant> =
    drafts.mapNotNull { draft ->
        val steps = draft.stepsText.lines().map(String::trim).filter(String::isNotBlank)
            .mapIndexed { index, text ->
                draft.existing?.steps?.getOrNull(index)?.takeIf { it.instruction == text && draft.device == draft.existing.device }
                    ?: RecipeStep(index + 1, text)
            }
        if (steps.isEmpty()) return@mapNotNull null
        draft.existing?.copy(device = draft.device, title = draft.device.label, steps = steps)
            ?: PreparationVariant(
                id = UUID.randomUUID().toString(), device = draft.device, title = draft.device.label,
                totalMinutes = 0, verification = PreparationVerification.UNVERIFIED, steps = steps,
            )
    }
