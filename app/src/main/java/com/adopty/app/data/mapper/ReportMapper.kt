package com.adopty.app.data.mapper

import com.adopty.app.data.remote.dto.ReportRequestDto
import com.adopty.app.domain.model.NewReport

fun NewReport.toDto() = ReportRequestDto(
    title = title,
    description = description,
    location = location,
    latitude = point.latitude,
    longitude = point.longitude,
    type = type.name,
)
