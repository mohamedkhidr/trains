package com.enr.trains.data.station

data class Station(
    val id: Long,
    val arName: String,
    val arNormalized: String,
    val enName: String,
    val lat: Double,
    val lng: Double,
)
