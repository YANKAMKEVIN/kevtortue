package dev.kevin.kevtortue.domain.model

/** Ce que le joueur a peint sur une case : rien, de l'eau, ou du sable sûr (un repère « ici, c'est une île »). */
enum class Mark { EMPTY, WATER, SAND }

/**
 * Une lagune à peindre : [width] x [height] cases numérotées ligne par ligne (`i = y * width + x`).
 * [clues] associe à certaines cases la taille de l'île qui y germe ([MYSTERY] : taille inconnue).
 * [reefs] sont des cases d'eau déjà posées (les récifs), que le joueur ne change pas.
 */
data class Level(
    val width: Int,
    val height: Int,
    val clues: Map<Int, Int>,
    val reefs: Set<Int> = emptySet(),
) {
    val size: Int get() = width * height

    /** Vrai si au moins une île a une taille inconnue. */
    val mystery: Boolean get() = clues.values.any { it == MYSTERY }

    /** Nombre de cases d'eau de la solution, s'il se déduit des nombres (`null` avec une bouée mystère). */
    val waterCount: Int? get() = if (mystery) null else size - clues.values.sum()

    private val links: Array<IntArray> by lazy { Array(size) { i -> computeNeighbors(i) } }

    fun x(i: Int): Int = i % width

    fun y(i: Int): Int = i / width

    fun index(
        x: Int,
        y: Int,
    ): Int = y * width + x

    fun isClue(i: Int): Boolean = i in clues

    /** Case que le toucher ne change pas : un nombre ou un récif. */
    fun isFixed(i: Int): Boolean = i in clues || i in reefs

    /** Voisines orthogonales de la case [i]. */
    fun neighbors(i: Int): IntArray = links[i]

    private fun computeNeighbors(i: Int): IntArray {
        val x = x(i)
        val y = y(i)
        val list = ArrayList<Int>(4)
        if (y > 0) list += i - width
        if (x > 0) list += i - 1
        if (x < width - 1) list += i + 1
        if (y < height - 1) list += i + width
        return list.toIntArray()
    }

    /** Les blocs de 2 x 2 cases, chacun par sa case en haut à gauche. */
    fun squares(): List<IntArray> =
        (0 until height - 1).flatMap { y ->
            (0 until width - 1).map { x ->
                val i = index(x, y)
                intArrayOf(i, i + 1, i + width, i + width + 1)
            }
        }

    /** Le niveau en texte, une ligne par rangée : chiffre, `?` (mystère), `~` (récif) ou `.`. */
    fun encode(): List<String> =
        (0 until height).map { y ->
            (0 until width).joinToString("") { x ->
                val i = index(x, y)
                when {
                    i in reefs -> "~"
                    clues[i] == MYSTERY -> "?"
                    i in clues -> clueChar(clues.getValue(i)).toString()
                    else -> "."
                }
            }
        }

    companion object {
        /** Valeur d'une bouée mystère : l'île existe, sa taille est à trouver. */
        const val MYSTERY = 0

        /** Plus grande île possible (les nombres s'écrivent 1 à 9, puis A, B, C…). */
        const val MAX_CLUE = 15

        private const val DIGITS = 9

        fun clueChar(value: Int): Char = if (value <= DIGITS) '0' + value else 'A' + (value - DIGITS - 1)

        /** Relit un niveau écrit par [encode]. */
        fun parse(rows: List<String>): Level {
            require(rows.isNotEmpty() && rows.all { it.length == rows[0].length }) { "Lignes inégales" }
            val width = rows[0].length
            val clues = HashMap<Int, Int>()
            val reefs = HashSet<Int>()
            rows.forEachIndexed { y, row ->
                row.forEachIndexed { x, c ->
                    val i = y * width + x
                    when (c) {
                        '.' -> Unit
                        '~' -> reefs += i
                        '?' -> clues[i] = MYSTERY
                        in '1'..'9' -> clues[i] = c - '0'
                        in 'A'..'F' -> clues[i] = c - 'A' + DIGITS + 1
                        else -> throw IllegalArgumentException("Caractère inconnu : $c")
                    }
                }
            }
            return Level(width, rows.size, clues, reefs)
        }
    }
}
