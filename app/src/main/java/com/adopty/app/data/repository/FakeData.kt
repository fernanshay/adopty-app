package com.adopty.app.data.repository

import androidx.annotation.DrawableRes
import com.adopty.app.BuildConfig
import com.adopty.app.R
import com.adopty.app.domain.model.ActivityLevel
import com.adopty.app.domain.model.Compatibility
import com.adopty.app.domain.model.Conversation
import com.adopty.app.domain.model.Message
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
import java.time.Instant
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

    /** Tres conversaciones de ejemplo para la pestaña Mensajes (el backend no tiene mensajería). */
    val conversations: List<SeedConversation>
        get() = Instant.now().let { now ->
            fun at(minutesAgo: Long) = now.minusSeconds(minutesAgo * 60)
            fun msg(id: Long, text: String, mine: Boolean, minutesAgo: Long) = Message(id, text, mine, at(minutesAgo))
            listOf(
                SeedConversation(
                    Conversation(1, huellitas.name, true, CANELA_ID, "Canela", "Claro, esta semana tenemos visitas el sábado.", at(12), 2),
                    listOf(
                        msg(1, "¡Hola! Me encantó Canela. ¿Sigue disponible para adopción?", true, 60 * 26),
                        msg(2, "¡Hola! Sí, Canela sigue disponible.", false, 60 * 25),
                        msg(3, "Claro, esta semana tenemos visitas el sábado.", false, 12),
                    ),
                ),
                SeedConversation(
                    Conversation(2, patitas.name, true, ROCKY_ID, "Rocky", "Gracias por tu interés en Rocky.", at(60 * 30), 0),
                    listOf(
                        msg(4, "¿Es posible coordinar una visita para conocer a Rocky?", true, 60 * 31),
                        msg(5, "Gracias por tu interés en Rocky.", false, 60 * 30),
                    ),
                ),
                SeedConversation(
                    Conversation(3, patitas.name, true, LUNA_ID, "Luna", "Luna ya fue evaluada por la veterinaria.", at(60 * 24 * 6), 1),
                    listOf(
                        msg(6, "Luna ya fue evaluada por la veterinaria.", false, 60 * 24 * 6),
                    ),
                ),
            )
        }

    /** Compatibilidad de ejemplo con la forma real del backend: puntaje, motivo y recomendación. */
    val compatibility: Map<Long, Compatibility> = mapOf(
        CANELA_ID to Compatibility(
            score = 96,
            reason = "Vives en departamento con paseos diarios cubiertos y Canela es tranquila, sociable y buena con niños.",
            recommendation = "Pasea a Canela dos veces al día y preséntale tu hogar con calma durante la primera semana.",
        ),
        BUDDY_ID to Compatibility(
            score = 72,
            reason = "Buddy tiene mucha energía y pasarías varias horas fuera de casa, pero se lleva bien con otras mascotas.",
            recommendation = "Planea paseos largos por la mañana y juguetes para que no se aburra cuando estés fuera.",
        ),
        ROCKY_ID to Compatibility(
            score = 94,
            reason = "Rocky es tranquilo, se adapta a espacios pequeños y coincide con tu tiempo disponible.",
            recommendation = "Un paseo diario y una rutina estable son suficientes para que esté feliz.",
        ),
        LUNA_ID to Compatibility(
            score = 88,
            reason = "Luna es cariñosa y de energía media, ideal para tu estilo de vida.",
            recommendation = "Dedícale tiempo de juego al volver a casa y ofrécele un rincón propio.",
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

    /**
     * Publicaciones del feed, de la más reciente a la más antigua. Rocky no aparece: está adoptado y,
     * como en el backend, su publicación se cerró al aprobar la adopción.
     */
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
    )
}
