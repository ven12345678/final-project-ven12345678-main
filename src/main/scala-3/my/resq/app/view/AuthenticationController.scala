package my.resq.app.view

import javafx.fxml.FXML
import javafx.scene.media.{Media, MediaPlayer, MediaView}
import java.net.URL
import javafx.scene.control.{Label, PasswordField, TextField}
import javafx.scene.layout.{AnchorPane, GridPane}
import my.resq.app.MainApp
import my.resq.app.model.User
import my.resq.app.util.SessionManager

@FXML
class AuthenticationController():

  // MediaView and root
  @FXML private var mediaView: MediaView = _
  @FXML private var rootPane: AnchorPane = _

  // Login View Elements
  @FXML private var loginView: GridPane = _
  @FXML private var loginUsernameField: TextField = _
  @FXML private var loginPasswordField: PasswordField = _
  @FXML private var loginErrorLabel: Label = _

  // Sign Up View Elements
  @FXML private var signUpView: GridPane = _
  @FXML private var signUpUsernameField: TextField = _
  @FXML private var signUpPasswordField: PasswordField = _
  @FXML private var confirmPasswordField: PasswordField = _
  @FXML private var signUpErrorLabel: Label = _

  @FXML 
  def initialize(): Unit =
    bindMediaViewSizeToRoot()
    setupBackgroundVideo()
    showLoginView()

  private def bindMediaViewSizeToRoot(): Unit =
    mediaView.fitWidthProperty().bind(rootPane.widthProperty())
    mediaView.fitHeightProperty().bind(rootPane.heightProperty())

  private def setupBackgroundVideo(): Unit =
    try
      val videoUrl: URL = getClass.getResource("/videos/AuthenticationBackground.mp4")
      if videoUrl == null then
        println("Video file not found!")
        return

      val media = new Media(videoUrl.toURI.toString)
      val mediaPlayer = new MediaPlayer(media)
      mediaPlayer.setAutoPlay(true)
      mediaPlayer.setCycleCount(MediaPlayer.INDEFINITE)
      mediaView.setMediaPlayer(mediaPlayer)
    catch
      case e: Exception =>
        println("Failed to load background video: " + e.getMessage)

  @FXML 
  def handleLogin(): Unit =
    val username = loginUsernameField.getText.trim
    val password = loginPasswordField.getText.trim

    if username.isEmpty || password.isEmpty then
      loginErrorLabel.setText("Username and password are required")
      return

    User.findByUsername(username) match
      case Some(user) if user.password == password =>
        SessionManager.login(user)
        MainApp.showNavigationAndDashboardPage()
      case _ =>
        loginErrorLabel.setText("Invalid username or password")

  @FXML 
  def handleSignUp(): Unit =
    val username = signUpUsernameField.getText.trim
    val password = signUpPasswordField.getText.trim
    val confirmPassword = confirmPasswordField.getText.trim

    if username.isEmpty || password.isEmpty then
      signUpErrorLabel.setText("Username and password are required")
      return

    if password != confirmPassword then
      signUpErrorLabel.setText("Passwords do not match")
      return

    if User.findByUsername(username).isDefined then
      signUpErrorLabel.setText("Username already exists")
      return

    try
      val newUser = User.create(
        userName = username,
        password = password,
        role = User.UserRole.User
      )
      signUpErrorLabel.setText("Sign up successful!")
      clearSignUpFields()
      showLoginView()
    catch
      case e: Exception =>
        signUpErrorLabel.setText("Error creating account: " + e.getMessage)

  @FXML 
  def showSignUpView(): Unit =
    loginView.setVisible(false)
    signUpView.setVisible(true)
    clearLoginFields()

  @FXML 
  def showLoginView(): Unit =
    signUpView.setVisible(false)
    loginView.setVisible(true)
    clearSignUpFields()

  private def clearLoginFields(): Unit =
    loginUsernameField.clear()
    loginPasswordField.clear()
    loginErrorLabel.setText("")

  private def clearSignUpFields(): Unit =
    signUpUsernameField.clear()
    signUpPasswordField.clear()
    confirmPasswordField.clear()
    signUpErrorLabel.setText("")
