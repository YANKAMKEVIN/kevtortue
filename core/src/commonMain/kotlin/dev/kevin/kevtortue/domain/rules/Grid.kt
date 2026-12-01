package dev.kevin.kevtortue.domain.rules

import dev.kevin.kevtortue.domain.model.GameState
import dev.kevin.kevtortue.domain.model.Level
import dev.kevin.kevtortue.domain.model.Mark

/**
 * La lagune vue par la logique : chaque case est inconnue, de l'eau ou de la terre (île).
 * Les nombres sont de la terre, les récifs de l'eau. Sert aux règles, au solveur et aux indices.
 */
class Grid(
    val level: Level,
    val cells: IntArray,
) {
    operator fun get(i: Int): Int = cells[i]

    operator fun set(
        i: Int,
        value: Int,
    ) {
        cells[i] = value
    }

    fun copy(): Grid = Grid(level, cells.copyOf())

    val unknowns: Int get() = cells.count { it == UNKNOWN }

    companion object {
        const val UNKNOWN = 0
        const val WATER = 1
        const val LAND = 2

        /** Lagune vierge : seuls les nombres (terre) et les récifs (eau) sont connus. */
        fun fresh(level: Level): Grid =
            Grid(
                level,
                IntArray(level.size) { i ->
                    when {
                        level.isClue(i) -> LAND
                        i in level.reefs -> WATER
                        else -> UNKNOWN
                    }
                },
            )

        /** Ce que le joueur a peint ; une case vide est inconnue, ou de la terre si [emptyIsLand]. */
        fun of(
            state: GameState,
            emptyIsLand: Boolean = false,
        ): Grid {
            val level = state.level
            return Grid(
                level,
                IntArray(level.size) { i ->
                    when {
                        level.isClue(i) -> LAND
                        state.marks[i] == Mark.WATER -> WATER
                        state.marks[i] == Mark.SAND -> LAND
                        emptyIsLand -> LAND
                        else -> UNKNOWN
                    }
                },
            )
        }

        /** Une solution écrite en eau (`true`) / terre. */
        fun solved(
            level: Level,
            water: BooleanArray,
        ): Grid = Grid(level, IntArray(level.size) { if (water[it]) WATER else LAND })
    }
}

/** Un groupe de cases voisines de même nature, ses nombres et ses cases inconnues voisines (libertés). */
class Group(
    val cells: IntArray,
    val clues: IntArray,
    val liberties: IntArray,
) {
    val size: Int get() = cells.size

    /** Taille annoncée par l'unique nombre du groupe ; `null` sans nombre ou avec plusieurs. */
    fun value(level: Level): Int? = if (clues.size == 1) level.clues.getValue(clues[0]) else null
}

/** Les groupes de terre et d'eau d'une grille, calculés en un passage. */
class Analysis(
    val grid: Grid,
) {
    val level: Level get() = grid.level
    val landOf = IntArray(grid.level.size) { -1 }
    val waterOf = IntArray(grid.level.size) { -1 }
    val land: List<Group> = groups(Grid.LAND, landOf)
    val water: List<Group> = groups(Grid.WATER, waterOf)

    private fun groups(
        kind: Int,
        label: IntArray,
    ): List<Group> {
        val level = grid.level
        val result = ArrayList<Group>()
        val stack = IntArray(level.size)
        val seenLiberty = IntArray(level.size) { -1 }
        for (start in 0 until level.size) {
            if (grid[start] != kind || label[start] >= 0) continue
            val id = result.size
            val members = ArrayList<Int>()
            val clues = ArrayList<Int>()
            val liberties = ArrayList<Int>()
            var top = 0
            stack[top++] = start
            label[start] = id
            while (top > 0) {
                val c = stack[--top]
                members += c
                if (level.isClue(c)) clues += c
                for (n in level.neighbors(c)) {
                    when {
                        grid[n] == kind && label[n] < 0 -> {
                            label[n] = id
                            stack[top++] = n
                        }
                        grid[n] == Grid.UNKNOWN && seenLiberty[n] != id -> {
                            seenLiberty[n] = id
                            liberties += n
                        }
                    }
                }
            }
            result += Group(members.sorted().toIntArray(), clues.sorted().toIntArray(), liberties.sorted().toIntArray())
        }
        return result
    }
}
