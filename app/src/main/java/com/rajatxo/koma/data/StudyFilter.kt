package com.rajatxo.koma.data

/**
 * On-device keyword scorer for YouTube Study Mode. It judges the query or video title only,
 * so it works offline and never inspects the video itself.
 */
object StudyFilter {
    private val eduWords = setOf(
        "lecture", "lectures", "tutorial", "tutorials", "course", "courses", "lesson", "lessons",
        "study", "studying", "learn", "learning", "explained", "explanation", "education",
        "educational", "academic", "professor", "prof", "university", "college", "school",
        "exam", "exams", "syllabus", "curriculum", "chapter", "subject", "theory", "theorem",
        "formula", "equation", "derivation", "proof", "revision", "concept", "concepts",
        "fundamentals", "basics", "documentary", "research", "seminar", "workshop", "masterclass",
        "math", "maths", "mathematics", "algebra", "geometry", "trigonometry", "calculus",
        "statistics", "probability", "arithmetic", "physics", "chemistry", "biology", "science",
        "scientific", "botany", "zoology", "anatomy", "physiology", "medicine", "medical",
        "engineering", "mechanical", "electrical", "electronics", "civil", "chemical",
        "programming", "coding", "python", "java", "javascript", "kotlin", "typescript", "html",
        "css", "sql", "algorithm", "algorithms", "database", "networking", "linux", "git",
        "github", "machine", "deep", "data", "cybersecurity", "devops", "android", "software",
        "web", "accounting", "economics", "economy", "commerce", "history", "geography",
        "civics", "sociology", "psychology", "philosophy", "ethics", "law", "legal",
        "constitution", "english", "grammar", "vocabulary", "literature", "language", "hindi",
        "sanskrit", "french", "german", "spanish", "japanese", "jee", "neet", "upsc", "iit",
        "iim", "ncert", "cbse", "icse", "ssc", "ielts", "toefl", "gmat", "derivatives",
        "integration", "thermodynamics", "optics", "mechanics", "organic", "inorganic",
        "molecular", "genetics", "microbiology", "biochemistry", "astronomy", "cosmology",
        "geology", "architecture", "geopolitics", "polity", "banking", "investing", "finance",
        "entrepreneurship", "management", "marketing", "communication", "aptitude", "reasoning",
        "essay", "essays", "thesis", "dissertation", "viva", "quiz", "assignment",
    )
    private val eduPhrases = listOf(
        "khan academy", "mit opencourseware", "crash course", "ted ed", "ted-ed", "3blue1brown",
        "freecodecamp", "free code camp", "code with harry", "physics wallah", "unacademy",
        "byju s", "byjus", "vedantu", "apni kaksha", "computerphile", "numberphile",
        "minute physics", "minutephysics", "minute earth", "minuteearth", "crashcourse",
        "organic chemistry tutor", "professor leonard", "professor dave", "nanak", "step by step",
        "how to solve", "problem solving", "question paper", "answer key", "class 10", "class 12",
        "class 9", "class 11", "board exam", "competitive exam", "entrance exam", "mock test",
        "full course", "complete course", "crash course", "data structures", "operating system",
        "computer science", "machine learning", "artificial intelligence", "deep learning",
        "data science", "web development", "app development", "software engineering",
        "electrical engineering", "mechanical engineering", "civil engineering",
        "chemical engineering", "computer engineering", "stock market", "personal finance",
        "french revolution", "world war", "indian history", "modern history", "ancient history",
        "human anatomy", "cell biology", "quantum physics", "quantum mechanics",
        "classical mechanics", "organic chemistry", "inorganic chemistry", "physical chemistry",
        "differential equations", "linear algebra", "number theory", "graph theory",
        "sat exam", "sat prep", "gate exam", "cat exam", "cat preparation", "upsc preparation",
        "neet preparation", "jee preparation", "board preparation", "exam preparation",
    )
    private val entWords = setOf(
        "prank", "pranks", "challenge", "challenges", "vlog", "vlogs", "vlogging", "reaction",
        "reactions", "comedy", "funny", "meme", "memes", "roast", "trolling", "troll", "fail",
        "fails", "compilation", "compilations", "status", "song", "songs", "music", "movie",
        "movies", "film", "trailer", "teaser", "gameplay", "gaming", "game", "games", "pubg",
        "bgmi", "freefire", "minecraft", "roblox", "gta", "fortnite", "valorant", "fifa",
        "dance", "singing", "remix", "dj", "party", "wedding", "birthday", "drama", "serial",
        "anime", "cartoon", "edit", "edits", "aesthetic", "transition", "bloopers", "unboxing",
        "haul", "shopping", "makeup", "beauty", "fashion", "mukbang", "asmr", "trending",
        "viral", "shorts", "short", "reel", "reels", "tiktok", "entertainment", "gossip",
        "bollywood", "hollywood", "tollywood", "kpop", "celebrity", "celebrities", "interview",
        "podcast", "standup", "lyrics", "lyrical", "ringtone", "highlights", "fun",
        "funnyvideo", "memesdaily", "ytshorts", "ytshort", "shortsfeed", "love", "romantic",
        "comedyvideo", "prankvideo", "vlogvideo", "reactionvideo", "gamingvideo", "storytime",
    )
    private val entPhrases = listOf(
        "music video", "web series", "tv show", "stand up", "behind the scenes", "food challenge",
        "whatsapp status", "song status", "cover song", "love song", "sad song", "new song",
        "full movie", "short film", "web series", "comedy show", "funny video", "prank video",
        "vlog video", "reaction video", "gaming video", "music video", "lyric video",
        "official video", "official trailer", "movie trailer", "match highlights", "cricket highlights",
        "football highlights", "day in my life", "morning routine", "night routine", "grwm",
        "get ready with me", "mukbang", "asmr", "unboxing video", "makeup tutorial",
        "funny moments", "best moments", "try not to laugh", "tik tok", "free fire", "call of duty",
    )
    private val artWords = setOf("art", "music", "song", "songs", "movie", "movies", "game", "games")
    private val studyIntentPhrases = listOf(
        "how to", "tutorial", "lecture", "course", "explained", "lesson", "guide", "basics",
        "introduction", "intro to", "crash course", "full course", "step by step",
    )

    fun isEducational(raw: String): Boolean {
        val text = raw.lowercase()
            .replace(Regex("[\u2019']"), "")
            .replace(Regex("[^a-z0-9+#.]+"), " ")
            .trim()
        if (text.isEmpty()) return false
        val tokens = text.split(' ').filter { it.isNotEmpty() }
        val padded = " $text "
        var edu = 0
        for (word in tokens) {
            if (word in eduWords) edu += 2
            if (word in artWords && word !in eduWords) edu -= 1
        }
        for (phrase in eduPhrases) {
            if (phrase in padded) edu += 3
        }
        var ent = 0
        for (word in tokens) {
            if (word in entWords) ent += 2
        }
        for (phrase in entPhrases) {
            if (phrase in padded) ent += 3
        }
        if (edu <= 0) return false
        if (ent >= edu) return false
        // A lone generic "how to" is not enough to call a video educational.
        val onlyIntent = edu <= 2 && studyIntentPhrases.any { it in padded }
        return !onlyIntent || ent == 0
    }
}
