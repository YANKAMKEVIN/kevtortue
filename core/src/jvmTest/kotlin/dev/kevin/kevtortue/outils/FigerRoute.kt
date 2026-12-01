package dev.kevin.kevtortue.outils

import dev.kevin.kevtortue.domain.campaign.Campaign
import dev.kevin.kevtortue.domain.generator.LevelGenerator
import dev.kevin.kevtortue.domain.solver.Deducer
import dev.kevin.kevtortue.domain.solver.Solver
import dev.kevin.kevtortue.domain.solver.Verdict
import kotlin.test.Test

/**
 * Outil de conception : génère les lagunes 5 à 60 de la route avec leurs paramètres, vérifie qu'elles ont
 * une solution unique, et imprime les lignes à recopier dans `CampaignLevels.ROWS`. À lancer avec
 * `KEV_FIGER=1 ./gradlew :core:jvmTest --tests '*FigerRoute*' -i`.
 */
class FigerRoute {
    @Test
    fun `fige les lagunes de la route`() {
        if (System.getenv("KEV_FIGER") == null) return
        val lines = ArrayList<String>()
        for (number in FIRST_GENERATED..Campaign.LEVELS) {
            val level = LevelGenerator.generate(Campaign.params(number), Campaign.seed(number))
            check(Solver.count(level).verdict == Verdict.UNIQUE) { "Niveau $number ambigu" }
            val d = Deducer.solve(level)
            println("niveau $number : ${level.width}x${level.height}, ${d.hypotheses} hypothèses, ${d.steps} déductions")
            lines += "            \"${level.encode().joinToString("/")}\","
        }
        println(lines.joinToString("\n"))
    }

    private companion object {
        const val FIRST_GENERATED = 5
    }
}
