package io.github.devnadeemashraf.tapestry.domain

/**
 * Finds a station's name from the gate the card logged. The rider's own tags win, then the
 * bundled list. [suggest] is a guess from a neighbouring gate and is only ever offered.
 */
class StationBook(
    private val operators: Map<String, String>,
    private val patterns: Map<String, List<Pair<String, String>>>,
) {
    fun operatorName(operator: String): String? = operators[operator]

    fun name(gate: Gate, tags: Map<Gate, String>): String? =
        tags[gate] ?: patterns[gate.operator]?.firstOrNull { (pattern, _) -> matches(pattern, gate.terminal) }?.second

    fun suggest(gate: Gate, tags: Map<Gate, String>): String? =
        tags.entries
            .filter { it.key.operator == gate.operator && it.key != gate }
            .map { it.value to it.key.terminal.commonPrefixWith(gate.terminal).length }
            .filter { it.second >= SAME_STATION_PREFIX }
            .maxByOrNull { it.second }?.first

    /** Known names for this operator. Lucknow comes first when the operator is not mapped yet. */
    fun choices(operator: String): List<String> {
        val mapped = patterns[operator].orEmpty().map { it.second }.distinct().sorted()
        return mapped.ifEmpty { LUCKNOW }
    }

    private fun matches(pattern: String, terminal: String) = pattern.length == terminal.length &&
        pattern.indices.all { pattern[it] == '?' || pattern[it] == terminal[it] }

    companion object {
        private const val SAME_STATION_PREFIX = 4

        fun parse(lines: Sequence<String>): StationBook {
            val operators = mutableMapOf<String, String>()
            val patterns = mutableMapOf<String, MutableList<Pair<String, String>>>()
            for (line in lines) {
                if (line.isBlank() || line.startsWith("#")) continue
                val parts = line.trim().split('|')
                if (line.startsWith("@")) operators[parts[0].drop(1)] = parts[1]
                else patterns.getOrPut(parts[0]) { mutableListOf() } += parts[1] to parts[2]
            }
            return StationBook(operators, patterns)
        }

        /** Red Line, south to north. */
        val LUCKNOW = listOf(
            "CCS Airport", "Amausi", "Transport Nagar", "Krishna Nagar", "Singar Nagar", "Alambagh",
            "Alambagh Bus Station", "Mawaiya", "Durgapuri", "Charbagh", "Hussain Ganj", "Sachivalaya",
            "Hazratganj", "KD Singh Babu Stadium", "Vishwavidyalaya", "IT College", "Badshah Nagar",
            "Lekhraj Market", "Bhootnath Market", "Indira Nagar", "Munshipulia",
        )
    }
}
