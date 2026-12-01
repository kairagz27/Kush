package kz.kush

internal fun Exercise.technique(lang: Language): List<String> {
    fun steps(kk: String, ru: String, en: String) = lang.words(kk, ru, en).split('|')
    return when (id) {
        "bench" -> steps(
            "Жауырынды жақындатып, аяқты еденге тіре.|Штанганы кеуденің төменгі бөлігіне бақылап түсір.|Штанганы серпімей, жоғары итер.",
            "Сведи лопатки и упрись стопами в пол.|Подконтрольно опусти гриф к нижней части груди.|Выжми штангу вверх, не отбивая её от груди.",
            "Set your shoulder blades and plant your feet.|Lower the bar under control to the lower chest.|Press up without bouncing the bar."
        )
        "squat" -> steps(
            "Штанганы арқаның жоғарғы бөлігіне қой.|Тізені аяқ ұшымен бір бағытта ұстап, отырып түс.|Табанды еденнен алмай, жоғары тұр.",
            "Положи гриф на верх спины, не на шею.|Опускайся, направляя колени туда же, куда носки.|Встань, сохраняя опору на всю стопу.",
            "Rest the bar on your upper back, not your neck.|Sit down with knees tracking in the direction of your toes.|Stand while keeping pressure through the entire foot."
        )
        "deadlift" -> steps(
            "Штанганы табанның ортасына жақын қой.|Жамбасты артқа жіберіп, денені қатайт.|Штанганы аяққа жақын ұстап, тік тұр.",
            "Поставь стопы так, чтобы гриф был над их серединой.|Отведи таз назад и напряги корпус.|Встань, ведя гриф рядом с ногами, не перегибаясь назад.",
            "Set up with the bar over your midfoot.|Hinge at the hips and brace your torso.|Stand up keeping the bar close, without leaning back."
        )
        "pullup" -> steps(
            "Кермеден қолды иықтан сәл кең ұстап асыл.|Шынтақты төмен жіберіп, жоғары тартыл.|Серпілмей, баяу түс.",
            "Возьмись за перекладину чуть шире плеч.|Тяни локти вниз и подними себя к перекладине.|Опускайся под контролем, без раскачки.",
            "Grip the bar slightly wider than shoulders.|Drive your elbows down and pull yourself up.|Lower under control without swinging."
        )
        "db-curl","hammer-curl" -> {
            val grip = if (id == "hammer-curl") lang.words("Алақанды бір-біріне қарат.", "Держи гантели ладонями друг к другу.", "Hold the dumbbells with palms facing in.")
                else lang.words("Алақанды алға қарат.", "Разверни ладони вперёд.", "Turn your palms forward.")
            listOf(grip) + steps("Шынтақты денеге жуық ұстап, қолды бүк.|Денемен серпілмей түсір.", "Сгибай руки, оставляя локти у корпуса.|Опускай гантели плавно, без раскачки.", "Curl with elbows near your sides.|Lower slowly without leaning or swinging.")
        }
        "leg-press" -> steps(
            "Арқа мен жамбасты орындыққа тіре.|Тізені аяқ ұшына қарай бағыттап, платформаны түсір.|Тізені күрт жазбай итер.",
            "Прижми спину и таз к сиденью.|Опускай платформу, ведя колени по линии носков.|Выжимай платформу без резкого выпрямления коленей.",
            "Keep your back and hips against the seat.|Lower the platform with knees tracking over toes.|Press without snapping your knees straight."
        )
        "lat-pulldown" -> steps(
            "Санды тіреуішпен бекіт.|Шынтақты төмен тартып, тұтқаны кеудеге жақындат.|Тұтқаны бақылап қайтар.",
            "Зафиксируй бёдра под валиком.|Тяни локти вниз, направляя рукоять к верху груди.|Плавно верни рукоять, не раскачиваясь.",
            "Anchor your thighs under the pad.|Pull elbows down and bring the bar toward your upper chest.|Return smoothly without swinging."
        )
        "db-row" -> steps(
            "Денені алға еңкейтіп, арқаңды тұрақты ұста.|Шынтақты жамбасқа қарай тарт.|Денені бұрмай, гантельді түсір.",
            "Наклонись вперёд и стабилизируй корпус.|Веди локоть к тазу.|Плавно опусти гантель, не разворачивая корпус.",
            "Hinge forward and keep your torso steady.|Drive the elbow toward your hip.|Lower without twisting your torso."
        )
        "overhead-press" -> steps(
            "Штанганы иық деңгейінде ұстап, денені қатайт.|Белді шалқайтпай, штанганы бастан жоғары көтер.|Иыққа баяу түсір.",
            "Возьми гриф на уровне плеч и напряги корпус.|Выжми над головой, не прогибая поясницу.|Контролируя вес, верни штангу к плечам.",
            "Hold the bar near shoulder height and brace.|Press overhead without arching your lower back.|Return the bar to your shoulders under control."
        )
        "pushup" -> steps(
            "Қолды иықтан сәл кең қой, денені түзу ұста.|Кеудені еденге қарай түсір.|Жамбасты түсірмей, қайта итеріл.",
            "Поставь ладони чуть шире плеч, держи тело прямым.|Опусти грудь к полу.|Оттолкнись, сохраняя положение таза.",
            "Set hands slightly wider than shoulders and hold a straight line.|Lower your chest toward the floor.|Press back up without letting your hips drop."
        )
        "db-lateral-raise", "cable-lateral-raise" -> steps(
            "Шынтақты сәл бүгіп, иықты бос ұста.|Қолды жанға иық деңгейіне дейін көтер.|Серпілмей, баяу түсір.",
            "Слегка согни локоть и не поднимай плечо к уху.|Подними руку в сторону примерно до уровня плеча.|Опусти вес плавно, без рывка.",
            "Keep the elbow slightly bent and the shoulder relaxed.|Raise to the side to about shoulder height.|Lower under control without jerking."
        )
        "goblet-squat" -> steps(
            "Гантельді екі қолмен кеуде алдында ұста.|Тізені аяқ ұшымен бір бағытта ұстап, отырып түс.|Табанды тіреп, жоғары тұр.",
            "Держи гантель обеими руками у груди.|Присядь, направляя колени по линии стоп.|Поднимись, сохраняя опору на всю стопу.",
            "Hold a dumbbell with both hands in front of your chest.|Squat with knees tracking with your toes.|Stand while keeping your entire foot grounded."
        )
        "kb-swing" -> steps(
            "Гірді екі қолмен ұста, жамбасты артқа жібер.|Жамбасты алға серпіп, гірді иық деңгейіне дейін көтер.|Қайтарда жамбасты қайта артқа жібер.",
            "Возьми гирю двумя руками и отведи таз назад.|Выпрямись за счёт таза, чтобы гиря поднялась примерно до уровня плеч.|На спуске снова согнись в тазобедренных суставах.",
            "Grip the kettlebell with both hands and hinge.|Drive your hips forward, letting the bell swing to about shoulder height.|Hinge again as the bell comes back down."
        )
        "machine-chest-press" -> steps(
            "Орындықты тұтқа кеуде деңгейінде болатындай ретте.|Арқаңды тіреп, тұтқаны алға итер.|Салмақты жайлап қайтар.",
            "Настрой сиденье, чтобы ручки были на уровне груди.|Прижми спину к спинке и выжми ручки вперёд.|Верни ручки плавно, не бросая груз.",
            "Adjust the seat so the handles sit at chest height.|Keep your back on the pad and press forward.|Return smoothly without dropping the stack."
        )
        "face-pull" -> steps(
            "Арқанды бет деңгейіне қой.|Арқан ұштарын екі жаққа созып, бетке тарт.|Денені шалқайтпай, баяу қайтар.",
            "Установи канат примерно на уровне лица.|Тяни его к лицу, разводя концы в стороны.|Верни канат под контролем, не отклоняясь назад.",
            "Set the rope around face height.|Pull toward your face while separating the ends.|Return under control without leaning back."
        )
        "leg-extension" -> steps(
            "Тізені тренажер осіне келтір, валикті сирақтың төменгі бөлігіне қой.|Аяқты серпімей жаз.|Салмақты бақылап түсір.",
            "Совмести колено с осью тренажёра, поставь валик на низ голени.|Разогни ноги без рывка.|Опусти вес под контролем.",
            "Align knees with the machine pivot and set the pad low on the shins.|Extend your knees without kicking.|Lower under control."
        )
        else -> emptyList()
    }
}
