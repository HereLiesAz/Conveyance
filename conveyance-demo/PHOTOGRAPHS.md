# Photographs in the demo

The camera roll in `conveyance-demo` shows seven real photographs. They are bundled as Compose
resources under `src/commonMain/composeResources/drawable/`. None shows a person.

All seven were taken from the sample data that ships inside scikit-image 0.25.2
(`skimage/data/`, in the wheel published on PyPI:
<https://pypi.org/project/scikit-image/0.25.2/>). scikit-image's own code is BSD-3-Clause; the
images carry their own terms, which scikit-image records in the docstrings of
`skimage/data/_fetchers.py`. The source, author and licence below are taken from those docstrings.
They were not checked against the original pages, which could not be reached from the machine that
prepared these files.

Each file was downscaled to at most 900 pixels on its longer side and saved as a JPEG of at most
150 KB with Pillow. Nothing else was changed.

| File | What it is | Author | Licence | Original source |
|---|---|---|---|---|
| `coffee.jpg` | A coffee cup, courtesy of Pikolo Espresso Bar | Rachel Michetti | CC0 ("No copyright restrictions. CC0 by the photographer") | scikit-image `coffee.png` |
| `chelsea.jpg` | Chelsea the cat | Stefan van der Walt | CC0 ("No copyright restrictions. CC0 by the photographer") | scikit-image `chelsea.png` |
| `rocket.jpg` | Launch of DSCOVR on a Falcon 9, Cape Canaveral | SpaceX | Public domain (released by SpaceX) | <https://www.flickr.com/photos/spacexphotos/16511594820/>; release: <http://arstechnica.com/tech-policy/2015/03/elon-musk-puts-spacex-photos-into-the-public-domain/> |
| `hubble.jpg` | Hubble eXtreme Deep Field | NASA (Hubble Space Telescope) | Public domain ("captured by NASA and may be freely used in the public domain") | <http://hubblesite.org/newscenter/archive/releases/2012/37/image/a/>; terms: <http://www.nasa.gov/audience/formedia/features/MP_Photo_Guidelines.html> |
| `grass.jpg` | Grass, greyscale crop | linolafett (DeviantArt) | CC0 | <https://www.deviantart.com/linolafett/art/Grass-01-434853879> |
| `brick.jpg` | A brick wall, greyscale, perspective-corrected and cropped by scikit-image | CC0Textures (now ambientCG) | CC0 | <https://cc0textures.com/view.php?tex=Bricks25> |
| `gravel.jpg` | Gravel, greyscale crop | CC0Textures (now ambientCG) | CC0 | <https://cc0textures.com/view.php?tex=Gravel04> |

Public domain and CC0 need no attribution. It is given here anyway, because the people who made
these pictures are the reason the demo has anything to show.

The Hubble image is customarily credited as "NASA, ESA, and the HUDF09 Team". scikit-image
describes it as a NASA image free to use in the public domain, and that is the basis on which it is
included; if that ever turns out to be wrong for the ESA share of the credit, this is the file to
replace.

scikit-image's `coins.png` (Greek coins, Brooklyn Museum) was considered and left out: its terms
are "no known copyright restrictions", which is a museum's rights statement, not a public-domain
dedication or CC0.
