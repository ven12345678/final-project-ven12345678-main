package my.resq.app.view

import javafx.event.ActionEvent
import javafx.fxml.FXML
import scalafx.stage.Stage

@FXML
class AboutController():
  // STAGE PROPERTY
  var stage: Option[Stage] = None
  // RETURN PROPERTY
  var okCliked = false

  @FXML
  def handleClose(action: ActionEvent): Unit =
    okCliked = true
    stage. foreach (x => x.close())