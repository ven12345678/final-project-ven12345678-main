package my.resq.app.view

import javafx.fxml.FXML
import scalafx.Includes.*
import javafx.scene.layout.AnchorPane

@FXML
class DonateFormController():

  @FXML private var rootPane: AnchorPane = _

  private var cardController: DonateCardController = _
  private var addController: AddDonateController = _
  private var historyController: DonateHistoryController = _

  @FXML
  def initialize(): Unit =
    // Initially load DonateCard.fxml into rootPane
    showCardSelection()

  @FXML
  def showCardSelection(): Unit =
    val loader = new javafx.fxml.FXMLLoader(getClass.getResource("DonateCard.fxml"))
    val view = loader.load[javafx.scene.layout.AnchorPane]()
    cardController = loader.getController[DonateCardController]()
    cardController.setParent(this)
    rootPane.getChildren.setAll(view)

  @FXML
  def showAddDonationForm(): Unit =
    val loader = new javafx.fxml.FXMLLoader(getClass.getResource("AddDonation.fxml"))
    val view = loader.load[javafx.scene.layout.AnchorPane]()
    addController = loader.getController[AddDonateController]()
    addController.setParent(this)
    rootPane.getChildren.setAll(view)

  @FXML
  def showDonationHistory(): Unit =
    val loader = new javafx.fxml.FXMLLoader(getClass.getResource("DonationHistory.fxml"))
    val view = loader.load[javafx.scene.layout.AnchorPane]()
    historyController = loader.getController[DonateHistoryController]()
    historyController.setParent(this)
    rootPane.getChildren.setAll(view)