package com.example.abyte

import java.net.URI
import java.time.LocalDate

val types = listOf("Job", "Internship", "COOP", "Graduate Program")
val statuses = listOf("Saved", "Applied", "Interview", "Accepted", "Rejected")
val profileFields = listOf("Experience", "Education", "Certifications", "Skills", "Projects", "LinkedIn", "GitHub")

data class Application(
    val id: String = "",
    val companyName: String = "",
    val positionTitle: String = "",
    val applicationType: String = "Job",
    val status: String = "Saved",
    val applicationDate: String = LocalDate.now().toString(),
    val deadline: String = "",
    val notes: String = "",
    val opportunityUrl: String = "",
    val isFavorite: Boolean = false,
) {
    fun validationError(): String? = when {
        companyName.isBlank() || companyName.length > 120 -> "Enter a company name of up to 120 characters."
        positionTitle.isBlank() || positionTitle.length > 120 -> "Enter a position title of up to 120 characters."
        applicationType !in types || status !in statuses -> "Choose a valid type and status."
        date(applicationDate) == null -> "Enter a valid application date in YYYY-MM-DD format."
        deadline.isNotEmpty() && date(deadline) == null -> "Enter a valid deadline in YYYY-MM-DD format."
        notes.length > 4000 -> "Keep notes under 4,000 characters."
        opportunityUrl.isNotEmpty() && !validUrl(opportunityUrl) -> "Enter a valid HTTPS or HTTP link."
        else -> null
    }
}

fun date(value: String): LocalDate? =
    if (value.length == 10) runCatching { LocalDate.parse(value) }.getOrNull() else null

fun validUrl(value: String): Boolean = value.length <= 1000 && runCatching {
    val uri = URI(value)
    uri.scheme?.lowercase() in listOf("https", "http") && !uri.host.isNullOrBlank()
}.getOrDefault(false)

data class Profile(
    val name: String = "",
    val theme: String = "System",
    val portfolio: Map<String, String> = emptyMap(),
    val xp: Long = 0,
    val avatar: String = "person",
)

data class Opportunity(
    val id: String,
    val company: String,
    val title: String,
    val type: String,
    val deadline: String,
    val featured: Boolean = false,
    val description: String = "",
) {

    fun application() = Application(id = "catalog-$id", companyName = company, positionTitle = title,
        applicationType = type, deadline = deadline, notes = description)
}

val catalog = emptyList<Opportunity>()

val avatarOptions = listOf("person" to "Classic", "cat" to "Cat", "heart" to "Heart", "gem" to "Gem")
