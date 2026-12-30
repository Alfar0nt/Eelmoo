package id.eelmoo.app.data

import androidx.room.TypeConverter
import id.eelmoo.app.domain.model.PromptState
import id.eelmoo.app.domain.model.Term

class Converters {
    @TypeConverter
    fun fromTerm(term: Term): String = term.name

    @TypeConverter
    fun toTerm(value: String): Term = Term.valueOf(value)

    @TypeConverter
    fun fromPromptState(state: PromptState): String = state.name

    @TypeConverter
    fun toPromptState(value: String): PromptState = PromptState.valueOf(value)
}
