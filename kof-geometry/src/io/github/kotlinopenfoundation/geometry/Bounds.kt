package io.github.kotlinopenfoundation.geometry

/**
 * A rectangular region defined by the position of its upper-left corner and its dimensions.
 *
 * @property x The x-coordinate of the upper-left corner.
 * @property y The y-coordinate of the upper-left corner.
 * @property width The width of the rectangle.
 * @property height The height of the rectangle.
 */
data class Bounds(
  val x: Int,
  val y: Int,
  val width: Int,
  val height: Int
)
