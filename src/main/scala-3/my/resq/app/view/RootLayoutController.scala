package my.resq.app.view

import my.resq.app.MainApp
import javafx.event.ActionEvent
import javafx.fxml.FXML
import javafx.scene.layout.VBox

@FXML
class RootLayoutController():

  @FXML var topContainer: VBox = _

  @FXML
  def handleClose(action: ActionEvent): Unit =
    MainApp.stage.close()

  @FXML
  def handleClaim(action: ActionEvent): Unit =
    MainApp.showClaimPage()

  @FXML
  def handleDonate(action: ActionEvent): Unit =
    MainApp.showDonateFormPage()

  @FXML
  def handleHistory(action: ActionEvent): Unit =
    MainApp.showClaimHistoryPage()

  @FXML
  def handleAbout(action: ActionEvent): Unit =
    MainApp.showAboutPage()