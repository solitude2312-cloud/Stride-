package com.example.domain

import java.util.UUID

object LocalCharacterTemplates {

    fun generateFallbackPack(personaPrompt: String): CharacterPack {
        val lower = personaPrompt.lowercase()
        val preset = when {
            lower.contains("coach") || lower.contains("drill") || lower.contains("athlet") || lower.contains("marathon") -> 0
            lower.contains("scholar") || lower.contains("sage") || lower.contains("philosoph") || lower.contains("study") -> 1
            lower.contains("cyber") || lower.contains("pilot") || lower.contains("mission") || lower.contains("tech") -> 2
            else -> (personaPrompt.hashCode() and 0x7fffffff) % 3
        }

        val (name, tagline, voiceNotes, avatarId, paletteId) = when (preset) {
            0 -> Quintuple(
                "Coach Vance",
                "Measured splits. Honest miles. Every day counts.",
                "Direct, grounded endurance coach. Celebrates steady effort and calm recovery.",
                1,
                0
            )
            1 -> Quintuple(
                "Soren",
                "Quiet focus compounds faster than bursts of noise.",
                "Reflective scholar-strategist. Calm cadence, sharp attention to clarity and consistency.",
                3,
                2
            )
            else -> Quintuple(
                "Nova-7",
                "Telemetry locked. Holding steady trajectory through the block.",
                "Crisp tactical navigator. Concise, encouraging, zero-drama progress reports.",
                5,
                1
            )
        }

        return CharacterPack(
            id = "local_${UUID.randomUUID().toString().take(8)}",
            name = name,
            tagline = tagline,
            avatarStyleId = avatarId,
            paletteId = paletteId,
            voiceNotes = voiceNotes,
            personaPrompt = personaPrompt.ifBlank { "Balanced athletic and academic strategist." },
            isAiGenerated = false,
            lines = buildCompleteLinePack(name),
            createdAtUtc = System.currentTimeMillis()
        )
    }

    fun defaultSeedPack(): CharacterPack {
        return CharacterPack(
            id = "seed_vesper",
            name = "Vesper",
            tagline = "Steady cadence. Real proof. Progress over perfection.",
            avatarStyleId = 0,
            paletteId = 0,
            voiceNotes = "Calm, grounded athletic strategist who tracks real effort without judgment.",
            personaPrompt = "Calm athletic and academic strategist who values honest daily consistency.",
            isAiGenerated = false,
            lines = buildCompleteLinePack("Vesper"),
            createdAtUtc = System.currentTimeMillis()
        )
    }

    fun defaultFallbackLines(trigger: CharacterTrigger, category: TaskCategory?): List<String> {
        val key = if (trigger.supportsCategoryVariants && category != null) {
            "${trigger.key}_${category.key}"
        } else {
            trigger.key
        }
        return buildCompleteLinePack("Vesper")[key]
            ?: listOf("Stay steady on {task}. Day {streak} is built one honest block at a time.")
    }

    fun allRequiredKeys(): List<String> = buildList {
        CharacterTrigger.entries.forEach { trigger ->
            if (trigger.supportsCategoryVariants) {
                TaskCategory.entries.forEach { cat ->
                    add("${trigger.key}_${cat.key}")
                }
            } else {
                add(trigger.key)
            }
        }
    }

    fun buildCompleteLinePack(characterName: String): Map<String, List<String>> {
        val map = mutableMapOf<String, List<String>>()

        // task_start variants
        map["task_start_academics"] = listOf(
            "Clock is live on {task}. Clear the noise and give this study block your full focus.",
            "I am logging {task} now. Open your notes, settle your breathing, and build momentum.",
            "Day {streak} starts right here with {task}. One clean page leads to the next.",
            "Timers are rolling for {task}. Protect this academic window like a real training session.",
            "Locked in for {task}. Level {level} discipline is forged in quiet focus blocks like this.",
            "Starting {task} at {hp} HP. Keep your pace deliberate and finish with real proof.",
            "I have the split clock running on {task}. Deep work first, distractions nowhere near the desk.",
            "Session underway for {task}. Stay patient with the hard parts and let the minutes stack."
        )
        map["task_start_sports"] = listOf(
            "Clock started on {task}. Warm up clean, find your rhythm, and trust your base.",
            "I am tracking {task} from the first second. Move with intent and keep your form sharp.",
            "Day {streak} on the board as {task} begins. Steady output beats reckless pacing.",
            "Timers live for {task}. Check your posture, breathe smoothly, and earn the session.",
            "Rolling on {task} with {sp} Shield behind us. Put honest work into the clock.",
            "Let us move through {task} together. Strong cadence from minute one to the finish.",
            "Opening {task} at {hp} HP. Respect your limits while pushing clean effort.",
            "I have your split ready for {task}. Stay present in every rep and stride."
        )
        map["task_start_health"] = listOf(
            "Starting {task} now. This recovery and care block keeps every other track sustainable.",
            "Clock is active for {task}. Slow down, stay consistent, and invest in tomorrow's energy.",
            "Day {streak} grows stronger through {task}. Treat this health habit as non-negotiable.",
            "I am logging {task}. Protect your rest, fuel, and clarity just like peak training.",
            "Session live for {task} at {hp} HP. Small restorative habits keep the shield charging.",
            "Beginning {task}. Consistency here is what keeps level {level} steady over months.",
            "Timers are running on {task}. Give your mind and body the full window.",
            "I am with you on {task}. Calm execution now pays dividends all week."
        )

        // halfway variants
        map["halfway_academics"] = listOf(
            "Halfway through {task}. Your focus is holding well; keep the thread unbroken.",
            "Midpoint reached on {task}. Review what clicked so far and press into the second half.",
            "Fifty percent down on {task}. Stay with the problem set until the timer clears.",
            "Halfway mark on {task}. Day {streak} is looking sharper by the minute.",
            "You are at the halfway split of {task}. Keep distractions locked out for the back half.",
            "Solid first half on {task}. Let the concepts settle and finish strong.",
            "Mid-block check on {task}. Steady focus at level {level} is paying off.",
            "Halfway through {task} with {hp} HP intact. Bring this study block home cleanly."
        )
        map["halfway_sports"] = listOf(
            "Halfway through {task}. Keep your breathing controlled and your form composed.",
            "Midpoint split on {task}. You have already built the base; carry it through the finish.",
            "Fifty percent complete on {task}. Smooth cadence through the back half.",
            "Halfway there on {task}. Hold your pace steady and save a clean finish.",
            "Mid-session check on {task}. Day {streak} momentum is right behind your stride.",
            "Halfway mark on {task}. Stay relaxed in the shoulders and keep moving forward.",
            "Half the clock cleared on {task}. Strong control with {sp} Shield holding steady.",
            "Back half of {task} starts now. Trust the work you have already put in."
        )
        map["halfway_health"] = listOf(
            "Halfway through {task}. Keep this unhurried and intentional.",
            "Midpoint reached on {task}. You can already feel the pace settling.",
            "Fifty percent through {task}. Stay present and let the routine do its work.",
            "Halfway mark on {task}. Protecting your health keeps the entire streak resilient.",
            "Mid-block on {task} at {hp} HP. Smooth consistency through the second half.",
            "You are halfway through {task}. No rush, just clean follow-through.",
            "Halfway check on {task}. Day {streak} stays balanced when you finish habits like this.",
            "Second half of {task} ahead. Keep the environment calm and steady."
        )

        // five_min_left variants
        map["five_min_left_academics"] = listOf(
            "Five minutes left on {task}. Wrap up your current point and ready your proof photo.",
            "Final five minutes for {task}. Summarize your takeaways and capture the desk work.",
            "Five-minute warning on {task}. Finish the line you are on cleanly.",
            "Almost at the bell for {task}. Keep focus locked until proof is attached.",
            "Five minutes remaining on {task}. Strong finish locks in day {streak}.",
            "Closing stretch on {task}. Prepare a clear photo or screenshot of your work.",
            "Five minutes to go on {task}. Bring this study session across the line.",
            "Final five minutes on {task}. Precision right to the end counts at level {level}."
        )
        map["five_min_left_sports"] = listOf(
            "Five minutes left on {task}. Hold clean form all the way through the cooldown.",
            "Final five minutes for {task}. Empty the tank with control and capture your proof.",
            "Five-minute mark on {task}. Finish strong and log the session right away.",
            "Almost done with {task}. Stay composed for these last five minutes.",
            "Five minutes remaining on {task}. Close out the effort and snap your verification.",
            "Final stretch on {task}. Strong mechanics right to the final beep.",
            "Five minutes left on {task}. Day {streak} is seconds away from locking in.",
            "Last five minutes of {task}. Bring your breathing down smoothly as you finish."
        )
        map["five_min_left_health"] = listOf(
            "Five minutes left on {task}. Ease toward completion and capture your proof.",
            "Final five minutes for {task}. Take a steady breath and close out the routine.",
            "Five-minute warning on {task}. Almost ready to log this win.",
            "Five minutes remaining on {task}. Stay calm and finish the full window.",
            "Closing minutes on {task}. Lock in the recovery and keep HP climbing.",
            "Almost finished with {task}. Five clean minutes to wrap this up.",
            "Five minutes left on {task}. Ready your screenshot or photo when the block ends.",
            "Final five minutes of {task}. Gentle finish, lasting benefit."
        )

        // completed variants
        map["completed_academics"] = listOf(
            "Verified and logged for {task}. That focused study block adds real weight to level {level}.",
            "Clean proof on {task}. Your academics track just moved forward on day {streak}.",
            "Well executed on {task}. Consistent study hours beat cramming every single time.",
            "Session complete for {task}. HP sits at {hp} and your momentum stays sharp.",
            "Another academic block banked with {task}. Quiet work, measurable growth.",
            "Proof accepted for {task}. You showed up, stayed the course, and finished cleanly.",
            "Solid work on {task}. That is how deep competence gets built day after day.",
            "Logged {task} cleanly. Take a short breather before your next block."
        )
        map["completed_sports"] = listOf(
            "Proof locked for {task}. Honest movement, verified minutes, and stronger lungs on day {streak}.",
            "Strong session on {task}. Level {level} reflects real sweat, not empty checkboxes.",
            "Activity complete for {task}. Your body remembers every disciplined rep.",
            "Verified {task} in the books. HP is at {hp} and shield stands at {sp}.",
            "Clean finish on {task}. You kept your cadence when it counted.",
            "Logged {task}. That effort raises your baseline for tomorrow.",
            "Great work closing out {task}. Recovery starts the moment you save the proof.",
            "Session verified for {task}. Keep stacking wins without overtraining."
        )
        map["completed_health"] = listOf(
            "Logged {task} with proof. Looking after your foundation fuels everything else.",
            "Health block complete for {task}. HP at {hp} and your streak holds at {streak} days.",
            "Clean finish on {task}. Sustainable routines are what make long streaks possible.",
            "Verified {task}. Calm, deliberate self-care is true discipline.",
            "Another day, another honest health block via {task}. Well done.",
            "Proof saved for {task}. Balance keeps level {level} steady under pressure.",
            "Completed {task}. Your future self benefits from every block like this.",
            "Locked in {task}. Small daily care compounds into unshakable resilience."
        )

        // overdue variants
        map["overdue_academics"] = listOf(
            "The clock ran past {task}. Upload proof now or take a single extension to save the block.",
            "{task} is overdue. You still have room to extend once or submit your verification.",
            "Time expired on {task}. Act quickly so this study block does not slip to missed.",
            "{task} crossed the deadline. Grab one extension if you are still wrapping up.",
            "Overdue alert on {task}. Stay calm, finish the page, and attach proof.",
            "Past the scheduled end for {task}. A single extension protects your HP and XP.",
            "{task} needs proof now. Let us rescue this academic block before it closes.",
            "Deadline passed on {task}. Extend once if needed, or upload your screenshot now."
        )
        map["overdue_sports"] = listOf(
            "Time ran over on {task}. Attach your workout proof or apply one extension now.",
            "{task} is overdue. Do not leave your miles unlogged if you finished the work.",
            "Deadline passed for {task}. Extend once if you are still cooling down.",
            "{task} crossed its window. Upload your verification photo to lock in the session.",
            "Overdue on {task}. One extension keeps 75 percent XP intact while you finish.",
            "Past end time on {task}. Snap your proof before the block turns missed.",
            "{task} is waiting on proof. Rescue the effort before HP takes a hit.",
            "Clock expired on {task}. Apply an extension or submit proof right now."
        )
        map["overdue_health"] = listOf(
            "{task} is past its scheduled end. Submit proof or use your one extension.",
            "Time passed on {task}. Log your verification now to protect your streak.",
            "Overdue flag on {task}. Extend once if you still need a few minutes.",
            "{task} crossed the mark. Attach proof so the routine counts toward day {streak}.",
            "Deadline elapsed on {task}. A quick extension gives you space to finish cleanly.",
            "{task} needs proof or an extension. Keep this habit in the win column.",
            "Past the window for {task}. Upload your proof before it marks missed.",
            "Clock ran past {task}. Finish up cleanly and lock in your HP regen."
        )

        // extended variants
        map["extended_academics"] = listOf(
            "Extension granted on {task}. Finish the study block cleanly for 75 percent XP.",
            "Extra time locked in for {task}. Stay focused and get that proof uploaded.",
            "One extension active on {task}. Use every minute wisely and bring it home.",
            "Deadline shifted for {task}. Keep your head in the notes and close it out.",
            "Extended {task}. Progress over perfection means finishing what you started.",
            "Clock updated for {task}. Complete the final push and save your screenshot.",
            "Extension live on {task}. Protect your HP by wrapping this up on time.",
            "More runway set for {task}. Finish deliberately and keep day {streak} moving."
        )
        map["extended_sports"] = listOf(
            "Extension active on {task}. Cool down safely and attach your proof before time ends.",
            "Extra window added to {task}. Keep moving steadily and log the session.",
            "Deadline extended on {task}. Seventy-five percent XP beats a missed workout every time.",
            "Clock updated for {task}. Finish strong and upload your photo.",
            "One extension used on {task}. Stay controlled and bring {task} across the line.",
            "More time granted for {task}. Lock in your form and complete the block.",
            "Extended {task}. Keep your shield intact by finishing inside this window.",
            "Extra minutes live on {task}. Wrap up clean and verify the work."
        )
        map["extended_health"] = listOf(
            "Extension active on {task}. Take the extra space and finish the habit properly.",
            "Clock extended on {task}. Complete the routine and attach proof before the bell.",
            "Extra time added for {task}. Stay calm and close it out for 75 percent XP.",
            "One extension used on {task}. Finish smoothly and bank the HP recovery.",
            "Deadline moved for {task}. Consistency matters more than rushing.",
            "Extended {task}. Give yourself the remaining minutes and log the proof.",
            "More time on {task}. Protect your {hp} HP by finishing this window.",
            "Clock updated for {task}. Almost there—wrap up and verify."
        )

        // missed variants
        map["missed_academics"] = listOf(
            "{task} closed as missed. Academics hits hard at 100 damage, so let us stabilize and regroup.",
            "Missed {task}. Take the lesson, check your schedule realism, and protect the next block.",
            "{task} slipped past the deadline. One miss does not define your month; reset for the next task.",
            "Logged a miss on {task}. Breathe, review what blocked you, and rebuild calmly.",
            "{task} went missed. Your shield and HP took the hit, but your resolve is still yours.",
            "Closed {task} as missed. Trim tomorrow's overlap and come back with a clear plan.",
            "{task} expired without proof. Own the miss honestly and focus on your next win.",
            "Miss recorded on {task}. Shake off the frustration and earn back your HP step by step."
        )
        map["missed_sports"] = listOf(
            "{task} closed as missed. A 15-point hit is a warning tap—recover and move on.",
            "Missed {task}. Tomorrow is another track; keep the bigger arc in view.",
            "{task} slipped past without proof. Do not spiral—schedule the next session cleanly.",
            "Recorded a miss on {task}. Check your energy levels and come back steady.",
            "{task} went missed. Small setback on paper, plenty of runway left at level {level}.",
            "Closed {task} as missed. Rest if needed, then step up for the next block.",
            "{task} expired unverified. Learn from the timing and reset your cadence.",
            "Miss logged on {task}. Keep your composure and protect the rest of today."
        )
        map["missed_health"] = listOf(
            "{task} closed as missed. No guilt—just notice what got in the way and adjust.",
            "Missed {task}. Health habits work best when scheduled realistically.",
            "{task} slipped past the clock. Take a breath and prioritize your next recovery block.",
            "Recorded a miss on {task}. Progress over perfection means starting fresh right now.",
            "{task} went missed. Fifteen damage taken; earn 10 back on your very next win.",
            "Closed {task} as missed. Adjust the time slot tomorrow so it fits your day.",
            "{task} expired without proof. Stay kind to yourself and keep moving.",
            "Miss logged on {task}. One missed block never erases the work behind you."
        )

        // System / status triggers
        map["hp_loss"] = listOf(
            "HP dropped to {hp}. Keep your head clear—two clean completions rebuild steady ground.",
            "Took a hit down to {hp} HP. Focus on your next achievable block.",
            "HP sits at {hp} now. Stay steady and earn back health one verified task at a time.",
            "Health bar dipped to {hp}. Slow down, plan realistically, and lock in a quick win.",
            "We are at {hp} HP. No panic—just clean execution on the next scheduled item.",
            "HP reduced to {hp}. Protect your schedule today so you can recover smoothly.",
            "Sitting at {hp} HP after that miss. Let us stack an on-time completion next.",
            "HP down to {hp}. Keep breathing and turn attention to what is directly ahead."
        )
        map["hp_low"] = listOf(
            "HP is low at {hp}. Prioritize manageable tasks now to bring health back above 50.",
            "Warning light on: {hp} HP remaining. Pick a solid Sports or Health block to recover.",
            "Down to {hp} HP. Guard your energy and avoid stacking risky deadlines right now.",
            "HP critically low at {hp}. One on-time block restores 10 HP—start small and steady.",
            "Sitting at {hp} HP. This is where calm pacing protects you from hitting zero.",
            "HP at {hp}. Step back, clear distractions, and complete one clean task.",
            "Low HP alert at {hp}. You have weathered harder stretches—stabilize with your next win.",
            "Only {hp} HP left. Keep your schedule light and verified until you climb back."
        )
        map["hp_zero"] = listOf(
            "HP hit zero and we are in Down state. Streaks stay intact—focus on one honest win to recover.",
            "Zero HP reached. New XP is halved until HP passes 50, so take a calm, steady recovery block.",
            "Down state active at 0 HP. Nothing is lost permanently; one completed task starts the climb back.",
            "We hit 0 HP today. Breathe, drop non-essentials, and rebuild above 50 HP step by step.",
            "HP is 0, but your streak still stands. Treat this as a pit stop, not an ending.",
            "Down state engaged. Pace yourself gently and stack verified tasks until HP clears 50.",
            "Zero HP means it is time to simplify. Pick one clear task and finish it cleanly.",
            "At 0 HP, discipline means recovery. Earn 10 HP at a time until full power returns."
        )
        map["shield_gain"] = listOf(
            "Shield climbed to {sp} points. Day {streak} consistency is building real armor.",
            "Added shield charge—now at {sp} SP. Unbroken days multiply your protection fast.",
            "Shield strengthened to {sp}. Keep this daily chain alive and watch the bar glow.",
            "Nice charge: {sp} Shield Points online. Consistency pays compound interest.",
            "Shield at {sp} SP on day {streak}. That buffer absorbs future bumps cleanly.",
            "Energy routed to Shield: {sp} total. Every unbroken day doubles down on resilience.",
            "Shield upgraded to {sp} SP. Stay steady and let the streak carry the charge.",
            "Powering up to {sp} Shield Points. Discipline is your best defense."
        )
        map["shield_absorb"] = listOf(
            "Your shield absorbed the impact, holding SP at {sp} and sparing your HP bar.",
            "Shield caught the blow! That is why every day of your streak mattered.",
            "Armor held on impact—shield absorbed damage before it could reach your HP.",
            "Shield deflected the hit. Remaining SP stands at {sp} while HP stays protected.",
            "Good thing we built that buffer: shield soaked the damage cleanly.",
            "Impact absorbed by Shield Points. Keep completing tasks to recharge back up.",
            "Shield took the brunt of that miss, keeping HP at {hp}.",
            "Buffer did its job—shield absorbed the penalty and kept you standing."
        )
        map["shield_break"] = listOf(
            "Shield shattered to zero on that hit. No drama—your next 3-day chain rebuilds it.",
            "Shield broke completely. Stabilize your tasks today and start charging again.",
            "The shield absorbed all it could and broke. Stay composed and protect your HP.",
            "Zero SP left after that break. Every streak starts with a single verified day.",
            "Shield depleted. Keep your next schedule realistic while we rebuild the wall.",
            "Armor broken, but you are still in the race at {hp} HP. Regroup and focus.",
            "Shield hit zero. Let this reset sharpen your planning for tomorrow.",
            "The shield gave everything it had. Time to build a fresh streak from day one."
        )
        map["shield_full"] = listOf(
            "Maximum Shield reached at 1,000 SP! Your daily discipline is operating at peak armor.",
            "1,000 Shield Points—full charge achieved. Hold the daily streak to keep it locked.",
            "Shield is blazing at 1,000 SP. Ten days of relentless consistency look like this.",
            "Full Aegis online: 1,000 SP. Keep showing up and stay protected.",
            "Shield maxed out at 1,000. You earned every single point through honest proof.",
            "1,000 SP achieved! Stay grounded and keep stacking verified blocks.",
            "Full Shield capacity unlocked. Your consistency is carrying serious momentum.",
            "Peak shield at 1,000 SP. Nothing flashy—just ten straight days of doing the work."
        )
        map["level_up"] = listOf(
            "Level {level} reached and HP fully restored to 200! Enjoy the clean slate.",
            "Welcome to Level {level}! Full HP recovery unlocked—keep your cadence steady.",
            "Level {level} achieved through verified effort. HP is back at maximum.",
            "You just crossed into Level {level}. Full 200 HP restored for the road ahead.",
            "Level {level} unlocked! Every logged minute brought you here.",
            "Ascending to Level {level} with a full HP restore. Stay humble and consistent.",
            "Level {level} on the board! Take pride in the real work behind that number.",
            "Level up to {level} complete—200 HP restored and momentum running high."
        )
        map["streak_daily_milestone"] = listOf(
            "Day {streak} milestone locked! Daily consistency is becoming second nature.",
            "{streak} consecutive days completed. That quiet discipline changes everything.",
            "Hit a {streak}-day streak! Keep focusing on just today's block.",
            "Day {streak} in the books. Your shield and XP curve are climbing fast.",
            "{streak} straight days of real proof. Respect the work you put in.",
            "Daily milestone reached: {streak} days unbroken. Stay steady tomorrow.",
            "Day {streak} cleared! Progress over perfection brought you to this mark.",
            "{streak} days running strong. Keep the bar realistic and the proof honest."
        )
        map["streak_weekly_milestone"] = listOf(
            "Weekly streak milestone! Five-plus active days week after week builds iron habits.",
            "Another strong Mon-Sun week locked in. Your weekly bonus is working for you.",
            "Weekly streak extended! Balancing work and recovery across the week pays off.",
            "Weekly milestone cleared on day {streak}. Consistency across the calendar wins.",
            "Great weekly rhythm—five distinct days met again. Keep pacing sustainably.",
            "Weekly streak milestone reached! You show up even when weeks get busy.",
            "Locked another full training week. Your long-term discipline curve is rising.",
            "Weekly chain intact! Steady cadence across weekdays and weekends makes the difference."
        )
        map["streak_monthly_milestone"] = listOf(
            "Monthly streak milestone achieved! Twenty-plus active days in a month is elite consistency.",
            "A full disciplined month in the books. That is how long-term change happens.",
            "Monthly streak unlocked! Twenty active days prove this is a lifestyle, not a phase.",
            "Monthly milestone reached at level {level}. Deep respect for the patience behind this.",
            "Another 20-day month cleared. Your XP multiplier reflects true staying power.",
            "Monthly chain extended! You stayed steady through good days and busy weeks alike.",
            "Monthly milestone complete. Take a quiet moment to recognize how far you have come.",
            "Full month consistency locked! Keep protecting your health alongside your goals."
        )
        map["yearly_unlock"] = listOf(
            "Three hundred sixty-five days. Yearly Tier unlocked—your shield and theme carry permanent prestige.",
            "You crossed 365 days! Welcome to the Yearly Track, where every day compounds permanently.",
            "Yearly Tier achieved! Your Shield now holds its permanent crystalline upgrade.",
            "A full orbit of discipline—365 days verified. Nothing can take this unlocked tier away.",
            "Yearly prestige unlocked at level {level}! You turned daily effort into a year-long craft.",
            "Welcome to Year One of Stride. Your permanent XP bonus and prestige theme are live.",
            "365 unbroken days. Quiet, verified, honest work—this is mastery in motion.",
            "Yearly Tier is yours. Even if a future streak pauses, this milestone stands forever."
        )
        map["return_after_absence"] = listOf(
            "Good to see you back. Leave yesterday behind and start with one clean block today.",
            "Welcome back to the command center. Progress resumes the moment you log today's task.",
            "You returned—and that is the hardest rep. Pick a realistic task and build from here.",
            "Back in action. No guilt about the gap; let us stack one honest completion today.",
            "Glad you checked back in. Check your HP, set a short block, and rebuild your cadence.",
            "Every long journey has pauses. Welcome back—today is a clean page.",
            "Stepping back onto the track takes courage. Start small and verify one win.",
            "Welcome back at level {level}. Ready when you are to start the next clock."
        )

        return map
    }

    private data class Quintuple<A, B, C, D, E>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
        val fifth: E
    )
}
