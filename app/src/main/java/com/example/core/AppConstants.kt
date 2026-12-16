package com.example.core

object AppConstants {
    const val SUPER_ADMIN_UID = "zxkmo64agrdJRBd7WIHF4ooa9P23"
    const val ORGANIZATION_ID = "cumilla_sheba"
    const val ORGANIZATION_NAME = "কুমিল্লা সেবামূলক সংগঠন"
    const val APP_TITLE = "মানবতার সেবা"
    const val TAGLINE = "মানুষের পাশে, মানবতার জন্য"

    const val ROLE_MEMBER = "member"
    const val ROLE_ADMIN = "admin"
    const val ROLE_SUPER_ADMIN = "super_admin"

    const val STATUS_ACTIVE = "active"
    const val STATUS_INACTIVE = "inactive"

    val BLOOD_GROUPS = listOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-")

    val DEFAULT_POSITIONS = listOf(
        "সভাপতি",
        "সহ-সভাপতি",
        "সাধারণ সম্পাদক",
        "যুগ্ম সাধারণ সম্পাদক",
        "সাংগঠনিক সম্পাদক",
        "কোষাধ্যক্ষ",
        "প্রচার সম্পাদক",
        "রক্তদান বিষয়ক সম্পাদক",
        "কার্যনির্বাহী সদস্য",
        "কার্যকরী সদস্য",
        "স্বেচ্ছাসেবক"
    )

    val ALL_PERMISSIONS = listOf(
        PermissionDef("manage_services", "সেবা বিভাগ ও অনুরোধ পরিচালনা"),
        PermissionDef("manage_members", "সদস্য ও স্বেচ্ছাসেবক ব্যবস্থাপনা"),
        PermissionDef("manage_blood", "রক্তদান ও রক্তের অনুরোধ ব্যবস্থাপনা"),
        PermissionDef("manage_activities", "মানবিক কার্যক্রম পরিচালনা"),
        PermissionDef("manage_finance", "আর্থিক হিসাব, অনুদান ও ব্যয়"),
        PermissionDef("manage_notices", "নোটিশ, ঘোষণা ও ইভেন্ট প্রকাশ"),
        PermissionDef("manage_settings", "সংগঠন ও মিডিয়া সেটিংস")
    )

    data class StandardServiceTemplate(
        val titleBn: String,
        val titleEn: String,
        val description: String,
        val iconKey: String,
        val sortOrder: Long
    )

    // Explicit Admin template catalog (only saved to Firestore when an Admin explicitly chooses to add them)
    val STANDARD_SERVICE_TEMPLATES = listOf(
        StandardServiceTemplate("রক্তদান সেবা", "Blood Donation", "জরুরি রক্তের প্রয়োজনে ডোনার সংযোগ ও সহায়তা", "blood", 1L),
        StandardServiceTemplate("চিকিৎসা সহায়তা", "Medical Assistance", "অসহায় ও দরিদ্র রোগীদের চিকিৎসা ও ঔষধ সহায়তা", "medical", 2L),
        StandardServiceTemplate("খাদ্য বিতরণ", "Food Distribution", "অসহায় পরিবার ও দুস্থদের মাঝে খাদ্য সামগ্রী বিতরণ", "food", 3L),
        StandardServiceTemplate("শিক্ষা সহায়তা", "Education Assistance", "সুবিধাবঞ্চিত শিক্ষার্থীদের বই, খাতা ও বৃত্তি সহায়তা", "education", 4L),
        StandardServiceTemplate("শীতবস্ত্র বিতরণ", "Winter Clothing Distribution", "শীতার্ত মানুষের মাঝে কম্বল ও শীতবস্ত্র বিতরণ", "winter", 5L),
        StandardServiceTemplate("ত্রাণ বিতরণ", "Relief Distribution", "দুর্যোগ ও সংকটকালে জরুরি ত্রাণ সামগ্রী পৌঁছে দেওয়া", "relief", 6L),
        StandardServiceTemplate("জরুরি সহায়তা", "Emergency Assistance", "যেকোনো আকস্মিক বিপদ ও দুর্ঘটনায় তাৎক্ষণিক মানবিক সহায়তা", "emergency", 7L),
        StandardServiceTemplate("দরিদ্র পরিবারের সহায়তা", "Help for Poor Families", "অসচ্ছল ও বিধবা পরিবারের জন্য নিয়মিত জীবনযাত্রার সহায়তা", "family", 8L),
        StandardServiceTemplate("নির্মাণ ও সেবা সহায়তা", "Construction/Service Assistance", "অসহায়দের ঘর মেরামত ও সামাজিক অবকাঠামো সহায়তা", "construction", 9L),
        StandardServiceTemplate("পরিবেশ বিষয়ক কার্যক্রম", "Environmental Activities", "বৃক্ষরোপণ, পরিচ্ছন্নতা ও পরিবেশ সচেতনতা কার্যক্রম", "environment", 10L),
        StandardServiceTemplate("স্বেচ্ছাসেবক কার্যক্রম", "Volunteer Activities", "মাঠ পর্যায়ে সামাজিক ও মানবিক কার্যক্রমে স্বেচ্ছাসেবা", "volunteer", 11L),
        StandardServiceTemplate("অন্যান্য মানবিক সেবা", "Other Humanitarian Services", "সমাজের কল্যাণে প্রয়োজনীয় অন্যান্য মানবিক উদ্যোগ", "other", 12L)
    )
}

data class PermissionDef(val key: String, val labelBn: String)
