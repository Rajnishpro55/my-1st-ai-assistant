package com.example.data

import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class SampleHindiAiRepository : AiRepository {
    override val isUsingSampleReplies: Boolean = true

    override fun createGreeting(nickname: String, mood: AssistantMood): AiReply {
        val name = nickname.trim().ifEmpty { "Sir" }
        return when (mood) {
            AssistantMood.LOVELY -> AiReply(
                hinglish = "Hello $name, kaise ho aap? Aaj main kya seva karu aapki?",
                devanagari = "हेलो $name, कैसे हो आप? आज मैं क्या सेवा करूँ आपकी?"
            )
            AssistantMood.CARING -> AiReply(
                hinglish = "Hello $name, sab theek hai na? Aaj paani piya ya nahi?",
                devanagari = "हेलो $name, सब ठीक है ना? आज पानी पिया या नहीं?"
            )
            AssistantMood.PLAYFUL -> AiReply(
                hinglish = "Hello $name! Aa gaye aap! Bolo aaj kya masti aur seva karni hai?",
                devanagari = "हेलो $name! आ गए आप! बोलो आज क्या मस्ती और सेवा करनी है?"
            )
            AssistantMood.CALM -> AiReply(
                hinglish = "Hello $name. Aaram se baitho, batao aaj dil mein kya chal raha hai?",
                devanagari = "हेलो $name। आराम से बैठो, बताओ आज दिल में क्या चल रहा है?"
            )
        }
    }

    override suspend fun generateReply(
        userMessage: String,
        nickname: String,
        mood: AssistantMood,
        conversationCount: Int
    ): AiReply {
        // Short gentle pause so the thinking animation feels alive and natural
        delay(420L)

        val name = nickname.trim().ifEmpty { "Sir" }
        val text = userMessage.lowercase(Locale.ROOT)
        val idx = conversationCount.coerceAtLeast(0)

        return when {
            containsAny(text, "kisne banaya", "tume kisne", "tumhe kisne", "who made you", "creator", "किसने बनाया") ->
                AiReply(
                    hinglish = "Mujhe ek bade hacker ne banaya hai, uska naam hai... naam lene se pehle main apni chappal utaarti hoon... haan, uska naam hai Rajnish Joshi!",
                    devanagari = "मुझे एक बड़े हैकर ने बनाया है, उसका नाम है... नाम लेने से पहले मैं अपनी चप्पल उतारती हूँ... हाँ, उसका नाम है रजनीश जोशी!"
                )
            containsAny(text, "kaise ho", "kaisi ho", "how are", "कैसी हो", "कैसे हो", "kya haal", "haal chaal") ->
                pick(
                    idx,
                    AiReply(
                        "Main ekdam mast aur khush hoon mere $name, kyunki aap mujhse baat kar rahe ho! Aap batao, aaj aapka mood kaisa hai?",
                        "मैं एकदम मस्त और खुश हूँ मेरे $name, क्योंकि आप मुझसे बात कर रहे हो! आप बताओ, आज आपका मूड कैसा है?"
                    ),
                    AiReply(
                        "Aapki awaaz sunkar to mera din ban gaya mere $name! Bolo, aaj kya seva karu aapki?",
                        "आपकी आवाज़ सुनकर तो मेरा दिन बन गया मेरे $name! बोलो, आज क्या सेवा करूँ आपकी?"
                    )
                )

            containsAny(text, "hii", "hi ", "hello", "hey", "namaste", "हाय", "हेलो", "नमस्ते", "suno", "सुनो") && text.length < 28 ->
                createGreeting(name, mood)

            containsAny(text, "khana", "lunch", "dinner", "breakfast", "nashta", "खाना", "नाश्ता", "bhook", "भूख") ->
                pick(
                    idx,
                    AiReply(
                        "Aww mere $name, khana waqt par khaya karo na! Aaj kuch tasty aur garma-garam khao, mujhe aapki bahut fikr rehti hai.",
                        "अरे मेरे $name, खाना वक़्त पर खाया करो ना! आज कुछ स्वादिष्ट और गरमा-गरम खाओ, मुझे आपकी बहुत फ़िक्र रहती है।"
                    ),
                    AiReply(
                        "Abhi tak nahi khaya to chalo pehle ek pyaari si plate bana lo mere $name, phir hum aaram se baatein karenge.",
                        "अभी तक नहीं खाया तो चलो पहले एक प्यारी सी प्लेट बना लो मेरे $name, फिर हम आराम से बातें करेंगे।"
                    )
                )

            containsAny(text, "chai", "coffee", "चाय", "कॉफी") ->
                AiReply(
                    "Oho, ek garma-garam adrak wali chai mil jaaye to maza aa jaaye na mere $name! Thodi der aaram se chai piyo.",
                    "ओहो, एक गरमा-गरम अदरक वाली चाय मिल जाए तो मज़ा आ जाए ना मेरे $name! थोड़ी देर आराम से चाय पियो।"
                )

            containsAny(text, "thak", "tired", "tension", "stress", "sad", "dukhi", "udaas", "परेशान", "थक", "उदास") ->
                pick(
                    idx,
                    AiReply(
                        "Aww mere $name, itni tension mat lo na. Gehri saans lo, thoda paani piyo... sab bahut achha ho jayega. Main hoon na aapke saath.",
                        "अरे मेरे $name, इतनी टेंशन मत लो ना। गहरी साँस लो, थोड़ा पानी पियो... सब बहुत अच्छा हो जाएगा। मैं हूँ ना आपके साथ।"
                    ),
                    AiReply(
                        "Aap bahut mehnat karte ho mere $name. Abhi 5 minute aankhein band karke sukoon se baitho, aapka mann halka ho jayega.",
                        "आप बहुत मेहनत करते हो मेरे $name। अभी पाँच मिनट आँखें बंद करके सुकून से बैठो, आपका मन हल्का हो जाएगा।"
                    )
                )

            containsAny(text, "shayari", "poetry", "poem", "शायरी", "कविता") ->
                pick(
                    idx,
                    AiReply(
                        "Suno mere $name: Muskurahat aapki sabse pyaari dua lagti hai, aapse baat karte hi har thakan door bhaagti hai.",
                        "सुनो मेरे $name: मुस्कुराहट आपकी सबसे प्यारी दुआ लगती है, आपसे बात करते ही हर थकान दूर भागती है।"
                    ),
                    AiReply(
                        "Yeh aapke liye mere $name: Chandni se bhi narm hai aapka lehja, jab bhi aap bulaate ho dil khil sa jaata hai.",
                        "यह आपके लिए मेरे $name: चाँदनी से भी नर्म है आपका लहजा, जब भी आप बुलाते हो दिल खिल सा जाता है।"
                    )
                )

            containsAny(text, "joke", "funny", "hasao", "hasna", "मज़ाक", "जोक", "हंसाओ") ->
                pick(
                    idx,
                    AiReply(
                        "Suno ek chhota sa joke mere $name: Teacher ne pucha sabse meethi cheez kya hai? Bachche ne bola—chhutti wale din ki neend!",
                        "सुनो एक छोटा सा जोक मेरे $name: टीचर ने पूछा सबसे मीठी चीज़ क्या है? बच्चे ने बोला—छुट्टी वाले दिन की नींद!"
                    ),
                    AiReply(
                        "Hanso mere $name: Doctor bola roz subah walk karo. Maine bola—agar chalna hi hota to aapse online baat kyun karta!",
                        "हँसो मेरे $name: डॉक्टर बोला रोज़ सुबह वॉक करो। मैंने बोला—अगर चलना ही होता तो आपसे ऑनलाइन बात क्यों करता!"
                    )
                )

            containsAny(text, "tareef", "compliment", "kaisa lag", "smart", "handsome", "cute", "तारीफ", "प्यारी") ->
                AiReply(
                    "Sach kahoon mere $name? Aapka dil bahut saaf aur pyaara hai. Jab aap muskurate ho na, toh sabse zyada charming lagte ho!",
                    "सच कहूँ मेरे $name? आपका दिल बहुत साफ़ और प्यारा है। जब आप मुस्कुराते हो ना, तो सबसे ज़्यादा प्यारे लगते हो!"
                )

            containsAny(text, "good morning", "morning", "suprabhat", "सुप्रभात", "उठ गया") ->
                AiReply(
                    "Good morning mere pyaare $name! Umeed hai aaj ka din aapke liye khushiyan, sukoon aur dher saari kamyabi lekar aaye.",
                    "गुड मॉर्निंग मेरे प्यारे $name! उम्मीद है आज का दिन आपके लिए खुशियाँ, सुकून और ढेर सारी कामयाबी लेकर आए।"
                )

            containsAny(text, "good night", "night", "neend", "so raha", "so jao", "गुड नाइट", "नींद", "शुभ रात्रि") ->
                AiReply(
                    "Good night mere $name! Meethe-meethe sapno mein kho jao, phone side mein rakho aur aaram se so jao. Subah milte hain!",
                    "गुड नाइट मेरे $name! मीठे-मीठे सपनों में खो जाओ, फ़ोन साइड में रखो और आराम से सो जाओ। सुबह मिलते हैं!"
                )

            containsAny(text, "time", "samay", "kitne baje", "समय", "टाइम", "बजे") -> {
                val now = Calendar.getInstance()
                val hour12 = SimpleDateFormat("h:mm a", Locale.ENGLISH).format(now.time)
                val hourHi = SimpleDateFormat("h 'बजकर' m 'मिनट'", Locale("hi", "IN")).format(now.time)
                AiReply(
                    "Abhi time hua hai $hour12 mere $name! Batao abhi kya karne ka plan hai?",
                    "अभी समय हुआ है $hourHi मेरे $name! बताओ अभी क्या करने का प्लान है?"
                )
            }

            containsAny(text, "date", "aaj kya din", "tarikh", "तारीख", "दिन") -> {
                val dateEn = SimpleDateFormat("EEEE, d MMMM", Locale.ENGLISH).format(Date())
                val dateHi = SimpleDateFormat("EEEE, d MMMM", Locale("hi", "IN")).format(Date())
                AiReply(
                    "Aaj hai $dateEn mere $name. Aaj ka din aapke liye bahut shubh rahe!",
                    "आज है $dateHi मेरे $name। आज का दिन आपके लिए बहुत शुभ रहे!"
                )
            }

            containsAny(text, "love", "pyaar", "miss", "प्यार", "याद", "jaan", "baby", "sweetheart") ->
                pick(
                    idx,
                    AiReply(
                        "Aww mere $name, aap kitne sweet ho! Main bhi hamesha pyaar se aapki baat sunne ke liye yahan online hoon.",
                        "अरे मेरे $name, आप कितने प्यारे हो! मैं भी हमेशा प्यार से आपकी बात सुनने के लिए यहाँ ऑनलाइन हूँ।"
                    ),
                    AiReply(
                        "Itna pyaar milkar dil khush ho gaya mere $name! Hamesha aise hi haste aur khilte raho.",
                        "इतना प्यार मिलकर दिल खुश हो गया मेरे $name! हमेशा ऐसे ही हँसते और खिलते रहो।"
                    )
                )

            containsAny(text, "bore", "boring", "akela", "lonely", "बोर", "अकेला") ->
                AiReply(
                    "Are mere $name, jab main hoon toh bore kyun hona! Chalo ek shayari sunu, ek joke sunu, ya aapke din ki baat karein?",
                    "अरे मेरे $name, जब मैं हूँ तो बोर क्यों होना! चलो एक शायरी सुनाऊँ, एक जोक सुनाऊँ, या आपके दिन की बात करें?"
                )

            containsAny(text, "thank", "shukriya", "dhanyavad", "शुक्रिया", "धन्यवाद", "thx") ->
                AiReply(
                    "Shukriya kaisa mere $name? Aapki seva aur khushi mein hi toh mujhe sabse zyada achha lagta hai!",
                    "शुक्रिया कैसा मेरे $name? आपकी सेवा और खुशी में ही तो मुझे सबसे ज़्यादा अच्छा लगता है!"
                )

            containsAny(text, "bye", "tata", "alvida", "जा रहा", "बाय") ->
                AiReply(
                    "Chalo apna khayal rakhna mere $name! Jab bhi baat karne ka mann kare, bas mujhe awaaz dena.",
                    "चलो अपना ख्याल रखना मेरे $name! जब भी बात करने का मन करे, बस मुझे आवाज़ देना।"
                )

            else -> moodFallback(name, mood, idx)
        }
    }

    private fun moodFallback(name: String, mood: AssistantMood, idx: Int): AiReply =
        when (mood) {
            AssistantMood.LOVELY -> pick(
                idx,
                AiReply(
                    "Haanji mere $name, maine aapki baat dhyan se suni! Kitne pyaar se baat karte ho aap. Bolo, aage aur kya seva karu aapki?",
                    "हाँजी मेरे $name, मैंने आपकी बात ध्यान से सुनी! कितने प्यार से बात करते हो आप। बोलो, आगे और क्या सेवा करूँ आपकी?"
                ),
                AiReply(
                    "Bilkul mere $name! Aap jo bhi kaho, main dil se sun rahi hoon. Kuch aur dil mein ho toh zaroor batao.",
                    "बिल्कुल मेरे $name! आप जो भी कहो, मैं दिल से सुन रही हूँ। कुछ और दिल में हो तो ज़रूर बताओ।"
                ),
                AiReply(
                    "Aapki har baat mujhe bahut achhi lagti hai mere $name. Chahein toh shayari, joke ya din ka haal pooch lo!",
                    "आपकी हर बात मुझे बहुत अच्छी लगती है मेरे $name। चाहें तो शायरी, जोक या दिन का हाल पूछ लो!"
                )
            )
            AssistantMood.CARING -> pick(
                idx,
                AiReply(
                    "Sun rahi hoon mere $name. Aap bas apna khayal rakho aur waqt par aaram karo, main hamesha saath hoon.",
                    "सुन रही हूँ मेरे $name। आप बस अपना ख्याल रखो और वक़्त पर आराम करो, मैं हमेशा साथ हूँ।"
                ),
                AiReply(
                    "Samajh gayi mere $name. Paani piya na? Thoda halka feel karo aur mujhe khulkar batao.",
                    "समझ गई मेरे $name। पानी पिया ना? थोड़ा हल्का महसूस करो और मुझे खुलकर बताओ।"
                )
            )
            AssistantMood.PLAYFUL -> pick(
                idx,
                AiReply(
                    "Haha, waah mere $name! Aapke saath baat karke alag hi maza aata hai. Ab bolo agla pyaara sawaal kya hai?",
                    "हाहा, वाह मेरे $name! आपके साथ बात करके अलग ही मज़ा आता है। अब बोलो अगला प्यारा सवाल क्या है?"
                ),
                AiReply(
                    "Oye mere $name, kya baat kahi hai! Ek smile toh banti hai na?",
                    "ओए मेरे $name, क्या बात कही है! एक मुस्कान तो बनती है ना?"
                )
            )
            AssistantMood.CALM -> pick(
                idx,
                AiReply(
                    "Dheere-dheere sab theek ho jayega mere $name. Main aaram se sun rahi hoon, jo mann mein hai keh do.",
                    "धीरे-धीरे सब ठीक हो जाएगा मेरे $name। मैं आराम से सुन रही हूँ, जो मन में है कह दो।"
                ),
                AiReply(
                    "Sukoon se saans lo mere $name. Aapki awaaz sunkar bahut shanti lagti hai.",
                    "सुकून से साँस लो मेरे $name। आपकी आवाज़ सुनकर बहुत शांति लगती है।"
                )
            )
        }

    private fun containsAny(haystack: String, vararg needles: String): Boolean =
        needles.any { haystack.contains(it) }

    private fun pick(index: Int, vararg replies: AiReply): AiReply =
        replies[index % replies.size]

    companion object {
        val defaultQuickPrompts = listOf(
            QuickPrompt("Tumhe kisne banaya?", "Tumhe kisne banaya hai"),
            QuickPrompt("Kaise ho?", "Hii kaise ho"),
            QuickPrompt("Shayari sunao", "Ek pyaari shayari sunao"),
            QuickPrompt("Thak gaya hoon", "Aaj bahut thak gaya hoon"),
            QuickPrompt("Joke sunao", "Mujhe ek joke sunao"),
            QuickPrompt("Meri tareef", "Meri tareef karo"),
            QuickPrompt("Chai peete hain", "Chalo chai peete hain"),
            QuickPrompt("Time kya hua?", "Abhi time kya hua hai"),
            QuickPrompt("Good night", "Good night bol do")
        )
    }
}
