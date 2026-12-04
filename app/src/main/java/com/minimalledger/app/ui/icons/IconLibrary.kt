package com.minimalledger.app.ui.icons

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.graphics.vector.ImageVector

data class LedgerIconItem(
    val key: String,
    val label: String,
    val group: String,
    val icon: ImageVector
)

object IconLibrary {

    val groups: List<String> = listOf(
        "全部", "餐饮", "交通", "购物", "数码", "医疗", "宠物", "居家", "娱乐", "收入", "学习办公", "运动旅行", "人情其他"
    )

    val allIcons: List<LedgerIconItem> = listOf(
        // 餐饮 (14)
        LedgerIconItem("restaurant", "餐饮", "餐饮", Icons.Rounded.Restaurant),
        LedgerIconItem("local_cafe", "咖啡", "餐饮", Icons.Rounded.LocalCafe),
        LedgerIconItem("fastfood", "快餐", "餐饮", Icons.Rounded.Fastfood),
        LedgerIconItem("local_bar", "酒水", "餐饮", Icons.Rounded.LocalBar),
        LedgerIconItem("bakery_dining", "烘焙", "餐饮", Icons.Rounded.BakeryDining),
        LedgerIconItem("icecream", "甜品", "餐饮", Icons.Rounded.Icecream),
        LedgerIconItem("lunch_dining", "午餐", "餐饮", Icons.Rounded.LunchDining),
        LedgerIconItem("dinner_dining", "晚餐", "餐饮", Icons.Rounded.DinnerDining),
        LedgerIconItem("breakfast_dining", "早餐", "餐饮", Icons.Rounded.BreakfastDining),
        LedgerIconItem("ramen_dining", "面食", "餐饮", Icons.Rounded.RamenDining),
        LedgerIconItem("local_pizza", "披萨", "餐饮", Icons.Rounded.LocalPizza),
        LedgerIconItem("liquor", "饮品", "餐饮", Icons.Rounded.Liquor),
        LedgerIconItem("rice_bowl", "盖饭", "餐饮", Icons.Rounded.RiceBowl),
        LedgerIconItem("kitchen", "买菜", "餐饮", Icons.Rounded.Kitchen),

        // 交通 (12)
        LedgerIconItem("directions_car", "汽车", "交通", Icons.Rounded.DirectionsCar),
        LedgerIconItem("directions_bus", "公交", "交通", Icons.Rounded.DirectionsBus),
        LedgerIconItem("subway", "地铁", "交通", Icons.Rounded.Subway),
        LedgerIconItem("local_taxi", "打车", "交通", Icons.Rounded.LocalTaxi),
        LedgerIconItem("train", "火车", "交通", Icons.Rounded.Train),
        LedgerIconItem("flight", "飞机", "交通", Icons.Rounded.Flight),
        LedgerIconItem("two_wheeler", "骑行", "交通", Icons.Rounded.TwoWheeler),
        LedgerIconItem("pedal_bike", "单车", "交通", Icons.Rounded.PedalBike),
        LedgerIconItem("local_gas_station", "加油", "交通", Icons.Rounded.LocalGasStation),
        LedgerIconItem("ev_station", "充电", "交通", Icons.Rounded.EvStation),
        LedgerIconItem("local_parking", "停车", "交通", Icons.Rounded.LocalParking),
        LedgerIconItem("commute", "通勤", "交通", Icons.Rounded.Commute),

        // 购物 (12)
        LedgerIconItem("shopping_bag", "购物", "购物", Icons.Rounded.ShoppingBag),
        LedgerIconItem("shopping_cart", "超市", "购物", Icons.Rounded.ShoppingCart),
        LedgerIconItem("storefront", "商店", "购物", Icons.Rounded.Storefront),
        LedgerIconItem("checkroom", "服饰", "购物", Icons.Rounded.Checkroom),
        LedgerIconItem("watch", "配饰", "购物", Icons.Rounded.Watch),
        LedgerIconItem("diamond", "首饰", "购物", Icons.Rounded.Diamond),
        LedgerIconItem("face_retouching_natural", "美妆", "购物", Icons.Rounded.FaceRetouchingNatural),
        LedgerIconItem("local_mall", "商场", "购物", Icons.Rounded.LocalMall),
        LedgerIconItem("redeem", "礼盒", "购物", Icons.Rounded.Redeem),
        LedgerIconItem("loyalty", "会员", "购物", Icons.Rounded.Loyalty),
        LedgerIconItem("local_shipping", "快递", "购物", Icons.Rounded.LocalShipping),
        LedgerIconItem("sell", "日用", "购物", Icons.Rounded.Sell),

        // 数码 (12)
        LedgerIconItem("devices", "数码", "数码", Icons.Rounded.Devices),
        LedgerIconItem("smartphone", "手机", "数码", Icons.Rounded.Smartphone),
        LedgerIconItem("laptop_mac", "电脑", "数码", Icons.Rounded.LaptopMac),
        LedgerIconItem("tablet_mac", "平板", "数码", Icons.Rounded.TabletMac),
        LedgerIconItem("headphones", "耳机", "数码", Icons.Rounded.Headphones),
        LedgerIconItem("camera_alt", "相机", "数码", Icons.Rounded.CameraAlt),
        LedgerIconItem("keyboard", "外设", "数码", Icons.Rounded.Keyboard),
        LedgerIconItem("tv", "电视", "数码", Icons.Rounded.Tv),
        LedgerIconItem("router", "网络", "数码", Icons.Rounded.Router),
        LedgerIconItem("memory", "硬件", "数码", Icons.Rounded.Memory),
        LedgerIconItem("cloud", "云服务", "数码", Icons.Rounded.Cloud),
        LedgerIconItem("battery_charging_full", "配件", "数码", Icons.Rounded.BatteryChargingFull),

        // 医疗 (10)
        LedgerIconItem("local_hospital", "医院", "医疗", Icons.Rounded.LocalHospital),
        LedgerIconItem("medication", "药品", "医疗", Icons.Rounded.Medication),
        LedgerIconItem("medical_services", "体检", "医疗", Icons.Rounded.MedicalServices),
        LedgerIconItem("healing", "护理", "医疗", Icons.Rounded.Healing),
        LedgerIconItem("favorite", "健康", "医疗", Icons.Rounded.Favorite),
        LedgerIconItem("monitor_heart", "体检卡", "医疗", Icons.Rounded.MonitorHeart),
        LedgerIconItem("vaccines", "疫苗", "医疗", Icons.Rounded.Vaccines),
        LedgerIconItem("visibility", "眼科", "医疗", Icons.Rounded.Visibility),
        LedgerIconItem("spa", "理疗", "医疗", Icons.Rounded.Spa),
        LedgerIconItem("health_and_safety", "医保", "医疗", Icons.Rounded.HealthAndSafety),

        // 宠物 (6)
        LedgerIconItem("pets", "宠物", "宠物", Icons.Rounded.Pets),
        LedgerIconItem("cruelty_free", "兔宠", "宠物", Icons.Rounded.CrueltyFree),
        LedgerIconItem("pest_control_rodent", "仓鼠", "宠物", Icons.Rounded.PestControlRodent),
        LedgerIconItem("emoji_nature", "花鸟", "宠物", Icons.Rounded.EmojiNature),
        LedgerIconItem("forest", "遛宠", "宠物", Icons.Rounded.Forest),
        LedgerIconItem("water_drop", "水族", "宠物", Icons.Rounded.WaterDrop),

        // 居家 (14)
        LedgerIconItem("home", "居家", "居家", Icons.Rounded.Home),
        LedgerIconItem("apartment", "房租", "居家", Icons.Rounded.Apartment),
        LedgerIconItem("bed", "家具", "居家", Icons.Rounded.Bed),
        LedgerIconItem("chair", "家居", "居家", Icons.Rounded.Chair),
        LedgerIconItem("bolt", "电费", "居家", Icons.Rounded.Bolt),
        LedgerIconItem("water", "水费", "居家", Icons.Rounded.Water),
        LedgerIconItem("local_fire_department", "燃气", "居家", Icons.Rounded.LocalFireDepartment),
        LedgerIconItem("wifi", "宽带", "居家", Icons.Rounded.Wifi),
        LedgerIconItem("cleaning_services", "保洁", "居家", Icons.Rounded.CleaningServices),
        LedgerIconItem("build", "维修", "居家", Icons.Rounded.Build),
        LedgerIconItem("local_laundry_service", "洗衣", "居家", Icons.Rounded.LocalLaundryService),
        LedgerIconItem("lightbulb", "照明", "居家", Icons.Rounded.Lightbulb),
        LedgerIconItem("yard", "绿植", "居家", Icons.Rounded.Yard),
        LedgerIconItem("key", "物业", "居家", Icons.Rounded.Key),

        // 娱乐 (12)
        LedgerIconItem("movie", "电影", "娱乐", Icons.Rounded.Movie),
        LedgerIconItem("sports_esports", "游戏", "娱乐", Icons.Rounded.SportsEsports),
        LedgerIconItem("music_note", "音乐", "娱乐", Icons.Rounded.MusicNote),
        LedgerIconItem("theater_comedy", "演出", "娱乐", Icons.Rounded.TheaterComedy),
        LedgerIconItem("confirmation_number", "门票", "娱乐", Icons.Rounded.ConfirmationNumber),
        LedgerIconItem("mic", "K歌", "娱乐", Icons.Rounded.Mic),
        LedgerIconItem("casino", "桌游", "娱乐", Icons.Rounded.Casino),
        LedgerIconItem("photo_camera", "摄影", "娱乐", Icons.Rounded.PhotoCamera),
        LedgerIconItem("palette", "手账", "娱乐", Icons.Rounded.Palette),
        LedgerIconItem("headphones_battery", "播客", "娱乐", Icons.Rounded.HeadphonesBattery),
        LedgerIconItem("attractions", "乐园", "娱乐", Icons.Rounded.Attractions),
        LedgerIconItem("celebration", "聚会", "娱乐", Icons.Rounded.Celebration),

        // 收入 (12)
        LedgerIconItem("payments", "工资", "收入", Icons.Rounded.Payments),
        LedgerIconItem("account_balance_wallet", "钱包", "收入", Icons.Rounded.AccountBalanceWallet),
        LedgerIconItem("savings", "攒钱", "收入", Icons.Rounded.Savings),
        LedgerIconItem("trending_up", "理财", "收入", Icons.Rounded.TrendingUp),
        LedgerIconItem("account_balance", "银行", "收入", Icons.Rounded.AccountBalance),
        LedgerIconItem("attach_money", "现金", "收入", Icons.Rounded.AttachMoney),
        LedgerIconItem("currency_yen", "收益", "收入", Icons.Rounded.CurrencyYen),
        LedgerIconItem("card_giftcard", "红包", "收入", Icons.Rounded.CardGiftcard),
        LedgerIconItem("monetization_on", "奖金", "收入", Icons.Rounded.MonetizationOn),
        LedgerIconItem("request_quote", "报销", "收入", Icons.Rounded.RequestQuote),
        LedgerIconItem("receipt_long", "退税", "收入", Icons.Rounded.ReceiptLong),
        LedgerIconItem("assured_workload", "分红", "收入", Icons.Rounded.AssuredWorkload),

        // 学习办公 (10)
        LedgerIconItem("work", "办公", "学习办公", Icons.Rounded.Work),
        LedgerIconItem("school", "教育", "学习办公", Icons.Rounded.School),
        LedgerIconItem("menu_book", "书籍", "学习办公", Icons.Rounded.MenuBook),
        LedgerIconItem("edit_note", "文具", "学习办公", Icons.Rounded.EditNote),
        LedgerIconItem("science", "实验", "学习办公", Icons.Rounded.Science),
        LedgerIconItem("translate", "课程", "学习办公", Icons.Rounded.Translate),
        LedgerIconItem("library_books", "资料", "学习办公", Icons.Rounded.LibraryBooks),
        LedgerIconItem("print", "打印", "学习办公", Icons.Rounded.Print),
        LedgerIconItem("code", "软件", "学习办公", Icons.Rounded.Code),
        LedgerIconItem("business_center", "差旅", "学习办公", Icons.Rounded.BusinessCenter),

        // 运动旅行 (10)
        LedgerIconItem("fitness_center", "健身", "运动旅行", Icons.Rounded.FitnessCenter),
        LedgerIconItem("directions_run", "跑步", "运动旅行", Icons.Rounded.DirectionsRun),
        LedgerIconItem("pool", "游泳", "运动旅行", Icons.Rounded.Pool),
        LedgerIconItem("sports_basketball", "球类", "运动旅行", Icons.Rounded.SportsBasketball),
        LedgerIconItem("self_improvement", "瑜伽", "运动旅行", Icons.Rounded.SelfImprovement),
        LedgerIconItem("luggage", "旅行", "运动旅行", Icons.Rounded.Luggage),
        LedgerIconItem("hotel", "酒店", "运动旅行", Icons.Rounded.Hotel),
        LedgerIconItem("beach_access", "度假", "运动旅行", Icons.Rounded.BeachAccess),
        LedgerIconItem("terrain", "户外", "运动旅行", Icons.Rounded.Terrain),
        LedgerIconItem("camping", "露营", "运动旅行", Icons.Rounded.Park),

        // 人情其他 (10)
        LedgerIconItem("people", "人情", "人情其他", Icons.Rounded.People),
        LedgerIconItem("family_restroom", "家庭", "人情其他", Icons.Rounded.FamilyRestroom),
        LedgerIconItem("child_care", "育儿", "人情其他", Icons.Rounded.ChildCare),
        LedgerIconItem("elderly", "孝敬", "人情其他", Icons.Rounded.Elderly),
        LedgerIconItem("volunteer_activism", "公益", "人情其他", Icons.Rounded.VolunteerActivism),
        LedgerIconItem("auto_awesome", "心愿", "人情其他", Icons.Rounded.AutoAwesome),
        LedgerIconItem("star", "重要", "人情其他", Icons.Rounded.Star),
        LedgerIconItem("shield", "保险", "人情其他", Icons.Rounded.Shield),
        LedgerIconItem("credit_card", "还款", "人情其他", Icons.Rounded.CreditCard),
        LedgerIconItem("more_horiz", "其他", "人情其他", Icons.Rounded.MoreHoriz)
    )

    private val iconMap: Map<String, LedgerIconItem> = allIcons.associateBy { it.key }

    fun iconFor(key: String?): ImageVector {
        return iconMap[key]?.icon ?: Icons.Rounded.Category
    }

    fun labelFor(key: String?): String {
        return iconMap[key]?.label ?: ""
    }

    val presetColors: List<Long> = listOf(
        0xFFEF4444, 0xFFF97316, 0xFFF59E0B, 0xFF10B981,
        0xFF14B8A6, 0xFF0EA5E9, 0xFF3B82F6, 0xFF6366F1,
        0xFF8B5CF6, 0xFFEC4899, 0xFFE11D48, 0xFF64748B
    )
}
