package my.resq.app.model

import scalikejdbc._
import java.time.LocalDateTime
import my.resq.app.util.Database

case class Report(
                   id: Long = 0,
                   generatedBy: Long,
                   generatedAt: LocalDateTime = LocalDateTime.now(),
                   content: String // JSON or summary text
                 ) extends Database

object Report extends Database:
  def initializeTable(): Unit = DB autoCommit { implicit session =>
    sql"""
      CREATE TABLE Reports (
        id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
        generatedBy BIGINT,
        generatedAt TIMESTAMP,
        content CLOB,
        FOREIGN KEY (generatedBy) REFERENCES Users(id)
      )
    """.execute.apply()
  }

  def create(report: Report): Boolean = DB localTx { implicit session =>
    sql"""
      INSERT INTO Reports (generatedBy, generatedAt, content)
      VALUES (${report.generatedBy}, ${report.generatedAt}, ${report.content})
    """.update.apply() > 0
  }

  def all(): List[Report] = DB readOnly { implicit session =>
    sql"SELECT * FROM Reports ORDER BY generatedAt DESC"
      .map(rs => Report(
        id = rs.long("id"),
        generatedBy = rs.long("generatedBy"),
        generatedAt = rs.localDateTime("generatedAt"),
        content = rs.string("content")
      )).list.apply()
  }