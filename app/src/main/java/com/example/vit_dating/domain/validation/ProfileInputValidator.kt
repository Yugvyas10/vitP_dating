package com.example.vit_dating.domain.validation

import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.core.common.UiError
import com.example.vit_dating.domain.model.Gender
import java.util.Calendar
import java.util.Locale

object ProfileInputValidator {
    const val MIN_NAME_LENGTH = 2
    const val MAX_NAME_LENGTH = 40
    const val MIN_AGE = 18
    const val MAX_AGE = 35
    const val MAX_BIO_LENGTH = 500
    const val MAX_PROMPT_ANSWER_LENGTH = 200
    const val MAX_PROMPTS = 3
    const val MIN_INTERESTS = 2
    const val MAX_INTERESTS = 8
    const val MIN_PHOTOS = 2
    const val MAX_PHOTOS = 6
    const val MIN_GRAD_YEAR = 2025
    const val MAX_GRAD_YEAR = 2034
    const val MIN_BRANCH_LENGTH = 2
    const val MAX_BRANCH_LENGTH = 60

    fun validateDisplayName(raw: String): AppResult<String> {
        val cleaned = raw.trim().replace(Regex("\\s+"), " ")
        return when {
            cleaned.length < MIN_NAME_LENGTH ->
                AppResult.Failure(UiError.Validation("Enter your first name (at least 2 characters)."))
            cleaned.length > MAX_NAME_LENGTH ->
                AppResult.Failure(UiError.Validation("Name must be $MAX_NAME_LENGTH characters or fewer."))
            else -> AppResult.Success(cleaned)
        }
    }

    fun validateBirthDate(
        day: Int,
        month: Int,
        year: Int,
        today: Calendar = Calendar.getInstance()
    ): AppResult<String> {
        if (month !in 1..12 || day !in 1..31 || year < 1985 || year > today.get(Calendar.YEAR)) {
            return AppResult.Failure(UiError.Validation("Enter a valid date of birth."))
        }

        val dob = Calendar.getInstance().apply {
            isLenient = false
            set(year, month - 1, day, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val validDate = runCatching { dob.timeInMillis }.isSuccess
        if (!validDate) {
            return AppResult.Failure(UiError.Validation("Enter a valid calendar date."))
        }

        var age = today.get(Calendar.YEAR) - dob.get(Calendar.YEAR)
        val birthdayPassed =
            today.get(Calendar.MONTH) > dob.get(Calendar.MONTH) ||
                (today.get(Calendar.MONTH) == dob.get(Calendar.MONTH) &&
                    today.get(Calendar.DAY_OF_MONTH) >= dob.get(Calendar.DAY_OF_MONTH))
        if (!birthdayPassed) age -= 1

        if (age < MIN_AGE) {
            return AppResult.Failure(UiError.Validation("You must be at least 18 years old to join vit-dating."))
        }
        if (age > MAX_AGE) {
            return AppResult.Failure(UiError.Validation("Please verify your birth year."))
        }

        val formatted = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
        return AppResult.Success(formatted)
    }

    fun validatePreferredGenders(selected: Collection<Gender>): AppResult<Set<Gender>> {
        return if (selected.isEmpty()) {
            AppResult.Failure(UiError.Validation("Select who you'd like to meet."))
        } else {
            AppResult.Success(selected.toSet())
        }
    }

    fun validateBranch(raw: String): AppResult<String> {
        val cleaned = raw.trim()
        return when {
            cleaned.length < MIN_BRANCH_LENGTH ->
                AppResult.Failure(UiError.Validation("Select your branch."))
            cleaned.length > MAX_BRANCH_LENGTH ->
                AppResult.Failure(UiError.Validation("Branch name is too long."))
            else -> AppResult.Success(cleaned)
        }
    }

    fun validateGraduationYear(year: Int): AppResult<Int> {
        return if (year in MIN_GRAD_YEAR..MAX_GRAD_YEAR) {
            AppResult.Success(year)
        } else {
            AppResult.Failure(UiError.Validation("Select a valid graduation year."))
        }
    }

    fun validateBio(raw: String): AppResult<String> {
        val cleaned = raw.trim()
        return if (cleaned.length > MAX_BIO_LENGTH) {
            AppResult.Failure(UiError.Validation("Bio must be $MAX_BIO_LENGTH characters or fewer."))
        } else {
            AppResult.Success(cleaned)
        }
    }

    fun validateInterests(selected: Collection<String>): AppResult<List<String>> {
        val unique = selected.distinct()
        return when {
            unique.size < MIN_INTERESTS ->
                AppResult.Failure(UiError.Validation("Pick at least $MIN_INTERESTS interests."))
            unique.size > MAX_INTERESTS ->
                AppResult.Failure(UiError.Validation("Pick up to $MAX_INTERESTS interests."))
            else -> AppResult.Success(unique)
        }
    }

    fun validatePhotoCount(count: Int): AppResult<Int> = when {
        count < MIN_PHOTOS ->
            AppResult.Failure(UiError.Validation("Add at least $MIN_PHOTOS photos to finish your profile."))
        count > MAX_PHOTOS ->
            AppResult.Failure(UiError.Validation("You can add up to $MAX_PHOTOS photos."))
        else -> AppResult.Success(count)
    }

    fun validateOtpCode(raw: String): AppResult<String> {
        val cleaned = raw.trim()
        return if (cleaned.length == 6 && cleaned.all(Char::isDigit)) {
            AppResult.Success(cleaned)
        } else {
            AppResult.Failure(UiError.Validation("Enter the 6-digit verification code."))
        }
    }
}
