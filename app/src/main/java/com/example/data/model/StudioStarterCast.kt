package com.example.data.model

enum class CastCategory(val id: String, val labelBn: String, val labelEn: String) {
    ALL("all", "সব চরিত্র", "All"),
    BD_FAMILY("bd_family", "পরিবার", "Family"),
    VILLAGE("village", "গ্রামবাংলা", "Village"),
    URBAN("urban", "শহর", "Urban"),
    FANTASY("fantasy", "অন্যান্য", "Other")
}

/**
 * Built-in original starter cast available immediately inside the 2D/3D Animation Studio,
 * featuring Bangladeshi urban and rural family characters (মা, বাবা, ভাই, বোন, দাদা, দাদি,
 * শিশুপুত্র, কন্যাশিশু) plus adventure & mascot companions.
 */
object StudioStarterCast {

    val bangladeshiFamily: List<CharacterBibleEntry> = listOf(
        CharacterBibleEntry(
            id = "bd_ma_village",
            name = "মা (আমেনা)",
            role = "গ্রামীণ মা",
            personality = "মমতাময়ী, ধৈর্যশীল ও যত্নশীল",
            relationship = "পরিবারের মা",
            shape = CharacterShape.HUMAN,
            primaryColorHex = "#DC2626",
            secondaryColorHex = "#FBBF24",
            voiceStyle = "উষ্ণ ও স্নেহময়",
            clothingStyle = ClothingStyle.SAREE,
            hairStyle = HairStyle.BUN,
            hairColorHex = "#1C1917",
            skinToneHex = "#DDA16E",
            accessory = AccessoryStyle.BINDHI,
            defaultExpression = EmotionType.JOY,
            heightScale = 0.96f,
            voicePreset = VoicePreset.WARM_NARRATOR,
            costume = CustomCostumeConfig(
                pattern = CostumePattern.JAMDANI,
                patternOpacity = 0.45f,
                trimStyle = TrimStyle.GOLD_BORDER
            )
        ),
        CharacterBibleEntry(
            id = "bd_baba_village",
            name = "বাবা (করিম)",
            role = "গ্রামীণ বাবা",
            personality = "দায়িত্বশীল, পরিশ্রমী ও সৎ",
            relationship = "পরিবারের বাবা",
            shape = CharacterShape.HUMAN,
            primaryColorHex = "#047857",
            secondaryColorHex = "#F59E0B",
            voiceStyle = "শান্ত ও গভীর",
            clothingStyle = ClothingStyle.PANJABI,
            hairStyle = HairStyle.SHORT,
            hairColorHex = "#1F2937",
            skinToneHex = "#C68642",
            accessory = AccessoryStyle.NONE,
            defaultExpression = EmotionType.CALM,
            heightScale = 1.04f,
            voicePreset = VoicePreset.DRAMATIC_DEEP,
            costume = CustomCostumeConfig(
                pattern = CostumePattern.SOLID,
                trimStyle = TrimStyle.ROYAL_STITCH
            )
        ),
        CharacterBibleEntry(
            id = "bd_ma_urban",
            name = "মা (সালমা)",
            role = "শহরের মা",
            personality = "আধুনিক, বিচক্ষণ ও স্নেহময়ী",
            relationship = "শহুরে পরিবারের মা",
            shape = CharacterShape.HUMAN,
            primaryColorHex = "#0F766E",
            secondaryColorHex = "#FDE047",
            voiceStyle = "স্পষ্ট ও আন্তরিক",
            clothingStyle = ClothingStyle.SAREE,
            hairStyle = HairStyle.BUN,
            hairColorHex = "#1E1B4B",
            skinToneHex = "#EAB676",
            accessory = AccessoryStyle.GLASSES,
            defaultExpression = EmotionType.CALM,
            heightScale = 0.96f,
            voicePreset = VoicePreset.WARM_NARRATOR,
            costume = CustomCostumeConfig(
                pattern = CostumePattern.FLORAL_MOTIF,
                patternOpacity = 0.42f,
                trimStyle = TrimStyle.GOLD_BORDER
            )
        ),
        CharacterBibleEntry(
            id = "bd_baba_urban",
            name = "বাবা (রাশেদ)",
            role = "শহরের বাবা",
            personality = "শান্ত, চিন্তাশীল ও সহায়ক",
            relationship = "শহুরে পরিবারের বাবা",
            shape = CharacterShape.HUMAN,
            primaryColorHex = "#1E3A8A",
            secondaryColorHex = "#38BDF8",
            voiceStyle = "স্থির ও মার্জিত",
            clothingStyle = ClothingStyle.FORMAL,
            hairStyle = HairStyle.SHORT,
            hairColorHex = "#1E293B",
            skinToneHex = "#DCA373",
            accessory = AccessoryStyle.GLASSES,
            defaultExpression = EmotionType.CALM,
            heightScale = 1.05f,
            voicePreset = VoicePreset.NATURAL,
            costume = CustomCostumeConfig(
                beltEnabled = true,
                trimStyle = TrimStyle.DOUBLE_BAND
            )
        ),
        CharacterBibleEntry(
            id = "bd_bhai",
            name = "ভাই (তানভীর)",
            role = "বড় ভাই",
            personality = "প্রাণবন্ত, সাহসী ও মজাদার",
            relationship = "পরিবারের ছেলে/কলেজছাত্র",
            shape = CharacterShape.HUMAN,
            primaryColorHex = "#0284C7",
            secondaryColorHex = "#FACC15",
            voiceStyle = "তরুণ ও চঞ্চল",
            clothingStyle = ClothingStyle.HOODIE,
            hairStyle = HairStyle.SPIKY,
            hairColorHex = "#0F172A",
            skinToneHex = "#E0A870",
            accessory = AccessoryStyle.HEADPHONES,
            defaultExpression = EmotionType.EXCITED,
            heightScale = 1.0f,
            voicePreset = VoicePreset.YOUTH,
            costume = CustomCostumeConfig(
                pattern = CostumePattern.STRIPES,
                patternOpacity = 0.35f
            )
        ),
        CharacterBibleEntry(
            id = "bd_bon",
            name = "বোন (তাসনিম)",
            role = "বোন",
            personality = "হাসিখুশি, মেধাবী ও দয়ালু",
            relationship = "পরিবারের মেয়ে/কলেজছাত্রী",
            shape = CharacterShape.HUMAN,
            primaryColorHex = "#DB2777",
            secondaryColorHex = "#FDE047",
            voiceStyle = "মিষ্টি ও প্রাণবন্ত",
            clothingStyle = ClothingStyle.SAREE,
            hairStyle = HairStyle.LONG,
            hairColorHex = "#1C1917",
            skinToneHex = "#F1C27D",
            accessory = AccessoryStyle.BINDHI,
            defaultExpression = EmotionType.JOY,
            heightScale = 0.94f,
            voicePreset = VoicePreset.YOUTH,
            costume = CustomCostumeConfig(
                pattern = CostumePattern.FLORAL_MOTIF,
                patternOpacity = 0.4f,
                trimStyle = TrimStyle.GOLD_BORDER
            )
        ),
        CharacterBibleEntry(
            id = "bd_dada",
            name = "দাদা (রফিক)",
            role = "দাদা",
            personality = "জ্ঞানী, গল্পবাজ ও আশীর্বাদপরায়ণ",
            relationship = "পরিবারের প্রবীণ কর্তা",
            shape = CharacterShape.HUMAN,
            primaryColorHex = "#E2E8F0",
            secondaryColorHex = "#D97706",
            voiceStyle = "গভীর ও স্নেহশীল",
            clothingStyle = ClothingStyle.PANJABI,
            hairStyle = HairStyle.CAP,
            hairColorHex = "#CBD5E1",
            skinToneHex = "#D29B6B",
            accessory = AccessoryStyle.GLASSES,
            defaultExpression = EmotionType.CALM,
            heightScale = 0.98f,
            voicePreset = VoicePreset.DRAMATIC_DEEP,
            costume = CustomCostumeConfig(
                pattern = CostumePattern.DIAMOND,
                patternOpacity = 0.25f,
                trimStyle = TrimStyle.ROYAL_STITCH
            )
        ),
        CharacterBibleEntry(
            id = "bd_dadi",
            name = "দাদি (রাবেয়া)",
            role = "দাদি",
            personality = "নরম মনের, প্রাজ্ঞ ও রূপকথাপ্রিয়",
            relationship = "পরিবারের দাদিমা",
            shape = CharacterShape.HUMAN,
            primaryColorHex = "#F8FAFC",
            secondaryColorHex = "#991B1B",
            voiceStyle = "নরম ও গল্পকথক",
            clothingStyle = ClothingStyle.SAREE,
            hairStyle = HairStyle.BUN,
            hairColorHex = "#E2E8F0",
            skinToneHex = "#D8A474",
            accessory = AccessoryStyle.GLASSES,
            defaultExpression = EmotionType.JOY,
            heightScale = 0.90f,
            voicePreset = VoicePreset.WARM_NARRATOR,
            costume = CustomCostumeConfig(
                pattern = CostumePattern.DOTS,
                patternOpacity = 0.3f,
                trimStyle = TrimStyle.GOLD_BORDER
            )
        ),
        CharacterBibleEntry(
            id = "bd_baby_boy",
            name = "শিশুপুত্র (রাফি)",
            role = "শিশুপুত্র",
            personality = "দুষ্টু, কৌতূহলী ও হাস্যোজ্জ্বল",
            relationship = "পরিবারের ছোট্ট ছেলে",
            shape = CharacterShape.HUMAN,
            primaryColorHex = "#F97316",
            secondaryColorHex = "#38BDF8",
            voiceStyle = "মিষ্টি শিশু কণ্ঠ",
            clothingStyle = ClothingStyle.SCHOOL,
            hairStyle = HairStyle.CURLY,
            hairColorHex = "#1E1B4B",
            skinToneHex = "#F2C692",
            accessory = AccessoryStyle.NONE,
            defaultExpression = EmotionType.EXCITED,
            heightScale = 0.76f,
            voicePreset = VoicePreset.CHEERFUL_KID,
            costume = CustomCostumeConfig(
                pattern = CostumePattern.STRIPES,
                patternOpacity = 0.3f
            )
        ),
        CharacterBibleEntry(
            id = "bd_baby_girl",
            name = "কন্যাশিশু (টুনি)",
            role = "কন্যাশিশু",
            personality = "আদুরে, প্রাণচঞ্চল ও স্বপ্নপ্রবণ",
            relationship = "পরিবারের ছোট্ট মেয়ে",
            shape = CharacterShape.HUMAN,
            primaryColorHex = "#EC4899",
            secondaryColorHex = "#FDE047",
            voiceStyle = "কোকিলকণ্ঠী শিশু",
            clothingStyle = ClothingStyle.CASUAL,
            hairStyle = HairStyle.LONG,
            hairColorHex = "#1C1917",
            skinToneHex = "#F5CFA0",
            accessory = AccessoryStyle.BINDHI,
            defaultExpression = EmotionType.JOY,
            heightScale = 0.75f,
            voicePreset = VoicePreset.CHEERFUL_KID,
            costume = CustomCostumeConfig(
                pattern = CostumePattern.FLORAL_MOTIF,
                patternOpacity = 0.5f,
                trimStyle = TrimStyle.GOLD_BORDER
            )
        )
    )

    val classicCast: List<CharacterBibleEntry> = listOf(
        CharacterBibleEntry(
            id = "starter_arif",
            name = "আরিফ",
            role = "নায়ক",
            personality = "সাহসী, কৌতূহলী ও বন্ধুত্বপূর্ণ",
            relationship = "দলের নেতা",
            shape = CharacterShape.HUMAN,
            primaryColorHex = "#22D3EE",
            secondaryColorHex = "#F59E0B",
            voiceStyle = "তরুণ ও প্রাণবন্ত",
            clothingStyle = ClothingStyle.HOODIE,
            hairStyle = HairStyle.SPIKY,
            hairColorHex = "#1E1B4B",
            skinToneHex = "#FDE68A",
            accessory = AccessoryStyle.SCARF,
            defaultExpression = EmotionType.JOY,
            heightScale = 1.0f,
            voicePreset = VoicePreset.YOUTH
        ),
        CharacterBibleEntry(
            id = "starter_nabila",
            name = "নাবিলা",
            role = "বুদ্ধিমতী বন্ধু",
            personality = "বিচক্ষণ, শান্ত ও গল্পপ্রিয়",
            relationship = "আরিফের সহযাত্রী",
            shape = CharacterShape.HUMAN,
            primaryColorHex = "#A855F7",
            secondaryColorHex = "#FBBF24",
            voiceStyle = "মিষ্টি ও স্পষ্ট",
            clothingStyle = ClothingStyle.SAREE,
            hairStyle = HairStyle.LONG,
            hairColorHex = "#2E1065",
            skinToneHex = "#FDE68A",
            accessory = AccessoryStyle.GLASSES,
            defaultExpression = EmotionType.CALM,
            heightScale = 0.96f,
            voicePreset = VoicePreset.WARM_NARRATOR
        ),
        CharacterBibleEntry(
            id = "starter_robo7",
            name = "রবো-৭",
            role = "টেক বন্ধু",
            personality = "হাসিখুশি, চটপটে ও সাহায্যকারী",
            relationship = "প্রযুক্তি বিশেষজ্ঞ",
            shape = CharacterShape.HUMAN,
            primaryColorHex = "#38BDF8",
            secondaryColorHex = "#FB923C",
            voiceStyle = "চঞ্চল ও উচ্ছ্বসিত",
            clothingStyle = ClothingStyle.ARMOR,
            hairStyle = HairStyle.SPIKY,
            hairColorHex = "#0F172A",
            skinToneHex = "#FDE68A",
            accessory = AccessoryStyle.HEADPHONES,
            defaultExpression = EmotionType.EXCITED,
            heightScale = 0.95f,
            voicePreset = VoicePreset.EXCITED_HOST
        ),
        CharacterBibleEntry(
            id = "starter_mini",
            name = "মিনি",
            role = "মিষ্টি ছোট্ট বন্ধু",
            personality = "দুষ্টু, বুদ্ধিমান ও আদুরে",
            relationship = "সবাইকে আনন্দ দেয়",
            shape = CharacterShape.HUMAN,
            primaryColorHex = "#F472B6",
            secondaryColorHex = "#FDE047",
            voiceStyle = "মিষ্টি শিশু কণ্ঠ",
            clothingStyle = ClothingStyle.CASUAL,
            hairStyle = HairStyle.CURLY,
            hairColorHex = "#3B1E17",
            skinToneHex = "#FDE68A",
            accessory = AccessoryStyle.NONE,
            defaultExpression = EmotionType.JOY,
            heightScale = 0.86f,
            voicePreset = VoicePreset.CHEERFUL_KID
        ),
        CharacterBibleEntry(
            id = "starter_tiya",
            name = "টিয়া",
            role = "কথক বন্ধু",
            personality = "উচ্ছ্বসিত, গায়িকা ও খবরদার",
            relationship = "গল্পের বর্ণনাকারী",
            shape = CharacterShape.HUMAN,
            primaryColorHex = "#10B981",
            secondaryColorHex = "#FACC15",
            voiceStyle = "দ্রুত ও ছন্দময়",
            clothingStyle = ClothingStyle.SAREE,
            hairStyle = HairStyle.BUN,
            hairColorHex = "#1E1B4B",
            skinToneHex = "#FCD34D",
            accessory = AccessoryStyle.BINDHI,
            defaultExpression = EmotionType.EXCITED,
            heightScale = 0.84f,
            voicePreset = VoicePreset.CHEERFUL_KID
        ),
        CharacterBibleEntry(
            id = "starter_kabya",
            name = "কাব্য",
            role = "অভিযাত্রী",
            personality = "দৃঢ়চেতা, কল্পনাপ্রবণ ও রহস্যপ্রিয়",
            relationship = "অভিযানের পথপ্রদর্শক",
            shape = CharacterShape.HUMAN,
            primaryColorHex = "#14B8A6",
            secondaryColorHex = "#F59E0B",
            voiceStyle = "গভীর ও নাটকীয়",
            clothingStyle = ClothingStyle.ARMOR,
            hairStyle = HairStyle.CAP,
            hairColorHex = "#1F2937",
            skinToneHex = "#FCD34D",
            accessory = AccessoryStyle.NONE,
            defaultExpression = EmotionType.MYSTERY,
            heightScale = 1.04f,
            voicePreset = VoicePreset.DRAMATIC_DEEP
        )
    )

    val all: List<CharacterBibleEntry> = bangladeshiFamily + classicCast

    private val villageIds = setOf(
        "bd_ma_village", "bd_baba_village", "bd_dada", "bd_dadi", "bd_baby_boy", "bd_baby_girl"
    )
    private val urbanIds = setOf(
        "bd_ma_urban", "bd_baba_urban", "bd_bhai", "bd_bon", "bd_baby_boy", "bd_baby_girl", "starter_arif", "starter_nabila"
    )
    private val familyIds = bangladeshiFamily.map { it.id }.toSet()

    fun matchesCategory(entry: CharacterBibleEntry, category: CastCategory): Boolean = when (category) {
        CastCategory.ALL -> true
        CastCategory.BD_FAMILY -> entry.id in familyIds
        CastCategory.VILLAGE -> entry.id in villageIds
        CastCategory.URBAN -> entry.id in urbanIds
        CastCategory.FANTASY -> entry.id !in familyIds
    }
}
