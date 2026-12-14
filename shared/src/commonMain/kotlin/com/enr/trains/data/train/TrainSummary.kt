package com.enr.trains.data.train

data class TrainSummary(
    val id: Long,
    val trainNumber: String,
    val classId: Long,
    val classArName: String,
    val originStationName: String,
    val destinationStationName: String,
    val departureMinute: Int,
    val arrivalMinute: Int,
    val stopCount: Int,
    val info: String,
    val runsOnFridays: Boolean,
    val runsOnHolidays: Boolean,
    val onlyFridaysHolidays: Boolean,
)
