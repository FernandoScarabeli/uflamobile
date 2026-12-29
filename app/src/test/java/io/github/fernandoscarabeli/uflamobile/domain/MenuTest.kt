package io.github.fernandoscarabeli.uflamobile.domain

import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class MenuTest {
    private val monday = LocalDate.of(2030, 3, 4)
    private val meal = Meal(main = listOf("Peixe"))

    private fun menu(day: LocalDate, lunch: Boolean = true, dinner: Boolean = true) =
        DayMenu(day, meal.takeIf { lunch }, meal.takeIf { dinner })

    private fun List<DatedMeal>.names() = map { "${it.date.dayOfMonth} ${it.kind}" }

    @Test
    fun `the next meal changes when the restaurant closes`() {
        val menus = listOf(menu(monday.plusDays(1), dinner = false), menu(monday))

        fun at(time: String) = menus.upcomingMeals(LocalDateTime.parse("2030-03-04T$time")).names()
        assertEquals(listOf("4 LUNCH", "4 DINNER", "5 LUNCH"), at("12:59"))
        assertEquals(listOf("4 DINNER", "5 LUNCH"), at("13:00"))
        assertEquals(listOf("5 LUNCH"), at("19:00"))
    }

    @Test
    fun `only what came out and can still be eaten is new`() {
        val noon = monday.atTime(12, 0)
        val lunch = listOf(menu(monday, dinner = false))
        val both = listOf(menu(monday))

        assertEquals(emptyList<DatedMeal>(), releasedMeals(emptyList(), both, noon))
        assertEquals(listOf("4 DINNER"), releasedMeals(lunch, both, noon).names())
        assertEquals(emptyList<DatedMeal>(), releasedMeals(both, both, noon))
        assertEquals(listOf("4 LUNCH", "4 DINNER"), releasedMeals(listOf(DayMenu(monday)), both, noon).names())
        assertEquals(listOf("4 DINNER"), releasedMeals(listOf(DayMenu(monday)), both, monday.atTime(14, 0)).names())
    }

    @Test
    fun `splits the dishes and removes the translation`() {
        assertEquals(listOf("Iscas bovinas"), dishesOf("Iscas Bovinas ( beef strips )"))
        assertEquals(listOf("Arroz", "Feijão"), dishesOf("ARROZ  ( rice )\nFEIJÃO ( beans )"))
        assertEquals(listOf("Repolho", "Pepino"), dishesOf("Repolho / Pepino"))
        assertEquals(listOf("Pepino"), dishesOf("Pepino  Cucumber )"))
        assertEquals(
            listOf("Mix de folhas com abacaxi"),
            dishesOf("Mix de folhas com abacaxi 9 mixed leafy greens with pineapple )")
        )
        assertEquals(listOf("Lentilha com legumes"), dishesOf("Lentilha com legumes ( (lentils with vegetables)"))
        assertEquals(listOf("Frango com milho"), dishesOf("Frango com milho\n( chicken with corn )"))
        assertEquals(
            listOf("Salada mix de folhosos: repolho branco, pepino"),
            dishesOf("Salada mix de folhosos  ( mixed leaf salad ): Repolho branco, pepino ( white cabbage, cucumber )")
        )
    }

    @Test
    fun `survives what the restaurant really types`() {
        assertEquals(
            listOf("Abobrinha recheada com proteína de soja"),
            dishesOf("Abobrinha recheada c/ proteína de soja")
        )
        assertEquals(listOf("Bolo sem leite"), dishesOf("Bolo s/ leite"))
        assertEquals(
            listOf("Lombo ao molho agridoce", "Mix de folhosos"),
            dishesOf("Lombo ao molho agridoce sweet and sour pork loin\nMix de folhosos mixed leafy greens")
        )
        assertEquals(
            listOf("Salada tropical (alface, cenoura ralada, milho)"),
            dishesOf("Salada tropical (alface(lettuce), cenoura ralada ( grated carrots), milho (corn)")
        )
        assertEquals(
            listOf("Repolho roxo, milho e azeite"),
            dishesOf("Repolho roxo, milho e azeite ( red cabbage, corn e olive oil )")
        )
    }

    @Test
    fun `keeps ingredients and whatever it is not sure about`() {
        assertEquals(
            listOf("Salada de grão de bico (grão de bico, cenoura, azeite)"),
            dishesOf("Salada de grão de bico ( grão de bico, cenoura, azeite )")
        )
        assertEquals(listOf("Risoto (contém cogumelo shimeji)"), dishesOf("Risoto ( contém cogumelo shimeji )"))
        assertEquals(listOf("Molho (contains soy milk)"), dishesOf("Molho ( contains soy milk )"))
        assertEquals(listOf("Torta (contains peanuts)"), dishesOf("Torta ( contains peanuts )"))
        for (dish in listOf(
            "Torta de frango e cream cheese",
            "Torta de frango com cream cheese",
            "Torta de frango, cream cheese",
            "Torta de frango (cream cheese)",
            "Batata ou sour cream",
            "Bolo e peanut butter"
        )) {
            assertEquals(listOf(dish), dishesOf(dish))
        }
        assertEquals(listOf("Torta de frango", "Cream cheese"), dishesOf("Torta de frango / cream cheese"))
        assertEquals(listOf("Torta de frango", "Cream cheese"), dishesOf("Torta de frango\nCream cheese"))
        assertEquals(
            listOf("Torta de frango e cream cheese"),
            dishesOf("Torta de frango e cream cheese ( chicken and cream cheese pie )")
        )
        assertEquals(listOf("Grilled chicken"), dishesOf("Grilled chicken"))
        assertEquals(emptyList<String>(), dishesOf(" - \n\n"))
    }
}
