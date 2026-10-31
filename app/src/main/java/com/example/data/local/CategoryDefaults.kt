package com.example.data.local

object CategoryDefaults {
    fun getDefaultCategories(): List<CategoryEntity> = listOf(
        CategoryEntity(
            id = "cat_groceries",
            name = "Groceries & Bazar",
            nameBn = "মুদি ও কাঁচাবাজার",
            icon = "ShoppingCart",
            colorHex = "#10B981",
            subcategoriesJson = "Vegetables,Fish & Meat,Rice & Grains,Fruits,Cooking Oil,Spices,Household Items",
            isDefault = true,
            sortOrder = 1
        ),
        CategoryEntity(
            id = "cat_dairy",
            name = "Milk & Dairy",
            nameBn = "দুধ ও ডেইরি পণ্য",
            icon = "Milk",
            colorHex = "#06B6D4",
            subcategoriesJson = "Fresh Milk,Curd,Sweets,Butter & Ghee,Cheese",
            isDefault = true,
            sortOrder = 2
        ),
        CategoryEntity(
            id = "cat_food",
            name = "Food & Dining",
            nameBn = "খাবার ও রেস্তোরাঁ",
            icon = "UtensilsCrossed",
            colorHex = "#F97316",
            subcategoriesJson = "Breakfast,Lunch,Dinner,Tea & Coffee,Evening Snacks,Online Food Delivery",
            isDefault = true,
            sortOrder = 3
        ),
        CategoryEntity(
            id = "cat_fuel",
            name = "Fuel & Transport",
            nameBn = "যাতায়াত ও ভাড়া",
            icon = "Fuel",
            colorHex = "#F59E0B",
            subcategoriesJson = "Bus Fare,Rickshaw & Auto,Metro/Train,Petrol/Fuel,Bike/Car Maintenance,Taxi/Ride Share",
            isDefault = true,
            sortOrder = 4
        ),
        CategoryEntity(
            id = "cat_bills",
            name = "Bills & Utilities",
            nameBn = "বিদ্যুৎ ও ইউটিলিটি বিল",
            icon = "Zap",
            colorHex = "#EF4444",
            subcategoriesJson = "Electricity Bill,Mobile Recharge,Internet & Wi-Fi,Gas Bill,Water Bill,DTH/Cable",
            isDefault = true,
            sortOrder = 5
        ),
        CategoryEntity(
            id = "cat_home",
            name = "Home & Rent",
            nameBn = "বাড়ি ভাড়া ও ঘর",
            icon = "Home",
            colorHex = "#8B5CF6",
            subcategoriesJson = "House Rent,Home Repair,Furniture,Maid/Help,Pest Control",
            isDefault = true,
            sortOrder = 6
        ),
        CategoryEntity(
            id = "cat_shopping",
            name = "Shopping",
            nameBn = "কেনাকাটা ও জামাকাপড়",
            icon = "ShoppingBag",
            colorHex = "#EC4899",
            subcategoriesJson = "Clothes,Footwear,Electronics,Personal Grooming,Accessories",
            isDefault = true,
            sortOrder = 7
        ),
        CategoryEntity(
            id = "cat_healthcare",
            name = "Healthcare & Medicine",
            nameBn = "চিকিৎসা ও ওষুধ",
            icon = "HeartPulse",
            colorHex = "#14B8A6",
            subcategoriesJson = "Medicines,Doctor Fee,Medical Tests,Hospital Care,Vitamins",
            isDefault = true,
            sortOrder = 8
        ),
        CategoryEntity(
            id = "cat_education",
            name = "Education",
            nameBn = "শিক্ষা ও বইপত্র",
            icon = "GraduationCap",
            colorHex = "#3B82F6",
            subcategoriesJson = "School/College Fees,Books & Notes,Tution,Courses,Exam Fees",
            isDefault = true,
            sortOrder = 9
        ),
        CategoryEntity(
            id = "cat_entertainment",
            name = "Entertainment",
            nameBn = "বিনোদন ও আড্ডা",
            icon = "Film",
            colorHex = "#A855F7",
            subcategoriesJson = "Movies,OTT Subscriptions,Outing,Gaming,Events",
            isDefault = true,
            sortOrder = 10
        ),
        CategoryEntity(
            id = "cat_travel",
            name = "Travel & Trips",
            nameBn = "ভ্রমণ ও ট্যুর",
            icon = "Plane",
            colorHex = "#0284C7",
            subcategoriesJson = "Bus/Train Tickets,Hotel Booking,Sightseeing,Vacation Food",
            isDefault = true,
            sortOrder = 11
        ),
        CategoryEntity(
            id = "cat_family",
            name = "Family & Personal",
            nameBn = "পরিবার ও সাহায্য",
            icon = "Users",
            colorHex = "#E11D48",
            subcategoriesJson = "Gifts,Donation/Zakat,Family Expense,Pocket Money",
            isDefault = true,
            sortOrder = 12
        ),
        CategoryEntity(
            id = "cat_other",
            name = "Other Expenses",
            nameBn = "অন্যান্য খরচ",
            icon = "CircleDollarSign",
            colorHex = "#64748B",
            subcategoriesJson = "Miscellaneous,Emergency,Unplanned",
            isDefault = true,
            sortOrder = 13
        )
    )
}
