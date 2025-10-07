package my.resq.app.view

import javafx.event.ActionEvent
import javafx.fxml.FXML
import javafx.scene.control.*
import javafx.scene.layout.VBox
import javafx.stage.Window
import javafx.util.Callback
import java.time.{LocalDate, LocalDateTime}
import my.resq.app.model.{FoodItem, Item, NutritionInfo, SeedItem}
import my.resq.app.util.SessionManager
import scala.util.{Try, Success, Failure}
import my.resq.app.model.{User, DonationRecord}
import scalafx.Includes._

@FXML
class AddDonateController():
  private var parent: DonateFormController = _

  @FXML private var addDonationView: javafx.scene.layout.AnchorPane = _
  @FXML private var categoryBox: ChoiceBox[String] = _
  @FXML private var itemNameField: TextField = _
  @FXML private var itemTypeLabel: Label = _
  @FXML private var itemTypeBox: ChoiceBox[String] = _
  @FXML private var weightField: TextField = _
  @FXML private var locationBox: ChoiceBox[String] = _
  @FXML private var expiryDatePicker: DatePicker = _
  @FXML private var foodFieldsBox: VBox = _
  @FXML private var caloriesField: TextField = _
  @FXML private var carbohydratesField: TextField = _
  @FXML private var proteinField: TextField = _
  @FXML private var fatField: TextField = _
  @FXML private var sodiumField: TextField = _
  @FXML private var fiberField: TextField = _
  @FXML private var vitaminsField: TextField = _
  @FXML private var mineralsField: TextField = _
  @FXML private var estimateButton: Button = _
  @FXML private var seedFieldsBox: VBox = _
  @FXML private var plantingInstructionsField: TextArea = _
  @FXML private var submitButton: Button = _
  @FXML private var statusLabel: Label = _

  @FXML
  def initialize(): Unit =
    // Default: Food fields visible, seed hidden
    foodFieldsBox.setVisible(true)
    seedFieldsBox.setVisible(false)

    categoryBox.getItems.addAll("Food", "Seed")
    itemTypeBox.getItems.addAll("Canned", "Fresh", "Dry", "Frozen")
    locationBox.getItems.addAll(
      "The ResQ Food+, Sunway University",
      "The ResQ Food+, Pavilion Bukit Jalil",
      "The ResQ Food+, Damansara Heights",
      "The ResQ Food+, Mid Valley Megamall",
      "The ResQ Food+, KL Eco City",
      "The ResQ Food+, Mont Kiara",
      "The ResQ Food+, Bangsar South",
      "The ResQ Food+, Publika"
    )
    expiryDatePicker.setDayCellFactory(new Callback[DatePicker, DateCell] {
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
    categoryBox.getSelectionModel.selectedItemProperty.addListener((_, _, newValue) => {
      newValue match {
        case "Food" =>
          foodFieldsBox.setVisible(true)
          seedFieldsBox.setVisible(false)
          itemTypeLabel.setVisible(true)
          itemTypeBox.setVisible(true)
        case "Seed" =>
          foodFieldsBox.setVisible(false)
          seedFieldsBox.setVisible(true)
          itemTypeLabel.setVisible(false)
          itemTypeBox.setVisible(false)
        case _ =>
      }
    })

  def setParent(controller: DonateFormController): Unit =
    this.parent = controller


  @FXML
  def backToCards(): Unit = parent.showCardSelection()

  @FXML
  def handleEstimateNutrition(event: ActionEvent): Unit =
    val name = itemNameField.getText.trim.toLowerCase
    val weightStr = weightField.getText.trim

    if (name.isEmpty || weightStr.isEmpty) {
      showAlert("Missing Fields", "Please enter the item name and weight before estimating nutrition.")
      return
    }

    val grams = weightStr.toDoubleOption.getOrElse(-1.0)
    if (grams <= 0) {
      showAlert("Invalid Weight", "Weight must be a positive number.")
      return
    }

    NutritionInfo.estimateFromNameAndWeight(name, grams) match
      case Some(info) =>
        caloriesField.setText(f"${info.calories}%.2f")
        carbohydratesField.setText(f"${info.carbohydrates}%.2f")
        proteinField.setText(f"${info.protein}%.2f")
        fatField.setText(f"${info.fat}%.2f")
        fiberField.setText(f"${info.fiber}%.2f")
        sodiumField.setText(f"${info.sodium}%.2f")
        vitaminsField.setText(info.vitamins)
        mineralsField.setText(info.minerals)
        statusLabel.setText("Nutrition estimated successfully.")
      case None =>
        showAlert("Food Not Found", s"No nutrition data found for '$name'.")
        statusLabel.setText("No nutrition estimate available for this item.")

  private def showAlert(title: String, message: String): Unit =
    val alert = new Alert(Alert.AlertType.WARNING)
    alert.setTitle(title)
    alert.setHeaderText(null)
    alert.setContentText(message)

    // Attach to current window safely
    Option(statusLabel.getScene)
      .map(_.getWindow)
      .foreach(alert.initOwner)

    alert.showAndWait()

  @FXML
  def handleSubmit(): Unit =
    val userOpt = SessionManager.getCurrentUser
    if userOpt.isEmpty then
      showAlert("Not Logged In", "You must be logged in to donate.")
      statusLabel.setText("You must be logged in.")
      return

    val name = itemNameField.getText.trim
    val weightStr = weightField.getText.trim
    val weight = Try(weightStr.toDouble).getOrElse(-1.0)
    val location = Option(locationBox.getValue).getOrElse("").trim
    val expiryDateOpt = Option(expiryDatePicker.getValue)

    if name.isEmpty || weightStr.isEmpty || location.isEmpty || expiryDateOpt.isEmpty then
      showAlert("Missing Information", "Please fill in all required fields.")
      return

    if weight <= 0 then
      showAlert("Invalid Weight", "Please enter a valid positive number for weight.")
      return

    val donor = userOpt.get
    val now = LocalDateTime.now()

    val item: Item = categoryBox.getValue match
      case "Food" =>
        val itemType = Option(itemTypeBox.getValue).map(_.trim).getOrElse("")
        if itemType.isEmpty then
          showAlert("Missing Food Type", "Please select a food item type (Canned, Fresh, Dry, Frozen).")
          return

        val nutritionFields = Seq(
          caloriesField, carbohydratesField, proteinField, fatField, sodiumField,
          fiberField, vitaminsField, mineralsField
        )

        val missingNutrition = nutritionFields.exists(_.getText.trim.isEmpty)
        if missingNutrition then
          showAlert("Missing Nutrition Info", "Please fill in all nutrition fields for food items.")
          return

        val nutrition = NutritionInfo(
          calories = Try(caloriesField.getText.toDouble).getOrElse(0.0),
          carbohydrates = Try(carbohydratesField.getText.toDouble).getOrElse(0.0),
          protein = Try(proteinField.getText.toDouble).getOrElse(0.0),
          fat = Try(fatField.getText.toDouble).getOrElse(0.0),
          sodium = Try(sodiumField.getText.toDouble).getOrElse(0.0),
          vitamins = Try(vitaminsField.getText).getOrElse("N/A"),
          minerals = Try(mineralsField.getText).getOrElse("N/A"),
          fiber = Try(fiberField.getText.toDouble).getOrElse(0.0)
        )

        new FoodItem(
          _id = 0L,
          _name = name,
          _weight = weight,
          _location = location,
          _expiryDate = expiryDateOpt,
          _donor = donor,
          _isClaimed = false,
          _createdAt = now,
          nutritionInfo = Some(nutrition)
        )

      case "Seed" =>
        val instructions = plantingInstructionsField.getText.trim
        if instructions.isEmpty then
          showAlert("Missing Planting Instructions", "Please provide planting instructions for seeds.")
          return

        new SeedItem(
          _id = 0L,
          _name = name,
          _weight = weight,
          _location = location,
          _expiryDate = expiryDateOpt,
          _donor = donor,
          _isClaimed = false,
          _createdAt = now,
          plantingInstructions = Some(instructions)
        )

    item.save() match
      case Success(_) =>
        Item.findLatestByDonor(donor.id).foreach { savedItem =>
          User.findById(donor.id).foreach { donor =>
            val donation = DonationRecord(
              item = savedItem,
              donor = donor,
              donatedAt = now
            )
            DonationRecord.create(donation)

            DonationSummaryController.openSummaryDialog(savedItem, addDonationView.getScene.getWindow)
          }
        }

        statusLabel.setText("Donation submitted.")
        clearForm()

      case Failure(ex) =>
        showAlert("Error", s"Failed to save the donation: ${ex.getMessage}")
        statusLabel.setText("Failed to save donation.")


  private def clearForm(): Unit =
    itemNameField.clear()
    weightField.clear()
    locationBox.setValue(null)
    expiryDatePicker.setValue(null)
    itemTypeBox.setValue(null)
    categoryBox.setValue(null)
    caloriesField.clear()
    carbohydratesField.clear()
    proteinField.clear()
    fatField.clear()
    fiberField.clear()
    vitaminsField.clear()
    if (sodiumField != null) sodiumField.clear()
    if (mineralsField != null) mineralsField.clear()
    if (plantingInstructionsField != null) plantingInstructionsField.clear()
    statusLabel.setText("")