package com.example.model

object DefaultMessData {
    val defaultTimings = MessTimings(
        id = MESS_CONFIG_DOC_ID,
        hostelName = "Vrunda's Boys Hostel",
        breakfastStartMin = 7 * 60L,       // 7:00 AM
        breakfastEndMin = 9 * 60L,         // 9:00 AM
        lunchStartMin = 12 * 60L,          // 12:00 PM
        lunchEndMin = 14 * 60L + 30L,      // 2:30 PM
        teaStartMin = 16 * 60L,            // 4:00 PM
        teaEndMin = 18 * 60L,              // 6:00 PM
        dinnerStartMin = 19 * 60L,         // 7:00 PM
        dinnerEndMin = 21 * 60L            // 9:00 PM
    )

    val weeklyMenu: List<DayMenu> = listOf(
        DayMenu(
            id = "monday",
            hostelId = HOSTEL_ID,
            dayOfWeek = "Monday",
            dayOrder = 1L,
            breakfast = "Shabudana Khichadi + Dahi",
            lunch = "Dal Methi + Rajma Sabji + Dal + Jeera Rice + Papad + Chapati",
            tea = "Hot Masala Chai",
            dinner = "Alo Matar Rassa + Dal + Rice + Chapati + Salad"
        ),
        DayMenu(
            id = "tuesday",
            hostelId = HOSTEL_ID,
            dayOfWeek = "Tuesday",
            dayOrder = 2L,
            breakfast = "Upama / Dhokla",
            lunch = "Aakha Masur + Dodka Sabji + Pulao + Kadhi + Chapati",
            tea = "Hot Masala Chai",
            dinner = "Patta Kobi + Dal + Rice + Chapati + Aachar"
        ),
        DayMenu(
            id = "wednesday",
            hostelId = HOSTEL_ID,
            dayOfWeek = "Wednesday",
            dayOrder = 3L,
            breakfast = "Idli + Sambar",
            lunch = "Bhendi Masala + Soyabin Sabji + Dal + Rice + Chapati + Salad",
            tea = "Hot Masala Chai",
            dinner = "Pav Bhaji + Masala Rice + Sweet"
        ),
        DayMenu(
            id = "thursday",
            hostelId = HOSTEL_ID,
            dayOfWeek = "Thursday",
            dayOrder = 4L,
            breakfast = "Pohe + Shev",
            lunch = "Besan + Kala Chana Sabji + Dal Tadka + Jeera Rice + Chapati + Aachar",
            tea = "Hot Masala Chai",
            dinner = "Mix Veg + Chapati + Dal Fry + Rice + Salad"
        ),
        DayMenu(
            id = "friday",
            hostelId = HOSTEL_ID,
            dayOfWeek = "Friday",
            dayOrder = 5L,
            breakfast = "Misal Pav",
            lunch = "Tomato Chatani + Green Peace Masala + Dal Rice + Chapati + Aachar",
            tea = "Hot Masala Chai",
            dinner = "Chole Masala + Dal Khichadi + Khadi + Chapati + Papad"
        ),
        DayMenu(
            id = "saturday",
            hostelId = HOSTEL_ID,
            dayOfWeek = "Saturday",
            dayOrder = 6L,
            breakfast = "Medu Wada + Sambar + Chatani",
            lunch = "Shev Bhaji + Dry Aloo Sabji + Masala Rice + Chapati + Papad",
            tea = "Hot Masala Chai",
            dinner = "Chinese"
        ),
        DayMenu(
            id = "sunday",
            hostelId = HOSTEL_ID,
            dayOfWeek = "Sunday",
            dayOrder = 7L,
            breakfast = "Bread Butter Jam",
            lunch = "Dal Bati + Pulao + Sweet",
            tea = "Hot Masala Chai",
            dinner = "Veg Biryani + Raita"
        )
    )

    fun menuById(dayId: String): DayMenu =
        weeklyMenu.firstOrNull { it.id == dayId } ?: weeklyMenu.first()
}
