package my.resq.app.model

import upickle.default.{ReadWriter, macroRW}
import my.resq.app.util.Database

case class NutritionInfo(
                          calories: Double = 0.0,
                          carbohydrates: Double = 0.0,
                          protein: Double = 0.0,
                          fat: Double = 0.0,
                          sodium: Double = 0.0,
                          vitamins: String = "",
                          minerals: String = "",
                          fiber: Double = 0.0
                        ) extends Database:
  def toDisplayString: String = 
    f"""
       |Calories: ${calories}%.2f kcal
       |Carbohydrates: ${carbohydrates}%.2f g
       |Protein: ${protein}%.2f g
       |Fat: ${fat}%.2f g
       |Fiber: ${fiber}%.2f g
       |Sodium: ${sodium}%.2f mg
       |Vitamins: $vitamins
       |Minerals: $minerals
       |""".stripMargin.trim

object NutritionInfo extends Database:
  implicit val rw: ReadWriter[NutritionInfo] = macroRW

  private val basePer100g: Map[String, NutritionInfo] = Map(
    "chicken" -> NutritionInfo(239, 0, 27, 14, 70, "B6,B12", "Zinc,Phosphorus", 0),
    "broccoli" -> NutritionInfo(34, 7, 3, 0.4, 33, "C,K", "Calcium,Iron", 2.6),
    "rice" -> NutritionInfo(130, 28, 2.7, 0.3, 1, "B1", "Selenium", 0.4),
    "egg" -> NutritionInfo(155, 1.1, 13, 11, 124, "A,B2,B12", "Iron,Zinc", 0),
    "apple" -> NutritionInfo(52, 14, 0.3, 0.2, 1, "C", "Potassium", 2.4),
    "banana" -> NutritionInfo(89, 23, 1.1, 0.3, 1, "B6,C", "Magnesium", 2.6),
    "bread" -> NutritionInfo(265, 49, 9, 3.2, 490, "B1", "Iron", 2.4),
    "carrot" -> NutritionInfo(41, 10, 0.9, 0.2, 69, "A,K", "Potassium", 2.8),
    "potato" -> NutritionInfo(77, 17, 2, 0.1, 6, "C,B6", "Potassium,Magnesium", 2.2),
    "tofu" -> NutritionInfo(76, 1.9, 8, 4.8, 7, "B1", "Calcium,Iron", 0.3),
    "spinach" -> NutritionInfo(23, 3.6, 2.9, 0.4, 79, "A,C,K", "Iron,Magnesium", 2.2),
    "orange" -> NutritionInfo(47, 12, 0.9, 0.1, 0, "C", "Calcium,Potassium", 2.4),
    "beef" -> NutritionInfo(250, 0, 26, 17, 72, "B12,B6", "Zinc,Iron", 0),
    "cheese" -> NutritionInfo(402, 1.3, 25, 33, 621, "A,B2,B12", "Calcium,Phosphorus", 0),
    "milk" -> NutritionInfo(42, 5, 3.4, 1, 44, "B12,D", "Calcium,Phosphorus", 0),
    "tomato" -> NutritionInfo(18, 3.9, 0.9, 0.2, 5, "C,K", "Potassium", 1.2),
    "onion" -> NutritionInfo(40, 9.3, 1.1, 0.1, 4, "B6,C", "Manganese,Potassium", 1.7),
    "mushroom" -> NutritionInfo(22, 3.3, 3.1, 0.3, 5, "D,B3", "Selenium,Copper", 1),
    "yogurt" -> NutritionInfo(59, 3.6, 10, 0.4, 36, "B12,B2", "Calcium,Phosphorus", 0),
    "lentils" -> NutritionInfo(116, 20, 9, 0.4, 2, "B9,B1", "Iron,Magnesium", 7.9)
  )

  def estimateFromNameAndWeight(name: String, grams: Double): Option[NutritionInfo] = 
    basePer100g.get(name.toLowerCase).map { per100 =>
      NutritionInfo(
        calories = per100.calories * grams / 100,
        carbohydrates = per100.carbohydrates * grams / 100,
        protein = per100.protein * grams / 100,
        fat = per100.fat * grams / 100,
        sodium = per100.sodium * grams / 100,
        vitamins = per100.vitamins,
        minerals = per100.minerals,
        fiber = per100.fiber * grams / 100
      )
    }