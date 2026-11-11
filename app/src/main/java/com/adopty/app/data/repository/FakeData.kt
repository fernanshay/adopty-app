package com.adopty.app.data.repository

import androidx.annotation.DrawableRes
import com.adopty.app.BuildConfig
import com.adopty.app.R
import com.adopty.app.domain.model.ActivityLevel
import com.adopty.app.domain.model.Compatibility
import com.adopty.app.domain.model.CompatibilityCategory
import com.adopty.app.domain.model.CompatibilityItem
import com.adopty.app.domain.model.FeedPost
import com.adopty.app.domain.model.Gender
import com.adopty.app.domain.model.HousingType
import com.adopty.app.domain.model.Pet
import com.adopty.app.domain.model.PetSize
import com.adopty.app.domain.model.PetStatus
import com.adopty.app.domain.model.PostAuthor
import com.adopty.app.domain.model.PostPet
import com.adopty.app.domain.model.PostType
import com.adopty.app.domain.model.ReportType
import com.adopty.app.domain.model.Shelter
import com.adopty.app.domain.model.Specie
import java.time.LocalDateTime

/**
 * Datos de ejemplo tomados del prototipo de Figma (Canela, Pelusa, Buddy, Rocky) más dos extra
 * para que el feed tenga más de una página. Simulan respuestas del backend, por eso los textos
 * están aquí y no en strings.xml. Las fotos de Canela y Pelusa vienen del Figma (res/drawable-nodpi);
 * las demás mascotas no tienen foto en el prototipo y muestran el marcador de posición.
 */
object FakeData {
    // Coil 3 solo acepta android.resource con el id numérico, no con el nombre del recurso.
    private fun photo(@DrawableRes id: Int) = "android.resource://${BuildConfig.APPLICATION_ID}/$id"

    const val CANELA_ID = 1L
    const val BUDDY_ID = 2L
    const val ROCKY_ID = 3L
    const val LUNA_ID = 4L

    val huellitas = Shelter(
        id = 3, name = "Albergue Huellitas de Amor", district = "Miraflores, Lima",
        verified = true, lat = -12.1211, lng = -77.0297,
    )
    private val patitas = Shelter(
        id = 5, name = "Refugio Patitas Felices", district = "San Borja, Lima",
        verified = true, lat = -12.1009, lng = -76.9989,
    )

    val pets: List<Pet> = listOf(
        Pet(
            id = CANELA_ID, name = "Canela", specie = Specie.DOG, breed = "Mestiza (Golden Retriever mix)",
            ageYears = 2, weightKg = 14.0, gender = Gender.FEMALE, status = PetStatus.AVAILABLE,
            energyLevel = ActivityLevel.MEDIUM,
            description = "Canela es una perrita super cariñosa y tranquila. Le encantan los paseos por el " +
                "Malecón de Miraflores y se lleva excelente con niños y otros perritos. Cuenta con vacunas " +
                "completas y esterilización al día. 🐾",
            vaccinated = true, sterilized = true, goodWithChildren = true, goodWithOtherPets = true,
            idealHousing = HousingType.APARTMENT, healthCondition = null, photoUrls = listOf(photo(R.drawable.fake_canela)),
            size = PetSize.MEDIUM, district = "Miraflores, Lima", shelter = huellitas,
        ),
        Pet(
            id = BUDDY_ID, name = "Buddy", specie = Specie.DOG, breed = "Labrador mix",
            ageYears = 3, weightKg = 22.0, gender = Gender.MALE, status = PetStatus.AVAILABLE,
            energyLevel = ActivityLevel.HIGH,
            description = "Buddy es enérgico y muy leal. Ya fue evaluado por el veterinario y está listo para un hogar activo.",
            vaccinated = true, sterilized = true, goodWithChildren = true, goodWithOtherPets = false,
            idealHousing = HousingType.HOUSE_WITH_GARDEN, healthCondition = null, photoUrls = emptyList(),
            size = PetSize.LARGE, district = "Miraflores, Lima", shelter = huellitas,
        ),
        Pet(
            id = ROCKY_ID, name = "Rocky", specie = Specie.DOG, breed = "Schnauzer mix",
            ageYears = 5, weightKg = 9.0, gender = Gender.MALE, status = PetStatus.ADOPTED,
            energyLevel = ActivityLevel.LOW,
            description = "Rocky es tranquilo y dormilón. Ideal para departamento.",
            vaccinated = true, sterilized = true, goodWithChildren = true, goodWithOtherPets = true,
            idealHousing = HousingType.APARTMENT, healthCondition = null, photoUrls = emptyList(),
            size = PetSize.SMALL, district = "San Borja, Lima", shelter = patitas,
        ),
        Pet(
            id = LUNA_ID, name = "Luna", specie = Specie.CAT, breed = "Mestiza",
            ageYears = 1, weightKg = 3.5, gender = Gender.FEMALE, status = PetStatus.AVAILABLE,
            energyLevel = ActivityLevel.MEDIUM,
            description = "Luna es curiosa y muy limpia. Busca un hogar con mallas en las ventanas.",
            vaccinated = true, sterilized = false, goodWithChildren = true, goodWithOtherPets = true,
            idealHousing = HousingType.APARTMENT, healthCondition = null, photoUrls = emptyList(),
            size = PetSize.SMALL, district = "San Borja, Lima", shelter = patitas,
        ),
    )

    /** Desglose de la tarjeta de compatibilidad del Figma (nodo 71:2). */
    val compatibility: Map<Long, Compatibility> = mapOf(
        CANELA_ID to compatibility(30, 28, 25, 13),
        BUDDY_ID to compatibility(18, 24, 20, 10),
        ROCKY_ID to compatibility(30, 30, 22, 12),
        LUNA_ID to compatibility(28, 26, 23, 11),
    )

    private fun compatibility(housing: Int, family: Int, time: Int, prefs: Int) = Compatibility(
        score = housing + family + time + prefs,
        maxScore = 100,
        summary = "Según tu estilo de vida y hogar",
        items = listOf(
            CompatibilityItem(CompatibilityCategory.HOUSING, "Vivienda y espacio", housing, 30,
                "Departamento con paseos diarios cubiertos."),
            CompatibilityItem(CompatibilityCategory.FAMILY, "Convivencia familiar", family, 30,
                "Excelente con niños y amigable con otros perros."),
            CompatibilityItem(CompatibilityCategory.TIME, "Energía y tiempo disponible", time, 25,
                "Coincide con tus 4h fuera de casa."),
            CompatibilityItem(CompatibilityCategory.PREFERENCES, "Preferencias de adopción", prefs, 15,
                "Tamaño mediano y pelaje corto-medio deseado."),
        ),
    )

    private fun shelterAuthor(shelter: Shelter) =
        PostAuthor(id = shelter.id, name = shelter.name, avatarUrl = null, verified = shelter.verified)

    private fun adoptionPost(id: Long, pet: Pet, hoursAgo: Long, tags: List<String>, hashtags: List<String>,
                             likes: Int, comments: Int) = FeedPost(
        id = id, type = PostType.ADOPTION, author = shelterAuthor(pet.shelter!!),
        pet = PostPet(pet.id, pet.name, pet.specie, pet.breed, pet.ageYears, pet.photoUrls),
        district = pet.district.orEmpty(), createdAt = LocalDateTime.now().minusHours(hoursAgo),
        description = pet.description, tags = tags, hashtags = hashtags,
        compatibilityScore = compatibility[pet.id]?.score, aiBadge = null, lastSeenText = null, reportType = null,
        likeCount = likes, commentCount = comments, likedByMe = false, savedByMe = false,
    )

    /** Publicaciones del feed, de la más reciente a la más antigua. */
    val posts: List<FeedPost> = listOf(
        adoptionPost(101, pets[0], 2, listOf("Esterilizada", "Vacunas completas"),
            listOf("AdoptaNoCompres", "Mestiza", "Miraflores"), likes = 48, comments = 12),
        FeedPost(
            id = 201, type = PostType.REPORT,
            author = PostAuthor(id = 9, name = "Pelusa", avatarUrl = null, verified = false),
            pet = PostPet(null, "Pelusa", Specie.CAT, "Siamés mix", null, listOf(photo(R.drawable.fake_pelusa))),
            district = "Surco, Lima", createdAt = LocalDateTime.now().minusHours(3),
            description = "Gato siamés mix avistado merodeando por el parque con collar celeste. Parece " +
                "desorientado pero en buen estado de salud.",
            tags = listOf("Collar celeste", "Siamés mix"), hashtags = listOf("GatoPerdido", "Surco", "LomaAmarilla"),
            compatibilityScore = null, aiBadge = "Con collar detectado",
            lastSeenText = "Avistado cerca al Parque Loma Amarilla", reportType = ReportType.FOUND,
            likeCount = 29, commentCount = 6, likedByMe = false, savedByMe = false,
        ),
        adoptionPost(102, pets[1], 8, listOf("Esterilizado", "Vacunas completas"),
            listOf("AdoptaNoCompres", "Labrador"), likes = 35, comments = 4),
        FeedPost(
            id = 202, type = PostType.REPORT,
            author = PostAuthor(id = 12, name = "Daniela Ríos", avatarUrl = null, verified = false),
            pet = PostPet(null, "Toby", Specie.DOG, "Beagle", 4, emptyList()),
            district = "San Isidro, Lima", createdAt = LocalDateTime.now().minusHours(20),
            description = "Toby se perdió el domingo en la tarde. Responde a su nombre y tiene una mancha en el ojo izquierdo.",
            tags = listOf("Collar rojo", "Beagle"), hashtags = listOf("Perdido", "SanIsidro"),
            compatibilityScore = null, aiBadge = null,
            lastSeenText = "Visto por última vez en el Parque El Olivar", reportType = ReportType.LOST,
            likeCount = 52, commentCount = 18, likedByMe = false, savedByMe = false,
        ),
        adoptionPost(103, pets[3], 30, listOf("Vacunas completas"),
            listOf("AdoptaNoCompres", "Gatos"), likes = 21, comments = 3),
        adoptionPost(104, pets[2], 48, listOf("Esterilizado", "Vacunas completas"),
            listOf("Schnauzer"), likes = 17, comments = 2),
    )
}
