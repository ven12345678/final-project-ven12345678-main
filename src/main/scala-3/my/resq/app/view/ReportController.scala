package my.resq.app.view

import javafx.collections.FXCollections
import javafx.fxml.FXML
import javafx.scene.chart.{BarChart, PieChart, XYChart}
import javafx.scene.control.Label
import javafx.scene.image.ImageView
import javafx.scene.layout.{GridPane, StackPane}
import my.resq.app.model.{ClaimRecord, Item, User}
import my.resq.app.util.SessionManager
import java.time.Duration
import scalafx.scene.control.Alert
import scalafx.scene.control.Alert.AlertType
import scalafx.application.Platform
import scalafx.Includes.*

@FXML
class ReportController():

  @FXML private var rootPane: StackPane = _
  @FXML private var backgroundImage: ImageView = _
  @FXML private var reportGrid: GridPane = _

  @FXML private var totalDonatedLabel: Label = _
  @FXML private var totalClaimedLabel: Label = _
  @FXML private var mostDonatedItemLabel: Label = _
  @FXML private var avgClaimTimeLabel: Label = _
  @FXML private var sustainabilityLabel: Label = _
  @FXML private var co2SavedLabel: Label = _
  @FXML private var seedMealsLabel: Label = _

  @FXML private var donationPieChart: PieChart = _
  @FXML private var claimPieChart: PieChart = _
  @FXML private var topItemsBarChart: BarChart[String, Number] = _

  @FXML 
  def initialize(): Unit = 
    // Bind background image to rootPane size
    rootPane.sceneProperty().addListener((_, _, scene) => {
      if (scene != null) {
        backgroundImage.fitWidthProperty().bind(scene.widthProperty)
        backgroundImage.fitHeightProperty().bind(scene.heightProperty)
      }
    })

    val currentUserOpt = SessionManager.getCurrentUser
    println(s"[DEBUG] Current user: $currentUserOpt")

    currentUserOpt match {
      case Some(user) =>
        if (user.role == User.UserRole.Admin) {
          println("[DEBUG] Admin access granted")
          loadReport()
        } else {
          println("[DEBUG] Access denied: not admin")
          showAccessDeniedAlert("Access Denied", "Only administrators are allowed to view this report.")
          rootPane.getChildren.clear()
        }
      case None =>
        println("[DEBUG] No active user session found")
        reportGrid.getChildren.clear()
        reportGrid.add(new Label("No active session."), 0, 0)
    }

  private def loadReport(): Unit =
    val allItems = Item.all()
    val itemMap = allItems.map(i => i.id -> i).toMap
    val allClaims = ClaimRecord.all()

    val totalDonated = allItems.size
    val totalClaimed = allClaims.size

    val foodCount = allItems.count(_.itemType == "Food")
    val seedCount = allItems.count(_.itemType == "Seeds")
    val estimatedMeals = foodCount * 3 + seedCount * 5
    val co2SavedKg = foodCount * 0.2 + seedCount * 0.5

    val mostDonated = allItems
      .groupBy(_.name)
      .maxByOption(_._2.size)
      .map(_._1)
      .getOrElse("-")

    val claimDurations: List[Double] = allClaims.flatMap { c =>
      Option(c.item.createdAt).map { created =>
        Duration.between(created, c.claimedAt).toHours.toDouble
      }
    }

    val avgClaimHours =
      if (claimDurations.nonEmpty) claimDurations.sum / claimDurations.size
      else 0.0

    // Update UI labels
    totalDonatedLabel.setText(s"Total Items Donated: $totalDonated")
    totalClaimedLabel.setText(s"Total Items Claimed: $totalClaimed")
    mostDonatedItemLabel.setText(s"Most Donated Item: $mostDonated")
    avgClaimTimeLabel.setText(f"Average Claim Time: $avgClaimHours%.1f hours")
    co2SavedLabel.setText(f"Estimated CO₂ Saved: $co2SavedKg%.1f kg")
    seedMealsLabel.setText(s"🌱 Meals grown from Seeds: $estimatedMeals")

    val sustainability =
      if (seedCount > totalDonated / 2) "High" else "Moderate"
    sustainabilityLabel.setText(s"Sustainable Donations: $sustainability")

    // Pie chart 1: Donation breakdown
    val donationData = FXCollections.observableArrayList[PieChart.Data](
      new PieChart.Data("Food", foodCount),
      new PieChart.Data("Seeds", seedCount)
    )
    donationPieChart.setData(donationData)

    // Pie chart 2: Claimed breakdown
    val claimedItemIds = allClaims.map(_.item.id).toSet
    val claimedFood = allItems.count(i => i.itemType == "Food" && claimedItemIds.contains(i.id))
    val claimedSeeds = allItems.count(i => i.itemType == "Seeds" && claimedItemIds.contains(i.id))
    val claimData = FXCollections.observableArrayList[PieChart.Data](
      new PieChart.Data("Food Claimed", claimedFood),
      new PieChart.Data("Seeds Claimed", claimedSeeds)
    )
    claimPieChart.setData(claimData)

    // Bar chart: Top 5 donated items
    val topItems = allItems
      .groupBy(_.name)
      .view
      .mapValues(_.size)
      .toList
      .sortBy(-_._2)
      .take(5)

    val barSeries = new XYChart.Series[String, Number]()
    barSeries.setName("Top Donated Items")

    topItems.foreach { case (name, count) =>
      barSeries.getData.add(new XYChart.Data[String, Number](name, count))
    }

    topItemsBarChart.getData.clear()
    topItemsBarChart.getData.add(barSeries)


  private def showAccessDeniedAlert(title: String, content: String): Unit =
    Platform.runLater {
      val alert = new Alert(AlertType.Warning)
      alert.title = title
      alert.headerText = None
      alert.contentText = content

      // Set the owner window so the alert appears centered on the current window
      Option(rootPane.getScene).foreach { scene =>
        alert.initOwner(scene.getWindow) // Implicit conversion handles JavaFX -> ScalaFX
      }

      alert.showAndWait()
    }