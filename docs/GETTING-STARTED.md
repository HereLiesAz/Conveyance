# Getting started

This page gets one real Conveyance interaction on screen without making you learn the entire framework first. Every Kotlin sample below is complete enough to paste into a Compose Multiplatform project once the dependencies in step 1 resolve.

For philosophy, read the [manifesto](../README.md). For the semantic model and architecture, read the [framework spec](CONVEYANCE-FRAMEWORK.md). For individual rules, examples, ideas, and semantic opt-outs, see [Rules and their opt-outs](RULES-AND-OPTOUTS.md). Which versions of the sibling libraries go with this one is in [Compatibility](COMPATIBILITY.md).

---

## 1. Add the SDK

There are three ways in. They use different coordinates, because JitPack rewrites the group and a local build does not.

### From JitPack

~~~kotlin
// settings.gradle.kts
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}

// build.gradle.kts
dependencies {
    implementation("com.github.HereLiesAz.Conveyance:conveyance-core:<tag>")
    implementation("com.github.HereLiesAz.Conveyance:conveyance-compose:<tag>")
    // optional: the static auditor (plain JVM)
    implementation("com.github.HereLiesAz.Conveyance:conveyance-auditor:<tag>")
}
~~~

`<tag>` is a git tag such as `0.5.2` (the badge at the top of the [README](../README.md) links to the list of builds), or `main-SNAPSHOT` for the tip of `main`. `conveyance-compose` already brings `conveyance-core`.

If your project targets more than one Kotlin platform you may hit a Gradle resolution failure on the split `-android` / `-desktop` artifacts; the per-target exclude that fixes it is in [Publishing](PUBLISHING.md#a-gotcha-for-consumers-with-more-than-one-kotlin-target).

### Against source

~~~kotlin
// settings.gradle.kts
includeBuild("../Conveyance")

// build.gradle.kts
dependencies {
    implementation("com.hereliesaz.conveyance:conveyance-core")
    implementation("com.hereliesaz.conveyance:conveyance-compose")
}
~~~

An included build substitutes projects by their own coordinates, `com.hereliesaz.conveyance:<module>`, so the `com.github...` names above do not apply here and no version is needed.

### From your local Maven repository

~~~bash
git clone https://github.com/HereLiesAz/Conveyance
cd Conveyance
./gradlew :conveyance-core:publishToMavenLocal :conveyance-compose:publishToMavenLocal
~~~

This needs a JDK 21 and an Android SDK (`compileSdk 37`), because the Compose module has an Android target. The artifacts land under the version in `version.properties`.

~~~kotlin
// settings.gradle.kts
dependencyResolutionManagement {
    repositories {
        mavenLocal()
        google()
        mavenCentral()
    }
}

// build.gradle.kts
dependencies {
    implementation("com.hereliesaz.conveyance:conveyance-core:<version from version.properties>")
    implementation("com.hereliesaz.conveyance:conveyance-compose:<version from version.properties>")
}
~~~

Without `mavenLocal()` the artifacts you just published are invisible to your own build.

---

## 2. Declare an Act

An Act is a semantic action, not a button. Every sample from here to step 3 sits in one file:

~~~kotlin
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hereliesaz.conveyance.Act
import com.hereliesaz.conveyance.ActEmphasis
import com.hereliesaz.conveyance.ElementId
import com.hereliesaz.conveyance.Gate
import com.hereliesaz.conveyance.Outcome
import com.hereliesaz.conveyance.SubjectId
import com.hereliesaz.conveyance.compose.ConveyanceHost
import com.hereliesaz.conveyance.compose.Offer
import com.hereliesaz.conveyance.compose.element
import com.hereliesaz.conveyance.compose.tell
import com.hereliesaz.conveyance.compose.yielding

private data class Recipient(val name: String)

private val recipientField = ElementId("recipient.field")
private val recipientAvatar = ElementId("recipient.avatar")

@Composable
fun SendInvoice() {
    var chosenRecipient by remember { mutableStateOf<Recipient?>(null) }

    val send = remember {
        Act.send(
            id = "invoice.send",
            subject = SubjectId("invoice.41"),
            to = recipientAvatar,
            requires = listOf(
                Gate(
                    id = "recipient.chosen",
                    livesAt = recipientField,
                ) { chosenRecipient != null },
            ),
            emphasis = ActEmphasis.Primary,
        )
    }

    val choose = remember {
        Act.alter(
            id = "recipient.choose",
            subject = SubjectId("recipient"),
            property = "recipient",
            target = recipientField,
        ) {
            chosenRecipient = Recipient("Mara")
            Outcome.Done
        }
    }

    // step 3 fills this in
}
~~~

The Act already tells Conveyance:

- what kind of consequence this is (`send` is a Send);
- where it lands (`recipientAvatar`);
- what blocks it, and where that can be resolved (`recipientField`);
- whether it can be reversed (it cannot: no `inverse`);
- how broad its consequence is (`Scope.Item` by default);
- how much functional emphasis the product intends for it.

From that the framework can derive state, verb, weight, motion grammar, routing evidence, and audit evidence.

The `to` and `livesAt` addresses are promises about the screen. They only mean something once an element with that address is composed, which step 3 does. Until then the Send has nowhere to travel, and it does so silently.

---

## 3. Offer the Act

Wrap the surface in `ConveyanceHost`, render each Act with `Offer`, and give every address an Act points at an element to be:

~~~kotlin
    ConveyanceHost {
        Column {
            Offer(send) {
                Box(
                    Modifier
                        .tell(owesTell, weight)
                        .yielding(yielding, weight)
                        .clickable { engage() },
                ) {
                    BasicText("Send")
                }
            }

            // Offered at recipientField, so this element is that address.
            Offer(choose, element = recipientField) {
                Box(Modifier.clickable { engage() }) {
                    BasicText(chosenRecipient?.name ?: "Recipient")
                }
            }

            // The destination. Without a composed element at this address the Send has nowhere to land.
            Box(Modifier.size(48.dp).element(recipientAvatar)) {
                BasicText(chosenRecipient?.name?.take(1) ?: "?")
            }
        }
    }
~~~

Engage **Send** before choosing anyone. The Act is blocked by a Gate that already names where resolution lives, so the binding resists at the point of contact and escorts toward the resolver instead of doing nothing.

Engage the recipient, then **Send** again. The same offered element passes through the Act lifecycle rather than outsourcing progress and result to unrelated UI, and the Send travels to the avatar.

Inside `Offer`'s content, `engage()`, `owesTell`, `weight`, `yielding` and `state` come from the `ActScope`. Text on screen should name things; it does not need to tell a person how to use them.

---

## 4. Use Act emphasis as a functional hierarchy

Every Act has one emphasis level. The factories default to `Supporting`, so an Act that does not say anything claims nothing:

~~~kotlin
ActEmphasis.Heroic
ActEmphasis.Primary
ActEmphasis.Secondary
ActEmphasis.Tertiary
ActEmphasis.Supporting
~~~

Think of the visible Acts on a screen like a document outline:

~~~text
Heroic     ≈ page title
Primary    ≈ h1
Secondary  ≈ h2
Tertiary   ≈ h3
Supporting ≈ lower-level action
~~~

This hierarchy belongs to Acts: what they do for the interaction. It is not Employment and it is not UI state.

An Act keeps the level it declares:

~~~kotlin
act.emphasis
~~~

Compose resolves that declaration against the other visible Acts and hands the control only the result, as `emphasis` on its `ActScope`:

~~~kotlin
Offer(publish) {
    val treatment = MyTheme.actTreatment(emphasis)
    PublishControl(treatment)
}
~~~

(`MyTheme` and `PublishControl` stand for your own code; `emphasis` is `ActScope.emphasis`. The older `resolvedEmphasis()` still compiles and returns the same value, and is deprecated.)

A screen may present at most one Heroic Act. If two or more visible Acts claim Heroic, there is no unique title. The entire visible Act outline resolves one level lower:

~~~text
Heroic     → Primary
Primary    → Secondary
Secondary  → Tertiary
Tertiary   → Supporting
Supporting → Supporting
~~~

Conscience reports this as `HeroOfTheHill` so the developer can choose the Act that actually owns the hill.

Conveyance does not define `Heroic = huge yellow button` or any other universal appearance. Compose already has theming and token machinery. Your theme decides how resolved Act emphasis becomes shape, typography, color, motion, space, haptics, sound, or surrounding response.

---

## 5. Put working elements to work

A working element must do at least four distinct jobs:

~~~kotlin
Employment.Working(
    Job.Invite,
    Job.Report,
    Job.Progress,
    Job.Interrupt,
)
~~~

You attach it to an element that is not itself an `Offer`, with `Modifier.element(id, employment = ...)`. The registry already credits the jobs it can prove (`Invite`, `Locate`, `Identify`, `Receive`), so a declaration only needs to add what it cannot see.

Do not pad the set to satisfy the constructor. Reimagine the object until the jobs are real. Today a declared job is credited as declared and is not checked against what the element renders, so a padded declaration passes, and defeats the point.

If an element is intentionally non-operational, say so:

~~~kotlin
Employment.Ambient
~~~

That is a semantic opt-out, not an enforcement bypass: it says the element is not a working one, and an Ambient element that offers an Act contradicts itself.

---

## 6. Let Conscience look at the whole surface

The live Compose registry can produce an `AuditFrame` containing element geometry, observed jobs, offered Acts, Gates, consequences, reversibility, and declared Act emphasis. To run Conscience over a real screen, hand the host a registry and ask it for a frame once the screen has composed (a Compose UI test is the usual place):

~~~kotlin
import com.hereliesaz.conveyance.Conscience
import com.hereliesaz.conveyance.compose.ElementRegistry

val registry = ElementRegistry()
// setContent { ConveyanceHost(registry = registry) { SendInvoice() } }

val findings = Conscience.audit(registry.auditFrame("send-invoice"))
findings.forEach(::println)
check(!Conscience.blocks(findings))
~~~

Conscience uses the evidence relationally. **Expect findings on the screen from step 3.** None of its elements does four jobs yet: the Send has one (`Invite`), the recipient field has three (`Invite`, `Locate` and `Receive`, all derived), and the avatar has one (`Receive`, derived, because the Send lands there). A finding looks like:

~~~text
[Warning] IdleWorker at send-invoice
Found: recipient.avatar is doing 1 jobs
Try: Reimagine it until it honestly does four jobs. Enrich interface objects.
Examples, ideas, and opt-out: https://github.com/HereLiesAz/Conveyance/blob/main/docs/RULES-AND-OPTOUTS.md#employment
~~~

Honor it by making the element do more, and declaring only what is true. The avatar can identify who the invoice went to, report who is currently chosen, and confirm that the invoice arrived. With the derived `Receive` that is four (add `import com.hereliesaz.conveyance.Employment` and `import com.hereliesaz.conveyance.Job`):

~~~kotlin
Box(
    Modifier.size(48.dp).element(
        recipientAvatar,
        employment = Employment.Working(Job.Identify, Job.Report, Job.Confirm),
    ),
) {
    BasicText(chosenRecipient?.name?.take(1) ?: "?")
}
~~~

Declare `Job.Confirm` only if the avatar really shows the send landing (a mark, a count, a settle), and `Job.Report` only if it really shows the current choice. Or, where an element is genuinely decorative, declare `Employment.Ambient` instead. Do not do both to silence the warning.

If several nearby under-employed elements collectively describe one richer object, `ConsolidationAdvisor` can recommend combining them instead of issuing repetitive individual warnings. When the pattern matches a component the SDK already ships, the recommendation can name the replacement directly: for example `Offer`, `Form`, `Collection`, or `Places`.

If two or more visible Acts claim Heroic, Conscience reports `HeroOfTheHill`. The Acts themselves are not mutated; Compose simply resolves the screen's functional hierarchy one rung lower until one Act owns the Heroic slot.

Conscience reports; it does not gate anything by itself. See [Framework §12](CONVEYANCE-FRAMEWORK.md#12-conscience-is-a-design-critic-with-runtime-evidence) for what it does and does not do today.

---

## 7. Core constructions to know

### `Offer`

One Act lifecycle, one continuous identity.

### `Form`

A group of related fields and completion behavior treated as a coherent form rather than independent validation fragments.

### `Collection`

A repeating set of identified Subjects with creation and recovery behavior.

### `Places`

Continuity between a Place and the Element it came from, plus Return.

### `Gate`

A resolvable blocker that knows where resolution lives.

### `Employment.Ambient`

The explicit non-working opt-out from the four-job rule.

---

## 8. Reversible destruction

Ordinary destruction requires an inverse:

~~~kotlin
val document = SubjectId("document.7")
val collection = ElementId("documents")

val restore = Act.create(
    id = "document.restore",
    subject = document,
    into = collection,
)

val delete = Act.destroy(
    id = "document.delete",
    subject = document,
    target = collection,
    inverse = restore,
)
~~~

If reality genuinely provides no inverse, use the named exception:

~~~kotlin
val submission = SubjectId("submission.3")
val authority = ElementId("authority")

Act.destroyIrreversibly(
    id = "submission.finalise",
    subject = submission,
    target = authority,
)
~~~

Do not weaken ordinary destruction just because an exception exists.

---

## 9. Continue from here

- [Manifesto](../README.md): the authored philosophy.
- [Framework spec](CONVEYANCE-FRAMEWORK.md): the semantic model and architecture.
- [Rules and opt-outs](RULES-AND-OPTOUTS.md): the reference linked by linter findings.
- [Clauses](SPEC-CLAUSES.md): the numbered rules code and other libraries cite.
- [Compatibility](COMPATIBILITY.md): which versions of the sibling libraries pair with this one.
- [Core README](../conveyance-core/README.md): model-focused module guide.
- [Compose README](../conveyance-compose/README.md): binding-focused module guide.
- [`convey`](https://github.com/HereLiesAz/convey): a separate implementation of the manifesto.
- [`convey-web`](https://github.com/HereLiesAz/convey-web): a separate web implementation.

The important habit is simple: when you find yourself adding an explanation, a detached status object, or another one-purpose control, ask whether the interface could demonstrate the relationship instead.
