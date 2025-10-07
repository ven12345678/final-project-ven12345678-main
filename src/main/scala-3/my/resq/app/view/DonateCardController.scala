package my.resq.app.view

import javafx.fxml.FXML

@FXML
class DonateCardController():
  private var parent: DonateFormController = _

  @FXML
  def setParent(controller: DonateFormController): Unit =
    this.parent = controller

  @FXML
  def showAddDonationForm(): Unit = parent.showAddDonationForm()

  @FXML
  def showDonationHistory(): Unit = parent.showDonationHistory()
