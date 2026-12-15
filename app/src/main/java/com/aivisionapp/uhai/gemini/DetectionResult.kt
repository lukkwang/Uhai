package com.aivisionapp.uhai.gemini

data class BoundingBox2D(
    val top: Int,
    val left: Int,
    val bottom: Int,
    val right: Int
)

data class AnimalDetectionItem(
    val species: String,
    val breed: String,
    val count: Int,
    val confidence: Double,
    val box2dList: List<BoundingBox2D>
)

data class AnimalDetectionResult(
    val detections: List<AnimalDetectionItem>
)
