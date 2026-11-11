package com.adopty.app.domain.model

// Enums alineados con el backend real (ver docs/api-contract.md → "Diferencias transversales").
// Los nombres coinciden con los del backend para que los mappers del S2 sean directos.

enum class Specie { DOG, CAT }

enum class Gender { MALE, FEMALE }

/** El backend no tiene estado "en proceso" (spec 02, PET_CA06). */
enum class PetStatus { AVAILABLE, ADOPTED }

/** Nivel de actividad del usuario y nivel de energía de la mascota (`energyLevel`). */
enum class ActivityLevel { LOW, MEDIUM, HIGH }

enum class HousingType { APARTMENT, HOUSE, HOUSE_WITH_GARDEN, FARM, SHELTER, OTHER }

/** Tipo de reporte del backend. "Avistado" del Figma se muestra como FOUND (spec 01, Decisiones). */
enum class ReportType { LOST, FOUND }

/** Tamaño de la mascota. **Solo Fake**: el backend aún no lo tiene, por eso en [Pet] es opcional. */
enum class PetSize { SMALL, MEDIUM, LARGE }
