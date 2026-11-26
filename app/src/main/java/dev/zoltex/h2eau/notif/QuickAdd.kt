package dev.zoltex.h2eau.notif

import android.content.Context
import dev.zoltex.h2eau.H2eauApp
import dev.zoltex.h2eau.container
import dev.zoltex.h2eau.data.repository.AddResult
import dev.zoltex.h2eau.domain.DrinkType

object QuickAdd {

    suspend fun record(context: Context, volumeMl: Int): AddResult {
        val container = context.container
        val result = container.repository.addIntake(volumeMl, DrinkType.WATER)
        if (result is AddResult.Added && result.goalJustReached && !H2eauApp.isInForeground) {
            container.reminders.postGoalReached()
        }
        return result
    }
}
