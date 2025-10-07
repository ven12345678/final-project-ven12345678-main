package my.resq.app.model

import scalikejdbc.*
import my.resq.app.util.Database
import scala.util.Try

class User(
            val id: Long,
            val userName: String,
            var password: String,
            var role: User.UserRole
          ) extends Database:

  /** Save (insert or update) user */
  def save(): Try[Int] =
    if (!isExist) then
      Try(DB autoCommit { implicit session =>
        sql"""
          insert into users (user_name, password, role)
          values (${userName}, ${password}, ${role.value})
        """.update.apply()
      })
    else
      Try(DB autoCommit { implicit session =>
        sql"""
          update users
          set user_name = ${userName},
              password   = ${password},
              role       = ${role.value}
          where id = ${id}
        """.update.apply()
      })

  /** Delete user */
  def delete(): Try[Int] =
    if (isExist) then
      Try(DB autoCommit { implicit session =>
        sql"delete from users where id = ${id}".update.apply()
      })
    else
      throw new Exception(s"User with id=$id does not exist")

  /** Check if user exists in DB */
  def isExist: Boolean =
    (DB readOnly { implicit session: DBSession =>
      sql"select * from users where id = ${id}"
        .map(_.long("id")).single.apply()
    }).isDefined

object User extends Database:

  enum UserRole(val value: String):
    case Admin extends UserRole("Admin")
    case User  extends UserRole("User")

  private def toRole(str: String): UserRole =
    UserRole.values.find(_.value == str)
      .getOrElse(throw new IllegalArgumentException(s"Invalid role: $str"))

  def initializeTable(): Unit =
    DB autoCommit { implicit session =>
      sql"""
        create table users (
          id bigint not null GENERATED ALWAYS AS IDENTITY (START WITH 1, INCREMENT BY 1),
          user_name varchar(255) not null unique,
          password varchar(255) not null,
          role varchar(50) not null default 'User'
        )
      """.execute.apply()
    }

  def create(userName: String, password: String, role: UserRole = UserRole.User): User =
    var generatedId: Long = -1
    DB autoCommit { implicit session =>
      generatedId = sql"""
        insert into users (user_name, password, role)
        values (${userName}, ${password}, ${role.value})
      """.updateAndReturnGeneratedKey.apply()
    }
    new User(generatedId, userName, password, role)

  def findById(id: Long): Option[User] =
    DB readOnly { implicit session =>
      sql"select * from users where id = $id"
        .map(rs => new User(
          rs.long("id"),
          rs.string("user_name"),
          rs.string("password"),
          toRole(rs.string("role"))
        )).single.apply()
    }

  def findByUsername(username: String): Option[User] =
    DB readOnly { implicit session =>
      sql"select * from users where user_name = $username"
        .map(rs => new User(
          rs.long("id"),
          rs.string("user_name"),
          rs.string("password"),
          toRole(rs.string("role"))
        )).single.apply()
    }

  def getAll(): List[User] =
    DB readOnly { implicit session =>
      sql"select * from users"
        .map(rs => new User(
          rs.long("id"),
          rs.string("user_name"),
          rs.string("password"),
          toRole(rs.string("role"))
        )).list.apply()
    }

  def createDefaultAdmin(): Unit =
    if findByUsername("admin").isEmpty then
      create("admin", "admin123", UserRole.Admin)
      println("Default admin created: username=admin, password=admin123")