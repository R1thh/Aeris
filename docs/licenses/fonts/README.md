# Aeris — Font Licences

Aeris bundles two font families as Compose Multiplatform resources in
`shared/src/commonMain/composeResources/font/`.

Both are unmodified variable-axis TrueType files taken from the official Google Fonts
repository (`github.com/google/fonts`). No conversion, subsetting or third-party mirror was
used.

| Aeris resource | Upstream file | Source | Licence | SHA-256 |
|---|---|---|---|---|
| `plus_jakarta_sans_variable.ttf` | `PlusJakartaSans[wght].ttf` | [`ofl/plusjakartasans`](https://github.com/google/fonts/tree/main/ofl/plusjakartasans) | SIL OFL 1.1 | `89B3FB38AA0D275D7A731D0D817A4F1622B316B4D7FBDEDCF02EE9099FF68BC8` |
| `inter_variable.ttf` | `Inter[opsz,wght].ttf` | [`ofl/inter`](https://github.com/google/fonts/tree/main/ofl/inter) | SIL OFL 1.1 | `29160A80FF49DDCAB2C97711247E08B1FAB27A484A329CE8B813D820DC559031` |

## Copyright

- **Plus Jakarta Sans** — Copyright 2020 The Plus Jakarta Sans Project Authors
  (https://github.com/tokotype/PlusJakartaSans). Designed by Tokotype.
- **Inter** — Copyright 2020 The Inter Project Authors
  (https://github.com/rsms/inter). Designed by Rasmus Andersson.

## Licence

Both families are licensed under the **SIL Open Font License, Version 1.1**.
The full licence texts are stored next to this file:

- [`plus_jakarta_sans_OFL.txt`](plus_jakarta_sans_OFL.txt)
- [`inter_OFL.txt`](inter_OFL.txt)

The SIL OFL permits bundling and redistribution with software provided the copyright notice
and licence accompany the fonts, and that the fonts are not sold on their own. The files here
are byte-identical to upstream, which satisfies the reserved-font-name clause.

## Why the licences are not inside `composeResources`

The Compose resources Gradle plugin only accepts files placed directly inside a resource-type
directory (`drawable/`, `font/`, `values/`, ...). A subdirectory under `font/` makes
`:shared:generateResourceAccessorsForCommonMain` fail with `Access is denied` on the
subdirectory path, so the licence texts live in `docs/licenses/fonts/` instead.
