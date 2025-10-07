package my.resq.app.view

import javafx.fxml.FXML
import javafx.scene.control.Label
import javafx.scene.image.{Image, ImageView}
import javafx.scene.layout.{Background, BackgroundImage, BackgroundPosition, BackgroundRepeat, BackgroundSize, HBox, StackPane, VBox}
import javafx.geometry.{Insets, Pos}
import my.resq.app.model.ClaimRecord
import my.resq.app.util.{Database, SessionManager}
import scalafx.application.Platform
import java.time.LocalDateTime

@FXML
class ClaimHistoryController():

  @FXML private var claimContainer: VBox = _
  @FXML private var rootPane: StackPane = _

  @FXML
  def initialize(): Unit =
    val imageUrl = getClass.getResource("/images/Background.png")
    if imageUrl != null then
      val backgroundImage = new BackgroundImage(
        new Image(imageUrl.toExternalForm),
        BackgroundRepeat.NO_REPEAT,
        BackgroundRepeat.NO_REPEAT,
        BackgroundPosition.CENTER,
        new BackgroundSize(100, 100, true, true, true, true)
      )
      rootPane.setBackground(new Background(backgroundImage))
    else
      println("[WARN] Background.png not found in /images")

    println("[DEBUG] Initializing Claim History Page")

    SessionManager.getCurrentUser match
      case Some(user) =>
        val claims = Database.getUserClaims(user.id)
        println(s"[DEBUG] Found ${claims.length} claims for user ${user.userName}")

        val sortedClaims = claims.sortBy(_.claimedAt)(Ordering[LocalDateTime].reverse)
        var currentDateOpt: Option[java.time.LocalDate] = None

        sortedClaims.foreach { claim =>
          val item = claim.item
          val claimDate = claim.claimedAt.toLocalDate

          if currentDateOpt.forall(_ != claimDate) then
            val dateLabel = new Label(claimDate.toString)
            dateLabel.getStyleClass.add("claim-date-label")
            dateLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 16px; -fx-padding: 10 0 5 10;")
            claimContainer.getChildren.add(dateLabel)
            currentDateOpt = Some(claimDate)

          val card = createClaimCard(claim)
          claimContainer.getChildren.add(card)
        }

      case None =>
        println("[ERROR] No user logged in.")

  private def createClaimCard(record: ClaimRecord): VBox = {
      val container = new VBox()
      container.setSpacing(10)
      container.setPadding(new Insets(10))
      container.setAlignment(Pos.TOP_LEFT)
      container.setStyle("-fx-background-color: #f4f4f4; -fx-border-radius: 10; -fx-background-radius: 10;")

      val title = new Label(s"Item: ${record.item.name}")
      title.setStyle("-fx-font-weight: bold; -fx-font-size: 16px;")

      val imageView = new ImageView()
      imageView.setFitHeight(80)
      imageView.setFitWidth(80)
      imageView.setPreserveRatio(true)

      // Load image asynchronously if present
      record.item.imagePath match {
        case Some(path) =>
          val file = new java.io.File(path)
          if (file.exists()) {
            new Thread(() => {
              val image = new Image(file.toURI.toString, 80, 80, true, true)
              Platform.runLater(() => imageView.setImage(image))
            }).start()
          }
        case None => // No image
      }

      val recipientInfo = new Label(s"Recipient: ${record.recipient.userName}")
      val donorInfo = new Label(s"Donor: ${record.donor.userName}")
      val claimedAt = new Label(s"Claimed At: ${record.claimedAt}")
      val status = new Label(s"Status: ${record.status}")
      status.setStyle("-fx-font-style: italic;")

      val hbox = new HBox(15)
      hbox.setAlignment(Pos.CENTER_LEFT)
      hbox.getChildren.addAll(imageView, new VBox(5, title, recipientInfo, donorInfo, claimedAt, status))

      container.getChildren.add(hbox)
      container
    }