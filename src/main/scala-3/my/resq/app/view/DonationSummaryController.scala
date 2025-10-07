package my.resq.app.view

import javafx.fxml.FXML
import javafx.fxml.FXMLLoader
import javafx.scene.control.Label
import scalafx.scene.control.Alert
import javafx.scene.layout.VBox
import javafx.scene.image.{Image, ImageView}
import scalafx.stage.{FileChooser, Stage}
import my.resq.app.model.Item
import scalafx.stage.Window
import java.io.File
import java.nio.file.{Files, StandardCopyOption}
import javafx.scene.{Parent, Scene}
import scalafx.stage.Modality
import scala.util.{Failure, Success}

@FXML
class DonationSummaryController():

  @FXML private var summaryBox: VBox = _
  @FXML private var imageView: ImageView = _

  private var selectedFile: Option[File] = None
  private var item: Item = _
  private var itemId: Long = _

  @FXML
  def setItemInfo(item: Item): Unit = {
    this.item = item
    this.itemId = item.id

    // Populate summary details
    val labels = List(
      s"Name: ${item.name}",
      s"Type: ${item.itemType}",
      s"Weight: ${item.weight}g",
      s"Location: ${item.location}",
      s"Expiry Date: ${item.expiryDate}"
    ).map(text => new Label(text))

    summaryBox.getChildren.addAll(labels*)
  }

  @FXML
  def handleSelectImage(): Unit = {
    val chooser = new FileChooser()
    chooser.setTitle("Choose Donation Image")
    chooser.extensionFilters.add(new FileChooser.ExtensionFilter("Images", Seq("*.jpg", "*.jpeg", "*.png")))

    val file = chooser.showOpenDialog(imageView.getScene.getWindow)
    if file != null then
      imageView.setImage(new Image(file.toURI.toString))
      selectedFile = Some(file)
  }

  @FXML
  def handleConfirmDonate(): Unit = {
    println(s"[DEBUG] Starting donation confirmation")

    selectedFile match {
      case Some(file) =>
        try {
          // Step 1: Save the item if not already saved
          val savedItemTry = if (!item.isExist) {
            item.save()
          } else Success(1)

          savedItemTry match {
            case Failure(ex) =>
              showAlert(Alert.AlertType.Error, "Error", s"Failed to save donation: ${ex.getMessage}")
              return
            case Success(_) => // continue
          }

          // Refresh item id if it's new
          val itemId = item.id match {
            case 0L =>
              Item.findLatestByDonor(item.donor.id).map(_.id).getOrElse {
                showAlert(Alert.AlertType.Error, "Error", "Cannot determine item ID after saving.")
                return
              }
            case id => id
          }

          println(s"[DEBUG] Using itemId: $itemId")

          // Step 2: Copy file
          val imagesDir = new File("images/items")
          if (!imagesDir.exists()) imagesDir.mkdirs()

          val destFile = new File(imagesDir, s"${itemId}_${file.getName}")
          Files.copy(file.toPath, destFile.toPath, StandardCopyOption.REPLACE_EXISTING)
          println(s"[DEBUG] File copied to: ${destFile.getAbsolutePath}")

          val relativePath = s"images/items/${itemId}_${file.getName}"

          // Step 3: Update image path
          item.updateImagePath(relativePath) match {
            case Success(rows) if rows > 0 =>
              println(s"[DEBUG] Image path updated successfully for itemId $itemId")
              showAlert(Alert.AlertType.Information, "Success", "Your donation has been submitted successfully.")
              // Close the dialog
              val jfxStage = imageView.getScene.getWindow.asInstanceOf[javafx.stage.Stage]
              new scalafx.stage.Stage(jfxStage).close()
            case Success(_) =>
              showAlert(Alert.AlertType.Error, "Error", "Failed to save image path to database.")
            case Failure(ex) =>
              showAlert(Alert.AlertType.Error, "Error", s"Failed to save image path: ${ex.getMessage}")
          }

        } catch {
          case e: Exception =>
            showAlert(Alert.AlertType.Error, "Error", s"Unexpected error: ${e.getMessage}")
        }

      case None =>
        showAlert(Alert.AlertType.Warning, "Missing Image", "Please select an image before submitting.")
    }
  }

  private def showAlert(alertType: Alert.AlertType, title: String, message: String): Unit = {
    val window = summaryBox.getScene.getWindow
    val alert = new Alert(alertType)
    alert.setTitle(title)
    alert.setHeaderText(null)
    alert.setContentText(message)
    alert.initOwner(window)

    // Load and apply custom CSS
    val css = getClass.getResource("Styles.css").toExternalForm
    alert.getDialogPane.getStylesheets.add(css)

    alert.showAndWait()
  }

object DonationSummaryController:
  def openSummaryDialog(item: Item, ownerWindow: Window): Unit = {
    val loader = new FXMLLoader(getClass.getResource("/my/resq/app/view/DonationSummaryDialog.fxml"))
    val root = loader.load().asInstanceOf[Parent]
    val controller = loader.getController[DonationSummaryController]
    controller.setItemInfo(item)

    val stage = new Stage()
    stage.initModality(Modality.WindowModal)
    stage.initOwner(ownerWindow)
    stage.setTitle("Confirm Donation")
    stage.setScene(new Scene(root))
    stage.showAndWait()
  }
