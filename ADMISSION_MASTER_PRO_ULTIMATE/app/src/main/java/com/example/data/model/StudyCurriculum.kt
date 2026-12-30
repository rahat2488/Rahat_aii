package com.example.data.model

object StudyCurriculum {

    val routine22Days: List<DayPlan> = listOf(
        DayPlan(1, "দিন ১", "Noun", "বিলাসী", "ভাষা আন্দোলন"),
        DayPlan(2, "দিন ২", "Pronoun ও Determiner", "দ্বিরুক্ত শব্দ", "মুক্তিযুদ্ধের পটভূমি"),
        DayPlan(3, "দিন ৩", "Adjective ও Degree", "অপরিচিতা", "মুক্তিযুদ্ধ ও স্বাধীনতা সংগ্রাম"),
        DayPlan(4, "দিন ৪", "Verb", "বানান শুদ্ধি", "বাংলাদেশের ইতিহাস ও ঐতিহ্য"),
        DayPlan(5, "দিন ৫", "Subject-Verb Agreement", "তাহারেই মনে পড়ে", "সংবিধান"),
        DayPlan(6, "দিন ৬", "Tense", "সমাস", "সরকার ব্যবস্থা ও জাতীয় সংসদ"),
        DayPlan(7, "দিন ৭", "Right Form of Verbs", "যৌবনের গান", "বিচার বিভাগ ও প্রশাসন"),
        DayPlan(8, "দিন ৮", "Voice", "সন্ধি", "অর্থনীতি ও বাজেট"),
        DayPlan(9, "দিন ৯", "Narration", "গদ্য-পদ্যের কবি-সাহিত্যিক", "অর্থনৈতিক সমীক্ষা ও সূচক"),
        DayPlan(10, "দিন ১০", "Clause ও Phrase", "উপসর্গ ও অনুসর্গ", "ভূগোল ও পরিবেশ"),
        DayPlan(11, "দিন ১১", "Conditional ও Subjunctive", "পারিভাষিক শব্দ", "বাংলাদেশের নৃগোষ্ঠী ও সংস্কৃতি"),
        DayPlan(12, "দিন ১২", "Modifier", "সহপাঠ ১", "আন্তর্জাতিক সংস্থা ও চুক্তি"),
        DayPlan(13, "দিন ১৩", "Preposition", "কারক-বিভক্তি", "বিশ্ব রাজনীতি ও ভূ-রাজনীতি"),
        DayPlan(14, "দিন ১৪", "Conjunction ও Connector", "সহপাঠ ২", "আন্তর্জাতিক গুরুত্বপূর্ণ তথ্য"),
        DayPlan(15, "দিন ১৫", "Article ও Number-Gender", "বাক্য প্রকরণ", "সাধারণ বিজ্ঞান"),
        DayPlan(16, "দিন ১৬", "Synonyms ও Antonyms", "প্রবাদ-প্রবচন ও বাগধারা", "আধুনিক প্রযুক্তি"),
        DayPlan(17, "দিন ১৭", "Idioms ও Phrases", "এককথায় প্রকাশ ও সমার্থক শব্দ", "কম্পিউটার ও আইসিটি"),
        DayPlan(18, "দিন ১৮", "Group Verbs ও Spelling", "বিপরীত শব্দ ও ধ্বনি পরিবর্তন", "পুরস্কার, দিবস ও গুরুত্বপূর্ণ তথ্য"),
        DayPlan(19, "দিন ১৯", "Analogy ও Comprehension", "বিরামচিহ্ন ও ছন্দ-অলংকার", "সাম্প্রতিক বাংলাদেশ ও বিশ্ব"),
        DayPlan(20, "দিন ২০ — রিভিশন ১", "রিভিশন: English (Day 1–10)", "রিভিশন: বাংলা (Day 1–10)", "রিভিশন: সাধারণ জ্ঞান (Day 1–10)", true),
        DayPlan(21, "দিন ২১ — রিভিশন ২", "রিভিশন: English (Day 11–19)", "রিভিশন: বাংলা (Day 11–19)", "রিভিশন: সাধারণ জ্ঞান (Day 11–19)", true),
        DayPlan(22, "দিন ২২ — চূড়ান্ত রিভিশন", "ফাইনাল রিভিশন: English", "ফাইনাল রিভিশন: বাংলা", "ফাইনাল রিভিশন: সাধারণ জ্ঞান", true)
    )

    val vocab20Days: List<VocabDayMeta> = listOf(
        VocabDayMeta(1, "Preposition 69", "1–69", 69),
        VocabDayMeta(2, "Preposition 69", "70–138", 69),
        VocabDayMeta(3, "Preposition 69", "139–207", 69),
        VocabDayMeta(4, "Preposition 9, One Word Substitution 60", "208–276", 69),
        VocabDayMeta(5, "One Word Substitution 69", "277–345", 69),
        VocabDayMeta(6, "One Word Substitution 20, Group Verb 49", "346–414", 69),
        VocabDayMeta(7, "Group Verb 24, Idioms & Phrases 45", "415–483", 69),
        VocabDayMeta(8, "Idioms & Phrases 69", "484–552", 69),
        VocabDayMeta(9, "Idioms & Phrases 69", "553–621", 69),
        VocabDayMeta(10, "Idioms & Phrases 9, Parts of Speech 60", "622–690", 69),
        VocabDayMeta(11, "Parts of Speech 69", "691–759", 69),
        VocabDayMeta(12, "Parts of Speech 69", "760–828", 69),
        VocabDayMeta(13, "Parts of Speech 18, Spelling 51", "829–897", 69),
        VocabDayMeta(14, "Spelling 69", "898–966", 69),
        VocabDayMeta(15, "Spelling 69", "967–1035", 69),
        VocabDayMeta(16, "Spelling 59", "1036–1094", 59),
        VocabDayMeta(17, "রিভিশন: Day 1–4", "1–276", 276, isRevision = true, revisionDays = 1..4),
        VocabDayMeta(18, "রিভিশন: Day 5–8", "277–552", 276, isRevision = true, revisionDays = 5..8),
        VocabDayMeta(19, "রিভিশন: Day 9–12", "553–828", 276, isRevision = true, revisionDays = 9..12),
        VocabDayMeta(20, "রিভিশন: Day 13–16", "829–1094", 266, isRevision = true, revisionDays = 13..16)
    )

    val vocabCategories = listOf(
        "Preposition",
        "One Word Substitution",
        "Group Verb",
        "Idioms & Phrases",
        "Parts of Speech",
        "Spelling"
    )

    fun splitTopicString(raw: String): List<String> {
        // Split compound syllabus entries like "Pronoun ও Determiner" or "পুরস্কার, দিবস ও গুরুত্বপূর্ণ তথ্য"
        val normalized = raw
            .replace(" + ", " | ")
            .replace(" ও ", " | ")
            .replace(" এবং ", " | ")
        val commaSafe = buildString {
            var parenDepth = 0
            var idx = 0
            while (idx < normalized.length) {
                val ch = normalized[idx]
                when (ch) {
                    '(' -> {
                        parenDepth++
                        append(ch)
                    }
                    ')' -> {
                        if (parenDepth > 0) parenDepth--
                        append(ch)
                    }
                    ',' if parenDepth == 0 -> append('|')
                    else -> append(ch)
                }
                idx++
            }
        }
        val parts = commaSafe.split("|")
            .map { it.trim() }
            .filter { it.isNotBlank() }
        return if (parts.isEmpty()) listOf(raw.trim()) else parts
    }

    fun subtopicsForDay(plan: DayPlan): List<TopicUnit> {
        val result = mutableListOf<TopicUnit>()
        splitTopicString(plan.englishTopic).forEach {
            result.add(TopicUnit(plan.dayNumber, Subject.ENGLISH, it))
        }
        splitTopicString(plan.banglaTopic).forEach {
            result.add(TopicUnit(plan.dayNumber, Subject.BANGLA, it))
        }
        splitTopicString(plan.gkTopic).forEach {
            result.add(TopicUnit(plan.dayNumber, Subject.GK, it))
        }
        return result
    }

    /**
     * Returns all OTHER topic titles belonging to the same routine day so AI prompts
     * and question pools stay strictly locked to ONLY the single tapped topic.
     */
    fun siblingTopicsOnSameDay(dayNumber: Int, selectedTopic: String): List<String> {
        val plan = routine22Days.firstOrNull { it.dayNumber == dayNumber } ?: return emptyList()
        val normalizedSelected = selectedTopic.trim()
        return subtopicsForDay(plan)
            .map { it.title.trim() }
            .filter { it.isNotBlank() && !it.equals(normalizedSelected, ignoreCase = true) }
            .distinct()
    }
}
