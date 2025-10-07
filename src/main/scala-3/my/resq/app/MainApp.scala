package my.resq.app

import javafx.fxml.FXMLLoader
import javafx.scene as jfxs
import javafx.scene.layout.{AnchorPane as JFXAnchorPane, StackPane as JFXStackPane, VBox as JFXVBox}
import scalafx.application.JFXApp3
import scalafx.application.JFXApp3.PrimaryStage
import scalafx.Includes.*
import scalafx.scene.Scene
import my.resq.app.util.Database
import my.resq.app.view.{AboutController, RootLayoutController}
import my.resq.app.model.User
import scalafx.scene.image.Image
import scalafx.stage.Stage
import scalafx.stage.Modality.ApplicationModal

import java.net.URL

object MainApp extends JFXApp3:

  var rootPane: Option[javafx.scene.layout.BorderPane] = None
  var topContainer: Option[JFXVBox] = None
  var cssResource = getClass.getResource("view/Styles.css")

  override def start(): Unit =
    Database.init()
    User.createDefaultAdmin()

    val rootLayoutResource: URL = getClass.getResource("view/RootLayout.fxml")
    val loader = new FXMLLoader(rootLayoutResource)
    val rootLayout = loader.load[javafx.scene.layout.BorderPane]()
    rootPane = Option(loader.getRoot[javafx.scene.layout.BorderPane]())

    val controller = loader.getController[RootLayoutController]()
    topContainer = Option(controller.topContainer)

    stage = new PrimaryStage():
      title = "ResQFood+"
      icons += new Image(getClass.getResource("/images/Logo.png").toExternalForm)
      scene = new Scene():
        root = rootLayout
        stylesheets = Seq(cssResource.toExternalForm)
    showAuthenticationPage()

  def showAuthenticationPage(): Unit =
    val resource = getClass.getResource("view/Authentication.fxml")
    val loader = new FXMLLoader(resource)
    val pane = loader.load[javafx.scene.layout.AnchorPane]
    rootPane.foreach(_.setCenter(pane))

  def showNavigationAndDashboardPage(): Unit =
    val resource = getClass.getResource("view/NavigationBar.fxml")
    val loader = new FXMLLoader(resource)
    val navBar = loader.load[jfxs.layout.HBox]
    topContainer.foreach(_.getChildren.add(navBar))
    showDashboardPage()

  def showDashboardPage(): Unit =
    val resource = getClass.getResource("view/Dashboard.fxml")
    val loader = new FXMLLoader(resource)
    val dashboardRoot = loader.load[JFXAnchorPane]
    rootPane.foreach(_.setCenter(dashboardRoot))

  def showDonateFormPage(): Unit =
    val resource = getClass.getResource("view/DonateForm.fxml")
    val loader = new FXMLLoader(resource)
    val donateRoot = loader.load[JFXAnchorPane]
    rootPane.foreach(_.setCenter(donateRoot))

  def showClaimPage(): Unit =
    val resource = getClass.getResource("view/Claim.fxml")
    val loader = new FXMLLoader(resource)
    val claimRoot = loader.load[JFXStackPane]
    rootPane.foreach(_.setCenter(claimRoot))

  def showClaimHistoryPage(): Unit =
    val resource = getClass.getResource("view/ClaimHistory.fxml")
    val loader = new FXMLLoader(resource)
    val historyRoot = loader.load[JFXStackPane]
    rootPane.foreach(_.setCenter(historyRoot))

  def showReportPage(): Unit =
    try
      val resource = getClass.getResource("view/Report.fxml")
      val loader = new FXMLLoader(resource)
      val reportRoot = loader.load[JFXStackPane]
      rootPane.foreach(_.setCenter(reportRoot))
    catch
      case e: Exception =>
        e.printStackTrace()
        println("Failed to load report view")

  def showAboutPage(): Boolean =
    val resource = getClass.getResource("view/About.fxml")
    val loader = new FXMLLoader(resource)
    loader.load()
    val pane = loader.getRoot[javafx.scene.layout.AnchorPane]()
    val mywindow = new Stage():
      initOwner(stage)
      initModality(ApplicationModal)
      title = "About"
      scene = new Scene():
        root = pane
    val ctrl = loader.getController[AboutController]()
    ctrl.stage = Option(mywindow)
    mywindow.showAndWait() //pop up
    ctrl.okCliked