package com.rajatxo.koma.data

/**
 * On-device keyword check for typed text. It is a best-effort speed bump, not a
 * content classifier: it matches explicit terms and common variants, including
 * simple leetspeak and separator tricks, and never stores or sends the text.
 */
internal object PornKeywords {
    private val explicitStems = listOf(
        "porn", "hentai", "onlyfans", "fansly", "chaturbate", "stripchat",
        "xhamster", "xvideos", "xnxx", "redtube", "youporn", "spankbang",
        "eporner", "brazzers", "bangbros", "realitykings", "naughtyamerica",
        "livejasmin", "myfreecams", "bongacams", "rule34", "nsfw", "xxx",
        "sexcam", "sexchat", "sextoy", "sextoys", "sexdoll", "sexdolls",
        "sexvideo", "sexvideos", "sexstory", "sexstories", "sexsite", "sexsites",
        "sexgame", "sexgames", "sextube", "sextubes",
    )

    private val terms = listOf(
        "ass", "asses", "asshole", "assholes", "assfuck[a-z]*",
        "anal", "anally", "anilingus",
        "bdsm", "bondage", "dominatrix", "femdom", "findom",
        "masochis[a-z]*", "sadomasochis[a-z]*",
        "blowjob", "blowjobs", "blow job", "blow jobs", "deepthroat",
        "deep throat", "handjob", "handjobs", "hand job", "hand jobs",
        "footjob", "footjobs", "foot job", "titjob", "titfuck[a-z]*",
        "boobjob", "boob job",
        "boob", "boobs", "boobies", "tits", "titties", "nipple", "nipples",
        "pussy", "pussies", "vagina", "vaginas", "vaginal", "vulva",
        "clit", "clits", "clitoris", "penis", "penises", "cock", "cocks",
        "dick", "dicks", "phallus",
        "cum", "cums", "cumming", "cumshot", "cumshots", "jizz", "semen", "sperm",
        "nude", "nudes", "nudity", "naked[a-z]*",
        "erotic[a-z]*", "fetish[a-z]*", "kink", "kinks", "kinky", "kinkier", "kinkiest",
        "masturbat[a-z]*", "masterbat[a-z]*", "orgasm[a-z]*",
        "horny", "horniness", "foreplay", "nympho", "nymphomania", "nymphomaniac",
        "milf", "milfs", "dilf", "dilfs", "gilf", "gilfs",
        "rape", "raped", "rapes", "raping", "rapist", "rapists",
        "molest[a-z]*", "incest[a-z]*",
        "pedo", "pedophile", "pedophiles", "pedophilia", "pedophilic",
        "loli", "lolis", "lolicon", "shota", "shotacon",
        "yaoi", "yuri", "ecchi", "ahegao", "oppai", "futanari", "yiff",
        "prostitut[a-z]*", "hooker", "hookers", "whore", "whores",
        "slut", "sluts", "slutty", "brothel", "brothels",
        "stripper", "strippers", "striptease", "strip club", "strip clubs",
        "lap dance", "lap dances", "escort service", "escort services",
        "camgirl", "camgirls", "camboy", "cam boy", "cam model", "cam models",
        "swinger", "swingers", "cuckold", "cuckoldry", "cuck", "cucks",
        "pegging", "fisting", "golden shower", "bestiality", "zoophilia",
        "threesome", "threesomes", "foursome", "foursomes", "orgy", "orgies",
        "gangbang", "gangbangs", "gang bang", "gang bangs", "bukkake",
        "creampie", "creampies", "cream pie", "doggystyle", "doggy style",
        "missionary position", "reverse cowgirl", "facefuck[a-z]*", "face fuck",
        "mouthfuck[a-z]*", "smut", "smutty", "cybersex", "sextortion",
        "fap", "fapping", "fapped", "jerk off", "jerking off", "jerked off",
        "dirty talk",
        "sex", "sexes", "sexed", "sexing", "sexy", "sexier", "sexiest",
        "sexual[a-z]*", "sext", "sexts", "sexted", "sexting",
        "adult story", "adult stories", "adult fiction", "adult content",
        "adult video", "adult videos", "adult site", "adult sites",
        "adult game", "adult games", "adult chat", "adult roleplay", "adult massage",
    )

    private val separators = Regex("[^a-z0-9]+")

    private val wordPattern = Regex(
        "(?<![a-z0-9])(" + terms.joinToString("|") + ")(?![a-z0-9])",
    )

    fun matches(input: String): Boolean {
        val normalized = input.lowercase()
            .replace('0', 'o')
            .replace('1', 'i')
            .replace('3', 'e')
            .replace('4', 'a')
            .replace('5', 's')
            .replace('7', 't')
            .replace('@', 'a')
            .replace('$', 's')
            .replace(separators, " ")
            .trim()
        if (normalized.isEmpty()) return false
        val compact = normalized.replace(" ", "")
        if (explicitStems.any { it in compact }) return true
        return wordPattern.containsMatchIn(normalized)
    }
}
