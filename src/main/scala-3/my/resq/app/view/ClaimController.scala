package my.resq.app.view

import javafx.fxml.FXML
import javafx.scene.control.*
import javafx.scene.image.{Image, ImageView}
import javafx.scene.layout.{HBox, StackPane, TilePane, VBox}
import javafx.scene.text.Text
import javafx.scene.control.Alert.AlertType
import javafx.scene.control.ButtonType
import my.resq.app.model.{ClaimRecord, DonationRecord, FoodItem, Item, SeedItem, User}
import my.resq.app.util.SessionManager

import java.io.File

@FXML
class ClaimController():

  @FXML private var categoryFilter: ChoiceBox[String] = _
  @FXML private var locationFilter: ChoiceBox[String] = _
  @FXML private var itemTilePane: TilePane = _
  @FXML private var backgroundImage: ImageView = _
  @FXML private var rootPane: StackPane = _
  @FXML private var cartPane: VBox = _
  @FXML private var cartItemList: VBox = _

  private var allItems: List[Item] = List.empty
  private var selectedItems: Set[Item] = Set.empty

  @FXML
  def initialize(): Unit =
    rootPane.sceneProperty().addListener((_, _, scene) => {
      if (scene != null) {
        backgroundImage.fitWidthProperty().bind(scene.widthProperty)
        backgroundImage.fitHeightProperty().bind(scene.heightProperty)
      }
    })

    categoryFilter.getItems.addAll("All", "Food", "Seed")
    categoryFilter.getSelectionModel.selectFirst()

    refreshItems()

  private def refreshItems(): Unit = {
    allItems = Item.all().filterNot(_.isClaimed)
    renderItemCards(allItems)
    populateLocationFilter()
  }

  private def populateLocationFilter(): Unit = {
    val locations = List(
      "The ResQ Food+, Sunway University",
      "The ResQ Food+, Pavilion Bukit Jalil",
      "The ResQ Food+, Damansara Heights",
      "The ResQ Food+, Mid Valley Megamall",
      "The ResQ Food+, KL Eco City",
      "The ResQ Food+, Mont Kiara",
      "The ResQ Food+, Bangsar South",
      "The ResQ Food+, Publika"
    )

    locationFilter.getItems.clear()
    locationFilter.getItems.add("All")
    locationFilter.getItems.addAll(locations: _*)
    locationFilter.getSelectionModel.selectFirst()
  }

  @FXML
  def handleFilter(): Unit = {
    val category = categoryFilter.getValue
    val location = locationFilter.getValue

    val filtered = allItems.filter { item =>
      val categoryMatch = category match {
        case "Food" => item.itemType == "Food"
        case "Seed" => item.itemType == "Seeds"
        case _ => true
      }

      val locationMatch = location match {
        case null | "All" => true
        case loc => item.location == loc
      }

      categoryMatch && locationMatch
    }

    renderItemCards(filtered)
  }

  @FXML
  def handleConfirmAllSelected(): Unit = {
    if (selectedItems.isEmpty) {
      showError("No Selection", "Please select at least one item to claim.")
      return
    }

    val itemListText = selectedItems.toList
      .zipWithIndex
      .map { case (item, idx) =>
        s"${idx + 1}. ${item.name} — ${item.location}, ${item.weight}g, Exp: ${item.expiryDate.getOrElse("N/A")}"
      }
      .mkString("\n")

    val confirmationAlert = new Alert(AlertType.CONFIRMATION)
    confirmationAlert.setTitle("Confirm Items to Claim")
    confirmationAlert.setHeaderText("Please confirm the following items to claim:")
    confirmationAlert.setContentText(itemListText)
    confirmationAlert.getDialogPane.setPrefWidth(450)
    confirmationAlert.initOwner(rootPane.getScene.getWindow)

    val result = confirmationAlert.showAndWait()
    if (!result.isPresent || result.get() != ButtonType.OK) return

    SessionManager.getCurrentUser match {
      case Some(user) =>
        val failed = selectedItems.filterNot { item =>
          ClaimRecord.create(ClaimRecord(item = item, recipient = user, donor = item.donor)) &&
            Item.markClaimed(item.id)
        }

        selectedItems = Set.empty
        cartItemList.getChildren.clear()

        if (failed.isEmpty) {
          showInfo("Claim Successful", "All selected items have been claimed.")
        } else {
          showError("Partial Failure", s"Failed to claim: ${failed.map(_.name).mkString(", ")}")
        }

        refreshItems()

      case None =>
        showError("Not Logged In", "You must be logged in to claim.")
    }
  }

  private def addToCart(item: Item): Unit = {
    selectedItems += item
    updateCartDisplay()
  }

  private def updateCartDisplay(): Unit = {
    cartItemList.getChildren.clear()

    selectedItems.toList.zipWithIndex.foreach { case (item, idx) =>
      val numberLabel = new Label(s"${idx + 1}.")
      numberLabel.setMinWidth(25)
      numberLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;")

      val nameLabel = new Label(item.name)
      nameLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;")

      val locationLabel = new Label(s"• Location: ${item.location}")
      val weightLabel = new Label(s"• Weight: ${item.weight}g")
      val expiryLabel = new Label(s"• Expiry: ${item.expiryDate.getOrElse("N/A")}")

      List(locationLabel, weightLabel, expiryLabel).foreach { label =>
        label.setStyle("-fx-font-size: 13px; -fx-text-fill: #444;")
        label.setWrapText(true)
        label.setMaxWidth(180)
      }

      val textInfo = new VBox(2, nameLabel, locationLabel, weightLabel, expiryLabel)
      textInfo.setMaxWidth(200)

      val removeButton = new Button("X")
      removeButton.setStyle("-fx-background-color: transparent; -fx-text-fill: red;")
      removeButton.setOnAction { _ =>
        selectedItems -= item
        updateCartDisplay()
      }

      val itemRow = new HBox(10, numberLabel, textInfo, removeButton)
      itemRow.setStyle("-fx-alignment: top-left; -fx-padding: 5 0 5 0;")
      itemRow.setPrefWidth(cartItemList.getPrefWidth - 20)
      itemRow.setMaxWidth(Double.MaxValue)

      cartItemList.getChildren.add(itemRow)
    }
  }

  private def renderItemCards(items: List[Item]): Unit = {
    itemTilePane.getChildren.clear()

    items.foreach { item =>
      val card = new VBox(10)
      card.setPrefWidth(250)
      card.setStyle(
        "-fx-background-color: rgba(255,255,255,0.85); -fx-padding: 10; -fx-background-radius: 10; -fx-border-radius: 10; -fx-border-color: #ddd;")

      val imageView = new ImageView()
      imageView.setFitWidth(200)
      imageView.setFitHeight(150)
      imageView.setPreserveRatio(true)

      item.imagePath.foreach { path =>
        val file = new File(path)
        if (file.exists()) {
          imageView.setImage(new Image(file.toURI.toString))
        }
      }

      val name = new Label(item.name)
      name.setStyle("-fx-font-weight: bold; -fx-font-size: 18px;")

      val itemType = new Label(s"Type: ${item.itemType}")
      val location = new Label(s"Location: ${item.location}")
      location.setWrapText(true)
      location.setMaxWidth(220)
      val weight = new Label(s"Weight: ${item.weight}g")
      val expiry = new Label(s"Expiry date: ${item.expiryDate.getOrElse("N/A")}")

      val extra = item match {
        case f: FoodItem => f.nutritionInfo.map { ni =>
          s"""Nutrition Info:
             |• Calories: ${ni.calories}
             |• Carbohydrates: ${ni.carbohydrates}
             |• Protein: ${ni.protein}
             |• Fat: ${ni.fat}
             |• Sodium: ${ni.sodium}
             |• Vitamins: ${ni.vitamins}
             |• Minerals: ${ni.minerals}
             |• Fiber: ${ni.fiber}
             |""".stripMargin
        }.getOrElse("No nutrition info")

        case s: SeedItem => s"Planting Instruction:\n • ${s.plantingInstructions.getOrElse("No planting instructions")}"
        case _ => "N/A"
      }

      val extraLabel = new Text(extra)
      extraLabel.setWrappingWidth(220)
      extraLabel.setStyle("-fx-font-size: 16px; -fx-fill: #494949;")

      val claimButton = new Button("Add to Cart")
      claimButton.setOnAction { _ =>
        if (!selectedItems.contains(item)) {
          selectedItems += item
          addToCart(item)
        } else {
          showInfo("Already Added", s"'${item.name}' is already in your cart.")
        }
      }

      val isAdmin = SessionManager.getCurrentUser.exists(_.role == User.UserRole.Admin)
      val buttonBox = if (isAdmin) {
        val deleteButton = new Button("Delete")
        deleteButton.getStyleClass.add("delete-button")
        deleteButton.setOnAction { _ =>
          val alert = new Alert(AlertType.CONFIRMATION)
          alert.setTitle("Confirm Deletion")
          alert.setHeaderText(s"Delete '${item.name}'?")
          alert.setContentText("This will remove the item and associated claims. Proceed?")
          alert.initOwner(itemTilePane.getScene.getWindow)

          val result = alert.showAndWait()
          if (result.isPresent && result.get() == ButtonType.OK) {
            handleAdminDelete(item)
          }
        }
        new VBox(5, claimButton, deleteButton)
      } else {
        new VBox(5, claimButton)
      }

      card.getChildren.addAll(imageView, name, itemType, location, weight, expiry, extraLabel, buttonBox)
      itemTilePane.getChildren.add(card)
    }
  }

  private def handleAdminDelete(item: Item): Unit = {
    val donationsDeleted = DonationRecord.deleteByItemId(item.id)
    val itemDeleted = Item.deleteByItemId(item.id)

    if (itemDeleted) {
      showInfo("Item Deleted", s"'${item.name}' has been removed.")
      allItems = allItems.filterNot(_.id == item.id)
      handleFilter()
    } else {
      showError("Deletion Failed", "Unable to delete the item.")
    }
  }

  private def showInfo(title: String, content: String): Unit = {
    val alert = new Alert(AlertType.INFORMATION)
    alert.setTitle(title)
    alert.setHeaderText(null)
    alert.setContentText(content)
    alert.initOwner(rootPane.getScene.getWindow)
    alert.showAndWait()
  }

  private def showError(title: String, content: String): Unit = {
    val alert = new Alert(AlertType.ERROR)
    alert.setTitle(title)
    alert.setHeaderText(null)
    alert.setContentText(content)
    alert.initOwner(rootPane.getScene.getWindow)
    alert.showAndWait()
  }