# conveyance-demo

One product built from `conveyance-compose`: a photo tray and three people to send photographs to.
It is shared by the desktop launcher in this module and by `conveyance-demo-android`. It is not
part of a plain `./gradlew build`; include it with `-Pconveyance.includeDemo=true`.

## What it demonstrates

- **One Heroic act.** Send, in the detail place, is the only act declared Heroic. The faces, the
  discard control and the return are declared below it and shrink a little while Send is working.
  For a photograph already sent, the Heroic act is its inverse, Recall, so there is never a second
  hero.
- **Send with an inverse.** A sent photograph stays in the tray as a row marked with its holder.
  The detail place folds back into that slot by itself when the send settles.
- **Escort.** Sending before choosing a person takes you to the row of people, where the gate lives.
- **Discard as a residue.** The photograph leaves the list before the act returns; the collection
  draws what it left in the slot, and the slot shortens over the recovery window until it closes.
- **Exit.** A visible return control, and Android's Back through `Places`.
- **State.** The photographs, who holds them and the chosen person live in `GalleryState`, saved
  with `rememberSaveable` above `Places`. The place stack is saved by `Places`.

The residue is not saved: it holds the act that undoes it, which is a closure. A discard that is
followed by a rotation is final.

## Tests

~~~
./gradlew -Pconveyance.includeDemo=true :conveyance-demo:desktopTest
~~~

`DemoAudit` composes the gallery off-screen with reduced motion on, runs the census and the
Conscience audit over the tray and the detail place, and drives the send, escort and discard flows
through pointer events. It asserts no Error findings, exactly one visible Heroic act on the detail
place, touch targets of at least 48dp, a text contrast of at least 4.5:1, and that `GalleryState`
round-trips through its saver. It prints the warnings it does not fail on.

The audit cannot say the demo looks right. Whether the shapes read, whether the motion feels
weighted, and whether a person finds the return are questions for a screenshot or a person.

## Screenshots

Two paths need no display and write into `conveyance-demo/build/`:

- `AuditGallery` writes `audit/gallery.png`, one frame of the tray.
- `RenderMotion` writes one GIF per verb under `motion/`, driven by the same pointer events a hand
  would send.

To look at the running application, start the desktop launcher under a virtual display and capture
the window:

~~~
xvfb-run -a -s "-screen 0 1280x900x24" sh -c '
  ./gradlew -Pconveyance.includeDemo=true :conveyance-demo:run &
  sleep 60
  import -window root build/demo.png
'
~~~

Skiko falls back to software rendering when there is no GL context, which is expected under Xvfb.
ImageMagick's `import` is one way to capture; any X11 screenshot tool works. This procedure has not
been run for this version of the demo.
