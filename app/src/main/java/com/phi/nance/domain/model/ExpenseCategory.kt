package com.phi.nance.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class ExpenseCategory(
    val category: ExpenseCategoryType,
    val classification: Classification,
    val confidence: Double, // 0.0 - 1.0
    val reasoning: String
)

enum class ExpenseCategoryType(val displayName: String, val icon: String) {
    FOOD_DINING("Food & Dining", "🍔"),
    TRANSPORT("Transport", "🚌"),
    SHOPPING("Shopping", "🛍️"),
    ENTERTAINMENT("Entertainment", "🎮"),
    HEALTHCARE("Healthcare", "🏥"),
    EDUCATION("Education", "📚"),
    UTILITIES("Utilities", "⚡"),
    GROCERIES("Groceries", "🛒"),
    FITNESS("Fitness", "💪"),
    TRAVEL("Travel", "✈️"),
    SUBSCRIPTIONS("Subscriptions", "📺"),
    PERSONAL_CARE("Personal Care", "💇"),
    GIFTS_DONATIONS("Gifts & Donations", "🎁"),
    INCOME("Income", "💰"),
    OTHER("Other", "📦");
}

enum class Classification(
    val displayName: String,
    val badgeColor: String,
    val description: String
) {
    USEFUL("Essential", "🟢", "Necessary for daily living"),
    NEUTRAL("Neutral", "🟡", "Depends on context"),
    NON_USEFUL("Non-Essential", "🔴", "Can be reduced or eliminated");
    
    val sortOrder: Int
        get() = when (this) {
            USEFUL -> 0
            NEUTRAL -> 1
            NON_USEFUL -> 2
        }
}

// Default classification mapping
object ExpenseClassificationDefaults {
    
    private val categoryClassification = mapOf(
        ExpenseCategoryType.FOOD_DINING to Classification.USEFUL,
        ExpenseCategoryType.GROCERIES to Classification.USEFUL,
        ExpenseCategoryType.TRANSPORT to Classification.USEFUL,
        ExpenseCategoryType.HEALTHCARE to Classification.USEFUL,
        ExpenseCategoryType.EDUCATION to Classification.USEFUL,
        ExpenseCategoryType.UTILITIES to Classification.USEFUL,
        ExpenseCategoryType.FITNESS to Classification.NEUTRAL,
        ExpenseCategoryType.PERSONAL_CARE to Classification.NEUTRAL,
        ExpenseCategoryType.GIFTS_DONATIONS to Classification.NEUTRAL,
        ExpenseCategoryType.TRAVEL to Classification.NEUTRAL,
        ExpenseCategoryType.SHOPPING to Classification.NON_USEFUL,
        ExpenseCategoryType.ENTERTAINMENT to Classification.NON_USEFUL,
        ExpenseCategoryType.SUBSCRIPTIONS to Classification.NON_USEFUL,
        ExpenseCategoryType.INCOME to Classification.USEFUL,
        ExpenseCategoryType.OTHER to Classification.NEUTRAL
    )
    
    private val keywordBoosts = mapOf(
        // Useful boosts
        "rent" to Classification.USEFUL,
        "mortgage" to Classification.USEFUL,
        "electricity" to Classification.USEFUL,
        "water" to Classification.USEFUL,
        "gas" to Classification.USEFUL,
        "internet" to Classification.USEFUL,
        "phone" to Classification.USEFUL,
        "insurance" to Classification.USEFUL,
        "medical" to Classification.USEFUL,
        "doctor" to Classification.USEFUL,
        "pharmacy" to Classification.USEFUL,
        "hospital" to Classification.USEFUL,
        "grocery" to Classification.USEFUL,
        "supermarket" to Classification.USEFUL,
        "fuel" to Classification.USEFUL,
        "uber" to Classification.USEFUL,
        "ola" to Classification.USEFUL,
        "metro" to Classification.USEFUL,
        "bus" to Classification.USEFUL,
        "train" to Classification.USEFUL,
        "salary" to Classification.USEFUL,
        "income" to Classification.USEFUL,
        // Non-useful boosts
        "netflix" to Classification.NON_USEFUL,
        "spotify" to Classification.NON_USEFUL,
        "prime" to Classification.NON_USEFUL,
        "subscription" to Classification.NON_USEFUL,
        "movie" to Classification.NON_USEFUL,
        "cinema" to Classification.NON_USEFUL,
        "game" to Classification.NON_USEFUL,
        "shopping" to Classification.NON_USEFUL,
        "amazon" to Classification.NON_USEFUL,
        "flipkart" to Classification.NON_USEFUL,
        "zomato" to Classification.NON_USEFUL,
        "swiggy" to Classification.NON_USEFUL,
        "restaurant" to Classification.NON_USEFUL,
        "cafe" to Classification.NON_USEFUL,
        "coffee" to Classification.NON_USEFUL,
        "bar" to Classification.NON_USEFUL,
        "pub" to Classification.NON_USEFUL,
        "club" to Classification.NON_USEFUL,
        "party" to Classification.NON_USEFUL,
        "mall" to Classification.NON_USEFUL,
        "clothing" to Classification.NON_USEFUL,
        "fashion" to Classification.NON_USEFUL,
        "electronics" to Classification.NON_USEFUL,
        "gadget" to Classification.NON_USEFUL,
        "impulse" to Classification.NON_USEFUL,
        "sale" to Classification.NON_USEFUL,
        "discount" to Classification.NON_USEFUL
    )
    
    fun getClassification(category: ExpenseCategoryType): Classification =
        categoryClassification[category] ?: Classification.NEUTRAL
    
    fun getKeywordBoost(title: String): Classification? {
        val lower = title.lowercase()
        return keywordBoosts.entries.firstOrNull { (keyword, _) -> lower.contains(keyword) }?.value
    }
    
    fun classify(title: String, category: ExpenseCategoryType): ExpenseCategory {
        val defaultClass = getClassification(category)
        val keywordClass = getKeywordBoost(title)
        
        val finalClass = keywordClass ?: defaultClass
        val confidence = when {
            keywordClass != null -> 0.9
            defaultClass != Classification.NEUTRAL -> 0.7
            else -> 0.5
        }
        
        val reasoning = when {
            keywordClass != null -> "Keyword match: \"${keywordBoosts.entries.first { it.value == keywordClass }.key}\""
            defaultClass != Classification.NEUTRAL -> "Category default: ${category.displayName}"
            else -> "Neutral category"
        }
        
        return ExpenseCategory(
            category = category,
            classification = finalClass,
            confidence = confidence,
            reasoning = reasoning
        )
    }
}