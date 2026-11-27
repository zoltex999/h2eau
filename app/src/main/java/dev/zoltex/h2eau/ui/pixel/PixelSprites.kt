package dev.zoltex.h2eau.ui.pixel

data class Sprite(val originRow: Int, val originCol: Int, val rows: List<String>)

object PixelSprites {

    val BODY = listOf(
        ".....11.....",
        "....1111....",
        "...111111...",
        "..11111111..",
        ".1311111111.",
        ".1311111111.",
        "111111111111",
        "111111111111",
        "111111111111",
        "111111111111",
        ".1111111111.",
        "..11111111..",
        "...11..11...",
    )

    val EYES_NORMAL = listOf(6 to 3, 6 to 4, 7 to 3, 7 to 4, 6 to 7, 6 to 8, 7 to 7, 7 to 8)
    val EYES_HAPPY = listOf(6 to 3, 7 to 2, 7 to 4, 6 to 8, 7 to 7, 7 to 9)
    val EYES_TIRED = listOf(7 to 3, 7 to 4, 7 to 7, 7 to 8)
    val EYES_KO = listOf(6 to 2, 6 to 4, 7 to 3, 8 to 2, 8 to 4, 6 to 7, 6 to 9, 7 to 8, 8 to 7, 8 to 9)

    const val CANVAS_TOP = -4
    const val CANVAS_BOTTOM = 12
    const val CANVAS_LEFT = -2
    const val CANVAS_RIGHT = 13

    val CAP = Sprite(
        -2, -2,
        listOf(
            "......WWWW....",
            ".....WWWWWW...",
            "....WWWAWWWW..",
            "WWWWWWWWWWWW..",
            "....KKKKKK....",
        ),
    )

    val BEANIE = Sprite(
        -3, 0,
        listOf(
            ".....WW.....",
            ".....WW.....",
            "...WWWWWW...",
            "..WWWWWWWW..",
            "..WWWWWWWW..",
            ".LWLWLWLWLW.",
            ".WLWLWLWLWL.",
        ),
    )

    val BOWTIE = Sprite(
        9, 2,
        listOf(
            "WW....WW",
            "WWWKKWWW",
            "WW....WW",
        ),
    )

    val GLASSES = Sprite(
        5, 0,
        listOf(
            ".KKKKKKKKKK.",
            ".KWKK..KWKK.",
            "..KKK..KKK..",
        ),
    )

    val HEADPHONES = Sprite(
        -2, -1,
        listOf(
            "....WWWWWW....",
            "...W......W...",
            "..W........W..",
            ".W..........W.",
            ".W..........W.",
            "WWW........WWW",
            "WKW........WKW",
            "WKW........WKW",
            "WWW........WWW",
        ),
    )

    val NINJA = Sprite(
        4, 1,
        listOf(
            "WWWWWWWWWWW..",
            "..........WW.",
            "...........WW",
        ),
    )

    val PIRATE_BANDANA = Sprite(
        0, 1,
        listOf(
            "...WWWW.....",
            "..WWKWWW....",
            ".WWWWWWKW...",
            "WWKWWWWWWWW.",
            "..........WW",
            "...........W",
        ),
    )

    val PIRATE_PATCH = Sprite(
        5, 1,
        listOf(
            ".KKKKKKKKK",
            ".KKKK.....",
            ".KKKK.....",
            "..KK......",
        ),
    )

    val CROWN = Sprite(
        -3, 2,
        listOf(
            "W..WW..W",
            "WW.WW.WW",
            "WWWWWWWW",
            "WAWWWWAW",
            "WWWWWWWW",
        ),
    )

    val ANGEL_HALO = Sprite(
        -4, 3,
        listOf(
            ".WWWW.",
            "W....W",
            ".WWWW.",
        ),
    )

    val ANGEL_WING_LEFT = Sprite(
        4, -2,
        listOf(
            "WW.",
            "WWW",
            "WW.",
            ".W.",
        ),
    )

    val ANGEL_WING_RIGHT = Sprite(
        4, 11,
        listOf(
            ".WW",
            "WWW",
            ".WW",
            ".W.",
        ),
    )

    val FROST_CRYSTALS = Sprite(
        -4, -2,
        listOf(
            ".............L..",
            "............LWL.",
            "...L.........L..",
            "................",
            "L...............",
            "................",
            "..............W.",
            "................",
            "................",
            "................",
            "................",
            "W...............",
            "...............L",
            "................",
            "................",
            "................",
            "................",
        ),
    )

    val CRACKS = listOf(2 to 6, 3 to 7, 4 to 7, 5 to 8, 9 to 2, 10 to 3, 10 to 4, 8 to 9, 9 to 9, 9 to 10)

    val CHEST_CLOSED = listOf(
        "..LWGLLLLLLLLLLLLWGL..",
        ".LLWGLLLLLLLLLLLLWGLL.",
        "LAAWGAAAAAAAAAAAAWGAAD",
        "LAAKGAAAAAAAAAAAAKGAAD",
        "LAAWGAAAAAAAAAAAAWGAAD",
        "LAAWGAAAWWWWWGAAAWGAAD",
        "LDDGGDDDWWKKWGDDDGGDDD",
        "KKKKKKKKWKKKKGKKKKKKKK",
        "LAAWGAAAWWKKWGAAAWGAAD",
        "LAAWGAAAWWKKWGAAAWGAAD",
        "LAAKGAAAGGGGGGAAAKGAAD",
        "LDDWGDDDDDDDDDDDDWGDDD",
        "LAAWGAAAAAAAAAAAAWGAAD",
        "LAAWGAAAAAAAAAAAAWGAAD",
        "LDDWGDDDDDDDDDDDDWGDDD",
        "LAAKGAAAAAAAAAAAAKGAAD",
        "LAAWGAAAAAAAAAAAAWGAAD",
        "DDDGGDDDDDDDDDDDDGGDDD",
    )

    val CHEST_OPEN_TOP = listOf(
        "..AAAWAAAAAAAAAAWAAA..",
        "..ADDWDDDDDDDDDDWDDA..",
        "..ADDWDDDDDDDDDDWDDA..",
        "..ADDWDDDDDDDDDDWDDA..",
        "..AAAWAAAAAAAAAAWAAA..",
        "...W.WLW..WWW.LW.W....",
        "..WLWLAWLWLWAWLWLAWL..",
        ".LWLWLWLWLWLWLWLWLWLA.",
    )

    val CHEST_OPEN = CHEST_OPEN_TOP + CHEST_CLOSED.drop(7)

    val CHEST_SPARKLES = listOf(-2 to 3, -3 to 17, 4 to -3, 5 to 24, 15 to -2, 16 to 23)

    val GEM = listOf(
        ".WWW.",
        "WLWLA",
        ".LWA.",
        "..A..",
    )

    val ICE = listOf(
        ".WWWWWW.",
        "WLLWLLLA",
        "WLWLLLLA",
        "WLLLLLLA",
        "WLLLLLLA",
        "WLLLLLDA",
        ".AAAAAA.",
    )

    val FLAME = listOf(
        "...D...",
        "..DD...",
        "..DAD..",
        ".DAAD..",
        ".DALAD.",
        "DALLLAD",
        ".DAAAD.",
    )

    val HEART = listOf(
        ".DD.DD.",
        "DAADLAD",
        "DAAAAAD",
        ".DAAAD.",
        "..DAD..",
        "...D...",
    )

    val ALERT = listOf(
        "DD",
        "DD",
        "DD",
        "DD",
        "..",
        "DD",
    )

    val SLEEP = listOf(
        "DDD.....",
        "..D.....",
        ".D..DDD.",
        "DDD...D.",
        ".....D..",
        "....DDD.",
    )

    val NOTE = listOf(
        "...WW",
        "...WL",
        "...W.",
        "...W.",
        ".WWW.",
        "WWWW.",
        ".WW..",
    )

    val QUESTION = listOf(
        ".WW.",
        "W..W",
        "...W",
        "..W.",
        "....",
        "..W.",
    )

    val Z = listOf(
        "WWWW",
        "..W.",
        ".W..",
        "WWWW",
    )

    val DROP = listOf(
        "..WW..",
        ".WAAW.",
        "WAAAAW",
        "WAAAAW",
        "WAAADW",
        ".WDDW.",
    )
}
