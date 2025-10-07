package my.resq.app.view

import javafx.fxml.FXML
import my.resq.app.MainApp
import my.resq.app.util.SessionManager

@FXML
class NavigationBarController():

  @FXML def goClaim(): Unit =
    MainApp.showClaimPage()

  @FXML def goDonate(): Unit =
    MainApp.showDonateFormPage()

  @FXML def goHistory(): Unit =
    MainApp.showClaimHistoryPage()

  @FXML def goReport(): Unit =
    MainApp.showReportPage()

  @FXML def logout(): Unit =
    SessionManager.logout()
    MainApp.topContainer.foreach { vbox =>
      if vbox.getChildren.size() > 1 then
        vbox.getChildren.remove(1) // Remove only NavigationBar
    }
    MainApp.showAuthenticationPage()
