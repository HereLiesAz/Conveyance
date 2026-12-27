# conveyance-score

A product declared as places and acts, checked for holes, and composed at each moment into only what
the person needs. No UI toolkit. Design: [`docs/PREDICTIVE.md`](../docs/PREDICTIVE.md).

~~~kotlin
val product = score("quicloc") { /* places and acts */ }

product.check()                                   // holes; empty means it can run
val screen = product.screen(moment, habits, last) // what is there, and what is held
screen.recall("friend")                           // the one gesture, searched
product.forecast()                                // every situation, in words
~~~

| Call | Gives |
|---|---|
| `check()` | no root, unreachable place, dead gate, destruction with no way back, undecided first act, a name that instructs, and whatever core refuses |
| `screen()` | the present things with why, verb, weight, reversibility and blocker; the rest held |
| `Habits` | the person's usual next act, on device; decides presence only |
| `compile()` | the `conveyance-core` `Act` behind a declared one |

The application reports the `Moment`: what is in hand, running, refused, shut, recoverable, in
effect, offline, and how many of each subject exist. Nothing in it is guessed.

Rendering is `ScoreStage` in `conveyance-compose`:

~~~kotlin
val session = remember { ScoreSession(product) { act -> run(act) } }
ConveyanceHost { ScoreStage(session, World(shut = shut, counts = counts, offline = offline)) }
~~~
