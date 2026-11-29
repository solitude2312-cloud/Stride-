package com.example.domain

object MonologueEngine {
    fun pickLine(
        pack: CharacterPack,
        trigger: CharacterTrigger,
        category: TaskCategory? = null,
        taskTitle: String = "your session",
        progress: UserProgress,
        recentLines: List<String>
    ): Pair<String, List<String>> {
        val keysToCheck = buildList {
            if (trigger.supportsCategoryVariants && category != null) {
                add("${trigger.key}_${category.key}")
            }
            add(trigger.key)
        }

        val candidates = keysToCheck
            .asSequence()
            .mapNotNull { pack.lines[it] }
            .firstOrNull { it.isNotEmpty() }
            ?: LocalCharacterTemplates.defaultFallbackLines(trigger, category)

        val recentSet = recentLines.takeLast(3).toSet()
        val nonRepeating = candidates.filterNot { raw ->
            val rendered = renderPlaceholders(raw, taskTitle, progress)
            raw in recentSet || rendered in recentSet
        }
        val pool = if (nonRepeating.isNotEmpty()) nonRepeating else candidates
        val chosenRaw = pool.random()
        val rendered = renderPlaceholders(chosenRaw, taskTitle, progress)
        val updatedRecent = (recentLines + chosenRaw).takeLast(3)
        return rendered to updatedRecent
    }

    fun renderPlaceholders(
        template: String,
        taskTitle: String,
        progress: UserProgress
    ): String {
        val levelStr = ProgressionEngine.levelFromXp(progress.overallXp).toString()
        return template
            .replace("{task}", taskTitle.ifBlank { "this block" })
            .replace("{streak}", progress.dailyStreak.toString())
            .replace("{level}", levelStr)
            .replace("{hp}", progress.hp.toString())
            .replace("{sp}", progress.shieldPoints.toString())
            .trim()
    }

    fun sanitizeLine(raw: String): String {
        // Strip surrogate-pair emojis / dingbats while preserving punctuation and placeholders
        val sb = StringBuilder()
        var i = 0
        while (i < raw.length) {
            val cp = raw.codePointAt(i)
            val charCount = Character.charCount(cp)
            val isEmoji = (cp in 0x1F300..0x1FAFF) || (cp in 0x2600..0x27BF) || cp == 0xFE0F
            if (!isEmoji) {
                sb.appendCodePoint(cp)
            }
            i += charCount
        }
        val cleaned = sb.toString().replace(Regex("\\s+"), " ").trim()
        val words = cleaned.split(" ").filter { it.isNotBlank() }
        return if (words.size > 40) {
            words.take(40).joinToString(" ").trimEnd(',', ';') + "."
        } else {
            cleaned
        }
    }
}
