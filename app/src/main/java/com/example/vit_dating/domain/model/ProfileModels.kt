package com.example.vit_dating.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class Gender(val displayName: String, val dbValue: String) {
    WOMAN("Woman", "woman"),
    MAN("Man", "man"),
    NON_BINARY("Non-binary", "non_binary")
}

@Serializable
enum class DatingIntent(val displayName: String, val dbValue: String) {
    LONG_TERM("Long-term", "long_term"),
    OPEN_TO_SERIOUS("Open to serious", "open_to_serious"),
    CASUAL("Casual", "casual"),
    NEW_FRIENDS("New friends", "new_friends"),
    FIGURING_OUT("Still figuring it out", "figuring_out")
}

@Serializable
enum class ResidenceType(val displayName: String, val dbValue: String) {
    HOSTEL("Hostel", "hostel"),
    PG("PG / Flat", "pg"),
    DAY_SCHOLAR("Day Scholar", "day_scholar")
}

@Serializable
data class ProfilePrompt(
    val question: String,
    val answer: String
)

data class ProfilePhoto(
    val id: String,
    val uriOrPath: String,
    val sortOrder: Int,
    val isRemote: Boolean = false
)

data class InterestItem(
    val slug: String,
    val label: String,
    val category: String
)

data class UserProfile(
    val id: String,
    val displayName: String,
    val birthDateIso: String, // YYYY-MM-DD
    val gender: Gender,
    val campus: VitCampus,
    val branch: String,
    val graduationYear: Int,
    val residenceType: ResidenceType? = null,
    val bio: String = "",
    val intent: DatingIntent = DatingIntent.FIGURING_OUT,
    val prompts: List<ProfilePrompt> = emptyList(),
    val interests: List<String> = emptyList(),
    val photos: List<ProfilePhoto> = emptyList(),
    val isOnboardingComplete: Boolean = false,
    val isDiscoverable: Boolean = true,
    val isIncognito: Boolean = false,
    val preferredCampuses: Set<VitCampus> = VitCampus.entries.toSet(),
    val preferredGenders: Set<Gender> = Gender.entries.toSet(),
    val preferredMinAge: Int = 18,
    val preferredMaxAge: Int = 25,
    val preferredMinYear: Int = 2025,
    val preferredMaxYear: Int = 2032
)

object VitPuneCatalog {
    val branches: List<String> = listOf(
        "Computer Engineering",
        "Information Technology",
        "AI & Data Science",
        "AI & Machine Learning",
        "CS (AI & ML)",
        "CS (Software Engg)",
        "CS (Data Science)",
        "Electronics & Telecom",
        "Instrumentation & Control",
        "Mechanical Engineering",
        "Chemical Engineering",
        "Civil Engineering"
    )

    val graduationYears: List<Int> = (2026..2031).toList()

    val promptQuestions: List<String> = listOf(
        "My ideal evening around Bibwewadi / FC Road",
        "A VIT fest memory I'll never forget",
        "My go-to spot near campus after lectures",
        "Two truths and a lie",
        "You should swipe right if",
        "The most controversial tech opinion I hold"
    )

    val interests: List<InterestItem> = listOf(
        InterestItem("fc_road_cafes", "FC Road Cafes", "Campus"),
        InterestItem("sinhagad_treks", "Sinhagad Treks", "Outdoors"),
        InterestItem("hackathons", "Hackathons", "Tech"),
        InterestItem("badminton", "Badminton", "Sports"),
        InterestItem("football", "Football", "Sports"),
        InterestItem("photography", "Photography", "Creative"),
        InterestItem("indie_music", "Indie Music", "Culture"),
        InterestItem("cinema", "Cinema", "Culture"),
        InterestItem("f1", "Formula 1", "Sports"),
        InterestItem("coffee", "Specialty Coffee", "Food"),
        InterestItem("gym", "Gym & Lifting", "Wellness"),
        InterestItem("running", "Morning Runs", "Wellness"),
        InterestItem("books", "Reading", "Culture"),
        InterestItem("gaming", "Gaming", "Tech"),
        InterestItem("dance", "Dance", "Creative"),
        InterestItem("street_food", "Pune Street Food", "Food"),
        InterestItem("design", "UI & Design", "Creative"),
        InterestItem("travel", "Weekend Trips", "Outdoors")
    )
}
