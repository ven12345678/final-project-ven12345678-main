package my.resq.app.model

import scalikejdbc._
import java.time.LocalDateTime
import my.resq.app.util.Database

case class DonationRecord(
                     id: Long = 0,
                     item: Item,
                     donor: User,
                     donatedAt: LocalDateTime = LocalDateTime.now(),
                   ) extends Database

object DonationRecord extends Database:
  def initializeTable(): Unit = DB autoCommit { implicit session =>
    sql"""
      CREATE TABLE Donations (
        id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
        itemId BIGINT NOT NULL,
        donorId BIGINT NOT NULL,
        donatedAt TIMESTAMP NOT NULL,
        weight INT NOT NULL,
        itemType VARCHAR(50) NOT NULL,
        FOREIGN KEY (itemId) REFERENCES Items(id),
        FOREIGN KEY (donorId) REFERENCES Users(id)
      )
    """.execute.apply()
  }

  def create(donationRecord: DonationRecord): Boolean = DB localTx { implicit session =>
    sql"""
      INSERT INTO Donations (itemId, donorId, donatedAt, weight, itemType)
      VALUES (
        ${donationRecord.item.id},
        ${donationRecord.donor.id},
        ${donationRecord.donatedAt},
        ${donationRecord.item.weight},
        ${donationRecord.item.getClass.getSimpleName}
      )
    """.update.apply() > 0
  }

  def deleteByItemId(itemId: Long): Boolean = DB.localTx { implicit session =>
    sql"DELETE FROM Donations WHERE itemId = $itemId".update.apply() > 0
  }

  def findByUser(userId: Long): List[DonationRecord] = DB readOnly { implicit session =>
    sql"SELECT * FROM Donations WHERE donorId = $userId ORDER BY donatedAt DESC"
      .map(rs => {
        val item = Item.findById(rs.long("itemId")).getOrElse(throw new Exception("Item not found"))
        val user = User.findById(rs.long("donorId")).getOrElse(throw new Exception("User not found"))
        DonationRecord(
          id = rs.long("id"),
          item = item,
          donor = user,
          donatedAt = rs.localDateTime("donatedAt")
        )
      }).list.apply()
  }

  def all(): List[DonationRecord] = DB readOnly { implicit session =>
    sql"SELECT * FROM Donations ORDER BY donatedAt DESC"
      .map(rs => {
        val item = Item.findById(rs.long("itemId")).getOrElse(throw new Exception("Item not found"))
        val user = User.findById(rs.long("donorId")).getOrElse(throw new Exception("User not found"))
        DonationRecord(
          id = rs.long("id"),
          item = item,
          donor = user,
          donatedAt = rs.localDateTime("donatedAt")
        )
      }).list.apply()
  }
