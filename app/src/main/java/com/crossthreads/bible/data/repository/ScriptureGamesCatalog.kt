package com.crossthreads.bible.data.repository

data class ThreadMatchItem(
    val id: String,
    val otTitle: String,
    val otReference: String,
    val otSummary: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val ntReference: String,
    val ntBookId: String,
    val ntChapter: Int,
    val ntVerseNumber: Int
)

data class WhoSaidItItem(
    val id: String,
    val quote: String,
    val contextHint: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val reference: String,
    val bookId: String,
    val chapter: Int,
    val verseNumber: Int
)

/**
 * 100% offline curated banks for CrossThreads' two signature Scripture learning games:
 * 1. Connect the Thread (OT shadow / prophecy -> NT fulfillment)
 * 2. Who Said It? (iconic biblical speakers)
 */
object ScriptureGamesCatalog {

    val threadMatches: List<ThreadMatchItem> = listOf(
        ThreadMatchItem(
            id = "tm_1",
            otTitle = "The Passover Lamb",
            otReference = "Exodus 12:13",
            otSummary = "An unblemished lamb's blood painted on the doorposts spared Israel's households from judgment.",
            options = listOf("Christ, our Passover Lamb, sacrificed for us (1 Cor 5:7)", "Jesus calming the Sea of Galilee (Mark 4:39)", "Paul preaching in Athens (Acts 17:22)", "Peter walking on water (Matt 14:29)"),
            correctIndex = 0,
            explanation = "John the Baptist hailed Jesus as the Lamb of God, and Paul declared 'Christ, our Passover lamb, has been sacrificed.'",
            ntReference = "1 Corinthians 5:7", ntBookId = "1CO", ntChapter = 5, ntVerseNumber = 7
        ),
        ThreadMatchItem(
            id = "tm_2",
            otTitle = "The Bronze Serpent in the Wilderness",
            otReference = "Numbers 21:9",
            otSummary = "Moses lifted a bronze serpent on a pole so anyone bitten who looked up in faith lived.",
            options = listOf("The healing of Jairus' daughter (Mark 5:41)", "The Son of Man lifted up on the cross for eternal life (John 3:14)", "The feeding of the 5,000 (John 6:11)", "The healing of Bartimaeus (Mark 10:52)"),
            correctIndex = 1,
            explanation = "Jesus told Nicodemus directly: 'Just as Moses lifted up the snake in the wilderness, so the Son of Man must be lifted up.'",
            ntReference = "John 3:14", ntBookId = "JHN", ntChapter = 3, ntVerseNumber = 14
        ),
        ThreadMatchItem(
            id = "tm_3",
            otTitle = "Manna from Heaven",
            otReference = "Exodus 16:15",
            otSummary = "God rained daily bread across the desert floor to keep Israel alive for forty years.",
            options = listOf("Jesus declaring 'I am the Bread of Life' (John 6:35)", "Jesus riding a donkey into Jerusalem (Matt 21:7)", "Peter's vision of the sheet (Acts 10:11)", "Paul's shipwreck on Malta (Acts 28:1)"),
            correctIndex = 0,
            explanation = "Physical manna sustained Israel for a single day; Jesus offers Himself as the true Living Bread for eternal life.",
            ntReference = "John 6:35", ntBookId = "JHN", ntChapter = 6, ntVerseNumber = 35
        ),
        ThreadMatchItem(
            id = "tm_4",
            otTitle = "The Struck Rock at Horeb",
            otReference = "Exodus 17:6",
            otSummary = "Moses struck the rock in the dry wilderness and a river of life-giving water poured out.",
            options = listOf("Jesus turning water into wine (John 2:9)", "Paul revealing 'and that rock was Christ' (1 Cor 10:4)", "Stephen's defense before the council (Acts 7:2)", "Philip baptizing the Ethiopian (Acts 8:38)"),
            correctIndex = 1,
            explanation = "Paul unveiled the desert miracle as a Christ-centered portrait: Christ was struck once so living water flows to us.",
            ntReference = "1 Corinthians 10:4", ntBookId = "1CO", ntChapter = 10, ntVerseNumber = 4
        ),
        ThreadMatchItem(
            id = "tm_5",
            otTitle = "Jacob's Stairway to Heaven",
            otReference = "Genesis 28:12",
            otSummary = "In a dream at Bethel, Jacob saw angels ascending and descending a stairway linking heaven and earth.",
            options = listOf("Angels ascending and descending on the Son of Man (John 1:51)", "The Transfiguration on the mountain (Matt 17:2)", "The ascension from Mount Olivet (Acts 1:9)", "John's vision of seven lampstands (Rev 1:12)"),
            correctIndex = 0,
            explanation = "Jesus promised Nathanael he would see heaven opened with angels ascending and descending on Himself—the living bridge to God.",
            ntReference = "John 1:51", ntBookId = "JHN", ntChapter = 1, ntVerseNumber = 51
        ),
        ThreadMatchItem(
            id = "tm_6",
            otTitle = "Jonah's Three Days in the Fish",
            otReference = "Jonah 1:17",
            otSummary = "Swallowed by a great fish, Jonah spent three days and three nights in the depths before emerging alive.",
            options = listOf("Jesus fasting forty days (Matt 4:2)", "Jesus foretelling His three days in the tomb before rising (Matt 12:40)", "The miraculous catch of 153 fish (John 21:11)", "Paul's conversion on the Damascus road (Acts 9:4)"),
            correctIndex = 1,
            explanation = "Jesus called Jonah's deliverance the sign of His own death, burial, and triumphant resurrection on the third day.",
            ntReference = "Matthew 12:40", ntBookId = "MAT", ntChapter = 12, ntVerseNumber = 40
        ),
        ThreadMatchItem(
            id = "tm_7",
            otTitle = "Melchizedek, Priest-King of Salem",
            otReference = "Genesis 14:18",
            otSummary = "A mysterious king of righteousness and peace blessed Abraham with bread and wine.",
            options = listOf("Jesus as our eternal High Priest in the order of Melchizedek (Heb 7:1–3)", "Herod questioning the Magi (Matt 2:7)", "Jesus cleansing the temple courts (John 2:15)", "Cornelius welcoming Peter (Acts 10:25)"),
            correctIndex = 0,
            explanation = "Hebrews unpacks Melchizedek as a shadow of Christ—both eternal King and sinless High Priest.",
            ntReference = "Hebrews 7:1", ntBookId = "HEB", ntChapter = 7, ntVerseNumber = 1
        ),
        ThreadMatchItem(
            id = "tm_8",
            otTitle = "The Rejected Cornerstone",
            otReference = "Psalm 118:22",
            otSummary = "The stone the master builders tossed aside became the chief cornerstone holding up the whole structure.",
            options = listOf("Jesus healing the ten lepers (Luke 17:14)", "Peter declaring Jesus is the rejected stone turned cornerstone (Acts 4:11)", "Paul writing from prison in Philippi (Phil 1:13)", "Thomas confessing 'My Lord and my God' (John 20:28)"),
            correctIndex = 1,
            explanation = "Quoted by Jesus and Peter alike, Psalm 118:22 foresaw Christ's rejection leading to His supreme foundation in God's house.",
            ntReference = "Acts 4:11", ntBookId = "ACT", ntChapter = 4, ntVerseNumber = 11
        ),
        ThreadMatchItem(
            id = "tm_9",
            otTitle = "A King Riding Humble on a Donkey",
            otReference = "Zechariah 9:9",
            otSummary = "Zion is told to rejoice because her righteous King comes gently, seated on a donkey's colt.",
            options = listOf("Jesus' Triumphal Entry into Jerusalem on Palm Sunday (Matt 21:5)", "Jesus' birth in a Bethlehem manger (Luke 2:7)", "Jesus walking to Emmaus (Luke 24:15)", "Jesus teaching from Peter's boat (Luke 5:3)"),
            correctIndex = 0,
            explanation = "Choosing a colt instead of a warhorse, Jesus consciously fulfilled Zechariah 9:9 as the Prince of Peace.",
            ntReference = "Matthew 21:5", ntBookId = "MAT", ntChapter = 21, ntVerseNumber = 5
        ),
        ThreadMatchItem(
            id = "tm_10",
            otTitle = "The Spirit Poured Out on All People",
            otReference = "Joel 2:28",
            otSummary = "God promised a day when His Spirit would be poured out generously on sons, daughters, young, and old.",
            options = listOf("The baptism of Jesus in the Jordan (Matt 3:16)", "The birth of the Church at Pentecost (Acts 2:16–17)", "The raising of Lazarus (John 11:43)", "The healing at Bethesda (John 5:8)"),
            correctIndex = 1,
            explanation = "Peter stood before the Pentecost crowd and announced that Joel's ancient promise had burst into reality.",
            ntReference = "Acts 2:17", ntBookId = "ACT", ntChapter = 2, ntVerseNumber = 17
        ),
        ThreadMatchItem(
            id = "tm_11",
            otTitle = "The Temple Curtain Separating the Holy Place",
            otReference = "Exodus 26:33",
            otSummary = "A thick woven veil separated sinful humanity from the Holy of Holies where God's glory dwelled.",
            options = listOf("The curtain tearing from top to bottom at Jesus' death (Matt 27:51)", "The stone rolling from Lazarus' tomb (John 11:41)", "Paul escaping Damascus in a basket (Acts 9:25)", "The earthquake in Philippi (Acts 16:26)"),
            correctIndex = 0,
            explanation = "God tore the curtain from top to bottom at Calvary, opening direct, confident access into His presence through Christ.",
            ntReference = "Matthew 27:51", ntBookId = "MAT", ntChapter = 27, ntVerseNumber = 51
        ),
        ThreadMatchItem(
            id = "tm_12",
            otTitle = "The Tree of Life in Eden",
            otReference = "Genesis 2:9",
            otSummary = "Planted in the center of Eden, the Tree of Life was guarded after humanity fell into sin.",
            options = listOf("The withered fig tree (Mark 11:20)", "The Tree of Life restored beside New Jerusalem's crystal river (Rev 22:2)", "Zacchaeus' sycamore tree (Luke 19:4)", "The mustard tree of the kingdom (Matt 13:32)"),
            correctIndex = 1,
            explanation = "Scripture's grand arc closes where it began—with the Tree of Life open again for the healing of the nations.",
            ntReference = "Revelation 22:2", ntBookId = "REV", ntChapter = 22, ntVerseNumber = 2
        ),
        ThreadMatchItem(
            id = "tm_13",
            otTitle = "A New Covenant Written on Hearts",
            otReference = "Jeremiah 31:31–33",
            otSummary = "Rather than tablets of stone, God promised a new covenant written directly on human hearts with full forgiveness.",
            options = listOf("Jesus declaring the Last Supper cup the New Covenant in His blood (Luke 22:20)", "Jesus paying the temple tax (Matt 17:27)", "Paul appealing to Caesar (Acts 25:11)", "Barnabas encouraging Saul (Acts 9:27)"),
            correctIndex = 0,
            explanation = "At the Last Supper, Jesus inaugurated Jeremiah's promised New Covenant through His own blood.",
            ntReference = "Luke 22:20", ntBookId = "LUK", ntChapter = 22, ntVerseNumber = 20
        ),
        ThreadMatchItem(
            id = "tm_14",
            otTitle = "The Righteous Shall Live by Faith",
            otReference = "Habakkuk 2:4",
            otSummary = "Amidst dark Babylon's rise, God assured Habakkuk that the righteous live by steadfast faith.",
            options = listOf("Paul's gospel thesis of righteousness by faith in Romans 1:17", "Jesus' parable of the ten virgins (Matt 25:1)", "John's letter to Laodicea (Rev 3:15)", "James teaching on the tongue (James 3:5)"),
            correctIndex = 0,
            explanation = "Quoted three times in the New Testament, Habakkuk 2:4 anchors Paul's message of justification by faith.",
            ntReference = "Romans 1:17", ntBookId = "ROM", ntChapter = 1, ntVerseNumber = 17
        ),
        ThreadMatchItem(
            id = "tm_15",
            otTitle = "Born in Bethlehem Ephrathah",
            otReference = "Micah 5:2",
            otSummary = "Though small among Judah's clans, Bethlehem would produce Israel's eternal Ruler.",
            options = listOf("The scribes directing the Magi to Bethlehem where Jesus was born (Matt 2:5–6)", "Jesus growing up in Nazareth (Luke 2:39)", "Jesus turning water into wine at Cana (John 2:1)", "Jesus calling Matthew in Capernaum (Matt 9:9)"),
            correctIndex = 0,
            explanation = "Seven centuries before Christmas, Micah pinpointed the exact village of the Messiah's birth.",
            ntReference = "Matthew 2:6", ntBookId = "MAT", ntChapter = 2, ntVerseNumber = 6
        ),
        ThreadMatchItem(
            id = "tm_16",
            otTitle = "A Voice Crying in the Wilderness",
            otReference = "Isaiah 40:3",
            otSummary = "A herald calls out in the desert to prepare a straight highway for the Lord Himself to arrive.",
            options = listOf("John the Baptist preparing the way for Jesus (John 1:23)", "Paul sailing toward Rome (Acts 27:1)", "Stephen gazing into heaven (Acts 7:55)", "Peter preaching to Cornelius (Acts 10:34)"),
            correctIndex = 0,
            explanation = "When asked who he was, John the Baptist quoted Isaiah 40:3—identifying himself as the voice pointing to Jesus.",
            ntReference = "John 1:23", ntBookId = "JHN", ntChapter = 1, ntVerseNumber = 23
        ),
        ThreadMatchItem(
            id = "tm_17",
            otTitle = "God Tabernacling in Israel's Camp",
            otReference = "Exodus 40:34",
            otSummary = "The cloud of God's glorious presence filled the tent pitched right in the middle of His people.",
            options = listOf("'The Word became flesh and dwelt (tabernacled) among us' (John 1:14)", "The healing of the centurion's servant (Matt 8:13)", "The parable of the lost coin (Luke 15:8)", "Timothy's commissioning (2 Tim 1:6)"),
            correctIndex = 0,
            explanation = "John's Greek verb literally says Jesus 'pitched His tent' among us, unveiling God's glory face to face.",
            ntReference = "John 1:14", ntBookId = "JHN", ntChapter = 1, ntVerseNumber = 14
        ),
        ThreadMatchItem(
            id = "tm_18",
            otTitle = "The Good Shepherd Seeking Lost Sheep",
            otReference = "Ezekiel 34:11–16",
            otSummary = "God promised He Himself would search for His scattered sheep, bind up the injured, and shepherd them.",
            options = listOf("Jesus declaring 'I am the Good Shepherd' who lays down His life (John 10:11)", "Jesus cursing the fig tree (Mark 11:14)", "Paul debating at Ephesus (Acts 19:8)", "Peter healing Aeneas (Acts 9:34)"),
            correctIndex = 0,
            explanation = "Jesus stepped right into Ezekiel's promise—calling Himself the Good Shepherd who knows and rescues His flock.",
            ntReference = "John 10:11", ntBookId = "JHN", ntChapter = 10, ntVerseNumber = 11
        ),
        ThreadMatchItem(
            id = "tm_19",
            otTitle = "Pierced Hands & Divided Garments",
            otReference = "Psalm 22:16–18",
            otSummary = "David wrote of pierced hands and feet and onlookers casting lots for his garments.",
            options = listOf("Roman soldiers dividing Jesus' clothes by lot at Calvary (John 19:24)", "Jesus washing His disciples' feet (John 13:5)", "The women visiting the empty tomb (Luke 24:1)", "Paul shaking off a viper (Acts 28:5)"),
            correctIndex = 0,
            explanation = "A thousand years before crucifixion existed, Psalm 22 sketched the exact scene beneath the cross.",
            ntReference = "John 19:24", ntBookId = "JHN", ntChapter = 19, ntVerseNumber = 24
        ),
        ThreadMatchItem(
            id = "tm_20",
            otTitle = "Swallowing Up Death Forever",
            otReference = "Isaiah 25:8",
            otSummary = "At God's royal banquet, the Lord swallows up death permanently and wipes tears from every face.",
            options = listOf("Paul's triumph song 'Death has been swallowed up in victory!' (1 Cor 15:54)", "The parable of the sower (Mark 4:3)", "Jesus calling Zacchaeus down (Luke 19:5)", "Apollos teaching in Corinth (Acts 18:27)"),
            correctIndex = 0,
            explanation = "Both 1 Corinthians 15 and Revelation 21 quote Isaiah 25:8 as the ultimate victory of Christ's resurrection.",
            ntReference = "1 Corinthians 15:54", ntBookId = "1CO", ntChapter = 15, ntVerseNumber = 54
        ),
        ThreadMatchItem(
            id = "tm_21",
            otTitle = "All Nations Blessed Through Abraham",
            otReference = "Genesis 12:3",
            otSummary = "Calling Abraham out of Ur, God pledged that every family on earth would be blessed through his seed.",
            options = listOf("Paul calling this 'the gospel in advance' fulfilled in Christ (Gal 3:8)", "Jesus calming a demoniac in Gadara (Mark 5:8)", "Ananias praying for Saul (Acts 9:17)", "The council meeting in Jerusalem (Acts 15:6)"),
            correctIndex = 0,
            explanation = "God's missionary heart for every nation began in Genesis 12 and flowers fully in Jesus.",
            ntReference = "Galatians 3:8", ntBookId = "GAL", ntChapter = 3, ntVerseNumber = 8
        ),
        ThreadMatchItem(
            id = "tm_22",
            otTitle = "The Suffering Servant Led Like a Lamb",
            otReference = "Isaiah 53:7",
            otSummary = "Oppressed and afflicted, the Servant opened not His mouth, bearing the iniquity of us all.",
            options = listOf("Philip opening Isaiah 53 to preach Jesus to the Ethiopian official (Acts 8:32–35)", "Jesus feeding the 4,000 (Matt 15:36)", "Peter raising Tabitha (Acts 9:40)", "Paul's farewell to Ephesian elders (Acts 20:17)"),
            correctIndex = 0,
            explanation = "Starting right from that exact verse in Isaiah 53, Philip showed the traveler how every line pointed to Jesus.",
            ntReference = "Acts 8:35", ntBookId = "ACT", ntChapter = 8, ntVerseNumber = 35
        ),
        ThreadMatchItem(
            id = "tm_23",
            otTitle = "Noah's Ark Passing Through Water",
            otReference = "Genesis 7:17–23",
            otSummary = "Eight people were carried safely through the floodwaters inside the shelter God designed.",
            options = listOf("Peter comparing Noah's rescue to baptism's pledge of a clear conscience (1 Pet 3:20–21)", "Jesus walking on the Sea of Galilee (John 6:19)", "The healing of the blind man at Siloam (John 9:7)", "The river of fire in Daniel (Dan 7:10)"),
            correctIndex = 0,
            explanation = "1 Peter 3 draws a vivid thread from Noah's ark straight to Christ's resurrection bringing believers safely to God.",
            ntReference = "1 Peter 3:21", ntBookId = "1PE", ntChapter = 3, ntVerseNumber = 21
        ),
        ThreadMatchItem(
            id = "tm_24",
            otTitle = "The Year of the Lord's Favor",
            otReference = "Isaiah 61:1–2",
            otSummary = "An Anointed One brings good news to the poor, binds up the brokenhearted, and proclaims liberty to captives.",
            options = listOf("Jesus reading Isaiah 61 in Nazareth and saying 'Today this Scripture is fulfilled' (Luke 4:18–21)", "Jesus meeting Nicodemus at night (John 3:1)", "Paul writing to Philemon (Phlm 1:10)", "John exiled on Patmos (Rev 1:9)"),
            correctIndex = 0,
            explanation = "Jesus launched His public ministry by rolling up Isaiah's scroll and declaring Himself the promised Anointed One.",
            ntReference = "Luke 4:21", ntBookId = "LUK", ntChapter = 4, ntVerseNumber = 21
        ),
    )

    val whoSaidItItems: List<WhoSaidItItem> = listOf(
        WhoSaidItItem(
            id = "wsi_1",
            quote = "Where you go I will go, and where you stay I will stay. Your people will be my people, and your God my God.",
            contextHint = "Spoken along a dusty road from Moab toward Bethlehem.",
            options = listOf("Esther", "Ruth", "Hannah", "Miriam"),
            correctIndex = 1,
            explanation = "Ruth pledged covenant loyalty to her grieving mother-in-law Naomi, entering the family line of King David and Jesus.",
            reference = "Ruth 1:16", bookId = "RUT", chapter = 1, verseNumber = 16
        ),
        WhoSaidItItem(
            id = "wsi_2",
            quote = "As for me and my house, we will serve the Lord.",
            contextHint = "Spoken during a covenant renewal assembly at Shechem.",
            options = listOf("Moses", "Joshua", "Gideon", "Samuel"),
            correctIndex = 1,
            explanation = "At the close of his life, Joshua challenged Israel to choose wholeheartedly whom they would serve.",
            reference = "Joshua 24:15", bookId = "JOS", chapter = 24, verseNumber = 15
        ),
        WhoSaidItItem(
            id = "wsi_3",
            quote = "Here am I. Send me!",
            contextHint = "Answered immediately after seeing the Lord's holiness in the temple.",
            options = listOf("Jeremiah", "Isaiah", "Ezekiel", "Jonah"),
            correctIndex = 1,
            explanation = "Cleansed by a glowing coal from the altar, Isaiah volunteered immediately when God asked, 'Whom shall I send?'",
            reference = "Isaiah 6:8", bookId = "ISA", chapter = 6, verseNumber = 8
        ),
        WhoSaidItItem(
            id = "wsi_4",
            quote = "I know that my Redeemer lives, and in the end He will stand upon the earth.",
            contextHint = "Declared in the middle of staggering personal loss.",
            options = listOf("David", "Job", "Solomon", "Daniel"),
            correctIndex = 1,
            explanation = "Even when stripped of health, wealth, and family, Job clung fiercely to hope in a living Redeemer.",
            reference = "Job 19:25", bookId = "JOB", chapter = 19, verseNumber = 25
        ),
        WhoSaidItItem(
            id = "wsi_5",
            quote = "You intended to harm me, but God intended it for good to accomplish what is now being done, the saving of many lives.",
            contextHint = "Spoken in Egypt to trembling brothers after their father's death.",
            options = listOf("Moses", "Joseph", "Jacob", "Isaac"),
            correctIndex = 1,
            explanation = "Joseph forgave the brothers who sold him into slavery, recognizing God's sovereign hand redeeming their betrayal.",
            reference = "Genesis 50:20", bookId = "GEN", chapter = 50, verseNumber = 20
        ),
        WhoSaidItItem(
            id = "wsi_6",
            quote = "I will go to the king, even though it is against the law. And if I perish, I perish.",
            contextHint = "Spoken after asking her people to fast and pray for three days.",
            options = listOf("Deborah", "Esther", "Abigail", "Rahab"),
            correctIndex = 1,
            explanation = "Queen Esther risked her crown and life to intercede for the Jewish people before King Xerxes.",
            reference = "Esther 4:16", bookId = "EST", chapter = 4, verseNumber = 16
        ),
        WhoSaidItItem(
            id = "wsi_7",
            quote = "Speak, Lord, for Your servant is listening.",
            contextHint = "Spoken by a young boy awakened in the tabernacle at night.",
            options = listOf("David", "Samuel", "Josiah", "Timothy"),
            correctIndex = 1,
            explanation = "Guided by the priest Eli, young Samuel learned to recognize the Lord's voice and became a faithful prophet.",
            reference = "1 Samuel 3:9", bookId = "1SA", chapter = 3, verseNumber = 9
        ),
        WhoSaidItItem(
            id = "wsi_8",
            quote = "You come against me with sword and spear and javelin, but I come against you in the name of the Lord of Hosts.",
            contextHint = "Spoken in the Valley of Elah with five smooth stones in a shepherd's pouch.",
            options = listOf("Jonathan", "David", "Samson", "Gideon"),
            correctIndex = 1,
            explanation = "Young David stepped forward to face Goliath so the whole world would know the battle belongs to the Lord.",
            reference = "1 Samuel 17:45", bookId = "1SA", chapter = 17, verseNumber = 45
        ),
        WhoSaidItItem(
            id = "wsi_9",
            quote = "I am the Lord's servant. May it happen to me according to your word.",
            contextHint = "Spoken in Nazareth after an astonishing angelic announcement.",
            options = listOf("Elizabeth", "Mary", "Martha", "Anna"),
            correctIndex = 1,
            explanation = "Mary surrendered her plans in humble faith when Gabriel announced she would bear the Son of the Most High.",
            reference = "Luke 1:38", bookId = "LUK", chapter = 1, verseNumber = 38
        ),
        WhoSaidItItem(
            id = "wsi_10",
            quote = "Look, the Lamb of God, who takes away the sin of the world!",
            contextHint = "Proclaimed beside the Jordan River as Jesus walked toward him.",
            options = listOf("Peter", "John the Baptist", "Andrew", "Simeon"),
            correctIndex = 1,
            explanation = "John the Baptist pointed his own disciples straight to Jesus as the ultimate Passover Lamb.",
            reference = "John 1:29", bookId = "JHN", chapter = 1, verseNumber = 29
        ),
        WhoSaidItItem(
            id = "wsi_11",
            quote = "You are the Christ, the Son of the living God.",
            contextHint = "Confessed near Caesarea Philippi when Jesus asked, 'Who do you say I am?'",
            options = listOf("Thomas", "Simon Peter", "Matthew", "Philip"),
            correctIndex = 1,
            explanation = "Jesus blessed Peter, saying flesh and blood had not revealed this truth, but His Father in heaven.",
            reference = "Matthew 16:16", bookId = "MAT", chapter = 16, verseNumber = 16
        ),
        WhoSaidItItem(
            id = "wsi_12",
            quote = "My Lord and my God!",
            contextHint = "Spoken eight days after Easter when the risen Jesus invited him to see His scars.",
            options = listOf("Peter", "Thomas", "John", "James"),
            correctIndex = 1,
            explanation = "Moved from honest doubt to wholehearted worship, Thomas gave one of the clearest confessions of Christ's deity.",
            reference = "John 20:28", bookId = "JHN", chapter = 20, verseNumber = 28
        ),
        WhoSaidItItem(
            id = "wsi_13",
            quote = "I do believe; help my unbelief!",
            contextHint = "Cried out in tears by someone pleading for a suffering child's healing.",
            options = listOf("Jairus", "A desperate father", "The Roman centurion", "Bartimaeus"),
            correctIndex = 1,
            explanation = "Jesus immediately honored this raw, honest mixture of faith and frailty and healed the boy completely.",
            reference = "Mark 9:24", bookId = "MRK", chapter = 9, verseNumber = 24
        ),
        WhoSaidItItem(
            id = "wsi_14",
            quote = "One thing I do know: I was blind, and now I see!",
            contextHint = "Spoken calmly under fierce questioning by religious leaders.",
            options = listOf("Bartimaeus", "The man born blind in John 9", "Paul of Tarsus", "Lazarus"),
            correctIndex = 1,
            explanation = "Even without every theological answer, his firsthand experience of Jesus' mercy was undeniable.",
            reference = "John 9:25", bookId = "JHN", chapter = 9, verseNumber = 25
        ),
        WhoSaidItItem(
            id = "wsi_15",
            quote = "For to me, to live is Christ, and to die is gain.",
            contextHint = "Written from Roman custody in a letter overflowing with joy.",
            options = listOf("Peter", "Paul", "John", "Stephen"),
            correctIndex = 1,
            explanation = "Paul showed the Philippians that union with Jesus makes both earthly service and heavenly home a win.",
            reference = "Philippians 1:21", bookId = "PHP", chapter = 1, verseNumber = 21
        ),
        WhoSaidItItem(
            id = "wsi_16",
            quote = "Lord, do not hold this sin against them.",
            contextHint = "Prayed while kneeling under a hail of stones outside Jerusalem.",
            options = listOf("James", "Stephen", "Paul", "Barnabas"),
            correctIndex = 1,
            explanation = "Mirroring Jesus' own prayer on the cross, Stephen forgave his killers as he gazed into heaven.",
            reference = "Acts 7:60", bookId = "ACT", chapter = 7, verseNumber = 60
        ),
        WhoSaidItItem(
            id = "wsi_17",
            quote = "Even though I walk through the valley of the shadow of death, I will fear no evil, for You are with me.",
            contextHint = "Composed by a former shepherd who knew rugged Judean ravines firsthand.",
            options = listOf("Moses", "David", "Asaph", "Solomon"),
            correctIndex = 1,
            explanation = "David's Psalm 23 remains one of the most treasured prayers of comfort in all of human history.",
            reference = "Psalm 23:4", bookId = "PSA", chapter = 23, verseNumber = 4
        ),
        WhoSaidItItem(
            id = "wsi_18",
            quote = "Give Your servant a discerning heart to govern Your people and to distinguish between right and wrong.",
            contextHint = "Requested in a dream at Gibeon instead of wealth or long life.",
            options = listOf("David", "Solomon", "Hezekiah", "Josiah"),
            correctIndex = 1,
            explanation = "Pleased with Solomon's humble request for wisdom, God granted him both unmatched understanding and honor.",
            reference = "1 Kings 3:9", bookId = "1KI", chapter = 3, verseNumber = 9
        ),
        WhoSaidItItem(
            id = "wsi_19",
            quote = "How long will you waver between two opinions? If the Lord is God, follow Him!",
            contextHint = "Thundered atop Mount Carmel before fire fell from heaven.",
            options = listOf("Elisha", "Elijah", "Isaiah", "Samuel"),
            correctIndex = 1,
            explanation = "Elijah stood alone against 450 prophets of Baal to call Israel back to wholehearted devotion.",
            reference = "1 Kings 18:21", bookId = "1KI", chapter = 18, verseNumber = 21
        ),
        WhoSaidItItem(
            id = "wsi_20",
            quote = "You are the God who sees me.",
            contextHint = "Spoken beside a desert spring by a mistreated servant woman.",
            options = listOf("Sarah", "Hagar", "Rebekah", "Leah"),
            correctIndex = 1,
            explanation = "Hagar became the very first person in Scripture to give God a personal name—El Roi.",
            reference = "Genesis 16:13", bookId = "GEN", chapter = 16, verseNumber = 13
        ),
        WhoSaidItItem(
            id = "wsi_21",
            quote = "I am the way and the truth and the life. No one comes to the Father except through Me.",
            contextHint = "Spoken in the Upper Room to reassure Thomas and the disciples.",
            options = listOf("John the Baptist", "Jesus", "Paul", "Peter"),
            correctIndex = 1,
            explanation = "Jesus didn't merely point toward a distant path—He revealed Himself as the living Way to the Father.",
            reference = "John 14:6", bookId = "JHN", chapter = 14, verseNumber = 6
        ),
        WhoSaidItItem(
            id = "wsi_22",
            quote = "Come to Me, all you who are weary and burdened, and I will give you rest.",
            contextHint = "A tender invitation spoken to exhausted crowds weighed down by heavy rules.",
            options = listOf("Isaiah", "Jesus", "David", "Moses"),
            correctIndex = 1,
            explanation = "Jesus replaces crushing performance with His gentle yoke and deep rest for the soul.",
            reference = "Matthew 11:28", bookId = "MAT", chapter = 11, verseNumber = 28
        ),
        WhoSaidItItem(
            id = "wsi_23",
            quote = "Silver or gold I do not have, but what I have I give you: In the name of Jesus Christ of Nazareth, walk!",
            contextHint = "Spoken at the temple gate called Beautiful to a man lame from birth.",
            options = listOf("Paul", "Peter", "Philip", "Barnabas"),
            correctIndex = 1,
            explanation = "Peter took the man by the right hand and lifted him up—immediately he leaped and praised God.",
            reference = "Acts 3:6", bookId = "ACT", chapter = 3, verseNumber = 6
        ),
        WhoSaidItItem(
            id = "wsi_24",
            quote = "Even if He does not [rescue us], we want you to know, Your Majesty, that we will not serve your gods.",
            contextHint = "Declared calmly right outside a blazing Babylonian furnace.",
            options = listOf("Daniel", "Shadrach, Meshach, and Abednego", "Nehemiah", "Mordecai"),
            correctIndex = 1,
            explanation = "Their fearless loyalty did not depend on guaranteed comfort—and a fourth figure walked with them inside the fire.",
            reference = "Daniel 3:18", bookId = "DAN", chapter = 3, verseNumber = 18
        ),
        WhoSaidItItem(
            id = "wsi_25",
            quote = "The steadfast love of the Lord never ceases; His mercies never come to an end; they are new every morning.",
            contextHint = "Written amidst the smoking ruins of Jerusalem.",
            options = listOf("David", "Jeremiah", "Isaiah", "Ezra"),
            correctIndex = 1,
            explanation = "In the middle of Lamentations, Jeremiah anchored his heartbreak to God's unfailing daily mercy.",
            reference = "Lamentations 3:22–23", bookId = "LAM", chapter = 3, verseNumber = 22
        ),
        WhoSaidItItem(
            id = "wsi_26",
            quote = "I am not ashamed of the gospel, because it is the power of God for salvation to everyone who believes.",
            contextHint = "Written as the bold opening theme of the Book of Romans.",
            options = listOf("Peter", "Paul", "Luke", "Apollos"),
            correctIndex = 1,
            explanation = "Paul longed to preach the good news in Rome itself, confident in the gospel's life-changing power.",
            reference = "Romans 1:16", bookId = "ROM", chapter = 1, verseNumber = 16
        ),
        WhoSaidItItem(
            id = "wsi_27",
            quote = "What must I do to be saved?",
            contextHint = "Asked trembling at midnight right after an earthquake shook a prison.",
            options = listOf("Nicodemus", "The Philippian jailer", "Cornelius", "Zacchaeus"),
            correctIndex = 1,
            explanation = "Paul and Silas answered simply: 'Believe in the Lord Jesus, and you will be saved—you and your household.'",
            reference = "Acts 16:30", bookId = "ACT", chapter = 16, verseNumber = 30
        ),
        WhoSaidItItem(
            id = "wsi_28",
            quote = "He must increase, but I must decrease.",
            contextHint = "Spoken joyfully when his own followers noticed crowds flocking to Jesus.",
            options = listOf("Peter", "John the Baptist", "Andrew", "Barnabas"),
            correctIndex = 1,
            explanation = "John compared himself to the bridegroom's friend—thrilled whenever Jesus stepped into the spotlight.",
            reference = "John 3:30", bookId = "JHN", chapter = 3, verseNumber = 30
        ),
        WhoSaidItItem(
            id = "wsi_29",
            quote = "Lord, if it is You, command me to come to You on the water.",
            contextHint = "Shouted over howling wind and waves during the fourth watch of the night.",
            options = listOf("John", "Peter", "James", "Andrew"),
            correctIndex = 1,
            explanation = "Jesus answered with a single word—'Come'—and Peter stepped out of the boat in bold faith.",
            reference = "Matthew 14:28", bookId = "MAT", chapter = 14, verseNumber = 28
        ),
        WhoSaidItItem(
            id = "wsi_30",
            quote = "I have fought the good fight, I have finished the race, I have kept the faith.",
            contextHint = "Written near the end of his earthly life to his spiritual son Timothy.",
            options = listOf("Peter", "Paul", "John", "Barnabas"),
            correctIndex = 1,
            explanation = "Facing execution in Rome, Paul looked ahead with serene joy to the crown of righteousness waiting from Christ.",
            reference = "2 Timothy 4:7", bookId = "2TI", chapter = 4, verseNumber = 7
        ),
    )

    fun generateThreadRound(count: Int = 5): List<ThreadMatchItem> =
        threadMatches.shuffled().take(count.coerceAtMost(threadMatches.size)).map { item ->
            val indexed = item.options.mapIndexed { i, text -> i to text }.shuffled()
            val newCorrect = indexed.indexOfFirst { it.first == item.correctIndex }
            item.copy(options = indexed.map { it.second }, correctIndex = newCorrect)
        }

    fun generateWhoSaidItRound(count: Int = 5): List<WhoSaidItItem> =
        whoSaidItItems.shuffled().take(count.coerceAtMost(whoSaidItItems.size)).map { item ->
            val indexed = item.options.mapIndexed { i, text -> i to text }.shuffled()
            val newCorrect = indexed.indexOfFirst { it.first == item.correctIndex }
            item.copy(options = indexed.map { it.second }, correctIndex = newCorrect)
        }
}
