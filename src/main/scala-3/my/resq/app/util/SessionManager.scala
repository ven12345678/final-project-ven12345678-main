package my.resq.app.util

import my.resq.app.model.User

object SessionManager:
  private var currentUser: Option[User] = None

  def login(user: User): Unit = {
    currentUser = Some(user)
    println(s"[Session] Logged in as: ${user.userName} (${user.role})")
  }

  def logout(): Unit = {
    println(s"[Session] Logged out: ${currentUser.map(_.userName).getOrElse("None")}")
    currentUser = None
  }

  def getCurrentUser: Option[User] = currentUser

  def isLoggedIn: Boolean = currentUser.isDefined

  def isAdmin: Boolean = currentUser.exists(_.role == User.UserRole.Admin)
