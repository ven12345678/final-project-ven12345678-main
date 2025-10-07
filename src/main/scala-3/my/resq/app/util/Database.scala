package my.resq.app.util

import scalikejdbc.*
import my.resq.app.model.{ClaimRecord, DonationRecord, Item, User, Report}
import scala.util.{Try, Failure, Success}

trait Database:
  val derbyDriver = "org.apache.derby.jdbc.EmbeddedDriver"
  val dbURL = "jdbc:derby:resqdb;create=true"

  // Register Derby driver and set up connection
  Class.forName(derbyDriver)
  ConnectionPool.singleton(dbURL, "user", "pass")

  // Provide implicit session
  given AutoSession = AutoSession

  GlobalSettings.loggingSQLAndTime = new LoggingSQLAndTimeSettings(
    enabled = true,
    logLevel = "debug"
  )

object Database extends Database:

  def init(): Unit =
    Seq(
      ("USERS", () => User.initializeTable()),
      ("ITEMS", () => Item.initializeTable()),
      ("CLAIMS", () => ClaimRecord.initializeTable()),
      ("DONATIONS", () => DonationRecord.initializeTable()),
      ("REPORTS", () => Report.initializeTable())
    ).foreach { (name, initFunc) =>
      if !isTableInitialized(name) then
        Try(initFunc()) match
          case Success(_) => println(s"[DB] Initialized $name table")
          case Failure(ex) => println(s"[DB ERROR] Failed to initialize $name table: ${ex.getMessage}")
    }

  private def isTableInitialized(tableName: String): Boolean =
    DB readOnly { implicit session =>
      val result = sql"""
        SELECT TABLENAME FROM SYS.SYSTABLES WHERE TABLENAME = ${tableName.toUpperCase}
      """.map(_.string(1)).single.apply()
      result.isDefined
    }
  
  def getAllEntities[T](allFunc: () => Seq[T]): Seq[T] = allFunc()

  def getUserClaims(userId: Long): Seq[ClaimRecord] =
    ClaimRecord.findByUser(userId)
