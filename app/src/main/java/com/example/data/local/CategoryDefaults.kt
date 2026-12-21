package com.example.data.local

object CategoryDefaults {
    fun getDefaultCategories(): List<CategoryEntity> = listOf(
        CategoryEntity(
            id = "cat_groceries",
            name = "Groceries & Household",
            nameBn = "মুদি ও কাঁচাবাজার",
            icon = "ShoppingCart",
            colorHex = "#10B981",
            subcategoriesJson = "Vegetables,Fruits,Rice, Wheat & Grains,Grocery Shopping,Household Items,Other Groceries",
            isDefault = true,
            sortOrder = 1
        ),
        CategoryEntity(
            id = "cat_dairy",
            name = "Milk & Dairy",
            nameBn = "দুধ ও ডেইরি পণ্য",
            icon = "Milk",
            colorHex = "#06B6D4",
            subcategoriesJson = "Milk,Curd,Paneer,Butter & Cheese,Other Dairy Products",
            isDefault = true,
            sortOrder = 2
        ),
        CategoryEntity(
            id = "cat_food",
            name = "Food & Dining",
            nameBn = "খাবার ও রেস্তোরাঁ",
            icon = "UtensilsCrossed",
            colorHex = "#F97316",
            subcategoriesJson = "Tea & Coffee,Food Delivery,Snacks,Breakfast,Lunch,Dinner",
            isDefault = true,
            sortOrder = 3
        ),
        CategoryEntity(
            id = "cat_fuel",
            name = "Fuel & Transportation",
            nameBn = "যাতায়াত ও ভাড়া",
            icon = "Fuel",
            colorHex = "#F59E0B",
            subcategoriesJson = "Petrol,Diesel,CNG,Public Transport,Auto & Taxi,Bus & Train,Vehicle Maintenance,Parking & Tolls",
            isDefault = true,
            sortOrder = 4
        ),
        CategoryEntity(
            id = "cat_bills",
            name = "Bills & Utilities",
            nameBn = "বিদ্যুৎ ও ইউটিলিটি বিল",
            icon = "Zap",
            colorHex = "#EF4444",
            subcategoriesJson = "Electricity Bill,Water Bill,Mobile Recharge,Phone Bill,Internet & Wi-Fi,LPG Gas,Other Utility Bills",
            isDefault = true,
            sortOrder = 5
        ),
        CategoryEntity(
            id = "cat_home",
            name = "Home & Rent",
            nameBn = "বাড়ি ভাড়া ও ঘর",
            icon = "Home",
            colorHex = "#8B5CF6",
            subcategoriesJson = "House Rent,Home Repairs,Furniture,Cleaning Supplies,Other Home Expenses",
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
            name = "Healthcare",
            nameBn = "চিকিৎসা ও ওষুধ",
            icon = "HeartPulse",
            colorHex = "#14B8A6",
            subcategoriesJson = "Medicines,Doctor Consultation,Medical Tests,Hospital Expenses,Other Healthcare",
            isDefault = true,
            sortOrder = 8
        ),
        CategoryEntity(
            id = "cat_education",
            name = "Education",
            nameBn = "শিক্ষা ও বইপত্র",
            icon = "GraduationCap",
            colorHex = "#3B82F6",
            subcategoriesJson = "School Fees,Books & Stationery,Courses,Other Education",
            isDefault = true,
            sortOrder = 9
        ),
        CategoryEntity(
            id = "cat_entertainment",
            name = "Entertainment",
            nameBn = "বিনোদন ও আড্ডা",
            icon = "Film",
            colorHex = "#A855F7",
            subcategoriesJson = "Movies,Subscriptions,Outings,Hobbies,Other Entertainment",
            isDefault = true,
            sortOrder = 10
        ),
        CategoryEntity(
            id = "cat_travel",
            name = "Travel",
            nameBn = "ভ্রমণ ও ট্যুর",
            icon = "Plane",
            colorHex = "#0284C7",
            subcategoriesJson = "Hotel,Flights,Train Tickets,Local Travel,Other Travel",
            isDefault = true,
            sortOrder = 11
        ),
        CategoryEntity(
            id = "cat_family",
            name = "Family & Personal",
            nameBn = "পরিবার ও সাহায্য",
            icon = "Users",
            colorHex = "#E11D48",
            subcategoriesJson = "Gifts,Personal Expenses,Family Expenses,Donations,Other Personal Expenses",
            isDefault = true,
            sortOrder = 12
        ),
        CategoryEntity(
            id = "cat_dokan",
            name = "Dokan",
            nameBn = "দোকান",
            icon = "Store",
            colorHex = "#0EA5E9",
            subcategoriesJson = "Rice,Dal (Lentils),Flour (Atta & Maida),Sugar & Jaggery,Salt,Mustard Oil,Refined Oil,Spices & Masala,Turmeric & Chilli Powder,Tea & Coffee,Biscuits & Cookies,Snacks & Chips,Bread & Bakery,Noodles & Pasta,Soap & Shampoo,Detergent & Washing Powder,Toothpaste & Brush,Cold Drinks & Juice,Sweets & Chocolate,Dairy & Ghee,Dry Fruits & Nuts,Pooja Items,Incense & Matchbox,Batteries & Torch,Stationery,Packaging & Carry Bags,Ice Cream,Other Dokan Items",
            isDefault = true,
            sortOrder = 13
        ),
        CategoryEntity(
            id = "cat_other",
            name = "Other Expenses",
            nameBn = "অন্যান্য খরচ",
            icon = "CircleDollarSign",
            colorHex = "#64748B",
            subcategoriesJson = "Miscellaneous,Unclassified Expenses",
            isDefault = true,
            sortOrder = 14
        )
    )
}
