package com.hadihariri.sketchpad.learn

import com.hadihariri.sketchpad.theory.Chord
import com.hadihariri.sketchpad.theory.ChordQuality
import com.hadihariri.sketchpad.theory.Note

/**
 * The Chords skill: how chords are built, so you can make your own instead of memorising charts.
 *
 * The first three lessons are written. The rest are listed so you can see where the path goes.
 */
object ChordsSkill {
    private fun chord(root: String, quality: ChordQuality = ChordQuality.MAJOR) = Chord(Note.parse(root), quality)
    private val A = chord("A")
    private val Am = chord("A", ChordQuality.MINOR)
    private val A7 = chord("A", ChordQuality.DOMINANT7)
    private val C = chord("C")
    private val E = chord("E")
    private val Em = chord("E", ChordQuality.MINOR)
    private val E7 = chord("E", ChordQuality.DOMINANT7)
    private val D7 = chord("D", ChordQuality.DOMINANT7)
    private val F = chord("F")
    private val G = chord("G")

    /** A shape plus one extra note on top, for hearing "what if we added this?". */
    private fun with(shape: ChordShape, extra: Int) = shape.midi + extra

    /** A shape with one string moved, for hearing "what if we changed this note?". */
    private fun moved(shape: ChordShape, string: Int, fret: Int) = shape.withFret(string, fret).midi

    val whatMakesAChord = Lesson(
        id = "chords-1",
        title = "What makes a chord",
        subtitle = "Root, third, fifth",
        steps = listOf(
            LessonStep.Listen(
                title = "Listen first",
                prompt = "Two chords. Play each a few times.",
                chords = listOf(OpenShapes["C"], OpenShapes["Am"]),
                question = "Which one sounds brighter?",
                options = listOf("C", "Am"),
                usual = 0,
                explanation = "Most people hear C as brighter. Both are made the same way, from three notes stacked on a root. One of those notes sets the mood, and you'll meet it in the next lesson.",
            ),
            LessonStep.Rule(
                title = "The recipe",
                intro = "Every chord starts from a root note and stacks others on top at fixed distances.",
                recipes = listOf(C),
                rule = "R, then 4 frets up for the 3, then 3 more for the 5.",
                detail = "In C that's C, E and G. A chord chart just spreads those three notes across six strings, some of them twice.",
                outro = "That's why charts have five or six dots but only three different notes.",
            ),
            LessonStep.Build(
                title = "Find the odd one out",
                prompt = "This is almost C, but one string plays a note that isn't C, E or G. Fix it.",
                target = C,
                start = ChordShape.parse(C, "x32000"),
                labels = Labels.ALL,
                hint = "Look for the dot with no job. Move it up one fret and see what it becomes.",
            ),
            LessonStep.UseIt(
                title = "Use it in a song",
                prompt = "C, Am, F and G are all built from the same recipe. Here they are as a loop.",
                loop = listOf(C, Am, F, G),
                loopNote = "Four chords, one idea: a root with a 3 and a 5 on top.",
                takeaway = "A chord is a root with a 3 and a 5",
                takeawayDetail = "Every chart you'll ever see is that recipe, spread across the strings.",
            ),
        ),
    )

    val majorOrMinor = Lesson(
        id = "chords-2",
        title = "Major or minor",
        subtitle = "One fret changes the mood",
        steps = listOf(
            LessonStep.Listen(
                title = "Listen first",
                prompt = "Two chords with the same root. Play each a few times.",
                chords = listOf(OpenShapes["A"], OpenShapes["Am"]),
                question = "The second one sounds…",
                options = listOf("Happier", "Sadder", "The same"),
                usual = 1,
                explanation = "Most people hear Am as sadder. Only one note changed, and only by one fret.",
            ),
            OpenShapes["A"].let { a ->
                LessonStep.Guess(
                    title = "Which note moved?",
                    shape = a,
                    prompt = "This is A major. Lower one note by a fret to make it sad. Tap each to hear it.",
                    options = listOf(
                        GuessOption("A", "the R", moved(a, 3, 1)),
                        GuessOption("C#", "the 3", moved(a, 4, 1)),
                        GuessOption("E", "the 5", moved(a, 2, 1)),
                    ),
                    answer = 1,
                    explanation = "The 3. Drop C# to C and A major becomes A minor. The other two just sound wrong.",
                )
            },
            LessonStep.Rule(
                title = "The rule behind it",
                intro = "Major and minor share the root and the 5. Only the 3 is different.",
                recipes = listOf(A, Am),
                rule = "The b3 is the 3 moved down one fret.",
                detail = "Find the 3 in any major chord, lower it a fret, and you have the minor chord.",
                outro = "That works for every major chord, open or barred.",
            ),
            LessonStep.Build(
                title = "Build Am",
                prompt = "Start from A major. Make it minor.",
                target = Am,
                start = OpenShapes["A"],
                labels = Labels.ALL,
                hint = "Find the 3 and move it down one fret.",
            ),
            LessonStep.Build(
                title = "Now Em, on your own",
                prompt = "Same rule, new chord. Here is E major. Make it minor.",
                target = Em,
                start = OpenShapes["E"],
                labels = Labels.NONE,
                hint = "The 3 of E is G#. Find it, then lower it a fret. If there's no fret below, let the string ring open.",
            ),
            LessonStep.UseIt(
                title = "Use it in a song",
                prompt = "Swap major for minor and the mood flips. Here's a loop with both.",
                loop = listOf(Am, Em, Am, E),
                loopNote = "Listen to the last bar: E major instead of Em pulls you back to Am.",
                takeaway = "You can turn any major chord minor",
                takeawayDetail = "Find the 3, lower it one fret.",
            ),
        ),
    )

    val addTheB7 = Lesson(
        id = "chords-3",
        title = "Add the b7",
        subtitle = "Build A7, E7 and D7 yourself",
        steps = listOf(
            LessonStep.Listen(
                title = "Listen first",
                prompt = "Two chords. Play each a few times and notice what changes.",
                chords = listOf(OpenShapes["A"], OpenShapes["A7"]),
                question = "The second one sounds…",
                options = listOf("Happier", "Bluesier", "Sadder", "The same"),
                usual = 1,
                explanation = "Most people hear A7 as bluesier, as if it wants to move somewhere. It's A major with one note added.",
            ),
            OpenShapes["A"].let { a ->
                LessonStep.Guess(
                    title = "Something was added",
                    shape = a,
                    prompt = "This is A major. A7 keeps all of it and adds one note. Tap each to hear it over the A.",
                    options = listOf(
                        GuessOption("F#", "", with(a, 66)),
                        GuessOption("G", "", with(a, 67)),
                        GuessOption("G#", "", with(a, 68)),
                    ),
                    answer = 1,
                    explanation = "G. It's the one that sounds like the blues. F# sounds sweet and G# clashes with the root.",
                )
            },
            LessonStep.Rule(
                title = "The rule behind it",
                intro = "A7 is A major with one more note on the recipe.",
                recipes = listOf(A, A7),
                rule = "The b7 is 2 frets below the root.",
                detail = "A is on the 5th fret of the low E string, so G is on the 3rd. It works the same on every string.",
                outro = "That one rule gives you every 7 chord: E7, D7, B7, C7… You never need to memorise their shapes.",
            ),
            LessonStep.Build(
                title = "Build A7",
                prompt = "Start from A major. Find a G you can add to this shape.",
                target = A7,
                start = OpenShapes["A"],
                labels = Labels.ROOT_ONLY,
                hint = "Find an A, then go 2 frets down. Sometimes that means taking a finger off.",
            ),
            LessonStep.Build(
                title = "Now E7, on your own",
                prompt = "Same rule, new root. Here is E major. Add the b7.",
                target = E7,
                start = OpenShapes["E"],
                labels = Labels.NONE,
                hint = "Find an E, then go 2 frets down to find D.",
            ),
            LessonStep.UseIt(
                title = "Use it in a song",
                prompt = "The blues uses 7 chords all the way through. You can build all of these now.",
                loop = listOf(A7, D7, A7, E7),
                loopNote = "D7 is new. Same rule: find D, add the C two frets below.",
                takeaway = "You can build any 7 chord",
                takeawayDetail = "Find the root, then add the note 2 frets below it.",
            ),
        ),
    )

    val skill = Skill(
        id = "chords",
        title = "Chords",
        blurb = "How they're built, so you can make your own",
        lessons = listOf(
            whatMakesAChord,
            majorOrMinor,
            addTheB7,
            Lesson("chords-4", "Find your own shapes", "The same notes, anywhere on the neck"),
            Lesson("chords-5", "Minor sevens", "Mix what you know"),
            Lesson("chords-6", "Use them in a song", "Write with your new chords in Compose"),
        ),
    )
}
