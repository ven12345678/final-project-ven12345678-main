package my.resq.app.model

import scalikejdbc._
import java.time.{LocalDate, LocalDateTime}
import upickle.default.read
import scala.util.{Try, Failure}
import scalafx.beans.property.*
import my.resq.app.util.Database

abstract class Item(
                     val id: Long,
                     var name: String,
                     var itemType: String,
                     var weight: Double,
                     var location: String,
                     var expiryDate: Option[LocalDate],
                     val donor: User,
                     var isClaimed: Boolean,
                     var createdAt: LocalDateTime,
                     var imagePath: Option[String]
                   ) extends Database:

  // JavaFX properties
  def idProperty: LongProperty = new LongProperty(this, "id", id)
  def nameProperty: StringProperty = new StringProperty(name)
  def itemTypeProperty: StringProperty = new StringProperty(itemType)
  def weightProperty: DoubleProperty = new DoubleProperty(this, "weight", weight)
  def locationProperty: StringProperty = new StringProperty(location)
  def expiryDateProperty: StringProperty = new StringProperty(expiryDate.map(_.toString).getOrElse(""))
  def donorIdProperty: LongProperty = new LongProperty(this, "donorId", donor.id)
  def isClaimedProperty: BooleanProperty = new BooleanProperty(this, "isClaimed", isClaimed)
  def createdAtProperty: StringProperty = new StringProperty(createdAt.toString)
  def imagePathProperty: StringProperty = new StringProperty(imagePath.getOrElse(""))

  def save(): Try[Int] =
    if !isExist then
      insert()
    else
      update()

  def insert(): Try[Int]

  def update(): Try[Int]

  def delete(): Try[Int] =
    if isExist then
      Try(DB autoCommit { implicit session =>
        sql"DELETE FROM Items WHERE id = ${id}".update.apply()
      })
    else
      Failure(new Exception("Item does not exist in database"))

  def isExist: Boolean =
    (DB readOnly { implicit session: DBSession =>
      sql"SELECT id FROM Items WHERE id = ${id}"
        .map(_.long("id")).single.apply()
    }).isDefined

  def updateImagePath(path: String): Try[Int] =
    Try {
      DB autoCommit { implicit session =>
        sql"UPDATE Items SET imagePath = $path WHERE id = $id".update.apply()
      }
    }

object Item extends Database:
  def initializeTable(): Unit = DB autoCommit { implicit session =>
    sql"""
      CREATE TABLE Items (
        id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
        name VARCHAR(100),
        itemType VARCHAR(50),
        weight DOUBLE,
        location VARCHAR(100),
        expiryDate DATE,
        donorId BIGINT REFERENCES Users(id)
        nutritionJson VARCHAR(500),
        instructions VARCHAR(500),
        isClaimed BOOLEAN,
        createdAt TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
        imagePath VARCHAR(255)
      )
    """.execute.apply()
  }

  def all(): List[Item] = DB readOnly { implicit session =>
    sql"SELECT * FROM Items ORDER BY createdAt DESC"
      .map(fromResultSet).list.apply()
  }

  def findById(id: Long): Option[Item] = DB readOnly { implicit session =>
    sql"SELECT * FROM Items WHERE id = $id"
      .map(fromResultSet).single.apply()
  }

  def findByDonor(donorId: Long): List[Item] = DB readOnly { implicit session =>
    sql"""
        SELECT * FROM Items
        WHERE donorId = $donorId
        ORDER BY createdAt DESC
      """.map(fromResultSet).list.apply()
  }

  def deleteByItemId(itemId: Long): Boolean = DB localTx { implicit session =>
    sql"DELETE FROM Items WHERE id = $itemId".update.apply() > 0
  }

  def markClaimed(itemId: Long): Boolean = DB localTx { implicit session =>
    sql"UPDATE Items SET isClaimed = true WHERE id = $itemId".update.apply() > 0
  }

  def findLatestByDonor(donorId: Long): Option[Item] = DB readOnly { implicit session =>
    sql"""
        SELECT * FROM Items
        WHERE donorId = $donorId
        ORDER BY id DESC
        FETCH FIRST ROW ONLY
      """.map(fromResultSet).single.apply()
  }

  def fromResultSet(rs: WrappedResultSet): Item =
    val itemType = rs.string("itemType")
    val nutritionJson = rs.stringOpt("nutritionJson")
    val nutrition = nutritionJson.flatMap(s => scala.util.Try(read[NutritionInfo](s)).toOption)
    val imagePath = rs.stringOpt("imagePath")
    val donorId = rs.long("donorId")
    val donor = User.findById(donorId).getOrElse(
      throw new RuntimeException(s"User with id=$donorId not found")
    )

    itemType match
      case "Food" =>
        new FoodItem(
          _id = rs.long("id"),
          _name = rs.string("name"),
          _weight = rs.double("weight"),
          _location = rs.string("location"),
          _expiryDate = rs.dateOpt("expiryDate").map(_.toLocalDate),
          _donor = donor,
          _isClaimed = rs.boolean("isClaimed"),
          _createdAt = rs.localDateTime("createdAt"),
          nutritionInfo = nutrition,
          _imagePath = imagePath
        )
      case "Seeds" =>
        new SeedItem(
          _id = rs.long("id"),
          _name = rs.string("name"),
          _weight = rs.double("weight"),
          _location = rs.string("location"),
          _expiryDate = rs.dateOpt("expiryDate").map(_.toLocalDate),
          _donor = donor,
          _isClaimed = rs.boolean("isClaimed"),
          _createdAt = rs.localDateTime("createdAt"),
          plantingInstructions = rs.stringOpt("instructions"),
          _imagePath = imagePath
        )
      case _ =>
        throw new IllegalArgumentException(s"Unknown itemType: $itemType")