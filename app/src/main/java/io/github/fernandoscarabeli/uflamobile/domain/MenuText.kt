package io.github.fernandoscarabeli.uflamobile.domain

private val SPACES = Regex("[\\s\\u00A0]+")
private val DISH_SEPARATOR = Regex("\\s+/\\s*|\\s*/\\s+")
private val WITH = Regex("\\bc/\\s*", RegexOption.IGNORE_CASE)
private val WITHOUT = Regex("\\bs/\\s*", RegexOption.IGNORE_CASE)
private val SPACE_BEFORE_MARK = Regex("\\s+([:,;.)])")
private val EDGES = charArrayOf(' ', ',', ';', '.', '-', '/', ':')

/** Uma destas diz que o texto é em português, ou que avisa de um ingrediente. Aí ele fica. */
private val KEPT_WORDS = "com contem contains contain sem de da das dos ao em para pode may".split(' ').toSet()

/** Depois destas, o que vem ainda é do prato: "Torta de frango e cream cheese". */
private val JOINING_WORDS = KEPT_WORDS + "e ou a as os no na nos nas".split(' ')

/** Ingrediente que em português também se escreve assim. Sempre fica, por causa de alergia. */
private val BORROWED_INGREDIENT = Regex("\\b(cream cheese|sour cream)\\b", RegexOption.IGNORE_CASE)

/** O RU traduz os pratos pro inglês, à mão. Só entra aqui palavra que não existe em português. */
private val ENGLISH_WORDS = (
    "and with in of the on style " +
        "rice beans bean lentil lentils chickpea chickpeas pea peas soy corn cornmeal flour wheat oats noodles " +
        "beef pork chicken fish meat meatballs meatball steak rump sausage sausages turkey ham ribs loin tenderloin " +
        "egg eggs cheese milk cream butter creamy tuna shrimp liver strips strip cubes diced ground minced shredded " +
        "salad lettuce cabbage carrot carrots beet beets beetroot cucumber cucumbers tomato tomatoes onion onions " +
        "garlic pepper peppers potato potatoes cassava yam pumpkin squash zucchini eggplant okra chayote broccoli " +
        "cauliflower spinach kale collard greens arugula watercress chicory radish mushroom mushrooms vegetable " +
        "vegetables leaf leaves leafy mixed olives parsley coriander chives seeds peanut peanuts nuts chestnuts " +
        "pineapple apple orange watermelon melon papaya grape grapes strawberry lemon lime fruit fruits juice " +
        "sauce gravy soup stew stewed broth pie shepherd shepherds casserole stuffed breaded roast roasted grilled " +
        "fried baked boiled braised steamed sauteed cooked mashed grated crispy crunchy smoked fresh raw sliced " +
        "white red green black purple yellow brown sweet sour spicy hot whole dried toasted bread cake " +
        "pudding dessert oil olive plant based slaw swiss chard christmas lasagna stroganoff starch extract"
    ).split(' ').toSet()

/** Os pratos de uma célula do cardápio, um por item, sem a tradução e sem GRITAR. */
internal fun dishesOf(cell: String): List<String> {
    val lines = cell.lines()
        .map { it.replace(WITH, "com ").replace(WITHOUT, "sem ").replace(SPACES, " ").trim() }
        .filter { line -> line.any(Char::isLetter) }
    val translated = lines.map { line ->
        val text = line.withoutTranslation()
        val losesIngredient = BORROWED_INGREDIENT in line && BORROWED_INGREDIENT !in text
        if (losesIngredient) line else text
    }
    // Se tudo parece inglês, é melhor mostrar do que esconder.
    val kept = translated
        .filterNot { it.isBlank() || (it.hasOnlyEnglish() && BORROWED_INGREDIENT !in it) }
        .ifEmpty { lines }
    return kept.flatMap { it.splitDishes() }
        .map { it.replace(SPACE_BEFORE_MARK, "$1").trim(*EDGES).asSentence() }
        .filter { dish -> dish.any(Char::isLetter) }
        .distinct()
}

/** Tira a tradução, que quase sempre vem entre parênteses. Parêntese sem par também aparece, dos dois lados. */
private fun String.withoutTranslation(): String {
    var text = ""
    var index = 0
    while (index < length) {
        when (this[index]) {
            '(' -> {
                val end = closingIndex(index)
                val inside = substring(index + 1, end ?: length).withoutTranslation()
                text = text.withoutEnglishTail()
                if (inside.isNotEmpty() && !inside.isEnglish()) text = "${text.trimEnd()} ($inside) "
                index = end ?: length
            }

            ')' -> text = text.withoutEnglishTail(minWords = 1)

            else -> text += this[index]
        }
        index++
    }
    return text.withoutEnglishTail().replace(SPACES, " ").trim()
}

private fun String.closingIndex(start: Int): Int? {
    var depth = 0
    for (index in start until length) {
        if (this[index] == '(') depth++
        if (this[index] == ')' && --depth == 0) return index
    }
    return null
}

/**
 * "Pepino Cucumber" vira "Pepino". Um número antes da tradução é o "(" digitado sem Shift. Depois de "contém",
 * "com", "e" e parecidas vem ingrediente, então nada sai.
 */
private fun String.withoutEnglishTail(minWords: Int = 2): String {
    val words = trim().split(' ')
    val kept = words.dropLastWhile { it.hasOnlyEnglish() }
    if (kept.isEmpty() || words.size - kept.size < minWords) return this
    if (kept.last().normalizedWords().any { it in JOINING_WORDS }) return this
    return (if (kept.size > 1 && kept.last().all(Char::isDigit)) kept.dropLast(1) else kept).joinToString(" ")
}

private fun String.isEnglish(): Boolean {
    val words = normalizedWords()
    return words.any { it in ENGLISH_WORDS } && words.none { it in KEPT_WORDS }
}

private fun String.hasOnlyEnglish(): Boolean = normalizedWords().let { words ->
    words.isNotEmpty() && words.all { it in ENGLISH_WORDS }
}

/** Uma barra entre parênteses faz parte do prato. */
private fun String.splitDishes(): List<String> = if ('(' in this) listOf(this) else split(DISH_SEPARATOR)

private fun String.asSentence(): String = lowercase().replaceFirstChar(Char::titlecase)
