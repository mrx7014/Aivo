package com.mrx7014.aivo.ui.components

import androidx.annotation.StringRes
import com.mrx7014.aivo.R
import com.mrx7014.aivo.core.crypto.SecurityQuestion

@StringRes
fun SecurityQuestion.labelRes(): Int = when (this) {
    SecurityQuestion.FATHER_NAME -> R.string.security_q_father_name
    SecurityQuestion.PET_NAME -> R.string.security_q_pet_name
    SecurityQuestion.BIRTH_CITY -> R.string.security_q_birth_city
    SecurityQuestion.FIRST_SCHOOL -> R.string.security_q_first_school
    SecurityQuestion.BEST_FRIEND -> R.string.security_q_best_friend
    SecurityQuestion.FAVORITE_FOOD -> R.string.security_q_favorite_food
    SecurityQuestion.FAVORITE_MOVIE -> R.string.security_q_favorite_movie
    SecurityQuestion.DREAM_PLACE -> R.string.security_q_dream_place
}
