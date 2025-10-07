package my.resq.app.view

import javafx.fxml.FXML
import javafx.scene.control.{Button, Label, ListView}
import javafx.scene.image.{Image, ImageView}
import javafx.scene.layout.{AnchorPane, FlowPane}
import my.resq.app.model.{Item, ClaimRecord, DonationRecord, FoodItem}
import my.resq.app.util.SessionManager
import java.io.File

@FXML
class DashboardController():

  // FXML references
  @FXML private var rootPane: AnchorPane = _
  @FXML private var backgroundImage: ImageView = _
  @FXML private var welcomeLabel: Label = _
  @FXML private var recentClaimsList: ListView[String] = _
  @FXML private var donationImpactLabel: Label = _
  @FXML private var expiringItemsList: ListView[Item] = _
  @FXML private var nutritionEarnedLabel: Label = _
  @FXML private var activityListView: ListView[String] = _
  @FXML private var dashboardFlowPane: FlowPane = _
  @FXML private var expiringImageView: ImageView = _
  @FXML private var expiringNameLabel: Label = _
  @FXML private var leftButton: Button = _
  @FXML private var rightButton: Button = _

  private var expiringItems: Seq[Item] = Seq.empty
  private var currentIndex: Int = 0

  @FXML private def initialize(): Unit =
    try
      println("[DEBUG] Initializing DashboardController...")
      setupBackground()
      setupDashboardData()
    catch
      case e: Exception =>
        println("[ERROR] Initialization failed: " + e.getMessage)
        e.printStackTrace()

  private def setupBackground(): Unit =
    try
      val imageUrl = getClass.getResource("/images/DashboardBackground.png")
      if imageUrl == null then
        println("[WARN] Background image not found!")
        return

      val image = new Image(imageUrl.toExternalForm)
      backgroundImage.setImage(image)

      backgroundImage.fitWidthProperty().bind(rootPane.widthProperty())
      backgroundImage.fitHeightProperty().bind(rootPane.heightProperty())
    catch
      case e: Exception =>
        println("[ERROR] Failed to load banner image: " + e.getMessage)
        e.printStackTrace()

  private def setupDashboardData(): Unit =
    val userOpt = SessionManager.getCurrentUser
    val name = userOpt.map(_.userName).getOrElse("Guest")
    val role = userOpt.map(_.role).getOrElse("User")

    welcomeLabel.setText(s"WELCOME, $name! ($role)")
    loadRecentClaims()
    loadDonationImpact()
    loadExpiringItems()
    loadNutritionEarned()
    loadRecentActivity()

  private def loadRecentClaims(): Unit =
    val recentClaims = ClaimRecord.findByUser(SessionManager.getCurrentUser.map(_.id).getOrElse(0L))
      .sortBy(_.claimedAt)(Ordering[java.time.LocalDateTime].reverse)
      .take(5)
      .map(claim => s"${claim.item.name} claimed on ${claim.claimedAt.toLocalDate}")
    recentClaimsList.getItems.setAll(recentClaims: _*)

  private def loadDonationImpact(): Unit =
    val userId = SessionManager.getCurrentUser.map(_.id).getOrElse(0L)
    val totalDonated = DonationRecord.findByUser(userId).size
    donationImpactLabel.setText(s"You’ve contributed to $totalDonated donations!")

  private def loadExpiringItems(): Unit =
    val today = java.time.LocalDate.now()
    val cutoff = today.plusDays(7)
    expiringItems = Item.all()
      .filter(i => !i.isClaimed)
      .filter(i => i.expiryDate.exists(d => !d.isBefore(today) && !d.isAfter(cutoff)))
      .take(10)

    currentIndex = 0
    updateExpiringDisplay()

    leftButton.setOnAction(_ =>
      if expiringItems.nonEmpty then
        currentIndex = (currentIndex - 1 + expiringItems.length) % expiringItems.length
        updateExpiringDisplay()
    )

    rightButton.setOnAction(_ =>
      if expiringItems.nonEmpty then
        currentIndex = (currentIndex + 1) % expiringItems.length
        updateExpiringDisplay()
    )

  private def updateExpiringDisplay(): Unit =
    if expiringItems.isEmpty then
      expiringNameLabel.setText("No expiring items.")
      expiringImageView.setImage(null)
    else
      val item = expiringItems(currentIndex)
      expiringNameLabel.setText(item.name)

      // Debug logging
      println(s"[DEBUG] Loading image for item: ${item.name}")
      println(s"[DEBUG] Item ID: ${item.id}")
      println(s"[DEBUG] Image path from DB: ${item.imagePath}")

      item.imagePath match
        case Some(imagePath) if imagePath.nonEmpty =>
          // Try multiple loading strategies
          var imageLoaded = false

          // Strategy 1: Try as absolute path first
          val absoluteFile = new File(imagePath)
          if absoluteFile.exists() then
            println(s"[DEBUG] Loading from absolute path: ${absoluteFile.getAbsolutePath}")
            expiringImageView.setImage(new Image(absoluteFile.toURI.toString))
            imageLoaded = true
          else
            // Strategy 2: Try relative to current directory
            val relativeToWorkingDir = new File(System.getProperty("user.dir"), imagePath)
            if relativeToWorkingDir.exists() then
              println(s"[DEBUG] Loading from working dir: ${relativeToWorkingDir.getAbsolutePath}")
              expiringImageView.setImage(new Image(relativeToWorkingDir.toURI.toString))
              imageLoaded = true
            else
              // Strategy 3: Try relative to user.home (common on some systems)
              val relativeToHome = new File(System.getProperty("user.home"), imagePath)
              if relativeToHome.exists() then
                println(s"[DEBUG] Loading from home dir: ${relativeToHome.getAbsolutePath}")
                expiringImageView.setImage(new Image(relativeToHome.toURI.toString))
                imageLoaded = true
              else
                println(s"[DEBUG] Image file not found at any location:")
                println(s"  - Absolute: ${absoluteFile.getAbsolutePath} (exists: ${absoluteFile.exists()})")
                println(s"  - Working dir: ${relativeToWorkingDir.getAbsolutePath} (exists: ${relativeToWorkingDir.exists()})")
                println(s"  - Home dir: ${relativeToHome.getAbsolutePath} (exists: ${relativeToHome.exists()})")

          // If none of the strategies worked, fall back to default
          if !imageLoaded then
            loadFallbackImage()

        case _ =>
          println(s"[DEBUG] No image path found for item: ${item.name}")
          loadFallbackImage()

  private def loadFallbackImage(): Unit =
    val fallback = getClass.getResource("/images/default_food.png")
    if fallback != null then
      expiringImageView.setImage(new Image(fallback.toExternalForm))
    else
      println("[WARN] No fallback image found!")
      expiringImageView.setImage(null)

  private def loadNutritionEarned(): Unit =
    val userId = SessionManager.getCurrentUser.map(_.id).getOrElse(0L)
    val totalCalories = ClaimRecord.findByUser(userId)
      .collect {
        case claim: ClaimRecord if claim.item.isInstanceOf[FoodItem] =>
          val foodItem = claim.item.asInstanceOf[FoodItem]
          foodItem.nutritionInfo.map(_.calories).getOrElse(0.0)
      }
      .sum

    nutritionEarnedLabel.setText(f"Total calories earned: $totalCalories%.2f kcal")

  private def loadRecentActivity(): Unit =
    val activity = ClaimRecord.all()
      .sortBy(_.claimedAt)(Ordering[java.time.LocalDateTime].reverse)
      .take(5)
      .map(c => s"${c.item.name} claimed by ${c.recipient.userName} on ${c.claimedAt.toLocalDate}")
    activityListView.getItems.setAll(activity: _*)