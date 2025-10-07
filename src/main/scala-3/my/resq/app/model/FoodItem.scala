package my.resq.app.model

import scalikejdbc.*
import upickle.default.write
import java.time.{LocalDate, LocalDateTime}
import scala.util.Try

class FoodItem(
                _id: Long,
                _name: String,
                _itemType: String = "Food",
                _weight: Double,
                _location: String,
                _expiryDate: Option[LocalDate],
                _donor: User,
                _isClaimed: Boolean = false,
                _createdAt: LocalDateTime = LocalDateTime.now(),
                var nutritionInfo: Option[NutritionInfo],
                _imagePath: Option[String] = None
              ) extends Item(
  _id,
  _name,
  _itemType,
  _weight,
  _location,
  _expiryDate,
  _donor,
  _isClaimed,
  _createdAt,
  _imagePath
):

  def getNutritionInfo: String = nutritionInfo.map(_.toString).getOrElse("N/A")

  def insert(): Try[Int] =
    Try {
      DB autoCommit { implicit session =>
        val nutritionStr = nutritionInfo.map(write(_))
        sql"""
          INSERT INTO Items (
            name, itemType, weight, location, expiryDate,
            donorId, isClaimed, createdAt, nutritionJson, imagePath
          )
          VALUES (
            $name, $itemType, $weight, $location,
            $expiryDate, ${donor.id}, $isClaimed,
            $createdAt, $nutritionStr, $imagePath
          )
        """.update.apply()
      }
    }

  def update(): Try[Int] =
    Try {
      DB autoCommit { implicit session =>
        val nutritionStr = nutritionInfo.map(write(_))
        sql"""
          UPDATE Items SET
            name = $name,
            itemType = $itemType,
            weight = $weight,
            location = $location,
            expiryDate = $expiryDate,
            donorId = ${donor.id},
            nutritionJson = $nutritionStr,
            isClaimed = $isClaimed,
            imagePath = $imagePath
          WHERE id = $id
        """.update.apply()
      }
    }