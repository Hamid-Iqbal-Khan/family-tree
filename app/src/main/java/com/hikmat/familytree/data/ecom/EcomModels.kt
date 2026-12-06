package com.hikmat.familytree.data.ecom

data class EcomStore(
    val name: String = "Hikmat Family E-Store",
    val tagline: String = "Curated Books, Authentic Recipes & Premium Heritage Spices",
    val promoCode: String = "FAMILY20",
    val promoDiscount: String = "20% OFF",
    val websiteUrl: String = "https://hikmatecom.shop",
    val supportEmail: String = "developer@hikmatecom.shop"
)

enum class MainBannerSection(val title: String) {
    BOOKS("Books"),
    RECIPES("Recipe")
}

data class SpiceRecommendation(
    val name: String,
    val note: String,
    val emoji: String = "🌿"
)

data class EcomItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val section: MainBannerSection,
    val subcategory: String, // "Islamic Books", "Novel", "Kids Books", or "Biryani", "Bread", "Fastfood"
    val price: String,
    val originalPrice: String,
    val rating: Float,
    val coverEmoji: String,
    val description: String,
    val language: String = "English",
    val ageGroup: String = "All Ages",
    val tags: List<String> = emptyList(),
    val recommendedSpices: List<SpiceRecommendation> = emptyList()
)

object EcomCatalog {
    val store = EcomStore()

    val bookSubcategories = listOf("All", "Islamic Books", "Novel", "Kids Books")
    val recipeSubcategories = listOf("All", "Biryani", "Bread", "Fastfood")

    // --- BOOKS CATALOG ---
    val booksList = listOf(
        // 1. Islamic Books
        EcomItem(
            id = "bk_isl_1",
            title = "Riyad as-Salihin (Gardens of the Righteous)",
            subtitle = "By Imam An-Nawawi",
            section = MainBannerSection.BOOKS,
            subcategory = "Islamic Books",
            price = "$24.99",
            originalPrice = "$32.00",
            rating = 4.9f,
            coverEmoji = "📖",
            description = "Comprehensive collection of authentic hadiths covering character, spiritual mindfulness, and ethical family life.",
            language = "English",
            ageGroup = "Adult (18+)",
            tags = listOf("Hadith", "Ethics", "Bestseller")
        ),
        EcomItem(
            id = "bk_isl_2",
            title = "Stories of the Prophets (Qisas al-Anbiya)",
            subtitle = "By Ibn Kathir",
            section = MainBannerSection.BOOKS,
            subcategory = "Islamic Books",
            price = "$19.99",
            originalPrice = "$26.50",
            rating = 4.8f,
            coverEmoji = "📜",
            description = "Detailed historical chronicles and inspirational biographies of prophets from Adam to Muhammad (peace be upon them).",
            language = "English",
            ageGroup = "Adult (18+)",
            tags = listOf("History", "Biographies", "Heritage")
        ),
        EcomItem(
            id = "bk_isl_3",
            title = "The Sealed Nectar (Ar-Raheeq Al-Makhtum)",
            subtitle = "By Safiur Rahman Al-Mubarakpuri",
            section = MainBannerSection.BOOKS,
            subcategory = "Islamic Books",
            price = "$22.50",
            originalPrice = "$28.00",
            rating = 5.0f,
            coverEmoji = "🕌",
            description = "Award-winning comprehensive biography of the Prophet Muhammad ﷺ, featuring extensive geographical and cultural context.",
            language = "Urdu",
            ageGroup = "Adult (18+)",
            tags = listOf("Seerah", "Urdu Edition", "Award Winner")
        ),
        EcomItem(
            id = "bk_isl_4",
            title = "Reflections on the Holy Quran (Tafsir Insights)",
            subtitle = "By Dr. Mustafa Al-A'zami",
            section = MainBannerSection.BOOKS,
            subcategory = "Islamic Books",
            price = "$27.00",
            originalPrice = "$35.00",
            rating = 4.9f,
            coverEmoji = "✨",
            description = "Profound thematic commentary exploring moral governance, familial ties, compassion, and divine wisdom.",
            language = "Arabic / English",
            ageGroup = "Adult (18+)",
            tags = listOf("Tafsir", "Bilingual", "Spiritual")
        ),
        EcomItem(
            id = "bk_isl_5",
            title = "The Golden Age of Islamic Science & Medicine",
            subtitle = "By Prof. Jamil Ragep",
            section = MainBannerSection.BOOKS,
            subcategory = "Islamic Books",
            price = "$21.00",
            originalPrice = "$27.99",
            rating = 4.7f,
            coverEmoji = "🔭",
            description = "Fascinating examination of medieval discoveries in astronomy, algebra, optics, and medical treatises.",
            language = "English",
            ageGroup = "Adult (18+)",
            tags = listOf("History", "Science", "Discovery")
        ),

        // 2. Novels
        EcomItem(
            id = "bk_nov_1",
            title = "The Andalusian Traveler",
            subtitle = "By Tariq Mansoor",
            section = MainBannerSection.BOOKS,
            subcategory = "Novel",
            price = "$16.50",
            originalPrice = "$22.00",
            rating = 4.8f,
            coverEmoji = "🏰",
            description = "An epic historical fiction novel tracing a young scholar's quest across medieval Cordoba, Granada, and North Africa.",
            language = "English",
            ageGroup = "Young Adult & Adult",
            tags = listOf("Historical Fiction", "Andalusia", "Adventure")
        ),
        EcomItem(
            id = "bk_nov_2",
            title = "Whispers of the Bosphorus",
            subtitle = "By Leyla Demir",
            section = MainBannerSection.BOOKS,
            subcategory = "Novel",
            price = "$15.99",
            originalPrice = "$20.00",
            rating = 4.9f,
            coverEmoji = "🌊",
            description = "A poignant multi-generational family saga set along the shores of Istanbul, intertwining love, resilience, and heritage.",
            language = "English",
            ageGroup = "General Readers",
            tags = listOf("Family Saga", "Istanbul", "Drama")
        ),
        EcomItem(
            id = "bk_nov_3",
            title = "The Silk Merchant's Daughter",
            subtitle = "By Shireen Farooq",
            section = MainBannerSection.BOOKS,
            subcategory = "Novel",
            price = "$17.20",
            originalPrice = "$23.00",
            rating = 4.7f,
            coverEmoji = "🧵",
            description = "A gripping tale of courage and enterprise across the ancient Silk Road trading cities of Samarkand and Bukhara.",
            language = "English",
            ageGroup = "Young Adult & Adult",
            tags = listOf("Silk Road", "Inspirational", "Historical")
        ),

        // 3. Kids Books
        EcomItem(
            id = "bk_kid_1",
            title = "Little Explorer: Bedtime Animals & Night Sky",
            subtitle = "By Hana & Tariq Khan",
            section = MainBannerSection.BOOKS,
            subcategory = "Kids Books",
            price = "$12.99",
            originalPrice = "$16.00",
            rating = 4.9f,
            coverEmoji = "🐻",
            description = "Gentle illustrated rhyming tales exploring friendly animal families, constellations, and soothing bedtime lullabies.",
            language = "English",
            ageGroup = "Ages 3-6",
            tags = listOf("Ages 3-6", "Picture Book", "Bedtime")
        ),
        EcomItem(
            id = "bk_kid_2",
            title = "Tales of Kindness, Courage & Honesty",
            subtitle = "By Uncle Dawud Stories",
            section = MainBannerSection.BOOKS,
            subcategory = "Kids Books",
            price = "$14.50",
            originalPrice = "$18.00",
            rating = 5.0f,
            coverEmoji = "🌟",
            description = "Heartwarming moral adventures teaching friendship, helping elders, truthfulness, and gratitude.",
            language = "English",
            ageGroup = "Ages 6-9",
            tags = listOf("Ages 6-9", "Moral Values", "Illustrated")
        ),
        EcomItem(
            id = "bk_kid_3",
            title = "Young Inventors: Science Wonders & Secret Gadgets",
            subtitle = "By Dr. Maya Peterson",
            section = MainBannerSection.BOOKS,
            subcategory = "Kids Books",
            price = "$15.99",
            originalPrice = "$21.00",
            rating = 4.8f,
            coverEmoji = "🚀",
            description = "Thrilling STEM adventures packed with simple at-home experiments, robotics concepts, and real-life mystery puzzles.",
            language = "English",
            ageGroup = "Ages 9-13",
            tags = listOf("Ages 9-13", "STEM", "Hands-on")
        )
    )

    // --- RECIPES CATALOG WITH SPICES RECOMMENDATION ---
    val recipesList = listOf(
        // 1. Biryani Recipes
        EcomItem(
            id = "rec_bir_1",
            title = "Royal Hyderabadi Dum Biryani Masterclass",
            subtitle = "Traditional Kacchi Akhni Dum Technique",
            section = MainBannerSection.RECIPES,
            subcategory = "Biryani",
            price = "$18.99",
            originalPrice = "$25.00",
            rating = 5.0f,
            coverEmoji = "🍛",
            description = "Master the authentic slow-cooked mutton and chicken dum biryani, with sealed dough pots and layered basmati rice infused with milk and saffron.",
            tags = listOf("Dum Biryani", "Hyderabadi", "Celebration"),
            recommendedSpices = listOf(
                SpiceRecommendation("Pure Kashmiri Saffron (Zafraan)", "Warm floral infusion & royal golden color", "🌸"),
                SpiceRecommendation("Star Anise (Badian Khatai)", "Gives deep licorice aroma to boiling rice", "⭐"),
                SpiceRecommendation("Green Cardamom (Choti Elaichi)", "Delicate perfume essential in layers", "🌱"),
                SpiceRecommendation("Black Cardamom & Cloves (Laung)", "Deep smoky undertone in the meat marinade", "🍂"),
                SpiceRecommendation("Royal Cumin (Shahi Jeera)", "Finely toasted seeds for rice tempering", "🌾"),
                SpiceRecommendation("Mace & Nutmeg (Javitri & Jaiphal)", "Finely ground aromatic finishing pinch", "✨")
            )
        ),
        EcomItem(
            id = "rec_bir_2",
            title = "Sindhi Tangy Spiced Biryani",
            subtitle = "Zesty Potatoes, Prunes & Mint",
            section = MainBannerSection.RECIPES,
            subcategory = "Biryani",
            price = "$16.50",
            originalPrice = "$22.00",
            rating = 4.8f,
            coverEmoji = "🍲",
            description = "Famous for vibrant spiced potatoes, dried plums (aloo bukhara), green chilies, tomatoes, and aromatic mint layers.",
            tags = listOf("Sindhi", "Spicy", "Aloo Bukhara"),
            recommendedSpices = listOf(
                SpiceRecommendation("Dried Sour Plums (Aloo Bukhara)", "Authentic tangy sweet-sour bursts", "🫐"),
                SpiceRecommendation("Cinnamon Sticks (Dalchini)", "Sweet woody warmth in gravy base", "🪵"),
                SpiceRecommendation("Kashmiri Red Chili Powder", "Vibrant crimson color without harsh bitterness", "🌶️"),
                SpiceRecommendation("Fennel Powder (Saunf)", "Digestive sweetness balancing the bold chilies", "🌿")
            )
        ),
        EcomItem(
            id = "rec_bir_3",
            title = "Awadhi Lucknowi Mutton Yakhni Pulao & Biryani",
            subtitle = "Subtle, Fragrant & Delicate Rice",
            section = MainBannerSection.RECIPES,
            subcategory = "Biryani",
            price = "$17.99",
            originalPrice = "$24.00",
            rating = 4.9f,
            coverEmoji = "🥘",
            description = "Light and regal Awadhi yakhni stock reduction, subtly flavored with potli spices and finished with kewra and rose water.",
            tags = listOf("Lucknowi", "Awadhi", "Mellow Aroma"),
            recommendedSpices = listOf(
                SpiceRecommendation("Potli Masala (Fennel, Coriander seeds)", "Tied in cheesecloth to extract pure aroma into broth", "🫖"),
                SpiceRecommendation("White Pepper (Safed Mirch)", "Gentle heat that keeps the rice pristine white", "⚪"),
                SpiceRecommendation("Kewra & Rose Essence", "Traditional floral scenting of Awadhi courts", "🌹")
            )
        ),

        // 2. Bread Recipes
        EcomItem(
            id = "rec_brd_1",
            title = "Tandoori Naan, Garlic Naan & Butter Roti",
            subtitle = "Home Stovetop & Cast Iron Skillet Secrets",
            section = MainBannerSection.RECIPES,
            subcategory = "Bread",
            price = "$14.99",
            originalPrice = "$19.50",
            rating = 4.9f,
            coverEmoji = "🫓",
            description = "Achieve restaurant-quality charred bubbly naan, blistered butter rotis, and aromatic garlic-coriander flatbreads using everyday cookware.",
            tags = listOf("Naan", "Stovetop", "Flatbread"),
            recommendedSpices = listOf(
                SpiceRecommendation("Nigella Seeds (Kalonji)", "Characteristic nutty crunch & herbal aroma on naan surface", "🖤"),
                SpiceRecommendation("Crushed Garlic & Fresh Cilantro", "Sauteed in melted ghee for brushing", "🧄"),
                SpiceRecommendation("Kasuri Methi (Fenugreek Leaves)", "Rubbed over hot buttered bread for rustic dhaba aroma", "🌿")
            )
        ),
        EcomItem(
            id = "rec_brd_2",
            title = "Multi-Layered Crispy Laccha Paratha & Sheermal",
            subtitle = "Flaky Breakfast & Royal Saffron Milk Breads",
            section = MainBannerSection.RECIPES,
            subcategory = "Bread",
            price = "$15.50",
            originalPrice = "$21.00",
            rating = 4.8f,
            coverEmoji = "🥞",
            description = "Master pleated spiral layers for shattering flaky parathas, plus traditional mildly sweet Sheermal baked with cardamom and warm milk.",
            tags = listOf("Laccha Paratha", "Sheermal", "Breakfast"),
            recommendedSpices = listOf(
                SpiceRecommendation("Carom Seeds (Ajwain)", "Provides digestive warmth and herbal punch inside dough spirals", "🌱"),
                SpiceRecommendation("Green Cardamom Powder", "Infused in warm sweetened milk for Sheermal glaze", "✨"),
                SpiceRecommendation("Toasted White Sesame Seeds (Til)", "Sprinkled on top for golden baked crunch", "⚪")
            )
        ),

        // 3. Fastfood Recipes
        EcomItem(
            id = "rec_fst_1",
            title = "Gourmet Spiced Smash Burgers & Crispy Chicken",
            subtitle = "Secret Spice Rubs & Creamy Sauces",
            section = MainBannerSection.RECIPES,
            subcategory = "Fastfood",
            price = "$16.00",
            originalPrice = "$21.50",
            rating = 4.9f,
            coverEmoji = "🍔",
            description = "Crispy buttermilk fried chicken with a 12-spice dredge, juicy beef smash patties with caramelized onions, and signature burger dips.",
            tags = listOf("Smash Burgers", "Crispy Chicken", "Comfort Food"),
            recommendedSpices = listOf(
                SpiceRecommendation("Smoked Paprika & Cayenne", "Deep smoky color and gradual savory heat in the dredge", "🌶️"),
                SpiceRecommendation("Onion & Garlic Powders", "Essential umami backbone for patty seasoning", "🧅"),
                SpiceRecommendation("Dried Oregano & Celery Salt", "Secret herbs that elevate commercial fast-food batter", "🌿")
            )
        ),
        EcomItem(
            id = "rec_fst_2",
            title = "Street Shawarma, Falafel Wraps & Masala Fries",
            subtitle = "Authentic Marinades & Garlic Toum",
            section = MainBannerSection.RECIPES,
            subcategory = "Fastfood",
            price = "$14.50",
            originalPrice = "$18.99",
            rating = 4.8f,
            coverEmoji = "🌯",
            description = "Layered street-style chicken shawarma spit roasting on a vertical pan, herbed falafel, and crispy fries dusted with spicy chaat seasoning.",
            tags = listOf("Shawarma", "Falafel", "Street Food"),
            recommendedSpices = listOf(
                SpiceRecommendation("Cumin & Ground Coriander (Dhania-Jeera)", "Earthy citrusy foundation of Middle-Eastern shawarma", "🍂"),
                SpiceRecommendation("Sumac (Wild Tart Berry)", "Tangy lemon-like sprinkle for onions & pickles", "🔴"),
                SpiceRecommendation("Tangy Chaat Masala", "Amchur (dried mango) and black salt dust on hot fries", "🍟")
            )
        )
    )

    fun getItems(
        section: MainBannerSection,
        subcategory: String = "All",
        languageFilter: String = "All",
        kidAgeFilter: String = "All"
    ): List<EcomItem> {
        return when (section) {
            MainBannerSection.BOOKS -> {
                var list = booksList
                if (subcategory != "All") {
                    list = list.filter { it.subcategory.equals(subcategory, ignoreCase = true) }
                }
                if (subcategory == "Islamic Books" && languageFilter != "All") {
                    list = list.filter { it.language.contains(languageFilter, ignoreCase = true) }
                }
                if (subcategory == "Kids Books" && kidAgeFilter != "All") {
                    list = list.filter { it.ageGroup.contains(kidAgeFilter, ignoreCase = true) }
                }
                list
            }
            MainBannerSection.RECIPES -> {
                var list = recipesList
                if (subcategory != "All") {
                    list = list.filter { it.subcategory.equals(subcategory, ignoreCase = true) }
                }
                list
            }
        }
    }
}

/**
 * Tracks user details and their in-app browsing activity.
 * Transparent, local on-device tracking in full compliance with Google Play Policy.
 */
data class UserActivitySnapshot(
    val activeSection: MainBannerSection = MainBannerSection.BOOKS,
    val selectedBookSubcategory: String = "Islamic Books",
    val selectedRecipeSubcategory: String = "Biryani",
    val selectedLanguage: String = "English",
    val childAgeRange: String = "Ages 6-9",
    val profilesViewedCount: Int = 0,
    val treeInteractionsCount: Int = 0,
    val booksExploredCount: Int = 0,
    val recipesExploredCount: Int = 0,
    val activeProfileName: String? = null,
    val lastAction: String = "Browsing Tree View",
    val sessionDurationMinutes: Int = 15
)
