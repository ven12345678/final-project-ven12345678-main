package my.resq.app.model

import scalikejdbc._
import java.time.LocalDateTime
import my.resq.app.util.Database

case class ClaimRecord(
                  id: Long = 0,
                  item: Item,
                  recipient: User,
                  donor: User,
                  claimedAt: LocalDateTime = LocalDateTime.now(),
                  status: String = "Claimed"
                ) extends Database

object ClaimRecord extends Database:
  def initializeTable(): Unit = DB autoCommit { implicit session =>
    sql"""
      CREATE TABLE Claims (
        id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
        itemId BIGINT,
        donorId BIGINT,
        recipientId BIGINT,
        claimedAt TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
        status VARCHAR(255) DEFAULT 'Claimed',
        FOREIGN KEY (itemId) REFERENCES ITEMS(id),
        FOREIGN KEY (donorId) REFERENCES USERS(id),
        FOREIGN KEY (recipientId) REFERENCES USERS(id)
      )
    """.execute.apply()
  }

  def create(claim: ClaimRecord): Boolean = DB localTx { implicit session =>
    sql"""
      INSERT INTO Claims (itemId, recipientId, donorId, claimedAt, status)
      VALUES (
        ${claim.item.id},
        ${claim.recipient.id},
        ${claim.donor.id},
        ${claim.claimedAt},
        ${claim.status}
      )
    """.update.apply() > 0
  }

  def deleteByItemId(itemId: Long): Boolean = DB.localTx { implicit session =>
    sql"DELETE FROM Claims WHERE itemId = $itemId".update.apply() > 0
  }

  def findByUser(userId: Long): List[ClaimRecord] = DB.readOnly { implicit session =>
    sql"""
      SELECT
        c.id AS claim_id,
        c.claimedAt,
        c.status,
        i.*,
        r.id AS recipient_id, r.user_name AS recipient_name,
        d.id AS donor_id, d.user_name AS donor_name
      FROM CLAIMS c
      JOIN ITEMS i ON c.itemId = i.id
      JOIN USERS r ON c.recipientId = r.id
      JOIN USERS d ON c.donorId = d.id
      WHERE c.recipientId = $userId
      ORDER BY c.claimedAt DESC
    """.map { rs =>
      val item = Item.fromResultSet(rs)

      val recipient = new User(
        rs.long("recipient_id"),
        rs.string("recipient_name"),
        "", // password
        User.UserRole.User // role
      )

      val donor = new User(
        rs.long("donor_id"),
        rs.string("donor_name"),
        "", // password
        User.UserRole.User // role
      )

      ClaimRecord(
        id = rs.long("claim_id"),
        item = item,
        recipient = recipient,
        donor = donor,
        claimedAt = rs.localDateTime("claimedAt"),
        status = rs.string("status")
      )
    }.list.apply()
  }


  def all(): List[ClaimRecord] = DB readOnly { implicit session =>
    sql"SELECT * FROM Claims ORDER BY claimedAt DESC"
      .map { rs =>
        val item = Item.findById(rs.long("itemId")).getOrElse(throw new Exception("Item not found"))
        val recipient = User.findById(rs.long("recipientId")).getOrElse(throw new Exception("Recipient not found"))
        val donor = User.findById(rs.long("donorId")).getOrElse(throw new Exception("Donor not found"))
        ClaimRecord(
          id = rs.long("id"),
          item = item,
          recipient = recipient,
          donor = donor,
          claimedAt = rs.localDateTime("claimedAt"),
          status = rs.string("status")
        )
      }.list.apply()
  }