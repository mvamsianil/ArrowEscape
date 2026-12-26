package com.skedarrow.game

import kotlin.math.sqrt
import kotlin.random.Random

/** The pages of the album. */
enum class PictureGroup(val label: String) { FRUIT("Fruits"), ANIMAL("Animals"), VEHICLE("Vehicles"), OBJECT("Objects") }

/** A picture made of pixels. Each row has one letter per pixel, which stands for a colour, and a dot where it's empty. */
class Picture(val group: PictureGroup, val name: String, pixels: String) {
    private val grid = pixels.trim().split(Regex("\\s+"))
    val rows = grid.size
    val cols = grid[0].length
    /** Number of coloured pixels. */
    val size = grid.sumOf { row -> row.count { it != '.' } }

    init {
        require(grid.all { it.length == cols }) { "The rows of $name differ in length" }
    }

    /** The colour of a pixel, or 0 if it's empty. */
    fun color(x: Int, y: Int): Int = COLORS.getValue(grid[y][x])

    private companion object {
        val COLORS = mapOf(
            '.' to 0,
            'r' to 0xFFF2545B.toInt(),
            'd' to 0xFFC23A4B.toInt(),
            'w' to 0xFFF4F1E8.toInt(),
            'o' to 0xFFFF9A3C.toInt(),
            'k' to 0xFF7480A8.toInt(),
            'b' to 0xFF5BB8FF.toInt(),
            'c' to 0xFF9AD8FF.toInt(),
            'y' to 0xFFFFD44D.toInt(),
            'g' to 0xFF4FC27A.toInt(),
            'n' to 0xFFB98252.toInt(),
            't' to 0xFFE2B07A.toInt(),
            'p' to 0xFFFF9FB8.toInt(),
            'v' to 0xFFB48BFF.toInt(),
            'u' to 0xFF8A63E0.toInt(),
            'l' to 0xFFB8DC5A.toInt(),
            's' to 0xFFAAB4C8.toInt()
        )
    }
}

/**
 * The boards of the picture mode. Every piece has the colour of its pixel. The place in [ALL] is part of the number
 * under which a picture is stored, so new pictures go to the end.
 */
object Pictures {
    /** Share of the pixels that get a piece. With all of them, boards could be cleared from the outside in. */
    private const val FILL = 0.85
    private const val PLANES = 0.18
    /** Boards to build. The one that's furthest from being cleared from the outside in is kept. */
    private const val CANDIDATES = 15
    private const val ATTEMPTS = 400

    val ALL = listOf(
        Picture(
            PictureGroup.FRUIT, "Apple", """
            ......nn.gg..
            ......n.ggg..
            ..rrrr.rrrr..
            .rrrrrnrrrrr.
            rrwrrrrrrrrrr
            rwwrrrrrrrrrr
            rwrrrrrrrrrrd
            rrrrrrrrrrrrd
            rrrrrrrrrrrrd
            .rrrrrrrrrrd.
            .rrrrrrrrrdd.
            ..rrrrrrrdd..
            ...rrr.rrd...
            """
        ),
        Picture(
            PictureGroup.FRUIT, "Banana", """
            ..........nn.
            ..........yn.
            .........yyy.
            .........yyyo
            ........yyyyo
            .......yyyyyo
            ......yyyyyoo
            .....yyyyyyo.
            ...yyyyyyyoo.
            nyyyyyyyyyo..
            nyyyyyyyoo...
            .yyyyyyoo....
            ..ooooo......
            """
        ),
        Picture(
            PictureGroup.FRUIT, "Cherries", """
            ......ggg....
            ....nngggg...
            ...n..n.gg...
            ..n....n.....
            ..n.....n....
            .rrr....n....
            rrrrr..rrrr..
            rwrrr.rrrrrr.
            rwrrrrrwrrrrr
            rrrrd.rwrrrrr
            .rrdd.rrrrrrd
            ......rrrrrd.
            .......rrdd..
            """
        ),
        Picture(
            PictureGroup.FRUIT, "Strawberry", """
            ......g......
            ...gg.g.gg...
            ..ggggggggg..
            .rggrgggrggr.
            rrrgrrgrrgrrr
            rryrrrrrrryrr
            rrrrryryrrrrr
            ryrrrrrrrrryr
            rrrryrrryrrrr
            .rrrrryrrrrr.
            .ryrrrrrrryr.
            ..rryrrryrr..
            ...rrryrrr...
            ....rrrrr....
            .....rrr.....
            """
        ),
        Picture(
            PictureGroup.FRUIT, "Watermelon", """
            gwrrrrrrrrrrrwg
            gwrkrrrkrrrkrwg
            gwrrrkrrrkrrrwg
            gwrrrrrrrrrrrwg
            .gwrkrrkrrkrwg.
            .gwrrrrrrrrrwg.
            ..gwrrkrkrrwg..
            ..ggwrrrrrwgg..
            ...ggwwwwwgg...
            .....ggggg.....
            """
        ),
        Picture(
            PictureGroup.FRUIT, "Pineapple", """
            ....g....
            .g.ggg.g.
            .ggggggg.
            g.ggggg.g
            ggggggggg
            ..ggggg..
            .oyyoyyo.
            oyyoyoyyo
            yyoyyyoyy
            yoyyoyyoy
            oyyoyoyyo
            yyoyyyoyy
            yoyyoyyoy
            .yyoyoyy.
            ..oyyyo..
            """
        ),
        Picture(
            PictureGroup.FRUIT, "Pear", """
            .....n.....
            .....nggg..
            .....ngg...
            ....lll....
            ...lllll...
            ...wllll...
            ..wlllllg..
            ..wlllllg..
            .wllllllgg.
            lwlllllllgg
            llllllllllg
            lllllllllgg
            .llllllllg.
            ..llllggg..
            """
        ),
        Picture(
            PictureGroup.FRUIT, "Grapes", """
            .....n.....
            ...ggngg...
            ..gggnggg..
            .uv.vvv.vu.
            uvvuvvvuvvu
            vvuvvuvvuvv
            vuvvuvuvvuv
            .vvuvvvuvv.
            .uvvuvuvvu.
            ..vuvvvuv..
            ..vvuvuvv..
            ...vvuvv...
            ....uvu....
            .....v.....
            """
        ),
        Picture(
            PictureGroup.ANIMAL, "Cat", """
            oo.........oo
            opo.......opo
            oppo.ooo.oppo
            ooooooooooooo
            ooooooooooooo
            oogkoooookgoo
            oogkoooookgoo
            ooooopppooooo
            oowwwwpwwwwoo
            .owwwwwwwwwo.
            ..owwwwwwwo..
            ...ooooooo...
            """
        ),
        Picture(
            PictureGroup.ANIMAL, "Fish", """
            ......ooo......
            ....ooooooo...o
            ..owwooowwoo.oo
            .oowwooowwooooo
            okowwooowwooooo
            ooowwooowwooooo
            .oowwooowwooooo
            ..owwooowwoo.oo
            ....ooooooo...o
            ......ooo......
            """
        ),
        Picture(
            PictureGroup.ANIMAL, "Butterfly", """
            pp...........pp
            pvpp.......ppvp
            pvvpp..k..ppvvp
            pvyvpp.k.ppvyvp
            pvvvvppkppvvvvp
            .pvvvppkppvvvp.
            ..pppppkppppp..
            .ooooookoooooo.
            ooyyoookoooyyoo
            ooyyoo.k.ooyyoo
            .oooo..k..oooo.
            """
        ),
        Picture(
            PictureGroup.ANIMAL, "Penguin", """
            ...kkkkk...
            ..kkkkkkk..
            ..kwwkwwk..
            ..kwkkkwk..
            ..kwwowwk..
            ..kkoookk..
            .kkwwwwwkk.
            kkwwwwwwwkk
            kkwwwwwwwkk
            kkwwwwwwwkk
            .kwwwwwwwk.
            .kkwwwwwkk.
            ..kwwwwwk..
            ...kkkkk...
            ..ooo.ooo..
            """
        ),
        Picture(
            PictureGroup.ANIMAL, "Duck", """
            ....yyyy......
            ...yyyyyy.....
            ...yykyyy.....
            oooyyyyyy.....
            .ooyyyyyy.....
            ....yyyy.....y
            ....yyyyyyyyyy
            ...yyyyyooyyyy
            ..yyyyoooyyyy.
            ..yyyyyyyyyyy.
            ...yyyyyyyyy..
            bbbbbbbbbbbbbb
            bbcbbbcbbbcbbb
            """
        ),
        Picture(
            PictureGroup.ANIMAL, "Ladybird", """
            ..k.......k..
            ...k.kkk.k...
            ....kkkkk....
            ..rrkkkkkrr..
            .rrrrrkrrrrr.
            rrkkrrkrrkkrr
            rrkkrrkrrkkrr
            rrrrrrkrrrrrr
            rkkrrrkrrrkkr
            rkkrkkkkkrkkr
            .rrrkkkkkrrr.
            .rrrrrkrrrrr.
            ..rrrrkrrrr..
            ....rrkrr....
            """
        ),
        Picture(
            PictureGroup.ANIMAL, "Owl", """
            n.........n
            nn..nnn..nn
            nnnnnnnnnnn
            nwwwnnnwwwn
            nwkwwnwwkwn
            nwkwwowwkwn
            nwwwooowwwn
            nnnnnonnnnn
            ntttttttttn
            nntntttntnn
            ntttttttttn
            nnttntnttnn
            .ntttttttn.
            ..nnnnnnn..
            ..oo...oo..
            """
        ),
        Picture(
            PictureGroup.ANIMAL, "Frog", """
            .ggg.....ggg.
            gwwgg...ggwwg
            gwkgggggggkwg
            ggggggggggggg
            ggggggggggggg
            gpgggggggggpg
            ggdddddddddgg
            .ggggggggggg.
            ..glllllllg..
            .gglllllllgg.
            ggglllllllggg
            gggglllllgggg
            ggg.ggggg.ggg
            """
        ),
        Picture(
            PictureGroup.VEHICLE, "Rocket", """
            .....r.....
            ....rrr....
            ...rrrrr...
            ...wwwww...
            ...wwbww...
            ...wbbbw...
            ...wwbww...
            ...wwwww...
            ..rwwwwwr..
            .rrwwwwwrr.
            rrrwwwwwrrr
            rr.wwwww.rr
            r..rrrrr..r
            ....ooo....
            ....yyy....
            .....y.....
            """
        ),
        Picture(
            PictureGroup.VEHICLE, "Boat", """
            ......n......
            .....wnr.....
            ....wwnrr....
            ...wwwnrrr...
            ..wwwwnrrrr..
            .wwwwwnrrrrr.
            wwwwwwnrrrrrr
            ......n......
            nnnnnnnnnnnnn
            .ntttttttttn.
            ..nnnnnnnnn..
            bbbbbbbbbbbbb
            bcbbcbbcbbcbb
            """
        ),
        Picture(
            PictureGroup.VEHICLE, "Car", """
            ....rrrrrr.....
            ...rccrrccr....
            ..rcccrrcccr...
            ..rcccrrcccrr..
            rrrrrrrrrrrrrrr
            rrrrrrrrrrrrrry
            wrrrrrrrrrrrrrr
            drkkkrrrrkkkrrd
            ..ksk....ksk...
            ..kkk....kkk...
            """
        ),
        Picture(
            PictureGroup.VEHICLE, "Bus", """
            .yyyyyyyyyyyyy.
            yyyyyyyyyyyyyyy
            yccyccyccyccycc
            yccyccyccyccycc
            yccyccyccyccycc
            yyyyyyyyyyyyyyy
            kkkkkkkkkkkkkkk
            yyyyyyyyyyyyyyy
            oykkkyyyykkkyyw
            yykskyyyykskyyy
            ..kkk....kkk...
            """
        ),
        Picture(
            PictureGroup.VEHICLE, "Truck", """
            wwwwwwwww......
            wwwwwwwww.bbbb.
            wwwwwwwww.bccbb
            wwwwwwwww.bcccb
            wwwwwwwwwbbbbbb
            wwwwwwwwwbbbbbb
            sssssssssbbbbby
            kkkkkkkkkkkkkkk
            .ksk...ksk.ksk.
            .kkk...kkk.kkk.
            """
        ),
        Picture(
            PictureGroup.VEHICLE, "Tractor", """
            .......gggggg.
            .......gccccg.
            .k.....gccccg.
            .k.....gccccg.
            .gggggggggggg.
            yggggggggkkkkg
            gggggggggkkkkk
            ggggggggkkyykk
            gkkkggggkyyyyk
            kkykk...kkyykk
            kkykk....kkkk.
            .kkk..........
            """
        ),
        Picture(
            PictureGroup.VEHICLE, "Helicopter", """
            ..kkkkkkkkkkk.
            .......k......
            r....rrrrrr...
            rr..rrrrrccc..
            rrrrrrrrrcccc.
            rr..rrrrrccccc
            r....rrrrrrrrr
            ......rrrrrrr.
            .......k...k..
            .....kkkkkkkkk
            """
        ),
        Picture(
            PictureGroup.OBJECT, "Heart", """
            ..rrr...rrr..
            .rwwrr.rrrrr.
            rrwrrrrrrrrrr
            rwrrrrrrrrrrr
            rrrrrrrrrrrrd
            rrrrrrrrrrrrd
            .rrrrrrrrrrd.
            ..rrrrrrrrd..
            ...rrrrrrd...
            ....rrrrd....
            .....rrd.....
            ......d......
            """
        ),
        Picture(
            PictureGroup.OBJECT, "Tree", """
            ......y......
            .....yyy.....
            .....ggg.....
            ....ggrgg....
            ...gygggyg...
            .....ggg.....
            ....ggggg....
            ...grgggrg...
            ..ggggygggg..
            ....ggggg....
            ...ggggggg...
            ..gyggrggyg..
            .ggggggggggg.
            grggygggyggrg
            .....nnn.....
            .....nnn.....
            """
        ),
        Picture(
            PictureGroup.OBJECT, "House", """
            ......r......
            .....rrr.....
            ....rrrrr....
            ...rrrrrrr...
            ..rrrrrrrrr..
            .rrrrrrrrrrr.
            rrrrrrrrrrrrr
            .ttttttttttt.
            .tcctnnntcct.
            .tcctnnntcct.
            .ttttnnntttt.
            .ttttnnntttt.
            .ttttnnntttt.
            """
        ),
        Picture(
            PictureGroup.OBJECT, "Cupcake", """
            .....r.....
            ....rrr....
            ....ppp....
            ..ppppppp..
            .pppypyppp.
            .pcpppppcp.
            pppppcppppp
            ppypppppypp
            ppppppppppp
            .ttntttntt.
            .ttntttntt.
            .ttntttntt.
            ..tntttnt..
            ..tntttnt..
            """
        ),
        Picture(
            PictureGroup.OBJECT, "Umbrella", """
            ......k......
            ....rrrrr....
            ..yyrrrrryy..
            .yyyrrrrryyy.
            byyyrrrrryyyb
            byyyrrrrryyyb
            bbyyrrrrryybb
            b.y.r.r.r.y.b
            ......n......
            ......n......
            ......n......
            ......n......
            ...n..n......
            ...nnnn......
            """
        ),
        Picture(
            PictureGroup.OBJECT, "Mushroom", """
            ....rrrrr....
            ..rrrrrrrrr..
            .rwwrrrrrwwr.
            .rwwrrwrrwwr.
            rrrrrwwwrrrrr
            rwrrrwwwrrrwr
            rrrrrrrrrrrrr
            .rrrrrrrrrrr.
            ...ttttttt...
            ...tktttkt...
            ...tktttkt...
            ...ttttttt...
            ...ttttttt...
            ....ttttt....
            """
        ),
        Picture(
            PictureGroup.OBJECT, "Gift", """
            .yyy.....yyy.
            yy.yy...yy.yy
            .yyyyyyyyyyy.
            vvvvvyyyvvvvv
            vvvvvyyyvvvvv
            vvvvvyyyvvvvv
            .uuuuyyyuuuu.
            .vvvvyyyvvvv.
            .vvvvyyyvvvv.
            .vvvvyyyvvvv.
            .vvvvyyyvvvv.
            .vvvvyyyvvvv.
            """
        )
    )

    fun board(index: Int): Board {
        val picture = ALL[index]
        val rnd = Random(index * 7919L + 53_000_017L)
        return (1..CANDIDATES).map { build(picture, rnd) }.minBy { it.ringness() }
    }

    /**
     * Places the pieces in reverse removal order: each one can leave past those already there. Removing a piece never
     * blocks another, so the board can be solved from every state.
     */
    private fun build(picture: Picture, rnd: Random): Board {
        val cells = (0 until picture.cols * picture.rows).filter { picture.color(it % picture.cols, it / picture.cols) != 0 }
        val goal = (cells.size * FILL).toInt()
        repeat(ATTEMPTS) {
            val board = Board(picture.cols, picture.rows)
            // Starts around two or three pixels and grows from there.
            val seeds = List(2 + rnd.nextInt(2)) { cells.random(rnd) }
            val late = cells.associateWith { c -> seeds.minOf { distance(it, c, picture.cols) } + rnd.nextDouble() * 3 }
            var left = cells.sortedBy { late.getValue(it) }
            var planes = 0
            var moved = true
            while (moved && board.count < goal) {
                moved = false
                val next = ArrayList<Int>()
                for (c in left) {
                    if (board.count == goal) break
                    val piece = if (rnd.nextDouble() < 1 - FILL) null else piece(board, c, planes < cells.size * PLANES, rnd)
                    if (piece == null) { next += c; continue }
                    board.place(piece)
                    if (piece.plane) planes++
                    moved = true
                }
                left = next
            }
            if (board.count == goal) return board
        }
        error("No board for ${picture.name}")
    }

    private fun distance(a: Int, b: Int, cols: Int): Double {
        val dx = (a % cols - b % cols).toDouble()
        val dy = (a / cols - b / cols).toDouble()
        return sqrt(dx * dx + dy * dy)
    }

    /** A piece for [cell] that can leave the board as it is now, preferably across a long way. */
    private fun piece(board: Board, cell: Int, planeAllowed: Boolean, rnd: Random): Arrow? {
        val x = cell % board.cols
        val y = cell / board.cols
        val options = Dir.entries.sortedByDescending { d ->
            val way = when (d) {
                Dir.UP -> y
                Dir.DOWN -> board.rows - 1 - y
                Dir.LEFT -> x
                Dir.RIGHT -> board.cols - 1 - x
            }
            way + rnd.nextDouble() * 7
        }
        fun inWay(d: Dir) = board.ahead(Arrow(cell, x, y, d), 2).size
        val free = options.firstOrNull { inWay(it) == 0 }
        val jump = if (planeAllowed) options.firstOrNull { inWay(it) == 1 } else null
        return when {
            jump != null && (free == null || rnd.nextDouble() < 0.2) -> Arrow(cell, x, y, jump, plane = true)
            free != null -> Arrow(cell, x, y, free)
            else -> null
        }
    }

    /** The next picture that isn't [cleared], first on the same page, or -1 if the album is full. */
    fun next(from: Int, cleared: (Int) -> Boolean): Int {
        val after = ALL.indices.map { (from + 1 + it) % ALL.size }.filterNot(cleared)
        return after.firstOrNull { ALL[it].group == ALL[from].group } ?: after.firstOrNull() ?: -1
    }

    /** The pictures on the page of [group], as places in [ALL]. */
    fun page(group: PictureGroup): List<Int> = ALL.indices.filter { ALL[it].group == group }
}
