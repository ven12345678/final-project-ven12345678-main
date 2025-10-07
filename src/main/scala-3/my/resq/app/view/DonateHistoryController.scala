package my.resq.app.view

import javafx.fxml.FXML
import javafx.scene.control.{Alert, Button, ButtonBar, ButtonType, ChoiceBox, DateCell, DatePicker, Dialog, Label, TableColumn, TableRow, TableView, TextArea, TextField}
import javafx.beans.property.SimpleStringProperty
import javafx.event.ActionEvent
import javafx.util.Callback
import my.resq.app.util.SessionManager
import my.resq.app.model.{ClaimRecord, DonationRecord, FoodItem, Item, NutritionInfo, SeedItem}
import scalafx.collections.ObservableBuffer
import scalafx.application.Platform
import scalafx.stage.Stage
import java.time.LocalDate
import scala.util.Try

@FXML
class DonateHistoryController():

  private var parent: DonateFormController = _

  @FXML
  def setParent(controller: DonateFormController): Unit =
    this.parent = controller

  // FXML-injected controls
  @FXML private var donatedItemsTable: TableView[Item] = _
  @FXML private var nameColumn: TableColumn[Item, String] = _
  @FXML private var categoryColumn: TableColumn[Item, String] = _
  @FXML private var weightColumn: TableColumn[Item, String] = _
  @FXML private var locationColumn: TableColumn[Item, String] = _
  @FXML private var expiryColumn: TableColumn[Item, String] = _
  @FXML private var deleteButton: Button = _
  @FXML private var statusLabel: javafx.scene.control.Label = _
  @FXML private var rootPane: javafx.scene.layout.AnchorPane = _

  // Backing list
  private val itemList = ObservableBuffer[Item]()

  @FXML
  def initialize(): Unit =
    // Bind columns to Item model
    nameColumn.setCellValueFactory(cd => new SimpleStringProperty(cd.getValue.name))
    categoryColumn.setCellValueFactory(cd => new SimpleStringProperty(cd.getValue.getClass.getSimpleName))
    weightColumn.setCellValueFactory(cd => new SimpleStringProperty(cd.getValue.weight.toString))
    locationColumn.setCellValueFactory(cd => new SimpleStringProperty(cd.getValue.location))
    expiryColumn.setCellValueFactory(cd =>
      new SimpleStringProperty(cd.getValue.expiryDate.map(_.toString).getOrElse("-"))
    )

    // Load initial data
    refreshDonationHistory()

    donatedItemsTable.setRowFactory { _ =>
      val row = new javafx.scene.control.TableRow[Item]()
      row.setOnMouseClicked(event =>
        if event.getClickCount == 2 && !row.isEmpty then
          val item = row.getItem
          handleEdit(item)
      )
      row
    }

  private def refreshDonationHistory(): Unit =
    val donorId = SessionManager.getCurrentUser.map(_.id).getOrElse(0L)
    itemList.clear()
    itemList ++= Item.findByDonor(donorId)
    donatedItemsTable.setItems(itemList)

  @FXML
  def backToCards(): Unit = parent.showCardSelection()

  @FXML
  def handleEdit(item: Item): Unit =
    if item == null then
      statusLabel.setText("No item selected for editing.")
      return

    if item.isClaimed then
      showAlert("Edit Blocked", "This item has already been claimed and cannot be edited.")
      return

    item.update() match
      case scala.util.Success(rows) if rows > 0 =>
        // update in table view
        val index = itemList.indexOf(item)
        if index >= 0 then
          itemList.update(index, item)
        donatedItemsTable.refresh()
        showEditDialog(item)
        statusLabel.setText("Item updated successfully.")

      case scala.util.Success(_) =>
        showAlert("Update Failed", "No rows were updated. Please try again.")

      case scala.util.Failure(ex) =>
        showAlert("Update Failed", s"Database error: ${ex.getMessage}")


  private def showEditDialog(item: Item): Unit =
    val dialog = new Dialog[Boolean]()
    dialog.initOwner(rootPane.getScene.getWindow)
    dialog.setTitle("Edit Donation Item")
    dialog.setHeaderText("Update your donation details")

    val saveButtonType = new ButtonType("Save Changes", ButtonBar.ButtonData.OK_DONE)
    dialog.getDialogPane.getButtonTypes.addAll(saveButtonType, ButtonType.CANCEL)

    val grid = new javafx.scene.layout.GridPane()
    grid.setHgap(10)
    grid.setVgap(10)

    // Base fields
    val nameField = new TextField(item.name)
    val weightField = new TextField(item.weight.toString)
    val locationChoiceBox = new ChoiceBox[String]()
    val expiryPicker = new DatePicker()

    locationChoiceBox.getItems.setAll(
      "The ResQ Food+, Sunway University",
      "The ResQ Food+, Pavilion Bukit Jalil",
      "The ResQ Food+, Damansara Heights",
      "The ResQ Food+, Mid Valley Megamall",
      "The ResQ Food+, KL Eco City",
      "The ResQ Food+, Mont Kiara",
      "The ResQ Food+, Bangsar South",
      "The ResQ Food+, Publika"
    )

    locationChoiceBox.setValue(item.location)
    expiryPicker.setValue(item.expiryDate.orNull)

    expiryPicker.setDayCellFactory(new Callback[DatePicker, DateCell] {
      override def call(datePicker: DatePicker): DateCell = {
        new DateCell() {
          override def updateItem(item: LocalDate, empty: Boolean): Unit = {
            super.updateItem(item, empty)
            if (item.isBefore(LocalDate.now())) {
              setDisable(true)
              setStyle("-fx-background-color: rgba(154,152,152,0.98); -fx-text-fill: black;")
            }
          }
        }
      }
    })

    grid.add(new Label("Item Name:"), 0, 0)
    grid.add(nameField, 1, 0)
    grid.add(new Label("Weight (g):"), 0, 1)
    grid.add(weightField, 1, 1)
    grid.add(new Label("Location:"), 0, 2)
    grid.add(locationChoiceBox, 1, 2)
    grid.add(new Label("Expiry Date:"), 0, 3)
    grid.add(expiryPicker, 1, 3)

    var currentRow = 4

    item match {
      case foodItem: FoodItem =>
        val calField = new TextField()
        val proteinField = new TextField()
        val carbField = new TextField()
        val fatField = new TextField()
        val fiberField = new TextField()
        val sodiumField = new TextField()
        val vitaminField = new TextField()
        val mineralField = new TextField()

        foodItem.nutritionInfo.foreach { n =>
          calField.setText(n.calories.toString)
          proteinField.setText(n.protein.toString)
          carbField.setText(n.carbohydrates.toString)
          fatField.setText(n.fat.toString)
          fiberField.setText(n.fiber.toString)
          sodiumField.setText(n.sodium.toString)
          vitaminField.setText(n.vitamins)
          mineralField.setText(n.minerals)
        }

        grid.add(new Label("Calories:"), 0, currentRow);
        grid.add(calField, 1, currentRow);
        currentRow += 1
        grid.add(new Label("Protein (g):"), 0, currentRow);
        grid.add(proteinField, 1, currentRow);
        currentRow += 1
        grid.add(new Label("Carbohydrates (g):"), 0, currentRow);
        grid.add(carbField, 1, currentRow);
        currentRow += 1
        grid.add(new Label("Fat (g):"), 0, currentRow);
        grid.add(fatField, 1, currentRow);
        currentRow += 1
        grid.add(new Label("Fiber (g):"), 0, currentRow);
        grid.add(fiberField, 1, currentRow);
        currentRow += 1
        grid.add(new Label("Sodium (mg):"), 0, currentRow);
        grid.add(sodiumField, 1, currentRow);
        currentRow += 1
        grid.add(new Label("Vitamins:"), 0, currentRow);
        grid.add(vitaminField, 1, currentRow);
        currentRow += 1
        grid.add(new Label("Minerals:"), 0, currentRow);
        grid.add(mineralField, 1, currentRow)

        dialog.setResultConverter(dialogButton =>
          if (dialogButton == saveButtonType) {
            try {
              val updatedNutrition = NutritionInfo(
                calories = Try(calField.getText.toDouble).getOrElse(0.0),
                protein = Try(proteinField.getText.toDouble).getOrElse(0.0),
                carbohydrates = Try(carbField.getText.toDouble).getOrElse(0.0),
                fat = Try(fatField.getText.toDouble).getOrElse(0.0),
                fiber = Try(fiberField.getText.toDouble).getOrElse(0.0),
                sodium = Try(sodiumField.getText.toDouble).getOrElse(0.0),
                vitamins = vitaminField.getText,
                minerals = mineralField.getText
              )

              val updatedFoodItem = new FoodItem(
                _id = foodItem.id,
                _name = nameField.getText,
                _weight = Try(weightField.getText.toDouble).getOrElse(foodItem.weight),
                _location = locationChoiceBox.getValue,
                _expiryDate = Option(expiryPicker.getValue),
                _donor = foodItem.donor,
                _isClaimed = foodItem.isClaimed,
                _createdAt = foodItem.createdAt,
                nutritionInfo = Some(updatedNutrition),
                _imagePath = foodItem.imagePath
              )

              updatedFoodItem.update().map { rows =>
                if (rows > 0) {
                  val index = itemList.indexOf(item)
                  if (index >= 0) itemList.update(index, updatedFoodItem)
                  true
                } else false
              }.getOrElse(false)
            } catch {
              case _: Exception => false
            }
          } else false
        )

      case seedItem: SeedItem =>
        val instructionsArea = new TextArea(seedItem.plantingInstructions.getOrElse(""))
        grid.add(new Label("Planting Instructions:"), 0, currentRow)
        grid.add(instructionsArea, 1, currentRow)

        dialog.setResultConverter(dialogButton =>
          if (dialogButton == saveButtonType) {
            try {
              val updatedSeedItem = new SeedItem(
                _id = seedItem.id,
                _name = nameField.getText,
                _weight = Try(weightField.getText.toDouble).getOrElse(seedItem.weight),
                _location = locationChoiceBox.getValue,
                _expiryDate = Option(expiryPicker.getValue),
                _donor = seedItem.donor,
                _isClaimed = seedItem.isClaimed,
                _createdAt = seedItem.createdAt,
                plantingInstructions =
                  if (instructionsArea.getText.trim.nonEmpty) Some(instructionsArea.getText) else None,
                _imagePath = seedItem.imagePath
              )

              updatedSeedItem.update().map { rows =>
                if (rows > 0) {
                  val index = itemList.indexOf(item)
                  if (index >= 0) itemList.update(index, updatedSeedItem)
                  true
                } else false
              }.getOrElse(false)
            } catch {
              case _: Exception => false
            }
          } else false
        )
    }

    dialog.getDialogPane.setContent(grid)

    val result = dialog.showAndWait()
    result.ifPresent { success =>
      if (success) {
        statusLabel.setText("Donation item updated successfully.")
        refreshDonationHistory()
      } else {
        showAlert("Update Failed", "Could not update the item. Please try again.")
      }
    }

  @FXML
  def handleDelete(action: ActionEvent): Unit =
    val jfxStage = donatedItemsTable.getScene.getWindow.asInstanceOf[javafx.stage.Stage]
    val stage = new Stage(jfxStage)
    val selected = donatedItemsTable.getSelectionModel.getSelectedItem
    if selected == null then
      showAlert("No Selection", "Please select an item to delete.")
      return

    if selected.isClaimed then
      showAlert("Cannot Delete", "This item has already been claimed and cannot be deleted.")
      return

    val alert = new Alert(Alert.AlertType.CONFIRMATION)
    alert.setTitle("Delete Confirmation")
    alert.setHeaderText("Are you sure you want to delete this item?")
    alert.setContentText(s"Item: ${selected.name}")

    if rootPane.getScene != null && rootPane.getScene.getWindow != null then
      alert.initOwner(rootPane.getScene.getWindow)

    val result = alert.showAndWait()
    if result.isPresent && result.get() == ButtonType.OK then
      val itemId = selected.id

      // Delete related records first
      DonationRecord.deleteByItemId(itemId)
      ClaimRecord.deleteByItemId(itemId)

      val success = selected.delete().isSuccess
      if success then
        itemList.remove(selected)
        donatedItemsTable.refresh()
        statusLabel.setText(s"Item '${selected.name}' was successfully deleted.")
        Platform.runLater(() => showAlert("Deleted", s"Item '${selected.name}' was successfully deleted."))
      else
        showAlert("Error", "Failed to delete the item from the database.")

  private def showAlert(title: String, message: String): Unit =
    val alert = new Alert(Alert.AlertType.WARNING)
    alert.setTitle(title)
    alert.setHeaderText(null)
    alert.setContentText(message)

    Option(statusLabel.getScene)
      .map(_.getWindow)
      .foreach(alert.initOwner)

    alert.showAndWait()