package com.example.data.repository

import com.example.data.model.QuizQuestion
import com.example.data.model.QuizTopic

object QuizCatalog {

    val knowledgeTopic = QuizTopic(
        id = "knowledge",
        title = "Knowledge",
        rewardText = "You will get 50 coins",
        rewardCoins = 50,
        questionCount = 15,
        tag = "Popular",
        questions = listOf(
            QuizQuestion(
                id = "kn_1",
                prompt = "Which planet is known as the Morning Star and Evening Star?",
                options = listOf("Mars", "Venus", "Mercury", "Jupiter"),
                correctIndex = 1,
                explanation = "Venus shines brightly near sunrise and sunset because its thick clouds reflect sunlight strongly."
            ),
            QuizQuestion(
                id = "kn_2",
                prompt = "What is the largest ocean on Earth?",
                options = listOf("Atlantic Ocean", "Indian Ocean", "Pacific Ocean", "Arctic Ocean"),
                correctIndex = 2,
                explanation = "The Pacific Ocean covers about one-third of Earth's surface."
            ),
            QuizQuestion(
                id = "kn_3",
                prompt = "Who painted the famous artwork 'The Starry Night'?",
                options = listOf("Claude Monet", "Pablo Picasso", "Vincent van Gogh", "Salvador Dali"),
                correctIndex = 2,
                explanation = "Vincent van Gogh painted 'The Starry Night' in 1889."
            ),
            QuizQuestion(
                id = "kn_4",
                prompt = "Which element has the chemical symbol 'Au'?",
                options = listOf("Silver", "Aluminum", "Gold", "Argon"),
                correctIndex = 2,
                explanation = "'Au' comes from the Latin word for gold, 'aurum'."
            ),
            QuizQuestion(
                id = "kn_5",
                prompt = "In which country is the ancient city of Petra located?",
                options = listOf("Egypt", "Jordan", "Morocco", "Greece"),
                correctIndex = 1,
                explanation = "Petra is a famous archaeological site carved into rose-red cliffs in southern Jordan."
            ),
            QuizQuestion(
                id = "kn_6",
                prompt = "How many continents are there on Earth?",
                options = listOf("5", "6", "7", "8"),
                correctIndex = 2,
                explanation = "The seven continents are Asia, Africa, North America, South America, Antarctica, Europe, and Australia."
            ),
            QuizQuestion(
                id = "kn_7",
                prompt = "Which mammal is capable of true sustained flight?",
                options = listOf("Flying squirrel", "Bat", "Sugar glider", "Colugo"),
                correctIndex = 1,
                explanation = "Bats are the only mammals capable of true powered flight."
            ),
            QuizQuestion(
                id = "kn_8",
                prompt = "What is the capital city of Japan?",
                options = listOf("Kyoto", "Osaka", "Tokyo", "Yokohama"),
                correctIndex = 2,
                explanation = "Tokyo has been Japan's capital since 1868."
            ),
            QuizQuestion(
                id = "kn_9",
                prompt = "Which instrument measures atmospheric pressure?",
                options = listOf("Anemometer", "Hygrometer", "Barometer", "Thermometer"),
                correctIndex = 2,
                explanation = "A barometer measures air pressure to help forecast weather changes."
            ),
            QuizQuestion(
                id = "kn_10",
                prompt = "Which river flows through Cairo, Egypt?",
                options = listOf("Amazon", "Nile", "Danube", "Tigris"),
                correctIndex = 1,
                explanation = "The Nile River flows northward through Egypt and passes directly through Cairo."
            ),
            QuizQuestion(
                id = "kn_11",
                prompt = "Which country is home to the Great Barrier Reef?",
                options = listOf("Brazil", "Australia", "Thailand", "Indonesia"),
                correctIndex = 1,
                explanation = "The Great Barrier Reef stretches along the northeastern coast of Australia."
            ),
            QuizQuestion(
                id = "kn_12",
                prompt = "Who wrote the play 'Romeo and Juliet'?",
                options = listOf("Charles Dickens", "William Shakespeare", "Jane Austen", "Mark Twain"),
                correctIndex = 1,
                explanation = "William Shakespeare wrote the tragedy 'Romeo and Juliet' early in his career."
            ),
            QuizQuestion(
                id = "kn_13",
                prompt = "What is the tallest mountain peak on Earth above sea level?",
                options = listOf("K2", "Kilimanjaro", "Mount Everest", "Denali"),
                correctIndex = 2,
                explanation = "Mount Everest in the Himalayas rises to 8,848.86 meters above sea level."
            ),
            QuizQuestion(
                id = "kn_14",
                prompt = "Which gas do plants primarily absorb from the air for photosynthesis?",
                options = listOf("Oxygen", "Carbon Dioxide", "Nitrogen", "Helium"),
                correctIndex = 1,
                explanation = "Plants absorb carbon dioxide and sunlight to produce glucose and release oxygen."
            ),
            QuizQuestion(
                id = "kn_15",
                prompt = "In which city is the Eiffel Tower located?",
                options = listOf("Rome", "Madrid", "Paris", "Vienna"),
                correctIndex = 2,
                explanation = "Built in 1889 for the World's Fair, the Eiffel Tower stands in Paris, France."
            )
        )
    )

    val technologyTopic = QuizTopic(
        id = "technology",
        title = "Technology",
        rewardText = "You will get 25 coins",
        rewardCoins = 25,
        questionCount = 10,
        tag = "Trending",
        questions = listOf(
            QuizQuestion(
                id = "tc_1",
                prompt = "What does 'HTTP' stand for on the web?",
                options = listOf(
                    "HyperText Transfer Protocol",
                    "High Transmission Text Process",
                    "Hyperlink Terminal Transport Path",
                    "Host Transfer Type Protocol"
                ),
                correctIndex = 0,
                explanation = "HTTP stands for HyperText Transfer Protocol, the foundation of web data communication."
            ),
            QuizQuestion(
                id = "tc_2",
                prompt = "Which programming language is officially preferred for modern Android development?",
                options = listOf("Ruby", "Kotlin", "Swift", "PHP"),
                correctIndex = 1,
                explanation = "Google announced Kotlin as the preferred language for Android app development."
            ),
            QuizQuestion(
                id = "tc_3",
                prompt = "How many bits make up one byte?",
                options = listOf("4", "8", "16", "32"),
                correctIndex = 1,
                explanation = "One byte consists of 8 bits, capable of representing 256 distinct values."
            ),
            QuizQuestion(
                id = "tc_4",
                prompt = "What does 'CPU' stand for in computing?",
                options = listOf(
                    "Central Processing Unit",
                    "Core Program Utility",
                    "Computer Power Unit",
                    "Central Peripheral User"
                ),
                correctIndex = 0,
                explanation = "The Central Processing Unit executes instructions that make up computer programs."
            ),
            QuizQuestion(
                id = "tc_5",
                prompt = "Which company developed the Jetpack Compose UI toolkit?",
                options = listOf("Apple", "Microsoft", "Google", "Meta"),
                correctIndex = 2,
                explanation = "Jetpack Compose is Google's modern declarative UI toolkit for Android."
            ),
            QuizQuestion(
                id = "tc_6",
                prompt = "What type of memory loses its contents when a computer is powered off?",
                options = listOf("SSD", "ROM", "RAM", "Flash Drive"),
                correctIndex = 2,
                explanation = "RAM (Random Access Memory) is volatile memory that requires power to retain data."
            ),
            QuizQuestion(
                id = "tc_7",
                prompt = "Which data structure operates on a Last-In, First-Out (LIFO) principle?",
                options = listOf("Queue", "Stack", "Hash Table", "Linked List"),
                correctIndex = 1,
                explanation = "A stack pops the most recently pushed element first (LIFO)."
            ),
            QuizQuestion(
                id = "tc_8",
                prompt = "What does 'JSON' stand for?",
                options = listOf(
                    "Java Standard Object Network",
                    "JavaScript Object Notation",
                    "Joined System Output Node",
                    "Java Serialized Open Name"
                ),
                correctIndex = 1,
                explanation = "JSON stands for JavaScript Object Notation, a lightweight data-interchange format."
            ),
            QuizQuestion(
                id = "tc_9",
                prompt = "Which protocol secures web traffic with encryption over HTTPS?",
                options = listOf("FTP", "TLS", "SMTP", "DHCP"),
                correctIndex = 1,
                explanation = "TLS (Transport Layer Security) encrypts HTTP traffic to form HTTPS."
            ),
            QuizQuestion(
                id = "tc_10",
                prompt = "In Git, which command records staged changes into the repository history?",
                options = listOf("git clone", "git commit", "git fetch", "git status"),
                correctIndex = 1,
                explanation = "'git commit' creates a snapshot of the currently staged changes."
            )
        )
    )


    val sportsTopic = QuizTopic(
        id = "sports",
        title = "Sports & Brain",
        rewardText = "You will get 20 coins",
        rewardCoins = 20,
        questionCount = 10,
        tag = "Quick",
        questions = listOf(
            QuizQuestion("sp_1", "How many players are on a standard soccer team on the field?", listOf("9", "10", "11", "12"), 2, "Each soccer team fields 11 players including the goalkeeper."),
            QuizQuestion("sp_2", "In chess, which piece can only move diagonally?", listOf("Rook", "Bishop", "Knight", "Queen"), 1, "The bishop moves any number of vacant squares diagonally."),
            QuizQuestion("sp_3", "How many rings are on the Olympic flag?", listOf("4", "5", "6", "7"), 1, "Five interlocking rings represent the five inhabited regions of the world."),
            QuizQuestion("sp_4", "In basketball, how many points is a shot made from beyond the arc worth?", listOf("1", "2", "3", "4"), 2, "Shots made outside the three-point line award 3 points."),
            QuizQuestion("sp_5", "Which Grand Slam tennis tournament is played on grass courts?", listOf("US Open", "French Open", "Wimbledon", "Australian Open"), 2, "Wimbledon is famously played on natural grass courts."),
            QuizQuestion("sp_6", "What is a score of zero called in tennis?", listOf("Nil", "Blank", "Love", "Zero"), 2, "In tennis scoring, zero points is called 'love'."),
            QuizQuestion("sp_7", "How many squares are on a standard chessboard?", listOf("48", "56", "64", "72"), 2, "A chessboard is an 8x8 grid totaling 64 squares."),
            QuizQuestion("sp_8", "Which country hosted the first modern Olympic Games in 1896?", listOf("France", "Greece", "Italy", "United Kingdom"), 1, "The first modern Olympics took place in Athens, Greece."),
            QuizQuestion("sp_9", "In cricket, how many runs is a ball hit over the boundary without bouncing worth?", listOf("4", "5", "6", "8"), 2, "Clearing the boundary rope on the full scores 6 runs."),
            QuizQuestion("sp_10", "What color jersey does the overall leader of the Tour de France wear?", listOf("Green", "Polka dot", "Yellow", "White"), 2, "The race leader wears the iconic yellow jersey (maillot jaune).")
        )
    )

    val recommendedQuizzes: List<QuizTopic> = listOf(knowledgeTopic, technologyTopic)
    val allQuizzes: List<QuizTopic> = listOf(knowledgeTopic, technologyTopic, sportsTopic)

    fun findTopicById(id: String): QuizTopic =
        allQuizzes.firstOrNull { it.id == id } ?: knowledgeTopic
}
