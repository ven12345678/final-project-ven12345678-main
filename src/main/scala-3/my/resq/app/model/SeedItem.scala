package my.resq.app.model

import scalikejdbc.*
import java.time.{LocalDate, LocalDateTime}
import scala.util.Try

class SeedItem(
                _id: Long,
                _name: String,
                _itemType: String = "Seeds",
                _weight: Double,
                _location: String,
                _expiryDate: Option[LocalDate],
                _donor: User,
                _isClaimed: Boolean = false,
                _createdAt: LocalDateTime = LocalDateTime.now(),
                var plantingInstructions: Option[String],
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
  def getInstructions: String = plantingInstructions.getOrElse("N/A")

  def insert(): Try[Int] =
    Try {
      DB autoCommit { implicit session =>
        sql"""
            INSERT INTO Items (
              name, itemType, weight, location, expiryDate,
              donorId, isClaimed, createdAt, instructions, imagePath
            )
            VALUES (
              $name, $itemType, $weight, $location,
              $expiryDate, ${donor.id}, $isClaimed,
              $createdAt, $plantingInstructions, $imagePath
            )
          """.update.apply()
      }
    }

  def update(): Try[Int] =
    Try {
      DB autoCommit { implicit session =>
        sql"""
            UPDATE Items SET
              name = $name,
              itemType = $itemType,
              weight = $weight,
              location = $location,
              expiryDate = $expiryDate,
              donorId = ${donor.id},
              instructions = $plantingInstructions,
              isClaimed = $isClaimed,
              imagePath = $imagePath
            WHERE id = $id
          """.update.apply()
      }
    }